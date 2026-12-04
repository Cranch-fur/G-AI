/*
 * G AI Windows launcher. Starts the bundled Java runtime in-process (like jpackage's
 * launcher), so the process is "G AI.exe" (taskbar identity, autostart path detection).
 * Layout next to the exe:  app\*.jar   runtime\bin\server\jvm.dll
 */
#define WIN32_LEAN_AND_MEAN
#ifndef UNICODE
#define UNICODE
#endif
#ifndef _UNICODE
#define _UNICODE
#endif
#include <windows.h>
#include <shellapi.h>
#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <wchar.h>

typedef jint(JNICALL *CreateJavaVM_t)(JavaVM **, void **, void *);

static void fail(const wchar_t *msg) {
    MessageBoxW(NULL, msg, L"G AI", MB_ICONERROR | MB_OK);
    ExitProcess(1);
}

static wchar_t g_dir[MAX_PATH];

static DWORD WINAPI run_java(LPVOID unused) {
    (void)unused;
    wchar_t path[MAX_PATH * 2];

    swprintf(path, MAX_PATH * 2, L"%ls\\runtime\\bin", g_dir);
    SetDllDirectoryW(path);
    swprintf(path, MAX_PATH * 2, L"%ls\\runtime\\bin\\server\\jvm.dll", g_dir);
    HMODULE jvm = LoadLibraryW(path);
    if (!jvm) fail(L"Could not load the bundled Java runtime (runtime\\bin\\server\\jvm.dll).");
    CreateJavaVM_t create = (CreateJavaVM_t)(void *)GetProcAddress(jvm, "JNI_CreateJavaVM");
    if (!create) fail(L"Bundled Java runtime is damaged (JNI_CreateJavaVM missing).");

    /* Class path: app\*.jar, relative to the exe folder (made the working directory) so
       non-ASCII install paths don't matter (JVM options are in the ANSI code page). */
    SetCurrentDirectoryW(g_dir);
    size_t cap = 1 << 16, len = 0;
    char *cp = malloc(cap);
    len = (size_t)snprintf(cp, cap, "-Djava.class.path=");
    WIN32_FIND_DATAA fd;
    HANDLE h = FindFirstFileA("app\\*.jar", &fd);
    if (h == INVALID_HANDLE_VALUE) fail(L"The app\\ folder with the program files is missing.");
    int first = 1;
    do {
        size_t need = strlen(fd.cFileName) + 8;
        if (len + need >= cap) { cap *= 2; cp = realloc(cp, cap); }
        len += (size_t)snprintf(cp + len, cap - len, "%sapp\\%s", first ? "" : ";", fd.cFileName);
        first = 0;
    } while (FindNextFileA(h, &fd));
    FindClose(h);

    JavaVMOption opts[] = {
        {cp, NULL},
        {"-Dfile.encoding=UTF-8", NULL},
        {"-Dsun.stdout.encoding=UTF-8", NULL},
        {"-Xss2m", NULL},
        {"-XX:+UseSerialGC", NULL},
        {"-Xms32m", NULL},
    };
    JavaVMInitArgs args = {0};
    args.version = JNI_VERSION_10;
    args.nOptions = sizeof(opts) / sizeof(opts[0]);
    args.options = opts;
    args.ignoreUnrecognized = JNI_FALSE;

    JavaVM *vm;
    JNIEnv *env;
    if (create(&vm, (void **)&env, &args) != JNI_OK) fail(L"Could not start the Java runtime.");

    jclass mainCls = (*env)->FindClass(env, "com/gai/assistant/desktop/MainKt");
    if (!mainCls) { (*env)->ExceptionDescribe(env); fail(L"Main class not found in app\\desktop.jar."); }
    jmethodID mainId = (*env)->GetStaticMethodID(env, mainCls, "main", "([Ljava/lang/String;)V");
    if (!mainId) { (*env)->ExceptionDescribe(env); fail(L"main() not found."); }

    /* Pass our own command-line arguments through (e.g. --tray from autostart). */
    int argc = 0;
    LPWSTR *argv = CommandLineToArgvW(GetCommandLineW(), &argc);
    jclass strCls = (*env)->FindClass(env, "java/lang/String");
    jobjectArray jargs = (*env)->NewObjectArray(env, argc > 1 ? argc - 1 : 0, strCls, NULL);
    for (int i = 1; i < argc; i++) {
        jstring s = (*env)->NewString(env, (const jchar *)argv[i], (jsize)wcslen(argv[i]));
        (*env)->SetObjectArrayElement(env, jargs, i - 1, s);
    }
    LocalFree(argv);

    (*env)->CallStaticVoidMethod(env, mainCls, mainId, jargs);
    int code = 0;
    if ((*env)->ExceptionCheck(env)) { (*env)->ExceptionDescribe(env); code = 1; }
    (*vm)->DetachCurrentThread(vm);
    (*vm)->DestroyJavaVM(vm); /* waits for the UI threads; exitApplication() ends the process */
    return (DWORD)code;
}

int WINAPI wWinMain(HINSTANCE hi, HINSTANCE hp, PWSTR cmd, int show) {
    (void)hi; (void)hp; (void)cmd; (void)show;
    GetModuleFileNameW(NULL, g_dir, MAX_PATH);
    wchar_t *slash = wcsrchr(g_dir, L'\\');
    if (slash) *slash = 0;
    /* Java main on its own thread with a roomy stack, as the JDK launchers do. */
    HANDLE t = CreateThread(NULL, 8 * 1024 * 1024, run_java, NULL, STACK_SIZE_PARAM_IS_A_RESERVATION, NULL);
    if (!t) fail(L"Could not create the main thread.");
    WaitForSingleObject(t, INFINITE);
    DWORD code = 0;
    GetExitCodeThread(t, &code);
    return (int)code;
}

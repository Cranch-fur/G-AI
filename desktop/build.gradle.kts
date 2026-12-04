import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    // Same design system / themes / glass as the Android app.
    sourceSets["main"].kotlin.srcDir("../shared/src")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    // -PtargetOs=windows bundles the Windows Skia natives (for cross-building the .exe on Linux).
    val targetOs = (findProperty("targetOs") as String?) ?: "current"
    implementation(if (targetOs == "windows") compose.desktop.windows_x64 else compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
    implementation("net.java.dev.jna:jna:5.15.0")
    implementation("net.java.dev.jna:jna-platform:5.15.0")
}

// Reuse the Android app's translations (all 16 languages) on desktop.
val copyAndroidStrings by tasks.registering(Copy::class) {
    from("../app/src/main/res") { include("values*/strings.xml") }
    into(layout.buildDirectory.dir("generated/gai-strings/strings/android"))
}
sourceSets["main"].resources.srcDir(layout.buildDirectory.dir("generated/gai-strings"))
tasks.named("processResources") { dependsOn(copyAndroidStrings) }

compose.desktop {
    application {
        mainClass = "com.gai.assistant.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Exe, TargetFormat.Msi)
            packageName = "G AI"
            packageVersion = "1.1.0"
            description = "Ask Google Search AI Mode from the taskbar"
            vendor = "Cranch"
            copyright = "© 2026 Cranch"
            modules("java.prefs")
            windows {
                iconFile.set(project.file("icons/gai.ico"))
                menuGroup = "G AI"
                shortcut = true
                perUserInstall = true
                dirChooser = true
                upgradeUuid = "6b7f0c2e-8a7d-4a7e-9d3b-5f0f6c1d2e41"
            }
        }
        buildTypes.release.proguard { isEnabled.set(false) }
    }
}

// Cross-build helper: app jar + all runtime jars in one folder, for the Windows launcher
// (see packaging/windows). Run with -PtargetOs=windows so Skia natives are the Windows ones.
val stageWindowsApp by tasks.registering(Sync::class) {
    from(tasks.named("jar"))
    from(configurations.named("runtimeClasspath"))
    into(layout.buildDirectory.dir("windows/app"))
}

dependencies { testImplementation(compose.desktop.currentOs) }

// Offscreen screenshots of the popup (themes + intro animation frames) for checking colours.
val renderCheck by tasks.registering(JavaExec::class) {
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.gai.assistant.desktop.RenderCheckKt")
    args((findProperty("out") as String?) ?: layout.buildDirectory.dir("render-check").get().asFile.path)
}

// Phrase parser checks (English + Russian commands).
val parserCheck by tasks.registering(JavaExec::class) {
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.gai.assistant.desktop.ParserCheckKt")
}

val actionsRender by tasks.registering(JavaExec::class) {
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.gai.assistant.desktop.ActionsRenderCheckKt")
    args((findProperty("out") as String?) ?: layout.buildDirectory.dir("actions-render").get().asFile.path)
}

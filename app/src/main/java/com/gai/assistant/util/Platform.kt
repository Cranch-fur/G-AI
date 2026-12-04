package com.gai.assistant.util

import android.app.Activity
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.os.LocaleListCompat
import com.gai.assistant.R
import com.gai.assistant.data.OpenMode

fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

fun Context.toast(@StringRes res: Int) = Toast.makeText(this, res, Toast.LENGTH_SHORT).show()

/** Builds and opens Google Search AI Mode links. */
object AiMode {
    private const val HOME = "https://www.google.com/ai"

    fun uri(query: String?): Uri =
        if (query.isNullOrBlank()) Uri.parse(HOME)
        else Uri.parse("https://www.google.com/search").buildUpon()
            .appendQueryParameter("q", query.trim())
            .appendQueryParameter("udm", "50")
            .build()

    /**
     * Opens [query] in AI Mode.
     * @return true if a half-screen sheet was started for result (caller should wait for onActivityResult).
     */
    fun open(
        activity: Activity,
        query: String?,
        mode: OpenMode,
        dark: Boolean,
        toolbarColor: Int,
        requestCode: Int,
        newTask: Boolean = false,
    ): Boolean {
        val uri = uri(query)
        if (mode == OpenMode.BROWSER) {
            openInBrowser(activity, uri, newTask)
            return false
        }
        val pkg = CustomTabsClient.getPackageName(activity, null)
        if (pkg == null) {
            openInBrowser(activity, uri, newTask)
            return false
        }
        val colors = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(toolbarColor)
            .setNavigationBarColor(toolbarColor)
            .build()
        val builder = CustomTabsIntent.Builder()
            .setDefaultColorSchemeParams(colors)
            .setColorScheme(if (dark) CustomTabsIntent.COLOR_SCHEME_DARK else CustomTabsIntent.COLOR_SCHEME_LIGHT)
            .setShowTitle(true)
            .setShareState(CustomTabsIntent.SHARE_STATE_ON)
            .setUrlBarHidingEnabled(true)
        if (mode == OpenMode.SHEET) {
            val height = (activity.resources.displayMetrics.heightPixels * 0.75f).toInt()
            builder.setInitialActivityHeightPx(height, CustomTabsIntent.ACTIVITY_HEIGHT_ADJUSTABLE)
            builder.setToolbarCornerRadiusDp(16)
        }
        val tab = builder.build()
        tab.intent.setPackage(pkg)
        // From the assistant panel: the answer gets its own task (and Recents entry), so the
        // assistant button opens a fresh panel instead of bringing this answer back.
        if (newTask && mode != OpenMode.SHEET) tab.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            if (mode == OpenMode.SHEET) {
                // Partial Custom Tabs without a bound session must be started for result.
                tab.intent.data = uri
                @Suppress("DEPRECATION")
                activity.startActivityForResult(tab.intent, requestCode)
                true
            } else {
                tab.launchUrl(activity, uri)
                false
            }
        } catch (e: ActivityNotFoundException) {
            openInBrowser(activity, uri, newTask)
            false
        }
    }

    private fun openInBrowser(activity: Activity, uri: Uri, newTask: Boolean) {
        try {
            val i = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
            if (newTask) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            activity.startActivity(i)
        } catch (e: ActivityNotFoundException) {
            activity.toast(R.string.no_browser)
        }
    }
}

/** Default digital assistant status + the system screen to change it. */
object AssistantRole {
    fun isDefault(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = context.getSystemService(RoleManager::class.java) ?: return false
            return rm.isRoleAvailable(RoleManager.ROLE_ASSISTANT) && rm.isRoleHeld(RoleManager.ROLE_ASSISTANT)
        }
        val current = Settings.Secure.getString(context.contentResolver, "assistant") ?: return false
        return current.startsWith(context.packageName + "/")
    }

    /** The assistant role can't be requested with a dialog, so open the system picker. */
    fun openSettings(context: Context) {
        val candidates = listOf(
            Intent(Settings.ACTION_VOICE_INPUT_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        for (i in candidates) {
            try {
                context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: ActivityNotFoundException) {
            } catch (e: SecurityException) {
            }
        }
    }
}

/** Per-app language, stored by AppCompat (and by the system on Android 13+). */
object Languages {
    data class Language(val tag: String, val nativeName: String)

    val all = listOf(
        Language("en", "English"),
        Language("ru", "Русский"),
        Language("zh", "简体中文"),
        Language("es", "Español"),
        Language("hi", "हिन्दी"),
        Language("ar", "العربية"),
        Language("pt", "Português"),
        Language("fr", "Français"),
        Language("de", "Deutsch"),
        Language("ja", "日本語"),
        Language("ko", "한국어"),
        Language("tr", "Türkçe"),
        Language("id", "Bahasa Indonesia"),
        Language("it", "Italiano"),
        Language("uk", "Українська"),
        Language("vi", "Tiếng Việt"),
    )

    /** null = follow the system (English if the system language isn't supported). */
    fun current(): String? {
        val list = AppCompatDelegate.getApplicationLocales()
        if (list.isEmpty()) return null
        val tag = list[0]?.toLanguageTag()?.substringBefore('-') ?: return null
        return if (tag == "in") "id" else tag
    }

    fun set(tag: String?) {
        AppCompatDelegate.setApplicationLocales(
            if (tag == null) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
        )
    }
}

/** Launcher icon variants, switched through activity-aliases in the manifest. */
object AppIcons {
    data class Variant(val id: String, val name: String, @DrawableRes val bg: Int, @DrawableRes val fg: Int)

    val variants = listOf(
        Variant("aurora", "Aurora", R.drawable.ic_launcher_bg_aurora, R.drawable.ic_launcher_fg_aurora),
        Variant("midnight", "Midnight", R.drawable.ic_launcher_bg_midnight, R.drawable.ic_launcher_fg_midnight),
        Variant("paper", "Paper", R.drawable.ic_launcher_bg_paper, R.drawable.ic_launcher_fg_paper),
        Variant("sunset", "Sunset", R.drawable.ic_launcher_bg_sunset, R.drawable.ic_launcher_fg_sunset),
        Variant("lagoon", "Lagoon", R.drawable.ic_launcher_bg_lagoon, R.drawable.ic_launcher_fg_lagoon),
        Variant("mono", "Mono", R.drawable.ic_launcher_bg_mono, R.drawable.ic_launcher_fg_mono),
    )

    fun byId(id: String): Variant = variants.firstOrNull { it.id == id } ?: variants.first()

    fun component(context: Context, id: String) =
        ComponentName(context.packageName, "com.gai.assistant.Launcher" + id.replaceFirstChar { it.uppercaseChar() })

    fun apply(context: Context, id: String) {
        val pm = context.packageManager
        // Enable the new one first so there is never a moment with no launcher entry.
        pm.setComponentEnabledSetting(
            component(context, id),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        variants.filter { it.id != id }.forEach {
            pm.setComponentEnabledSetting(
                component(context, it.id),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
        QuickActions.publish(context)
    }
}

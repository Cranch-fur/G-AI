package com.gai.assistant.util

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.gai.assistant.R
import com.gai.assistant.ui.AssistActivity

/**
 * Launcher long-press shortcuts ("Voice question", "New question").
 *
 * They used to be static (res/xml/shortcuts.xml), but launchers resolve static shortcut labels
 * in the *system* language and ignore the app's own language setting. Dynamic shortcuts carry
 * labels we resolve ourselves, in the app language, so they're published from code instead.
 */
object QuickActions {

    /** A context whose resources use the in-app language (or the system one if none is set). */
    fun appLocaleContext(context: Context): Context {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return context
        val config = Configuration(context.resources.configuration)
        config.setLocales(LocaleList.forLanguageTags(locales.toLanguageTags()))
        return context.createConfigurationContext(config)
    }

    /** (Re)publishes the shortcuts with labels in the current app language. Safe to call often. */
    fun publish(context: Context) {
        val app = context.applicationContext
        val res = appLocaleContext(app)
        val activity = enabledLauncher(app)
        fun shortcut(id: String, action: String, label: Int, longLabel: Int, icon: Int) =
            ShortcutInfoCompat.Builder(app, id)
                .setShortLabel(res.getString(label))
                .setLongLabel(res.getString(longLabel))
                .setIcon(IconCompat.createWithResource(app, icon))
                .setActivity(activity)
                .setIntent(Intent(action).setClass(app, AssistActivity::class.java))
                .build()
        runCatching {
            ShortcutManagerCompat.setDynamicShortcuts(
                app,
                listOf(
                    shortcut("voice", AssistActivity.ACTION_VOICE, R.string.shortcut_voice, R.string.shortcut_voice, R.drawable.ic_shortcut_voice),
                    shortcut("ask", AssistActivity.ACTION_ASK, R.string.shortcut_ask, R.string.shortcut_ask, R.drawable.ic_shortcut_ask),
                ),
            )
        }
    }

    /** The launcher entry currently shown (icon variants are activity-aliases; one is enabled). */
    private fun enabledLauncher(context: Context): ComponentName {
        val pm = context.packageManager
        val all = AppIcons.variants.map { AppIcons.component(context, it.id) }
        return all.firstOrNull {
            pm.getComponentEnabledSetting(it) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } ?: all.first() // Aurora is the one enabled in the manifest by default
    }
}

/** Following the system language: refresh the labels when the system language changes. */
class LocaleChangedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_LOCALE_CHANGED) QuickActions.publish(context)
    }
}

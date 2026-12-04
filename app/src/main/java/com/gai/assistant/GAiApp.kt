package com.gai.assistant

import android.app.Application
import android.content.Context
import com.gai.assistant.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class GAiApp : Application() {
    /** Outlives activities, so writes (e.g. history) finish even if the overlay closes right away. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val settings: SettingsRepository by lazy { SettingsRepository(this) }

    override fun onCreate() {
        super.onCreate()
        com.gai.assistant.actions.AndroidActions.refreshLanguages()
        com.gai.assistant.util.QuickActions.publish(this)
    }
}

val Context.gaiApp: GAiApp get() = applicationContext as GAiApp
val Context.settingsRepo: SettingsRepository get() = gaiApp.settings

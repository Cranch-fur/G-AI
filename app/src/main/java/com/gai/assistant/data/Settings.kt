package com.gai.assistant.data

import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

object Keys {
    val theme = stringPreferencesKey("theme_mode")
    val dynamicColor = booleanPreferencesKey("dynamic_color")
    val edgeToEdge = booleanPreferencesKey("edge_to_edge")
    val liquidGlass = booleanPreferencesKey("liquid_glass") // legacy, read once for migration
    val designStyle = stringPreferencesKey("design_style")
    val pureBlack = booleanPreferencesKey("pure_black")
    val icon = stringPreferencesKey("icon_variant")
    val openMode = stringPreferencesKey("open_mode")
    val assistStart = stringPreferencesKey("assist_start")
    val autoSend = booleanPreferencesKey("auto_send_voice")
    val saveHistory = booleanPreferencesKey("save_history")
    val haptics = booleanPreferencesKey("haptics")
    val history = stringPreferencesKey("history")
    val openSound = stringPreferencesKey("open_sound")
    val popupAnimation = stringPreferencesKey("popup_animation")
    val motion = stringPreferencesKey("motion")
    val voiceLanguage = stringPreferencesKey("voice_language")
    val actions = stringPreferencesKey("actions")
}

// A damaged file is replaced instead of making every later read and write fail (which would
// look like settings and history being "forgotten" on each restart).
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
    this?.let { v -> enumValues<T>().firstOrNull { it.name == v } } ?: default

class SettingsRepository(private val context: Context) {

    val flow: Flow<AppSettings> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { p ->
            val d = AppSettings()
            AppSettings(
                themeMode = p[Keys.theme].toEnum(d.themeMode),
                dynamicColor = p[Keys.dynamicColor] ?: (Build.VERSION.SDK_INT >= 31),
                edgeToEdge = p[Keys.edgeToEdge] ?: d.edgeToEdge,
                designStyle = p[Keys.designStyle].toEnum(
                    if (p[Keys.liquidGlass] == false) DesignStyle.MATERIAL else d.designStyle
                ),
                pureBlack = p[Keys.pureBlack] ?: d.pureBlack,
                iconVariant = p[Keys.icon] ?: d.iconVariant,
                openMode = p[Keys.openMode].toEnum(d.openMode),
                assistStart = p[Keys.assistStart].toEnum(d.assistStart),
                autoSendVoice = p[Keys.autoSend] ?: d.autoSendVoice,
                saveHistory = p[Keys.saveHistory] ?: d.saveHistory,
                haptics = p[Keys.haptics] ?: d.haptics,
                openSound = p[Keys.openSound].toEnum(d.openSound),
                popupAnimation = p[Keys.popupAnimation].toEnum(d.popupAnimation),
                motion = p[Keys.motion].toEnum(d.motion),
                voiceLanguage = p[Keys.voiceLanguage] ?: d.voiceLanguage,
                history = decode(p[Keys.history]),
                actions = com.gai.assistant.actions.ActionsConfig.decode(p[Keys.actions]),
            )
        }

    suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        context.dataStore.edit { it[key] = value }
    }

    suspend fun setEnum(key: Preferences.Key<String>, value: Enum<*>) = set(key, value.name)

    suspend fun setActions(config: com.gai.assistant.actions.ActionsConfig) =
        set(Keys.actions, com.gai.assistant.actions.ActionsConfig.encode(config))

    suspend fun addHistory(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        context.dataStore.edit { p ->
            if (p[Keys.saveHistory] == false) return@edit
            p[Keys.history] = encode(decode(p[Keys.history]).withAsked(q))
        }
    }

    suspend fun removeHistory(query: String) {
        context.dataStore.edit { p -> p[Keys.history] = encode(decode(p[Keys.history]).filterNot { it.text == query }) }
    }

    suspend fun clearHistory() {
        context.dataStore.edit { it.remove(Keys.history) }
    }

    private companion object {
        /** Reads [{"q":..,"t":..}], and plain strings saved by older versions. */
        fun decode(raw: String?): List<HistoryEntry> {
            if (raw.isNullOrEmpty()) return emptyList()
            return runCatching {
                val a = JSONArray(raw)
                List(a.length()) { i ->
                    when (val v = a.get(i)) {
                        is JSONObject -> HistoryEntry(v.optString("q"), v.optLong("t"))
                        else -> HistoryEntry(v.toString(), 0L)
                    }
                }.filter { it.text.isNotBlank() }
            }.getOrDefault(emptyList())
        }

        fun encode(list: List<HistoryEntry>): String =
            JSONArray(list.map { JSONObject().put("q", it.text).put("t", it.at) }).toString()
    }
}

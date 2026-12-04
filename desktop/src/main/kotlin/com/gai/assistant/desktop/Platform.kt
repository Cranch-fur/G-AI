package com.gai.assistant.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.gai.assistant.data.AppSettings
import com.gai.assistant.data.DesignStyle
import com.gai.assistant.data.ThemeMode
import com.gai.assistant.data.HistoryEntry
import com.gai.assistant.data.OpenSound
import com.gai.assistant.data.withAsked
import com.gai.assistant.sound.Tones
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine
import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinReg
import com.sun.jna.platform.win32.WinUser
import java.awt.Desktop
import java.awt.Image
import java.awt.Robot
import java.awt.event.KeyEvent
import java.io.InputStream
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.prefs.Preferences
import javax.imageio.ImageIO
import javax.swing.SwingUtilities
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/* ------------------------------------------------------------------ settings */

/** Desktop settings, persisted with java.util.prefs (HKCU registry on Windows). */
class DesktopStore {
    private val prefs: Preferences = Preferences.userRoot().node("com/gai/assistant")
    /** One value per question: a single joined value could pass Preferences' 8 KB limit and throw. */
    private val historyNode: Preferences = prefs.node("history_entries")
    /** Commands config, one value per key (Preferences values are limited to 8 KB each). */
    private val actionsNode: Preferences = prefs.node("actions")

    var settings by mutableStateOf(load())
        private set

    /** null = follow the Windows display language (English if unsupported). */
    var language by mutableStateOf(prefs.get("language", "").ifBlank { null })
        private set

    fun update(block: (AppSettings) -> AppSettings) {
        val s = block(settings)
        settings = s
        prefs.put("theme_mode", s.themeMode.name)
        prefs.putBoolean("dynamic_color", s.dynamicColor)
        prefs.put("design_style", s.designStyle.name)
        prefs.putBoolean("pure_black", s.pureBlack)
        prefs.putBoolean("auto_send_voice", s.autoSendVoice)
        prefs.putBoolean("save_history", s.saveHistory)
        prefs.put("open_sound", s.openSound.name)
        prefs.put("popup_animation", s.popupAnimation.name)
        prefs.put("motion", s.motion.name)
        prefs.put("assist_start", s.assistStart.name)
        runCatching { writeHistory(s.history) }
        runCatching {
            actionsNode.clear()
            s.actions.toMap().forEach { (k, v) -> actionsNode.put(k, v.take(Preferences.MAX_VALUE_LENGTH)) }
        }
        runCatching { prefs.flush() }
    }

    private fun writeHistory(list: List<HistoryEntry>) {
        historyNode.clear()
        list.forEachIndexed { i, e ->
            historyNode.put(i.toString().padStart(3, '0'), "${e.at}$REC${e.text.take(MAX_TEXT)}")
        }
        // Old single-value format: drop it once migrated.
        prefs.remove("history")
    }

    private fun readHistory(): List<HistoryEntry> {
        val keys = runCatching { historyNode.keys().sorted() }.getOrDefault(emptyList())
        if (keys.isEmpty()) {
            return prefs.get("history", "").split(SEP).filter { it.isNotBlank() }.map { HistoryEntry(it, 0L) }
        }
        return keys.mapNotNull { k ->
            val v = historyNode.get(k, null) ?: return@mapNotNull null
            val at = v.substringBefore(REC, "").toLongOrNull() ?: 0L
            HistoryEntry(v.substringAfter(REC), at).takeIf { it.text.isNotBlank() }
        }
    }

    fun removeHistory(text: String) = update { s -> s.copy(history = s.history.filterNot { it.text == text }) }

    fun clearHistory() = update { it.copy(history = emptyList()) }

    fun changeLanguage(tag: String?) {
        language = tag
        prefs.put("language", tag ?: "")
        runCatching { prefs.flush() }
    }

    fun addHistory(query: String) {
        val q = query.trim()
        if (q.isEmpty() || !settings.saveHistory) return
        update { s -> s.copy(history = s.history.withAsked(q)) }
    }

    private fun load(): AppSettings {
        val d = AppSettings()
        fun <T : Enum<T>> e(key: String, values: Array<T>, def: T) =
            prefs.get(key, null)?.let { v -> values.firstOrNull { it.name == v } } ?: def
        return d.copy(
            themeMode = e("theme_mode", ThemeMode.entries.toTypedArray(), d.themeMode),
            dynamicColor = prefs.getBoolean("dynamic_color", false),
            designStyle = e("design_style", DesignStyle.entries.toTypedArray(), d.designStyle),
            pureBlack = prefs.getBoolean("pure_black", d.pureBlack),
            autoSendVoice = prefs.getBoolean("auto_send_voice", d.autoSendVoice),
            saveHistory = prefs.getBoolean("save_history", d.saveHistory),
            openSound = e("open_sound", OpenSound.entries.toTypedArray(), d.openSound),
            popupAnimation = e("popup_animation", com.gai.assistant.data.PopupAnimation.entries.toTypedArray(), d.popupAnimation),
            motion = e("motion", com.gai.assistant.data.MotionLevel.entries.toTypedArray(), d.motion),
            assistStart = e("assist_start", com.gai.assistant.data.AssistStart.entries.toTypedArray(), d.assistStart),
            history = readHistory(),
            actions = runCatching {
                com.gai.assistant.actions.ActionsConfig.fromMap(actionsNode.keys().associateWith { actionsNode.get(it, "") })
            }.getOrDefault(com.gai.assistant.actions.ActionsConfig()),
        )
    }

    private companion object {
        const val SEP = "\u001F"
        const val REC = "\u001E"
        const val MAX_TEXT = 4000
    }
}

/** Plays the open sound on a background thread (never blocks the UI). */
object DesktopSound {
    fun play(sound: OpenSound) {
        val pcm = Tones.pcm(sound) ?: return
        Thread {
            runCatching {
                val format = AudioFormat(Tones.RATE.toFloat(), 16, 1, true, false)
                val bytes = ByteArray(pcm.size * 2)
                for (i in pcm.indices) {
                    bytes[2 * i] = (pcm[i].toInt() and 0xFF).toByte()
                    bytes[2 * i + 1] = (pcm[i].toInt() shr 8).toByte()
                }
                val line = AudioSystem.getLine(DataLine.Info(SourceDataLine::class.java, format)) as SourceDataLine
                line.open(format)
                line.start()
                line.write(bytes, 0, bytes.size)
                line.drain()
                line.close()
            }
        }.apply { isDaemon = true; name = "gai-sound" }.start()
    }
}

/* ------------------------------------------------------------------ strings */

/** Loads the Android app's strings.xml files (+ desktop-only ones) from resources. */
object Strings {
    private val cache = HashMap<String, Map<String, String>>()

    val languages = listOf(
        "en" to "English", "ru" to "Русский", "zh" to "简体中文", "es" to "Español",
        "hi" to "हिन्दी", "ar" to "العربية", "pt" to "Português", "fr" to "Français",
        "de" to "Deutsch", "ja" to "日本語", "ko" to "한국어", "tr" to "Türkçe",
        "id" to "Bahasa Indonesia", "it" to "Italiano", "uk" to "Українська", "vi" to "Tiếng Việt",
    )

    fun folderFor(tag: String?): String {
        var lang = (tag ?: Locale.getDefault().language).lowercase()
        if (lang == "id") lang = "in"
        if (lang == "en") return "values"
        val folder = "values-$lang"
        return if (Strings::class.java.getResource("/strings/android/$folder/strings.xml") != null) folder else "values"
    }

    fun load(folder: String): Map<String, String> = synchronized(cache) {
        cache.getOrPut(folder) {
            val map = HashMap<String, String>()
            for (p in listOf("/strings/android/$folder/strings.xml", "/strings/desktop/$folder/strings.xml")) {
                Strings::class.java.getResourceAsStream(p)?.use { parse(it, map) }
            }
            map
        }
    }

    private fun parse(input: InputStream, into: MutableMap<String, String>) {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(input)
        val nodes = doc.getElementsByTagName("string")
        for (i in 0 until nodes.length) {
            val e = nodes.item(i) as Element
            into[e.getAttribute("name")] = unescape(e.textContent)
        }
    }

    private fun unescape(s: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                val n = s[i + 1]
                out.append(if (n == 'n') '\n' else n)
                i += 2
            } else {
                out.append(c)
                i++
            }
        }
        return out.toString()
    }
}

class Lang(tag: String?) {
    private val primary = Strings.load(Strings.folderFor(tag))
    private val fallback = Strings.load("values")
    val rtl = Strings.folderFor(tag) == "values-ar"

    operator fun get(key: String): String = primary[key] ?: fallback[key] ?: key
    fun format(key: String, vararg args: Any): String = String.format(get(key), *args)
}

val LocalLang = staticCompositionLocalOf { Lang(null) }

@Composable
fun str(key: String): String = LocalLang.current[key]

/* ------------------------------------------------------------------ Windows */

object Win {
    val isWindows = System.getProperty("os.name").lowercase().contains("win")

    private const val RUN_KEY = "Software\\Microsoft\\Windows\\CurrentVersion\\Run"
    private const val RUN_NAME = "G AI"
    private const val MOD_ALT = 0x1
    private const val MOD_CONTROL = 0x2
    private const val MOD_NOREPEAT = 0x4000
    private const val VK_SPACE = 0x20
    private const val WM_HOTKEY = 0x0312

    const val HOTKEY_LABEL = "Ctrl+Alt+Space"

    fun aiModeUri(query: String): URI =
        URI("https://www.google.com/search?q=" + URLEncoder.encode(query.trim(), StandardCharsets.UTF_8) + "&udm=50")

    fun browse(uri: URI) {
        val ok = runCatching { Desktop.getDesktop().browse(uri) }.isSuccess
        if (!ok && isWindows) runCatching { ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", uri.toString()).start() }
    }

    /** Opens a protocol link (spotify:, ms-settings:). false if nothing is registered for it. */
    fun openProtocol(uri: String): Boolean {
        if (!isWindows) return false
        val scheme = uri.substringBefore(':')
        val registered = runCatching { Advapi32Util.registryKeyExists(WinReg.HKEY_CLASSES_ROOT, scheme) }.getOrDefault(false)
        if (!registered) return false
        return runCatching { ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", uri).start() }.isSuccess
    }

    /** Windows accent color (DWM stores it as 0xAABBGGRR). */
    fun accentColor(): Color? {
        if (!isWindows) return null
        return runCatching {
            val v = Advapi32Util.registryGetIntValue(WinReg.HKEY_CURRENT_USER, "Software\\Microsoft\\Windows\\DWM", "AccentColor")
            Color(red = v and 0xFF, green = (v shr 8) and 0xFF, blue = (v shr 16) and 0xFF)
        }.getOrNull()
    }

    private fun exePath(): String? =
        ProcessHandle.current().info().command().orElse(null)
            ?.takeIf { it.endsWith(".exe", true) && !it.endsWith("java.exe", true) && !it.endsWith("javaw.exe", true) }

    fun isAutostart(): Boolean =
        isWindows && runCatching { Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, RUN_NAME) }.getOrDefault(false)

    /** Adds/removes the HKCU Run entry. Returns false if it couldn't (e.g. running from an IDE). */
    fun setAutostart(on: Boolean): Boolean {
        if (!isWindows) return false
        return runCatching {
            if (on) {
                val exe = exePath() ?: return false
                Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, RUN_NAME, "\"$exe\" --tray")
            } else if (Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, RUN_NAME)) {
                Advapi32Util.registryDeleteValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, RUN_NAME)
            }
            true
        }.getOrDefault(false)
    }

    /** Opens Windows voice typing (Win+H); it types into the focused text field. */
    fun startVoiceTyping() {
        if (!isWindows) return
        Thread {
            runCatching {
                Thread.sleep(200)
                val r = Robot()
                r.keyPress(KeyEvent.VK_WINDOWS)
                r.keyPress(KeyEvent.VK_H)
                r.keyRelease(KeyEvent.VK_H)
                r.keyRelease(KeyEvent.VK_WINDOWS)
            }
        }.apply { isDaemon = true }.start()
    }

    /** Global Ctrl+Alt+Space. Runs a tiny message loop on its own thread. */
    fun registerHotkey(onPress: () -> Unit) {
        if (!isWindows) return
        Thread(hotkey@{
            runCatching {
                val u = User32.INSTANCE
                if (!u.RegisterHotKey(null, 1, MOD_CONTROL or MOD_ALT or MOD_NOREPEAT, VK_SPACE)) return@hotkey
                val msg = WinUser.MSG()
                while (u.GetMessage(msg, null, 0, 0) > 0) {
                    if (msg.message == WM_HOTKEY) SwingUtilities.invokeLater(onPress)
                }
            }
        }, "gai-hotkey").apply { isDaemon = true }.start()
    }
}

object Assets {
    fun image(name: String): Image? =
        Assets::class.java.getResource("/$name")?.let { runCatching { ImageIO.read(it) }.getOrNull() }
}


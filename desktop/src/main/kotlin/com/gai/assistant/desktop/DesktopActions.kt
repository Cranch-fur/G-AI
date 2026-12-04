package com.gai.assistant.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.gai.assistant.actions.ActionCategory
import com.gai.assistant.actions.ActionsConfig
import com.gai.assistant.actions.Command
import com.gai.assistant.actions.CommandMatcher
import com.gai.assistant.actions.Translit
import com.gai.assistant.actions.WebLinks
import java.io.File
import java.net.URI
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.prefs.Preferences

/** Windows side of commands. Timers and alarms are run by G AI itself (Windows has no API for the Clock app). */
object DesktopActions {
    val available: Set<ActionCategory> = setOf(
        ActionCategory.TIMER, ActionCategory.ALARM, ActionCategory.CALENDAR, ActionCategory.ROUTE,
        ActionCategory.MAP, ActionCategory.MUSIC, ActionCategory.OPEN_APP,
    )

    fun matcher(config: ActionsConfig) = CommandMatcher(config, available) { WindowsApps.find(it) != null }

    /** id to display name; the first is the default (""). */
    fun handlers(c: ActionCategory, lang: Lang): List<Pair<String, String>> = when (c) {
        ActionCategory.ROUTE, ActionCategory.MAP -> listOf(
            "" to "Google Maps", "bing" to "Bing Maps", "yandex" to "Yandex Maps", "osm" to "OpenStreetMap",
        )
        ActionCategory.CALENDAR -> listOf("" to "Google Calendar", "outlook" to "Outlook.com")
        ActionCategory.MUSIC -> listOf(
            "" to "YouTube Music", "spotify" to "Spotify", "spotify_web" to "Spotify (web)",
            "youtube" to "YouTube", "yandex" to "Yandex Music",
        )
        else -> listOf("" to lang["action_handler_builtin"])
    }

    fun handlerName(c: ActionCategory, id: String, lang: Lang): String? =
        handlers(c, lang).let { list -> if (list.size > 1) (list.firstOrNull { it.first == id } ?: list.first()).second else null }

    /** Runs [cmd]. false = couldn't (caller asks AI Mode instead). */
    fun run(cmd: Command, config: ActionsConfig, timers: DesktopTimers): Boolean {
        val h = config.handler(cmd.category)
        fun open(url: String) = Win.browse(URI(url))
        when (cmd) {
            is Command.Timer -> timers.startTimer(cmd.seconds)
            is Command.Alarm -> timers.startAlarm(cmd.time)
            is Command.Route -> open(
                when (h) {
                    "bing" -> WebLinks.bingRoute(cmd.place)
                    "yandex" -> WebLinks.yandexRoute(cmd.place)
                    "osm" -> WebLinks.osmRoute(cmd.place)
                    else -> WebLinks.googleMapsRoute(cmd.place)
                }
            )
            is Command.MapSearch -> open(
                when (h) {
                    "bing" -> WebLinks.bingSearch(cmd.place)
                    "yandex" -> WebLinks.yandexSearch(cmd.place)
                    "osm" -> WebLinks.osmSearch(cmd.place)
                    else -> WebLinks.googleMapsSearch(cmd.place)
                }
            )
            is Command.Event -> open(if (h == "outlook") WebLinks.outlookCalendar(cmd) else WebLinks.googleCalendar(cmd))
            is Command.Music -> when (h) {
                // The Spotify app registers spotify: links; without it, fall back to the web player.
                "spotify" -> if (!Win.openProtocol(WebLinks.spotifyApp(cmd.query))) open(WebLinks.spotifyWeb(cmd.query))
                "spotify_web" -> open(WebLinks.spotifyWeb(cmd.query))
                "youtube" -> open(WebLinks.youtube(cmd.query))
                "yandex" -> open(WebLinks.yandexMusic(cmd.query))
                else -> open(WebLinks.youtubeMusic(cmd.query))
            }
            is Command.OpenApp -> return WindowsApps.launch(cmd.app)
            else -> return false
        }
        return true
    }
}

/* ------------------------------------------------------------------ apps */

/** Start-menu shortcuts plus a few built-in Windows apps, by (English or Russian) name. */
object WindowsApps {
    private val builtins: Map<String, String> = mapOf(
        "calculator" to "calc", "калькулятор" to "calc",
        "notepad" to "notepad", "блокнот" to "notepad",
        "paint" to "mspaint", "паинт" to "mspaint",
        "settings" to "ms-settings:", "настройки" to "ms-settings:", "параметры" to "ms-settings:",
        "file explorer" to "explorer", "explorer" to "explorer", "проводник" to "explorer",
        "task manager" to "taskmgr", "диспетчер задач" to "taskmgr",
        "command prompt" to "cmd", "cmd" to "cmd", "командная строка" to "cmd",
        "terminal" to "wt", "терминал" to "wt",
        "clock" to "ms-clock:", "часы" to "ms-clock:",
        "camera" to "microsoft.windows.camera:", "камера" to "microsoft.windows.camera:",
        "store" to "ms-windows-store:", "microsoft store" to "ms-windows-store:", "магазин" to "ms-windows-store:",
        "snipping tool" to "ms-screenclip:", "ножницы" to "ms-screenclip:",
    )

    @Volatile private var cache: List<Pair<String, File>> = emptyList()
    private var cachedAt = 0L

    private fun shortcuts(): List<Pair<String, File>> {
        val now = System.currentTimeMillis()
        if (now - cachedAt > 60_000) {
            cachedAt = now
            val roots = listOfNotNull(
                System.getenv("ProgramData")?.let { File(it, "Microsoft\\Windows\\Start Menu\\Programs") },
                System.getenv("APPDATA")?.let { File(it, "Microsoft\\Windows\\Start Menu\\Programs") },
            )
            cache = roots.filter { it.isDirectory }.flatMap { root ->
                root.walkTopDown().maxDepth(4)
                    .filter { it.isFile && (it.extension.equals("lnk", true) || it.extension.equals("url", true)) }
                    .filterNot { it.nameWithoutExtension.contains("uninstall", true) || it.nameWithoutExtension.contains("удал", true) }
                    .map { norm(it.nameWithoutExtension) to it }
                    .toList()
            }
        }
        return cache
    }

    private sealed interface Target
    private data class Shortcut(val file: File) : Target
    private data class Builtin(val command: String) : Target

    private fun resolve(name: String): Target? {
        val q = norm(name)
        if (q.length < 2) return null
        builtins[q]?.let { return Builtin(it) }
        val list = shortcuts()
        list.firstOrNull { it.first == q }?.let { return Shortcut(it.second) }
        list.firstOrNull { it.first.startsWith("$q ") }?.let { return Shortcut(it.second) }
        val lat = Translit.latin(q)
        list.firstOrNull { it.first == lat }?.let { return Shortcut(it.second) }
        if (lat.length >= 5) {
            list.filter { Translit.distance(it.first.replace(" ", ""), lat.replace(" ", "")) <= 2 }
                .minByOrNull { Translit.distance(it.first, lat) }?.let { return Shortcut(it.second) }
        }
        return null
    }

    fun find(name: String): Any? = if (Win.isWindows) resolve(name) else null

    fun launch(name: String): Boolean = when (val t = resolve(name)) {
        is Shortcut -> runCatching { ProcessBuilder("cmd", "/c", "start", "\"\"", t.file.absolutePath).start() }.isSuccess
        is Builtin -> if (t.command.endsWith(":")) Win.openProtocol(t.command)
        else runCatching { ProcessBuilder("cmd", "/c", "start", "\"\"", t.command).start() }.isSuccess
        null -> false
    }

    private fun norm(s: String) = s.lowercase().replace('ё', 'е').replace(Regex("[^\\p{L}\\p{N} ]"), " ").replace(Regex("\\s+"), " ").trim()
}

/* ------------------------------------------------------------------ timers */

/** Timers and alarms run by G AI; kept in the registry so they survive a restart. */
class DesktopTimers {
    data class Item(val id: Long, val alarm: Boolean, val endsAt: Long, val seconds: Int = 0)

    private val node: Preferences = Preferences.userRoot().node("com/gai/assistant/timers")

    var running by mutableStateOf(load())
        private set
    /** Finished ones waiting to be dismissed. */
    var ringing by mutableStateOf(emptyList<Item>())
        private set

    fun startTimer(seconds: Int) = add(Item(System.nanoTime(), false, System.currentTimeMillis() + seconds * 1000L, seconds))

    fun startAlarm(time: java.time.LocalTime) {
        val now = LocalDateTime.now()
        var at = now.toLocalDate().atTime(time)
        if (!at.isAfter(now)) at = at.plusDays(1)
        add(Item(System.nanoTime(), true, at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()))
    }

    fun cancel(item: Item) { running = running - item; save() }

    fun dismissAll() { ringing = emptyList() }

    /** Called about twice a second. */
    fun tick(now: Long = System.currentTimeMillis()) {
        val due = running.filter { it.endsAt <= now }
        if (due.isEmpty()) return
        running = running - due.toSet()
        // Missed by more than an hour (G AI wasn't running): drop silently.
        ringing = ringing + due.filter { now - it.endsAt < 3_600_000L }
        save()
    }

    private fun add(item: Item) { running = (running + item).sortedBy { it.endsAt }; save() }

    private fun save() {
        runCatching {
            node.clear()
            running.forEach { node.put(it.id.toString(), "${if (it.alarm) "A" else "T"}|${it.endsAt}|${it.seconds}") }
            node.flush()
        }
    }

    private fun load(): List<Item> = runCatching {
        node.keys().mapNotNull { k ->
            val p = node.get(k, "").split('|')
            if (p.size < 3) null else Item(k.toLongOrNull() ?: return@mapNotNull null, p[0] == "A", p[1].toLong(), p[2].toIntOrNull() ?: 0)
        }.sortedBy { it.endsAt }
    }.getOrDefault(emptyList())
}

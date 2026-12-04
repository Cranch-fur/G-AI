package com.gai.assistant.actions

import java.time.LocalDate
import java.time.LocalTime

/**
 * On-device commands ("timer for 5 minutes", "маршрут до вокзала") that run an action
 * instead of asking AI Mode. Each category has editable phrase templates.
 *
 * Template syntax:
 *  - {slot}       captured text, e.g. {duration}, {time}, {place}
 *  - [word]       optional word, [a|the] optional choice
 *  - (a|b|c)      one of these words
 * Matching ignores case and trailing punctuation; the whole text must match.
 */
enum class ActionCategory(
    /** Slots every phrase of this category must contain. */
    val required: List<String>,
    /** Slots a phrase may also contain. */
    val optional: List<String> = emptyList(),
) {
    // Order = matching priority (more specific categories first).
    FLASHLIGHT(emptyList()),
    TIMER(listOf("duration")),
    ALARM(listOf("time")),
    ROUTE(listOf("place")),
    MAP(listOf("place")),
    CALL(listOf("contact")),
    MESSAGE(listOf("contact"), listOf("text")),
    CALENDAR(listOf("text")),
    OPEN_APP(listOf("app")),
    MUSIC(listOf("query"));

    val slots: List<String> get() = required + optional
    /** Key suffix for strings: action_cat_timer, action_cat_timer_desc, ... */
    val key: String get() = name.lowercase()
}

/** A recognised command, ready to run. */
sealed interface Command {
    val category: ActionCategory

    data class Timer(val seconds: Int) : Command { override val category get() = ActionCategory.TIMER }
    data class Alarm(val time: LocalTime) : Command { override val category get() = ActionCategory.ALARM }
    data class Route(val place: String) : Command { override val category get() = ActionCategory.ROUTE }
    data class MapSearch(val place: String) : Command { override val category get() = ActionCategory.MAP }
    data class Call(val contact: String) : Command { override val category get() = ActionCategory.CALL }
    data class Message(val contact: String, val text: String?) : Command { override val category get() = ActionCategory.MESSAGE }
    /** [date] null = no day said; [time] null = all-day / no time said. */
    data class Event(val title: String, val date: LocalDate?, val time: LocalTime?) : Command {
        override val category get() = ActionCategory.CALENDAR
    }
    data class OpenApp(val app: String) : Command { override val category get() = ActionCategory.OPEN_APP }
    data class Music(val query: String) : Command { override val category get() = ActionCategory.MUSIC }
    /** [on] null = toggle. */
    data class Flashlight(val on: Boolean?) : Command { override val category get() = ActionCategory.FLASHLIGHT }
}

/** User configuration. Missing phrase lists mean "use the defaults". */
data class ActionsConfig(
    val enabled: Boolean = true,
    val disabled: Set<ActionCategory> = emptySet(),
    val phrases: Map<ActionCategory, List<String>> = emptyMap(),
    /** Category → handler id (Android: package name; Windows: handler key). "" or missing = default. */
    val handlers: Map<ActionCategory, String> = emptyMap(),
    /** Languages whose built-in phrases are used (tags like "en", "ru"). Empty = automatic, see [PhraseLanguages]. */
    val languages: Set<String> = emptySet(),
) {
    val activeLanguages: List<String> get() = PhraseLanguages.ordered(languages.ifEmpty { PhraseLanguages.auto })
    fun defaults(c: ActionCategory): List<String> = DefaultPhrases.of(c, activeLanguages)
    fun phrasesFor(c: ActionCategory): List<String> = phrases[c] ?: defaults(c)
    fun isCustom(c: ActionCategory): Boolean = phrases[c] != null && phrases[c] != defaults(c)
    fun isOn(c: ActionCategory): Boolean = enabled && c !in disabled
    fun handler(c: ActionCategory): String = handlers[c].orEmpty()

    fun withPhrases(c: ActionCategory, list: List<String>?): ActionsConfig =
        copy(phrases = if (list == null || list == defaults(c)) phrases - c else phrases + (c to list))

    fun withHandler(c: ActionCategory, id: String): ActionsConfig =
        copy(handlers = if (id.isEmpty()) handlers - c else handlers + (c to id))

    fun withCategory(c: ActionCategory, on: Boolean): ActionsConfig =
        copy(disabled = if (on) disabled - c else disabled + c)

    /** Flat key/value form, used by both platforms' storage. Values never contain newlines. */
    fun toMap(): Map<String, String> = buildMap {
        put("enabled", if (enabled) "1" else "0")
        put("off", disabled.joinToString(",") { it.name })
        phrases.forEach { (c, l) -> put("phrases.${c.name}", l.joinToString(SEP)) }
        handlers.forEach { (c, h) -> put("handler.${c.name}", h) }
        if (languages.isNotEmpty()) put("langs", languages.joinToString(","))
    }

    companion object {
        private const val SEP = "\u001F"

        fun fromMap(m: Map<String, String>): ActionsConfig {
            fun cat(s: String) = ActionCategory.entries.firstOrNull { it.name == s }
            return ActionsConfig(
                enabled = m["enabled"] != "0",
                disabled = m["off"].orEmpty().split(',').mapNotNull { cat(it.trim()) }.toSet(),
                phrases = m.filterKeys { it.startsWith("phrases.") }.mapNotNull { (k, v) ->
                    cat(k.removePrefix("phrases."))?.let { it to v.split(SEP).filter { p -> p.isNotBlank() } }
                }.toMap(),
                handlers = m.filterKeys { it.startsWith("handler.") }.mapNotNull { (k, v) ->
                    cat(k.removePrefix("handler."))?.let { it to v }
                }.filter { it.second.isNotEmpty() }.toMap(),
                languages = m["langs"].orEmpty().split(',').map { it.trim() }.filter { it in PhraseLanguages.all }.toSet(),
            )
        }

        /** One-string form (Android DataStore). */
        fun decode(raw: String?): ActionsConfig =
            if (raw.isNullOrEmpty()) ActionsConfig()
            else fromMap(raw.split('\n').filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') })

        fun encode(c: ActionsConfig): String = c.toMap().entries.joinToString("\n") { "${it.key}=${it.value}" }
    }
}


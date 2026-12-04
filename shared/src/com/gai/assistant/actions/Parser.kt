package com.gai.assistant.actions

import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/* ================================================================== folding */

/**
 * Makes text comparable across spellings: lower case, accents removed (Latin/Cyrillic/Greek),
 * Arabic vowel marks and letter variants unified, Hindi nukta removed, native digits → 0-9,
 * commas → spaces, single spaces. Keeps a map back to the original so captured details keep
 * their accents and case.
 */
internal object Fold {
    private val stripScripts = setOf(Character.UnicodeScript.LATIN, Character.UnicodeScript.CYRILLIC, Character.UnicodeScript.GREEK)
    private val cjkScripts = setOf(
        Character.UnicodeScript.HAN, Character.UnicodeScript.HIRAGANA,
        Character.UnicodeScript.KATAKANA, Character.UnicodeScript.HANGUL,
    )

    fun isCjk(c: Char) = runCatching { Character.UnicodeScript.of(c.code) in cjkScripts }.getOrDefault(false)
    /** Chinese/Japanese (written without spaces); Korean uses spaces. */
    fun isHanKana(c: Char) = isCjk(c) && Character.UnicodeScript.of(c.code) != Character.UnicodeScript.HANGUL

    private fun char(c: Char): String {
        when {
            c in '0'..'9' -> return c.toString()
            Character.isDigit(c) -> return Character.getNumericValue(c).coerceIn(0, 9).toString()
            c == '：' -> return ":"
            c in "’ʼ`´‘" -> return "'"
            c in ",，、;；" -> return " "
            c == 'ё' || c == 'Ё' -> return "е"
            c.code in 0x064B..0x065F || c.code == 0x0670 || c.code == 0x0640 -> return ""   // Arabic marks, tatweel
            c in "أإآٱ" -> return "ا"
            c == 'ى' -> return "ي"
            c == 'ة' -> return "ه"
            c.code == 0x093C -> return ""                                                // Devanagari nukta
            c.code == 0x0901 -> return "ं"                                          // chandrabindu → anusvara
        }
        val script = runCatching { Character.UnicodeScript.of(c.code) }.getOrNull()
        if (script in stripScripts || script == Character.UnicodeScript.DEVANAGARI) {
            val nfd = Normalizer.normalize(c.toString(), Normalizer.Form.NFD)
            if (nfd.length > 1) {
                val base = if (script == Character.UnicodeScript.DEVANAGARI) nfd.filter { it.code != 0x093C }
                else nfd.filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
                if (base.length == 1) return base.lowercase()
            }
        }
        return c.lowercaseChar().toString()
    }

    /** Folded text and, for each of its chars, the index in [s]. */
    fun apply(s: String): Pair<String, IntArray> {
        val out = StringBuilder()
        val map = ArrayList<Int>(s.length)
        s.forEachIndexed { i, c ->
            for (f in char(c)) {
                if (f.isWhitespace()) {
                    if (out.isEmpty() || out.last() == ' ') continue
                    out.append(' ')
                } else out.append(f)
                map += i
            }
        }
        while (out.isNotEmpty() && out.last() == ' ') { out.setLength(out.length - 1); map.removeAt(map.lastIndex) }
        return out.toString() to map.toIntArray()
    }

    fun str(s: String): String = apply(s).first
}

/** Kept for callers that only need the folded form. */
internal fun normalize(s: String): String = Fold.str(s)

/* ================================================================== templates */

/** Compiles phrase templates (see [ActionCategory]) to regular expressions. */
object PhraseTemplate {

    class Invalid(val key: String, val arg: String = "") : IllegalArgumentException(key)

    private sealed interface El {
        /** Whitespace before it in the template. No space → the words may touch ("ب{contact}", "打开{app}"). */
        val spaced: Boolean
        val optional: Boolean
        fun regex(): String
        val first: Char?
        val last: Char?
    }
    private data class Word(val text: String, override val spaced: Boolean) : El {
        override val optional = false
        override fun regex() = Regex.escape(text)
        override val first get() = text.first()
        override val last get() = text.last()
    }
    private data class Choice(val options: List<String>, override val optional: Boolean, override val spaced: Boolean) : El {
        override fun regex() = options.joinToString("|", "(?:", ")") { o ->
            val words = o.split(' ').filter { it.isNotEmpty() }
            buildString {
                words.forEachIndexed { i, w ->
                    if (i > 0) append(if (Fold.isCjk(words[i - 1].last()) || Fold.isCjk(w.first())) "\\s*" else "\\s+")
                    append(Regex.escape(w))
                }
            }
        }
        override val first get() = options.firstOrNull()?.firstOrNull()
        override val last get() = options.firstOrNull()?.lastOrNull()
    }
    private data class Slot(val name: String, override val spaced: Boolean) : El {
        override val optional = false
        override fun regex() = "(.+?)"
        override val first: Char? get() = null
        override val last: Char? get() = null
    }

    /** Slot names used by [template], in order. Throws [Invalid] on bad syntax. */
    fun slots(template: String): List<String> = parse(template).filterIsInstance<Slot>().map { it.name }

    fun compile(template: String): Regex {
        val els = parse(template)
        if (els.isEmpty()) throw Invalid("action_err_empty")
        // Separator between neighbours: optional space where the template had none or the script has no spaces.
        val seps = (0 until els.size - 1).map { i ->
            val a = els[i]; val b = els[i + 1]
            if (!b.spaced || a.last?.let(Fold::isCjk) == true || b.first?.let(Fold::isCjk) == true) "\\s*" else "\\s+"
        }
        val sb = StringBuilder("^")
        var needSep = false
        els.forEachIndexed { i, e ->
            val last = i == els.lastIndex
            val before = if (i > 0) seps[i - 1] else ""
            when {
                !e.optional -> {
                    if (needSep) sb.append(before)
                    sb.append(e.regex())
                    needSep = true
                }
                !last && !needSep -> sb.append("(?:").append(e.regex()).append(seps[i]).append(")?")
                !last -> { sb.append("(?:").append(before).append(e.regex()).append(")?"); needSep = true }
                else -> sb.append("(?:").append(if (needSep) before else "").append(e.regex()).append(")?")
            }
        }
        sb.append("$")
        return Regex(sb.toString(), setOf(RegexOption.IGNORE_CASE))
    }

    /** null if [template] is valid for [category], otherwise an error string key (and argument). */
    fun validate(template: String, category: ActionCategory): Pair<String, String>? = try {
        val s = slots(template)
        val unknown = s.firstOrNull { it !in category.slots }
        val missing = category.required.firstOrNull { it !in s }
        val dup = s.groupBy { it }.entries.firstOrNull { it.value.size > 1 }?.key
        when {
            unknown != null -> "action_err_unknown_slot" to "{$unknown}"
            missing != null -> "action_err_missing_slot" to "{$missing}"
            dup != null -> "action_err_duplicate_slot" to "{$dup}"
            else -> { compile(template); null }
        }
    } catch (e: Invalid) {
        e.key to e.arg
    } catch (e: Exception) {
        "action_err_syntax" to ""
    }

    private fun parse(template: String): List<El> {
        val t = Fold.str(template)
        val out = ArrayList<El>()
        var i = 0
        var spaced = false
        val word = StringBuilder()
        fun flush() {
            if (word.isNotEmpty()) { out += Word(word.toString(), spaced); word.clear(); spaced = false }
        }
        while (i < t.length) {
            val c = t[i]
            when {
                c.isWhitespace() -> { flush(); spaced = true; i++ }
                c == '{' -> {
                    flush()
                    val end = t.indexOf('}', i)
                    if (end < 0) throw Invalid("action_err_syntax")
                    val name = t.substring(i + 1, end).trim()
                    if (!name.matches(Regex("[a-z]+"))) throw Invalid("action_err_unknown_slot", "{$name}")
                    out += Slot(name, spaced); spaced = false
                    i = end + 1
                }
                c == '[' || c == '(' -> {
                    flush()
                    val close = if (c == '[') ']' else ')'
                    val end = t.indexOf(close, i)
                    if (end < 0) throw Invalid("action_err_syntax")
                    val inner = t.substring(i + 1, end)
                    if (inner.any { it in "[](){}" }) throw Invalid("action_err_syntax")
                    val opts = inner.split('|').map { it.trim() }.filter { it.isNotEmpty() }
                    if (opts.isEmpty()) throw Invalid("action_err_syntax")
                    out += Choice(opts, optional = c == '[', spaced = spaced); spaced = false
                    i = end + 1
                }
                c in "])}" -> throw Invalid("action_err_syntax")
                else -> { word.append(c); i++ }
            }
        }
        flush()
        return out
    }
}

/* ================================================================== matcher */

/**
 * Finds the command in a typed/spoken text, or null to ask AI Mode as usual.
 * [available] = categories this platform can run; [appExists] checks app names for OPEN_APP.
 */
class CommandMatcher(
    private val config: ActionsConfig,
    available: Set<ActionCategory>,
    private val appExists: (String) -> Boolean = { true },
) {
    private val compiled: List<Pair<ActionCategory, List<Pair<Regex, List<String>>>>> =
        if (!config.enabled) emptyList()
        else ActionCategory.entries.filter { it in available && config.isOn(it) }.map { c ->
            c to config.phrasesFor(c).mapNotNull { p ->
                if (PhraseTemplate.validate(p, c) == null) runCatching { PhraseTemplate.compile(p) to PhraseTemplate.slots(p) }.getOrNull() else null
            }
        }

    fun match(text: String, now: LocalDateTime = LocalDateTime.now()): Command? {
        val (folded, map) = Fold.apply(text)
        val (s, e) = core(folded)
        if (s >= e) return null
        val input = folded.substring(s, e)
        for ((c, regexes) in compiled) {
            for ((r, names) in regexes) {
                val m = r.matchEntire(input) ?: continue
                // Slots are the only capturing groups, in template order. Take them from the original text.
                val slots = c.slots.associateWith { name ->
                    val idx = names.indexOf(name)
                    val g = if (idx < 0) null else m.groups[idx + 1]
                    g?.let { text.substring(map[s + it.range.first], map[s + it.range.last] + 1) }
                        ?.let { tidy(it) }?.takeIf { it.isNotEmpty() }
                }
                build(c, slots, input, now)?.let { return it }
            }
        }
        return null
    }

    private fun build(c: ActionCategory, s: Map<String, String?>, input: String, now: LocalDateTime): Command? = when (c) {
        ActionCategory.FLASHLIGHT -> {
            val toks = Words.tokens(input).toSet()
            fun has(words: Set<String>) = words.any { w -> w in toks || (w.any(Fold::isCjk) && input.contains(w)) }
            Command.Flashlight(
                when {
                    has(Lexicon.flashOff) -> false
                    has(Lexicon.flashOn) -> true
                    else -> null
                }
            )
        }
        ActionCategory.TIMER -> Durations.parse(s["duration"]!!)?.let { Command.Timer(it) }
        ActionCategory.ALARM -> Times.parse(s["time"]!!)?.let { Command.Alarm(it.time) }
        ActionCategory.ROUTE -> Command.Route(s["place"]!!)
        ActionCategory.MAP -> Command.MapSearch(s["place"]!!)
        ActionCategory.CALL -> Command.Call(stripSuffix(s["contact"]!!))
        ActionCategory.MESSAGE -> Command.Message(stripSuffix(s["contact"]!!), s["text"])
        ActionCategory.CALENDAR -> Events.parse(s["text"]!!, now)
        ActionCategory.OPEN_APP -> stripSuffix(s["app"]!!).takeIf(appExists)?.let { Command.OpenApp(it) }
        ActionCategory.MUSIC -> Command.Music(s["query"]!!)
    }

    companion object {
        private const val TRAIL = ".!?…。？！؟।\"'«»“”„「」 "
        private const val LEAD = "\"'«»“”„「 "

        /** Start/end of the command inside [f]: drops quotes, end punctuation and "please". */
        private fun core(f: String): Pair<Int, Int> {
            var s = 0
            var e = f.length
            fun trim() {
                while (e > s && f[e - 1] in TRAIL) e--
                while (s < e && f[s] in LEAD) s++
            }
            trim()
            var changed = true
            while (changed) {
                changed = false
                for (p in Lexicon.politeStart) {
                    if (e - s > p.length && f.startsWith(p, s) &&
                        (!f[s + p.length].isLetterOrDigit() || Fold.isCjk(p.last()))
                    ) { s += p.length; while (s < e && f[s] == ' ') s++; trim(); changed = true }
                }
                for (p in Lexicon.politeEnd) {
                    if (e - s > p.length && f.regionMatches(e - p.length, p, 0, p.length) &&
                        (!f[e - p.length - 1].isLetterOrDigit() || Fold.isCjk(p.first()))
                    ) { e -= p.length; while (e > s && f[e - 1] == ' ') e--; trim(); changed = true }
                }
            }
            return s to e
        }

        /** Used by the settings tester. */
        fun clean(text: String): String = Fold.str(text).let { f -> core(f).let { (s, e) -> if (s < e) f.substring(s, e) else "" } }

        private fun tidy(v: String) = v.trim().trim(',', '.', '!', '?', ':', '"', '«', '»', '“', '”', ' ', '、', '，', '。')

        /** Turkish case endings after an apostrophe: "Ali'yi" → "Ali", "Spotify'ı" → "Spotify". */
        private fun stripSuffix(v: String) = v.replace(Regex("['’](?:[yn]?[ıiuü]|[yn]?[ae]|[dt][ae]|[dt][ae]n|ya|ye|yı|yi|yu|yü)$"), "")
    }
}

/* ================================================================== words */

internal object Words {
    private val cjkRegex: Regex by lazy { Regex(Lexicon.cjkWords.joinToString("|") { Regex.escape(it) } + "|時") }
    private val cjkSet: Set<String> by lazy { Lexicon.cjkWords.toSet() + "時" }

    /** Puts spaces around date/time words and numbers in Chinese/Japanese text. Works on original or folded text. */
    fun cjkSpace(s: String): String {
        if (s.none(Fold::isHanKana)) return s
        val spaced = cjkRegex.replace(s) { " ${it.value} " }
        return spaced.split(' ').joinToString(" ") { tok ->
            if (tok in cjkSet) tok
            else tok.replace(Regex("([${Lexicon.CJK_NUMERALS}]+|\\p{Nd}+(?:[:.：]\\p{Nd}+)?)"), " $1 ")
        }.replace(Regex(" +"), " ").trim()
    }

    fun number(t: String): Double? =
        Lexicon.numbers[t]
            ?: t.replace(',', '.').toDoubleOrNull()?.takeIf { t.first().isDigit() }
            ?: cjkNumber(t)

    /** 三 → 3, 十五 → 15, 二十五 → 25, 两 → 2. */
    private fun cjkNumber(t: String): Double? {
        if (t.isEmpty() || t.any { it !in Lexicon.CJK_NUMERALS }) return null
        var total = 0
        var cur = 0
        for (c in t) {
            when (c) {
                '十' -> { total += (if (cur == 0) 1 else cur) * 10; cur = 0 }
                '百' -> { total += (if (cur == 0) 1 else cur) * 100; cur = 0 }
                else -> cur = cur * 10 + "〇一二三四五六七八九".indexOf(c).let { if (it >= 0) it else if (c == '零') 0 else 2 }
            }
        }
        return (total + cur).toDouble()
    }

    private val elision = Regex("^(?:l|d|j|qu|s|n|m|t|c|all|dell|sull|nell)'(?=\\p{L})")
    private val koreanParticles = listOf("에서", "까지", "부터", "에", "을", "를", "은", "는")

    /** Folded tokens: "5min" → [5, min], "twenty-five" → [twenty, five], "下午3点半" → [下午, 3, 点, 半]. */
    fun tokens(s: String): List<String> = cjkSpace(Fold.str(s))
        .replace("a.m.", "am").replace("p.m.", "pm").replace("o'clock", "oclock")
        .replace(Regex("(?<=\\d)'\\p{L}+"), "")
        .replace(Regex("(?<=\\d)(?=[^\\d\\s.,:])|(?<=[^\\d\\s.,:])(?=\\d)"), " ")
        .replace(Regex("(?<=\\p{L})-(?=\\p{L})"), " ")
        .split(' ', '\t')
        .map { it.trim('!', '?', ';', '(', ')', '"', '«', '»').trimEnd('.') }
        .map { it.replace(elision, "") }
        .map { t ->
            if (t.length >= 2 && t.all { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HANGUL }) {
                koreanParticles.firstOrNull { t.endsWith(it) && t.length > it.length }?.let { t.dropLast(it.length) } ?: t
            } else t
        }
        .filter { it.isNotEmpty() }
}

/* ================================================================== durations */

object Durations {
    /** Seconds in "5 minutes", "полтора часа", "media hora", "一个半小时", "10분". null if not a duration. */
    fun parse(s: String): Int? {
        val toks = Words.tokens(s)
        if (toks.isEmpty()) return null
        var total = 0.0
        var num: Double? = null
        var article = false
        var numFromWords = false
        var lastUnit = 0
        var i = 0
        fun unitAt(j: Int): Pair<Int, Int>? {
            var k = j
            while (k < toks.size && (toks[k] in Lexicon.articles || toks[k] in Lexicon.durationFillers)) k++
            return toks.getOrNull(k)?.let { Lexicon.units[it] }?.let { it to k }
        }
        while (i < toks.size) {
            val t = toks[i]
            when {
                t in Lexicon.joiners || t in Lexicon.durationFillers -> {}
                Lexicon.wholeDurations[t] != null -> { total += Lexicon.wholeDurations.getValue(t); lastUnit = 60; num = null }
                // "a/an/una/eine …": one, but "eine halbe Stunde" is half an hour, not one and a half.
                t in Lexicon.articles -> { if (num == null) { num = 1.0; article = true } }
                t in Lexicon.halves -> {
                    val next = unitAt(i + 1)
                    when {
                        // "bir buçuk saat", "satu setengah jam", "一个半小时"
                        next != null && num != null && !article -> { total += (num + 0.5) * next.first; lastUnit = next.first; i = next.second }
                        // "half an hour", "media hora", "пів години"
                        next != null -> { total += 0.5 * next.first; lastUnit = next.first; i = next.second }
                        // "an hour and a half", "1時間半", "한 시간 반"
                        lastUnit > 0 && (num == null || article) -> {}
                        else -> return null
                    }
                    if (next == null) total += 0.5 * lastUnit
                    num = null; article = false
                }
                Lexicon.units[t] != null -> {
                    val u = Lexicon.units.getValue(t)
                    total += (num ?: 1.0) * u
                    lastUnit = u
                    num = null; article = false; numFromWords = false
                }
                Lexicon.multipliers[t] != null && num != null -> { num *= Lexicon.multipliers.getValue(t); numFromWords = true }
                Words.number(t) != null -> {
                    val v = Words.number(t)!!
                    val isWord = !t.first().isDigit()
                    // "twenty five" / "двадцать пять" / "hai mươi lăm" add up; anything else replaces.
                    num = if (num != null && isWord && numFromWords && !article && v < num) num + v else v
                    numFromWords = isWord
                    article = false
                }
                else -> return null
            }
            i++
        }
        if (num != null && !article) {
            total += num * when (lastUnit) {
                0 -> 60      // "timer 10" = 10 minutes
                3600 -> 60   // "1 hour 30"
                60 -> 1      // "2 minutes 30"
                else -> return null
            }
        } else if (lastUnit == 0) return null
        val sec = total.roundToInt()
        return sec.takeIf { it in 1..(99 * 3600) }
    }

    fun format(seconds: Int, h: String, m: String, s: String): String {
        val parts = ArrayList<String>()
        if (seconds >= 3600) parts += "${seconds / 3600} $h"
        if (seconds % 3600 >= 60) parts += "${seconds % 3600 / 60} $m"
        if (seconds % 60 > 0) parts += "${seconds % 60} $s"
        return parts.joinToString(" ")
    }
}

/* ================================================================== times */

object Times {
    /** [hadAmPm]: "pm"/"вечера"/"下午" said. [strong]: clearly a time (o'clock word, am/pm or h:mm), not just a number. */
    data class Parsed(val time: LocalTime, val hadAmPm: Boolean, val strong: Boolean)

    private val hourWords = setOf("oclock", "uhr", "h", "heure", "heures", "hora", "horas", "ore", "saat", "jam", "pukul", "gio",
        "बजे", "الساعه", "시", "点", "點", "時", "时", "годині", "година", "часов", "часа", "час", "ч").map { Fold.str(it) }.toSet()

    /** "7", "7:30", "7.30 pm", "seven thirty", "семь утра", "las 7 de la tarde", "halb acht", "下午3点半", "오후 3시 30분". */
    fun parse(s: String): Parsed? {
        val toks = Words.tokens(s)
        if (toks.isEmpty()) return null
        val joined = toks.joinToString(" ")
        if (joined in Lexicon.noon) return Parsed(LocalTime.NOON, true, true)
        if (joined in Lexicon.midnight) return Parsed(LocalTime.MIDNIGHT, true, true)

        val nums = ArrayList<Double>()
        var ampm = 0          // -1 am, +1 pm
        var strong = false
        var halfBefore = false
        var quarterBefore = 0 // +15 / -15 before the hour ("quarter past/to seven")
        var halfAfter = false
        var quarterAfter = false
        var minusSeen = false
        var pastSeen = false
        var hindi = 0
        var halb = false
        var numFromWords = false
        for (t in toks) {
            val colon = Regex("^(\\d{1,2})[:.](\\d{2})$").matchEntire(t)
            when {
                colon != null -> {
                    nums += colon.groupValues[1].toDouble(); nums += colon.groupValues[2].toDouble(); strong = true
                }
                t in Lexicon.am -> { ampm = -1; strong = true }
                t in Lexicon.pm -> { ampm = 1; strong = true }
                Lexicon.hindiPrefix[t] != null -> { hindi = Lexicon.hindiPrefix.getValue(t); strong = true }
                t == "halb" && nums.isEmpty() -> { halb = true; strong = true }
                t in Lexicon.halves -> if (nums.isEmpty()) halfBefore = true else halfAfter = true
                t in Lexicon.quarters -> if (nums.isEmpty()) quarterBefore = 15 else quarterAfter = true
                t in Lexicon.minus -> { minusSeen = true; if (nums.isEmpty() && quarterBefore != 0) quarterBefore = -15 }
                t == "past" -> pastSeen = true
                t in hourWords -> { strong = true }
                t in Lexicon.minuteWords -> { strong = true }
                t in Lexicon.timeFillers || t == "oh" -> {}
                // "tomorrow at 7" for an alarm: the alarm goes off at the next 7:00 anyway.
                Lexicon.days.any { (w, d) -> d <= 1 && w.size == 1 && w[0] == t } -> {}
                Words.number(t) != null -> {
                    val v = Words.number(t)!!
                    val isWord = !t.first().isDigit()
                    // "twenty one" → 21 (one number); "seven thirty" → 7, 30 (two).
                    if (nums.isNotEmpty() && isWord && numFromWords && nums.last() >= 20 && nums.last() % 10 == 0.0 && v < 10) {
                        nums[nums.lastIndex] = nums.last() + v
                    } else nums += v
                    numFromWords = isWord
                }
                else -> return null
            }
        }
        if (nums.isEmpty() || nums.size > 2) return null
        var hourD = nums[0]
        var minute = nums.getOrNull(1)?.toInt() ?: 0
        if (hourD % 1.0 == 0.5) { minute = 30; hourD -= 0.5 }   // "डेढ़" = 1:30, "ढाई" = 2:30
        if (hourD % 1.0 != 0.0) return null
        var hour = hourD.toInt()
        when {
            halb -> { hour -= 1; minute = 30 }                                           // halb acht = 7:30
            halfBefore && (pastSeen || nums.size == 1) -> minute = 30                    // half past seven
            quarterBefore != 0 -> if (quarterBefore > 0 && !minusSeen) minute = 15 else { hour -= 1; minute = 45 }
            hindi != 0 -> if (hindi > 0) minute = hindi else { hour -= 1; minute = 60 + hindi }
            halfAfter && nums.size == 1 -> minute = 30                                   // 7 y media, 3点半
            quarterAfter && nums.size == 1 -> if (minusSeen) { hour -= 1; minute = 45 } else minute = 15
        }
        if (hour < 0) hour += 24
        when (ampm) {
            1 -> if (hour in 1..11) hour += 12
            -1 -> if (hour == 12) hour = 0
        }
        if (hour !in 0..23 || minute !in 0..59) return null
        if (nums.size == 2) strong = true
        return Parsed(LocalTime.of(hour, minute), ampm != 0, strong)
    }
}

/* ================================================================== events */

object Events {
    /** "buy milk tomorrow at 5" → Event("Buy milk", tomorrow, 17:00). Works in all app languages. */
    fun parse(text: String, now: LocalDateTime): Command.Event {
        val cjk = text.any(Fold::isHanKana)
        val words = (if (cjk) Words.cjkSpace(text) else text).split(Regex("\\s+")).filter { it.isNotEmpty() }
        val low = words.map { Fold.str(it).trim(',', '.', '!', '?') }
        val removed = BooleanArray(words.size)
        var date = null as java.time.LocalDate?
        var time = null as LocalTime?
        fun drop(from: Int, count: Int) { for (k in from until from + count) removed[k] = true }
        fun seqAt(i: Int, seq: List<String>) = i + seq.size <= low.size && seq.indices.all { low[i + it] == seq[it] }
        fun span(a: Int, b: Int) = low.subList(a, b).joinToString(" ")
        fun setTime(p: Times.Parsed) {
            var t = p.time
            // "at 5" without am/pm: 1–7 almost always means the afternoon/evening.
            if (!p.hadAmPm && t.hour in 1..7) t = t.plusHours(12)
            time = t
        }

        var i = 0
        while (i < words.size) {
            val w = low[i]
            val day = Lexicon.days.firstOrNull { seqAt(i, it.first) }
            val wd = Lexicon.weekdays.firstOrNull { seqAt(i, it.first) }
            when {
                day != null -> {
                    date = now.toLocalDate().plusDays(day.second.toLong()); drop(i, day.first.size); i += day.first.size - 1
                }
                wd != null -> {
                    date = now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.of(wd.second)))
                    drop(i, wd.first.size)
                    if (i > 0 && low[i - 1] in Lexicon.dayPrepositions && !removed[i - 1]) removed[i - 1] = true
                    i += wd.first.size - 1
                }
                w in Lexicon.atWords && tryTime(i + 1, words.size, strongOnly = false, ::span)?.let { (k, p) ->
                    setTime(p); drop(i, k + 1); i += k; true
                } == true -> {}
                w in Lexicon.inWords && (4 downTo 1).firstOrNull { k ->
                    i + k <= words.size - 1 && Durations.parse(span(i + 1, i + 1 + k))?.let { sec ->
                        val at = now.plusSeconds(sec.toLong())
                        date = at.toLocalDate(); time = at.toLocalTime().withSecond(0).withNano(0)
                        drop(i, k + 1); true
                    } == true
                }?.also { i += it } != null -> {}
                w in Lexicon.afterWords && (4 downTo 1).firstOrNull { k ->
                    i - k >= 0 && (i - k until i).none { removed[it] } && Durations.parse(span(i - k, i))?.let { sec ->
                        val at = now.plusSeconds(sec.toLong())
                        date = at.toLocalDate(); time = at.toLocalTime().withSecond(0).withNano(0)
                        drop(i - k, k + 1); true
                    } == true
                } != null -> {}
                // A clear time without "at": "शाम 5 बजे", "3시에", "下午3点", "17:00".
                else -> tryTime(i, words.size, strongOnly = true, ::span)?.let { (k, p) ->
                    setTime(p); drop(i, k); i += k - 1
                }
            }
            i++
        }
        if (time != null && date == null) {
            date = if (time!!.isAfter(now.toLocalTime())) now.toLocalDate() else now.toLocalDate().plusDays(1)
        }
        val rest = words.filterIndexed { k, _ -> !removed[k] }.toMutableList()
        while (rest.isNotEmpty() && Fold.str(rest.first()).trim(',') in Lexicon.titlePrefixes) rest.removeAt(0)
        while (rest.isNotEmpty() && Fold.str(rest.last()).trim(',') in Lexicon.titlePrefixes) rest.removeAt(rest.lastIndex)
        var title = rest.joinToString(if (cjk) "" else " ").trim(' ', ',', '.', '、', '，')
            .replace(Regex("^(?:d|l|qu|di|ad)['’](?=\\p{L})", RegexOption.IGNORE_CASE), "")   // "d'appeler" → "appeler"
        if (title.isEmpty()) title = text.trim()
        return Command.Event(title.replaceFirstChar { it.uppercase() }, date, time)
    }

    /** Longest time phrase starting at [from]: (number of words, parsed). */
    private fun tryTime(from: Int, size: Int, strongOnly: Boolean, span: (Int, Int) -> String): Pair<Int, Times.Parsed>? {
        for (k in 5 downTo 1) {
            if (from + k > size) continue
            val p = Times.parse(span(from, from + k)) ?: continue
            if (strongOnly && !p.strong) continue
            return k to p
        }
        return null
    }
}

package com.gai.assistant.actions

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Web fallbacks (and the Windows handlers), shared by both apps. */
object WebLinks {
    fun enc(s: String): String = URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20")

    fun googleMapsRoute(place: String) = "https://www.google.com/maps/dir/?api=1&destination=${enc(place)}"
    fun googleMapsSearch(place: String) = "https://www.google.com/maps/search/?api=1&query=${enc(place)}"
    fun bingRoute(place: String) = "https://www.bing.com/maps?rtp=~adr.${enc(place)}"
    fun bingSearch(place: String) = "https://www.bing.com/maps?q=${enc(place)}"
    fun yandexRoute(place: String) = "https://yandex.ru/maps/?mode=routes&rtext=~${enc(place)}"
    fun yandexSearch(place: String) = "https://yandex.ru/maps/?text=${enc(place)}"
    fun osmRoute(place: String) = "https://www.openstreetmap.org/directions?to=${enc(place)}"
    fun osmSearch(place: String) = "https://www.openstreetmap.org/search?query=${enc(place)}"

    fun youtubeMusic(q: String) = "https://music.youtube.com/search?q=${enc(q)}"
    fun youtube(q: String) = "https://www.youtube.com/results?search_query=${enc(q)}"
    fun spotifyApp(q: String) = "spotify:search:${enc(q)}"
    fun spotifyWeb(q: String) = "https://open.spotify.com/search/${enc(q)}"
    fun yandexMusic(q: String) = "https://music.yandex.ru/search?text=${enc(q)}"

    private val stamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private val day = DateTimeFormatter.ofPattern("yyyyMMdd")

    fun googleCalendar(e: Command.Event): String {
        val sb = StringBuilder("https://calendar.google.com/calendar/render?action=TEMPLATE&text=${enc(e.title)}")
        when {
            e.date != null && e.time != null -> {
                val start = e.date.atTime(e.time)
                sb.append("&dates=${start.format(stamp)}/${start.plusHours(1).format(stamp)}")
                sb.append("&ctz=${enc(ZoneId.systemDefault().id)}")
            }
            e.date != null -> sb.append("&dates=${e.date.format(day)}/${e.date.plusDays(1).format(day)}")
        }
        return sb.toString()
    }

    fun outlookCalendar(e: Command.Event): String {
        val sb = StringBuilder("https://outlook.live.com/calendar/0/deeplink/compose?subject=${enc(e.title)}")
        val iso = DateTimeFormatter.ISO_LOCAL_DATE_TIME
        when {
            e.date != null && e.time != null -> {
                val start = e.date.atTime(e.time)
                sb.append("&startdt=${enc(start.format(iso))}&enddt=${enc(start.plusHours(1).format(iso))}")
            }
            e.date != null -> sb.append("&startdt=${e.date}&enddt=${e.date.plusDays(1)}&allday=true")
        }
        return sb.toString()
    }
}

/** Russian → Latin letters, for matching app names said in Russian ("телеграм" → "telegram"). */
object Translit {
    private val map = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ж' to "zh", 'з' to "z",
        'и' to "i", 'й' to "y", 'к' to "k", 'л' to "l", 'м' to "m", 'н' to "n", 'о' to "o", 'п' to "p",
        'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u", 'ф' to "f", 'х' to "h", 'ц' to "ts", 'ч' to "ch",
        'ш' to "sh", 'щ' to "sch", 'ъ' to "", 'ы' to "y", 'ь' to "", 'э' to "e", 'ю' to "yu", 'я' to "ya",
    )

    fun latin(s: String): String = buildString { s.lowercase().forEach { append(map[it] ?: it.toString()) } }

    /** Levenshtein distance. */
    fun distance(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            prev = cur
        }
        return prev[b.length]
    }
}

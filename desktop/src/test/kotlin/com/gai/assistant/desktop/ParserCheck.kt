package com.gai.assistant.desktop

import com.gai.assistant.actions.ActionCategory
import com.gai.assistant.actions.ActionsConfig
import com.gai.assistant.actions.CommandMatcher
import com.gai.assistant.actions.DefaultPhrases
import com.gai.assistant.actions.PhraseTemplate
import java.time.LocalDateTime

/** Prints what each sample phrase turns into; exits 1 if an expectation fails. */
fun main() {
    val now = LocalDateTime.of(2026, 12, 2, 10, 0) // a Wednesday
    val m = CommandMatcher(ActionsConfig(languages = com.gai.assistant.actions.PhraseLanguages.all), ActionCategory.entries.toSet()) { it.lowercase() in setOf("spotify", "telegram", "калькулятор") }
    val cases = listOf(
        "Set a timer for 5 minutes" to "Timer(seconds=300)",
        "timer 10" to "Timer(seconds=600)",
        "set a timer for an hour and a half" to "Timer(seconds=5400)",
        "start a 25 minute timer" to "Timer(seconds=1500)",
        "timer for twenty five minutes." to "Timer(seconds=1500)",
        "Поставь таймер на 5 минут" to "Timer(seconds=300)",
        "таймер на полчаса" to "Timer(seconds=1800)",
        "таймер на полторы минуты" to "Timer(seconds=90)",
        "засеки 1 час 20 минут" to "Timer(seconds=4800)",
        "таймер на минуту, пожалуйста" to "Timer(seconds=60)",
        "Set an alarm for 7:30 am" to "Alarm(time=07:30)",
        "wake me up at seven" to "Alarm(time=07:00)",
        "alarm at 6.45 pm" to "Alarm(time=18:45)",
        "Поставь будильник на 7 утра" to "Alarm(time=07:00)",
        "разбуди меня в 6:15" to "Alarm(time=06:15)",
        "будильник на семь тридцать" to "Alarm(time=07:30)",
        "Directions to Ikea Khimki" to "Route(place=Ikea Khimki)",
        "how do I get to the airport?" to "Route(place=the airport)",
        "Маршрут до Красной площади" to "Route(place=Красной площади)",
        "как доехать до Шереметьево" to "Route(place=Шереметьево)",
        "where is Big Ben" to "MapSearch(place=Big Ben)",
        "покажи Эрмитаж на карте" to "MapSearch(place=Эрмитаж)",
        "call Mom" to "Call(contact=Mom)",
        "позвони маме" to "Call(contact=маме)",
        "text Alex saying I'm late" to "Message(contact=Alex, text=I'm late)",
        "напиши Саше что буду через час" to "Message(contact=Саше, text=буду через час)",
        "remind me to buy milk tomorrow at 5" to "Event(title=Buy milk, date=2026-12-03, time=17:00)",
        "напомни мне завтра в 9 утра позвонить врачу" to "Event(title=Позвонить врачу, date=2026-12-03, time=09:00)",
        "remind me to stretch in 20 minutes" to "Event(title=Stretch, date=2026-12-02, time=10:20)",
        "добавь событие встреча с Олегом в пятницу в 15:00" to "Event(title=Встреча с Олегом, date=2026-12-04, time=15:00)",
        "open Spotify" to "OpenApp(app=Spotify)",
        "открой калькулятор" to "OpenApp(app=калькулятор)",
        "open the pod bay doors" to "null",
        "play Bohemian Rhapsody" to "Music(query=Bohemian Rhapsody)",
        "включи песню Кино Группа крови" to "Music(query=Кино Группа крови)",
        "turn on the flashlight" to "Flashlight(on=true)",
        "выключи фонарик" to "Flashlight(on=false)",
        "фонарик" to "Flashlight(on=null)",
        "what is a timer" to "null",
        "how long to boil an egg" to "null",
        "timer for pasta" to "null",
        "сколько ехать до Москвы" to "null",
        // Ukrainian
        "постав таймер на п'ять хвилин" to "Timer(seconds=300)",
        "розбуди мене о 7:30" to "Alarm(time=07:30)",
        "як доїхати до Хрещатика" to "Route(place=Хрещатика)",
        "нагадай завтра о 9 ранку купити хліб" to "Event(title=Купити хліб, date=2026-12-03, time=09:00)",
        // Spanish
        "pon un temporizador de 10 minutos" to "Timer(seconds=600)",
        "temporizador de media hora" to "Timer(seconds=1800)",
        "pon una alarma a las 7 y media" to "Alarm(time=07:30)",
        "despiértame a las 6 de la mañana" to "Alarm(time=06:00)",
        "cómo llego a la Plaza Mayor" to "Route(place=la Plaza Mayor)",
        "Llama a mamá" to "Call(contact=mamá)",
        "recuérdame comprar leche mañana a las 5 de la tarde" to "Event(title=Comprar leche, date=2026-12-03, time=17:00)",
        "enciende la linterna" to "Flashlight(on=true)",
        // Portuguese
        "coloque um temporizador de uma hora e meia" to "Timer(seconds=5400)",
        "me acorda às 7" to "Alarm(time=07:00)",
        "onde fica o Cristo Redentor" to "MapSearch(place=o Cristo Redentor)",
        "liga para o João" to "Call(contact=o João)",
        // French
        "mets un minuteur de 5 minutes" to "Timer(seconds=300)",
        "minuteur d'une demi-heure" to "Timer(seconds=1800)",
        "réveille-moi à 7h30" to "Alarm(time=07:30)",
        "itinéraire vers la tour Eiffel" to "Route(place=la tour Eiffel)",
        "rappelle-moi d'appeler Paul demain à 18h" to "Event(title=Appeler Paul, date=2026-12-03, time=18:00)",
        "éteins la lampe torche" to "Flashlight(on=false)",
        // German
        "stell einen Timer für 15 Minuten" to "Timer(seconds=900)",
        "Timer für eine halbe Stunde" to "Timer(seconds=1800)",
        "weck mich um halb acht" to "Alarm(time=07:30)",
        "wie komme ich zum Hauptbahnhof" to "Route(place=Hauptbahnhof)",
        "ruf Anna an" to "Call(contact=Anna)",
        "erinnere mich morgen um 9 Uhr an den Zahnarzt" to "Event(title=Den Zahnarzt, date=2026-12-03, time=09:00)",
        "Taschenlampe an" to "Flashlight(on=true)",
        // Italian
        "imposta un timer di 20 minuti" to "Timer(seconds=1200)",
        "svegliami alle 6:45" to "Alarm(time=06:45)",
        "dove si trova il Colosseo" to "MapSearch(place=il Colosseo)",
        "spegni la torcia" to "Flashlight(on=false)",
        // Turkish
        "10 dakikalık zamanlayıcı kur" to "Timer(seconds=600)",
        "bir buçuk saat zamanlayıcı kur" to "Timer(seconds=5400)",
        "beni saat 7'de uyandır" to "Alarm(time=07:00)",
        "Taksim nerede" to "MapSearch(place=Taksim)",
        "Ali'yi ara" to "Call(contact=Ali)",
        "yarın saat 5'te süt almayı hatırlat" to "Event(title=Süt almayı, date=2026-12-03, time=17:00)",
        // Indonesian
        "setel timer 5 menit" to "Timer(seconds=300)",
        "timer setengah jam" to "Timer(seconds=1800)",
        "bangunkan saya jam 6 pagi" to "Alarm(time=06:00)",
        "rute ke Monas" to "Route(place=Monas)",
        "ingatkan saya untuk minum obat besok jam 8 malam" to "Event(title=Minum obat, date=2026-12-03, time=20:00)",
        // Vietnamese
        "hẹn giờ 10 phút" to "Timer(seconds=600)",
        "đặt báo thức lúc 6 giờ sáng" to "Alarm(time=06:00)",
        "chỉ đường đến Hồ Gươm" to "Route(place=Hồ Gươm)",
        "bật đèn pin" to "Flashlight(on=true)",
        "nhắc tôi gọi mẹ lúc 7 giờ tối" to "Event(title=Gọi mẹ, date=2026-12-02, time=19:00)",
        // Hindi
        "5 मिनट का टाइमर लगाओ" to "Timer(seconds=300)",
        "आधा घंटा का टाइमर लगाओ" to "Timer(seconds=1800)",
        "सुबह 7 बजे का अलार्म लगाओ" to "Alarm(time=07:00)",
        "साढ़े 6 बजे का अलार्म लगाओ" to "Alarm(time=06:30)",
        "इंडिया गेट का रास्ता दिखाओ" to "Route(place=इंडिया गेट)",
        "माँ को फ़ोन करो" to "Call(contact=माँ)",
        "टॉर्च चालू करो" to "Flashlight(on=true)",
        // Arabic
        "اضبط مؤقت لمدة ١٠ دقائق" to "Timer(seconds=600)",
        "مؤقت نصف ساعة" to "Timer(seconds=1800)",
        "أيقظني الساعة 7 صباحا" to "Alarm(time=07:00)",
        "الطريق إلى برج خليفة" to "Route(place=برج خليفة)",
        "اتصل بأحمد" to "Call(contact=أحمد)",
        "شغل الكشاف" to "Flashlight(on=true)",
        // Chinese
        "设置一个10分钟的计时器" to "Timer(seconds=600)",
        "定一个半小时的计时器" to "Timer(seconds=1800)",
        "设一个一个半小时的倒计时" to "Timer(seconds=5400)",
        "明天早上7点叫醒我" to "Alarm(time=07:00)",
        "设置一个早上7点的闹钟" to "Alarm(time=07:00)",
        "下午3点半叫醒我" to "Alarm(time=15:30)",
        "导航到天安门" to "Route(place=天安门)",
        "故宫在哪里" to "MapSearch(place=故宫)",
        "给妈妈打电话" to "Call(contact=妈妈)",
        "提醒我明天下午3点买牛奶" to "Event(title=买牛奶, date=2026-12-03, time=15:00)",
        "打开手电筒" to "Flashlight(on=true)",
        "关闭手电筒" to "Flashlight(on=false)",
        "播放周杰伦的歌" to "Music(query=周杰伦的歌)",
        // Japanese
        "5分のタイマーをセットして" to "Timer(seconds=300)",
        "1時間半のタイマーをセット" to "Timer(seconds=5400)",
        "7時に起こして" to "Alarm(time=07:00)",
        "東京駅までのルート" to "Route(place=東京駅)",
        "母に電話して" to "Call(contact=母)",
        "ライトをつけて" to "Flashlight(on=true)",
        // Korean
        "10분 타이머 맞춰줘" to "Timer(seconds=600)",
        "한 시간 반 타이머 맞춰줘" to "Timer(seconds=5400)",
        "오전 7시에 알람 맞춰줘" to "Alarm(time=07:00)",
        "서울역까지 길안내해줘" to "Route(place=서울역)",
        "엄마한테 전화해줘" to "Call(contact=엄마)",
        "손전등 켜줘" to "Flashlight(on=true)",
        "내일 오후 3시에 우유 사라고 알려줘" to "Event(title=우유 사, date=2026-12-03, time=15:00)",
        // More phrasings
        "can you set a timer for 10 minutes" to "Timer(seconds=600)",
        "set me a timer for 3 minutes please" to "Timer(seconds=180)",
        "start a countdown for 30 seconds" to "Timer(seconds=30)",
        "remind me in 15 minutes" to "Timer(seconds=900)",
        "alert me in 15 minutes" to "Timer(seconds=900)",
        "hey, could you start a 5 minute timer" to "Timer(seconds=300)",
        "wake me up tomorrow at 6:30 am" to "Alarm(time=06:30)",
        "I need to get up at 7 am" to "Alarm(time=07:00)",
        "set an alarm clock for 8" to "Alarm(time=08:00)",
        "take me to Central Park" to "Route(place=Central Park)",
        "what's the fastest way to the airport" to "Route(place=the airport)",
        "navigate me to 221B Baker Street" to "Route(place=221B Baker Street)",
        "how can I get to the train station" to "Route(place=the train station)",
        "where is the Louvre located" to "MapSearch(place=the Louvre)",
        "where's Times Square" to "MapSearch(place=Times Square)",
        "find the nearest pharmacy" to "MapSearch(place=pharmacy)",
        "coffee shops near me" to "MapSearch(place=coffee shops)",
        "give Mom a call" to "Call(contact=Mom)",
        "call Dad back" to "Call(contact=Dad)",
        "make a phone call to John" to "Call(contact=John)",
        "tell Alex that I'm running late" to "Message(contact=Alex, text=I'm running late)",
        "send Sam a text saying see you soon" to "Message(contact=Sam, text=see you soon)",
        "let Kate know I'll be there at 6" to "Message(contact=Kate, text=I'll be there at 6)",
        "set a reminder to call the bank tomorrow at 10" to "Event(title=Call the bank, date=2026-12-03, time=10:00)",
        "add dentist appointment on Friday at 3 pm to my calendar" to "Event(title=Dentist appointment, date=2026-12-04, time=15:00)",
        "don't let me forget to water the plants" to "Event(title=Water the plants, date=null, time=null)",
        "launch the Spotify app" to "OpenApp(app=Spotify)",
        "could you open Telegram" to "OpenApp(app=Telegram)",
        "put on some jazz" to "Music(query=jazz)",
        "I want to listen to Queen" to "Music(query=Queen)",
        "play the album Thriller" to "Music(query=Thriller)",
        "switch off the torch" to "Flashlight(on=false)",
        "enable flashlight" to "Flashlight(on=true)",
        "можешь поставить таймер на 10 минут" to "Timer(seconds=600)",
        "засеки время 3 минуты" to "Timer(seconds=180)",
        "разбуди меня через 20 минут" to "Timer(seconds=1200)",
        "разбуди меня завтра в 7 утра" to "Alarm(time=07:00)",
        "мне нужно встать в 6:30" to "Alarm(time=06:30)",
        "отвези меня в аэропорт" to "Route(place=аэропорт)",
        "как попасть на Невский проспект" to "Route(place=Невский проспект)",
        "ближайшая аптека" to "MapSearch(place=аптека)",
        "кафе рядом" to "MapSearch(place=кафе)",
        "набери маму" to "Call(contact=маму)",
        "скажи Саше что я опоздаю" to "Message(contact=Саше, text=я опоздаю)",
        "отправь смс Лене что я дома" to "Message(contact=Лене, text=я дома)",
        "поставь напоминание купить хлеб" to "Event(title=Купить хлеб, date=null, time=null)",
        "запиши в календарь встреча с врачом завтра в 10" to "Event(title=Встреча с врачом, date=2026-12-03, time=10:00)",
        "запусти приложение Telegram" to "OpenApp(app=Telegram)",
        "хочу послушать Земфиру" to "Music(query=Земфиру)",
        "погаси фонарик" to "Flashlight(on=false)",
        "pon una alarma mañana a las 7" to "Alarm(time=07:00)",
        "llévame al aeropuerto" to "Route(place=aeropuerto)",
        "farmacia más cercana" to "MapSearch(place=farmacia)",
        "dile a Ana que llego tarde" to "Message(contact=Ana, text=llego tarde)",
        "quiero escuchar Shakira" to "Music(query=Shakira)",
        "réveille-moi demain à 7 heures" to "Alarm(time=07:00)",
        "dis à Paul que je suis en retard" to "Message(contact=Paul, text=je suis en retard)",
        "weck mich morgen um 7" to "Alarm(time=07:00)",
        "bring mich zum Bahnhof" to "Route(place=Bahnhof)",
        "nächste Apotheke" to "MapSearch(place=Apotheke)",
        "ich möchte Mama anrufen" to "Call(contact=Mama)",
        "me leva para o aeroporto" to "Route(place=o aeroporto)",
        "portami alla stazione" to "Route(place=stazione)",
        "帮我设一个明天早上7点的闹钟" to "Alarm(time=07:00)",
        "附近的咖啡店" to "MapSearch(place=咖啡店)",
        "5分後に教えて" to "Timer(seconds=300)",
        "근처 카페 찾아줘" to "MapSearch(place=카페)",
        "Ankara'ya nasıl gidilir" to "Route(place=Ankara'ya)",
        "antar saya ke bandara" to "Route(place=bandara)",
        "đưa tôi đến sân bay" to "Route(place=sân bay)",
        // Still searches
        "listen to me" to "Music(query=me)",
        "where are my keys" to "MapSearch(place=my keys)",
        "how far is the moon" to "null",
        "can you explain quantum physics" to "null",
        "what's the best way to learn piano" to "Route(place=learn piano)",
        "听说北京下雪了" to "null",
        // Ordinary questions in other languages stay searches
        "¿cuál es la capital de Australia?" to "null",
        "wie hoch ist der Eiffelturm" to "null",
        "北京今天天气怎么样" to "null",
        "날씨 알려줘" to "null",
        "how to open a bank account" to "null",
        "quelle heure est-il à Tokyo" to "null",
    )
    var fail = 0
    for ((input, want) in cases) {
        val got = m.match(input, now)?.toString()?.substringAfter('.')?.let { it.substringAfterLast('$') } ?: "null"
        val ok = got == want
        if (!ok) fail++
        println("${if (ok) "ok  " else "FAIL"}  $input  →  $got${if (ok) "" else "   (want $want)"}")
    }
    // The example shown in Settings for each command, in every app language, must run that command
    // with only that language's phrases on.
    for ((tag, _) in com.gai.assistant.actions.PhraseLanguages.names) {
        val lang = Lang(tag)
        val lm = CommandMatcher(ActionsConfig(languages = setOf(tag)), ActionCategory.entries.toSet()) { true }
        for (c in ActionCategory.entries) {
            val example = lang["action_cat_${c.key}_example"]
            val got = lm.match(example, now)
            val ok = got?.category == c
            if (!ok) fail++
            println("${if (ok) "ok  " else "FAIL"}  [$tag] $example  →  ${got?.toString()?.substringAfterLast('$') ?: "null"}")
        }
    }
    // Every default phrase must be valid for its category.
    ActionCategory.entries.forEach { c ->
        DefaultPhrases.of(c).forEach { p -> PhraseTemplate.validate(p, c)?.let { println("BAD DEFAULT $c: $p → $it"); fail++ } }
    }
    println(PhraseTemplate.validate("timer {place}", ActionCategory.TIMER))
    println(PhraseTemplate.validate("timer [for {duration}", ActionCategory.TIMER))
    println(PhraseTemplate.validate("countdown {duration}", ActionCategory.TIMER))
    println(if (fail == 0) "ALL PASS" else "$fail FAILED")
    if (fail > 0) kotlin.system.exitProcess(1)
}

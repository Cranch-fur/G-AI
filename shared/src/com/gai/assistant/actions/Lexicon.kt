package com.gai.assistant.actions

/**
 * Words the parser understands, for all 16 app languages (en ru zh es hi ar pt fr de ja ko tr id it uk vi).
 * All tables are merged: a timer phrase in any language uses the same number/unit lists.
 * Keys are written naturally and folded (lower case, accents removed …) when loaded.
 */
internal object Lexicon {
    private fun set(vararg w: String): Set<String> = w.map { Fold.str(it) }.toSet()
    private fun <V> map(vararg p: Pair<String, V>): Map<String, V> = p.associate { Fold.str(it.first) to it.second }

    /* ---------------------------------------------------------------- numbers */

    val numbers: Map<String, Double> = buildMap {
        fun add(v: Number, vararg w: String) = w.forEach { put(Fold.str(it), v.toDouble()) }
        // English
        listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve",
            "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen").forEachIndexed { i, w -> add(i, w) }
        listOf("twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety").forEachIndexed { i, w -> add((i + 2) * 10, w) }
        add(2, "couple")
        // Russian
        add(0, "ноль"); add(1, "один", "одна", "одну"); add(2, "два", "две"); add(3, "три"); add(4, "четыре"); add(5, "пять")
        add(6, "шесть"); add(7, "семь"); add(8, "восемь"); add(9, "девять"); add(10, "десять"); add(11, "одиннадцать")
        add(12, "двенадцать"); add(13, "тринадцать"); add(14, "четырнадцать"); add(15, "пятнадцать"); add(16, "шестнадцать")
        add(17, "семнадцать"); add(18, "восемнадцать"); add(19, "девятнадцать"); add(20, "двадцать"); add(30, "тридцать")
        add(40, "сорок"); add(50, "пятьдесят"); add(60, "шестьдесят"); add(70, "семьдесят"); add(80, "восемьдесят")
        add(90, "девяносто"); add(100, "сто"); add(1.5, "полтора", "полторы")
        // Ukrainian
        add(1, "одна", "одну"); add(2, "дві"); add(4, "чотири"); add(5, "п'ять"); add(6, "шість"); add(7, "сім"); add(8, "вісім")
        add(9, "дев'ять"); add(11, "одинадцять"); add(12, "дванадцять"); add(15, "п'ятнадцять"); add(20, "двадцять")
        add(30, "тридцять"); add(45, "сорок п'ять"); add(50, "п'ятдесят"); add(60, "шістдесят"); add(1.5, "півтори", "півтора")
        // Spanish
        add(1, "uno", "una", "un"); add(2, "dos"); add(3, "tres"); add(4, "cuatro"); add(5, "cinco"); add(6, "seis"); add(7, "siete")
        add(8, "ocho"); add(9, "nueve"); add(10, "diez"); add(11, "once"); add(12, "doce"); add(15, "quince"); add(20, "veinte")
        add(25, "veinticinco"); add(30, "treinta"); add(40, "cuarenta"); add(50, "cincuenta"); add(60, "sesenta")
        // Portuguese
        add(1, "um", "uma"); add(2, "dois", "duas"); add(3, "três"); add(4, "quatro"); add(7, "sete"); add(8, "oito"); add(9, "nove")
        add(10, "dez"); add(11, "onze"); add(12, "doze"); add(15, "quinze"); add(20, "vinte"); add(30, "trinta"); add(40, "quarenta")
        add(50, "cinquenta"); add(60, "sessenta")
        // French
        add(1, "une"); add(2, "deux"); add(3, "trois"); add(4, "quatre"); add(5, "cinq"); add(7, "sept"); add(8, "huit"); add(9, "neuf")
        add(10, "dix"); add(11, "onze"); add(12, "douze"); add(15, "quinze"); add(20, "vingt"); add(30, "trente"); add(40, "quarante")
        add(50, "cinquante"); add(60, "soixante")
        // German
        add(1, "ein", "eine", "einen", "einer", "eins"); add(2, "zwei"); add(3, "drei"); add(4, "vier"); add(5, "fünf"); add(6, "sechs")
        add(7, "sieben"); add(8, "acht"); add(9, "neun"); add(10, "zehn"); add(11, "elf"); add(12, "zwölf"); add(15, "fünfzehn")
        add(20, "zwanzig"); add(30, "dreißig"); add(40, "vierzig"); add(45, "fünfundvierzig"); add(50, "fünfzig"); add(60, "sechzig")
        add(1.5, "anderthalb", "eineinhalb")
        // Italian
        add(1, "uno", "una", "un"); add(2, "due"); add(3, "tre"); add(4, "quattro"); add(5, "cinque"); add(6, "sei"); add(7, "sette")
        add(8, "otto"); add(9, "nove"); add(10, "dieci"); add(11, "undici"); add(12, "dodici"); add(15, "quindici"); add(20, "venti")
        add(30, "trenta"); add(40, "quaranta"); add(50, "cinquanta"); add(60, "sessanta")
        // Turkish
        add(1, "bir"); add(2, "iki"); add(3, "üç"); add(4, "dört"); add(5, "beş"); add(6, "altı"); add(7, "yedi"); add(8, "sekiz")
        add(9, "dokuz"); add(10, "on"); add(20, "yirmi"); add(30, "otuz"); add(40, "kırk"); add(50, "elli"); add(60, "altmış")
        // Indonesian
        add(1, "satu"); add(2, "dua"); add(3, "tiga"); add(4, "empat"); add(5, "lima"); add(6, "enam"); add(7, "tujuh")
        add(8, "delapan"); add(9, "sembilan"); add(10, "sepuluh"); add(11, "sebelas"); add(15, "lima belas")
        // Vietnamese ("mươi" folds to the same word as "mười": 10 alone, ×10 after a number)
        add(1, "một"); add(2, "hai"); add(3, "ba"); add(4, "bốn"); add(5, "năm", "lăm"); add(6, "sáu"); add(7, "bảy"); add(8, "tám")
        add(9, "chín"); add(10, "mười")
        // Hindi
        add(1, "एक"); add(2, "दो"); add(3, "तीन"); add(4, "चार"); add(5, "पांच", "पाँच"); add(6, "छह", "छः"); add(7, "सात"); add(8, "आठ")
        add(9, "नौ"); add(10, "दस"); add(11, "ग्यारह"); add(12, "बारह"); add(15, "पंद्रह"); add(20, "बीस"); add(25, "पच्चीस")
        add(30, "तीस"); add(40, "चालीस"); add(45, "पैंतालीस"); add(50, "पचास"); add(60, "साठ"); add(1.5, "डेढ़"); add(2.5, "ढाई")
        // Arabic
        add(1, "واحد", "واحدة"); add(2, "اثنين", "اثنان", "اثنتين"); add(3, "ثلاث", "ثلاثة"); add(4, "أربع", "أربعة")
        add(5, "خمس", "خمسة"); add(6, "ست", "ستة"); add(7, "سبع", "سبعة"); add(8, "ثمان", "ثماني", "ثمانية"); add(9, "تسع", "تسعة")
        add(10, "عشر", "عشرة"); add(15, "خمسة عشر", "خمس عشرة"); add(20, "عشرين", "عشرون"); add(30, "ثلاثين", "ثلاثون")
        add(40, "أربعين"); add(50, "خمسين"); add(60, "ستين")
        // Korean (native and Sino-Korean)
        add(1, "한", "하나", "일"); add(2, "두", "둘", "이"); add(3, "세", "셋", "삼"); add(4, "네", "넷", "사"); add(5, "다섯", "오")
        add(6, "여섯", "육"); add(7, "일곱", "칠"); add(8, "여덟", "팔"); add(9, "아홉", "구"); add(10, "열", "십"); add(11, "열한", "십일")
        add(12, "열두", "십이"); add(15, "열다섯", "십오"); add(20, "스무", "스물", "이십"); add(30, "서른", "삼십"); add(40, "마흔", "사십")
        add(45, "사십오"); add(50, "쉰", "오십"); add(60, "육십")
    }

    /** "dua puluh" = 20, "hai mươi" = 20. */
    val multipliers: Map<String, Int> = map("puluh" to 10, "mươi" to 10)

    /** Words meaning "a/one" before a unit. */
    val articles = set("a", "an", "un", "une", "una", "uno", "um", "uma", "ein", "eine", "einen", "einer", "se")

    /* ---------------------------------------------------------------- durations */

    val units: Map<String, Int> = buildMap {
        fun add(v: Int, vararg w: String) = w.forEach { put(Fold.str(it), v) }
        add(1, "s", "sec", "secs", "second", "seconds", "с", "сек", "секунда", "секунду", "секунды", "секунд", "секундочку",
            "секунди", "seg", "segundo", "segundos", "seconde", "secondes", "sekunde", "sekunden", "secondo", "secondi",
            "saniye", "saniyelik", "detik", "giây", "सेकंड", "सेकेंड", "ثانية", "ثواني", "ثوان", "초", "秒", "秒钟", "秒鐘")
        add(60, "m", "min", "mins", "minute", "minutes", "м", "мин", "минута", "минуту", "минуты", "минут", "минутку", "минутки",
            "хвилина", "хвилину", "хвилини", "хвилин", "хв", "minuto", "minutos", "minuten", "minuti", "dakika", "dakikalık",
            "menit", "phút", "मिनट", "دقيقة", "دقائق", "دقيقه", "분", "分", "分钟", "分鐘", "分間")
        add(3600, "h", "hr", "hrs", "hour", "hours", "ч", "час", "часа", "часов", "часик", "часика", "година", "годину", "години",
            "годин", "год", "hora", "horas", "heure", "heures", "stunde", "stunden", "ora", "ore", "saat", "saatlik", "jam",
            "giờ", "tiếng", "घंटा", "घंटे", "घंटों", "ساعة", "ساعات", "ساعه", "시간", "小时", "小時", "钟头", "鐘頭", "時間")
    }

    /** Single words that are a whole duration. */
    val wholeDurations: Map<String, Int> = map(
        "полчаса" to 1800, "полминуты" to 30, "півгодини" to 1800, "пiвгодини" to 1800, "mezz'ora" to 1800, "mezzora" to 1800,
        "un'ora" to 3600, "sejam" to 3600, "semenit" to 60, "دقيقتين" to 120, "ساعتين" to 7200, "ثانيتين" to 2,
        "quart d'heure" to 900, "viertelstunde" to 900,
    )

    val halves = set(
        "half", "пол", "пів", "halb", "halbe", "halben", "media", "medio", "meia", "meio", "demi", "demie", "mezza", "mezzo",
        "yarım", "buçuk", "setengah", "nửa", "rưỡi", "आधा", "आधे", "نصف", "ونصف", "반", "半",
    )

    val joiners = set("and", "plus", "и", "і", "й", "y", "e", "et", "und", "ve", "dan", "và", "और", "و")

    /** Ignored inside durations ("10 分钟", "10분 동안", "一个小时"). */
    val durationFillers = set("个", "钟", "鐘", "間", "的", "동안", "for", "de", "di", "per", "durante", "pendant", "lang", "selama", "trong")

    /* ---------------------------------------------------------------- times */

    val am = set(
        "am", "morning", "утра", "ночи", "ранку", "ночі", "mañana", "madrugada", "manhã", "matin", "morgens", "früh", "mattina",
        "mattino", "sabah", "pagi", "sáng", "सुबह", "صباحا", "صباحًا", "صباح", "الصبح", "오전", "아침", "새벽", "上午", "早上", "凌晨",
        "早晨", "午前", "朝",
    )
    val pm = set(
        "pm", "afternoon", "evening", "night", "tonight", "вечера", "дня", "вечора", "tarde", "noche", "noite", "soir", "après",
        "abends", "nachmittags", "abend", "sera", "pomeriggio", "akşam", "öğleden", "siang", "sore", "malam", "chiều", "tối",
        "शाम", "रात", "दोपहर", "مساء", "مساءً", "المساء", "오후", "저녁", "밤", "下午", "晚上", "中午", "傍晚", "午後", "夜", "夕方",
    )
    val timeFillers = set(
        "oclock", "o'clock", "uhr", "h", "heure", "heures", "hora", "horas", "ore", "ora", "saat", "jam", "pukul", "giờ",
        "बजे", "الساعة", "시", "点", "點", "時", "时", "годині", "година", "годину", "часов", "часа", "час", "ч", "la", "las",
        "alle", "all'", "a", "at", "de", "del", "di", "da", "du", "der", "in", "the", "um", "о", "об", "lúc", "vào", "midi",
        "sonra", "y", "e", "et", "und", "ve", "и", "і", "past", "nach", "в", "к",
    )
    val minuteWords = set(
        "минут", "минуты", "минута", "min", "mins", "minute", "minutes", "minutos", "minuto", "minuten", "minuti", "dakika",
        "menit", "phút", "मिनट", "دقيقة", "دقائق", "분", "分", "хвилин", "хвилини", "хвилина",
    )
    val quarters = set("quarter", "cuarto", "quart", "quarto", "viertel", "çeyrek", "seperempat")
    val minus = set("to", "menos", "moins", "meno", "vor", "kurang", "kala")
    /** Hindi: साढ़े 7 = 7:30, सवा 7 = 7:15, पौने 7 = 6:45. */
    val hindiPrefix: Map<String, Int> = map("साढ़े" to 30, "सवा" to 15, "पौने" to -15)

    val noon = set("noon", "midday", "полдень", "полудень", "mediodía", "meio dia", "midi", "mittag", "mezzogiorno", "öğlen",
        "trưa", "दोपहर", "الظهر", "정오", "正午", "中午")
    val midnight = set("midnight", "полночь", "північ", "medianoche", "meia noite", "minuit", "mitternacht", "mezzanotte",
        "gece yarısı", "tengah malam", "nửa đêm", "आधी रात", "منتصف الليل", "자정", "午夜", "真夜中", "零点")

    /* ---------------------------------------------------------------- dates */

    /** Day words (possibly several tokens) → days from today. */
    val days: List<Pair<List<String>, Int>> = listOf(
        0 to listOf("today", "сегодня", "сьогодні", "hoy", "hoje", "aujourd'hui", "heute", "oggi", "bugün", "hari ini", "hôm nay",
            "आज", "اليوم", "오늘", "今天", "今日", "きょう"),
        1 to listOf("tomorrow", "завтра", "mañana", "amanhã", "demain", "morgen", "domani", "yarın", "besok", "ngày mai", "कल",
            "غدا", "غدًا", "بكرة", "내일", "明天", "明日", "あした"),
        2 to listOf("day after tomorrow", "послезавтра", "післязавтра", "pasado mañana", "depois de amanhã", "après demain",
            "übermorgen", "dopodomani", "öbür gün", "lusa", "ngày kia", "परसों", "بعد غد", "모레", "后天", "後天", "明後日", "あさって"),
    ).flatMap { (d, words) -> words.map { Fold.str(it).split(' ') to d } }.sortedByDescending { it.first.size }

    /** Weekday words → ISO day (1 = Monday). */
    val weekdays: List<Pair<List<String>, Int>> = listOf(
        1 to listOf("monday", "понедельник", "понеділок", "lunes", "segunda", "segunda feira", "lundi", "montag", "lunedì",
            "pazartesi", "senin", "thứ hai", "सोमवार", "الاثنين", "월요일", "星期一", "周一", "礼拜一", "月曜日", "月曜"),
        2 to listOf("tuesday", "вторник", "вівторок", "martes", "terça", "terça feira", "mardi", "dienstag", "martedì", "salı",
            "selasa", "thứ ba", "मंगलवार", "الثلاثاء", "화요일", "星期二", "周二", "礼拜二", "火曜日", "火曜"),
        3 to listOf("wednesday", "среду", "среда", "середу", "середа", "miércoles", "quarta", "quarta feira", "mercredi",
            "mittwoch", "mercoledì", "çarşamba", "rabu", "thứ tư", "बुधवार", "الأربعاء", "수요일", "星期三", "周三", "礼拜三", "水曜日", "水曜"),
        4 to listOf("thursday", "четверг", "четвер", "jueves", "quinta", "quinta feira", "jeudi", "donnerstag", "giovedì",
            "perşembe", "kamis", "thứ năm", "गुरुवार", "الخميس", "목요일", "星期四", "周四", "礼拜四", "木曜日", "木曜"),
        5 to listOf("friday", "пятницу", "пятница", "п'ятницю", "п'ятниця", "viernes", "sexta", "sexta feira", "vendredi",
            "freitag", "venerdì", "cuma", "jumat", "thứ sáu", "शुक्रवार", "الجمعة", "금요일", "星期五", "周五", "礼拜五", "金曜日", "金曜"),
        6 to listOf("saturday", "субботу", "суббота", "суботу", "субота", "sábado", "samedi", "samstag", "sabato", "cumartesi",
            "sabtu", "thứ bảy", "शनिवार", "السبت", "토요일", "星期六", "周六", "礼拜六", "土曜日", "土曜"),
        7 to listOf("sunday", "воскресенье", "неділю", "неділя", "domingo", "dimanche", "sonntag", "domenica", "pazar", "minggu",
            "chủ nhật", "रविवार", "الأحد", "일요일", "星期日", "星期天", "周日", "礼拜天", "日曜日", "日曜"),
    ).flatMap { (d, words) -> words.map { Fold.str(it).split(' ') to d } }.sortedByDescending { it.first.size }

    /** Dropped together with a weekday ("on Monday", "в пятницу", "el lunes"). */
    val dayPrepositions = set("on", "в", "во", "у", "el", "le", "am", "il", "na", "no", "pada", "hari", "vào", "को", "يوم", "next")
    /** Before a time: "at 5", "в 5", "a las 5", "um 5", "saat 5", "jam 5", "lúc 5", "الساعة 5". */
    val atWords = set("at", "в", "к", "by", "a", "à", "às", "um", "alle", "saat", "jam", "pukul", "о", "об", "lúc", "vào", "الساعة", "في", "о")
    /** Before a duration: "in 20 minutes", "через 20 минут", "dans 20 minutes". */
    val inWords = set("in", "через", "en", "em", "dans", "tra", "fra", "dalam", "sau", "trong", "بعد")
    /** After a duration: "20 dakika sonra", "20 मिनट में", "20분 후", "20分钟后". */
    val afterWords = set("sonra", "में", "बाद", "후", "뒤", "后", "後", "以后", "以後", "later")
    /** Stripped from the start of a reminder title. */
    val titlePrefixes = set("to", "что", "чтобы", "щоб", "що", "que", "de", "à", "a", "di", "che", "dass", "zu", "daran",
        "an", "untuk", "rằng", "là", "कि", "أن", "ان", "の", "に", "は", "を", "で", "的", "在", "我")

    /* ---------------------------------------------------------------- CJK */

    /** Split apart in Chinese/Japanese text so the token-based parsers can read it. */
    val cjkWords: List<String> = (
        days.filter { (w, _) -> w.size == 1 }.map { it.first[0] } +
            weekdays.filter { (w, _) -> w.size == 1 }.map { it.first[0] } +
            listOf("上午", "下午", "早上", "晚上", "中午", "凌晨", "傍晚", "早晨", "午前", "午後", "夕方", "小时", "小時", "钟头",
                "時間", "分钟", "分鐘", "分間", "秒钟", "秒", "以后", "以後", "后", "後", "个", "的", "に", "を", "は", "で",
                "点", "點", "半", "分")
        ).filter { s -> s.any { Fold.isCjk(it) } }.distinct().sortedByDescending { it.length }

    const val CJK_NUMERALS = "〇零一二两三四五六七八九十百"

    /* ---------------------------------------------------------------- misc */

    val flashOff = set("off", "выключи", "выключить", "выкл", "вимкни", "вимкнути", "apaga", "apagar", "apague", "desliga",
        "desligar", "desligue", "éteins", "éteindre", "aus", "ausschalten", "spegni", "spegnere", "kapat", "matikan", "tắt",
        "बंद", "बुझाओ", "ऑफ", "اطفئ", "أطفئ", "اغلق", "أغلق", "꺼", "关", "关闭", "关掉", "消して", "オフ", "apagada", "desligada",
        "spenta", "mati", "disable", "deactivate", "погаси", "погасить", "вимкнути", "apagala", "desactiva", "désactive",
        "deaktiviere", "disattiva", "kapa", "nonaktifkan", "выруби", "coupe", "éteinte", "eteinte", "desativa", "关上", "けして", "طفي", "سكر", "बुझा",
        "band", "söndür", "ausmachen")
    val flashOn = set("on", "включи", "включить", "вкл", "увімкни", "увімкнути", "enciende", "prende", "encender", "liga",
        "ligar", "ligue", "acende", "allume", "allumer", "an", "ein", "einschalten", "accendi", "accendere", "aç", "nyalakan",
        "hidupkan", "bật", "चालू", "जलाओ", "ऑन", "شغل", "اشعل", "أشعل", "افتح", "켜", "打开", "开", "つけて", "オン",
        "encendida", "ligada", "accesa", "nyala", "enable", "activate", "зажги", "зажечь", "засвети", "activa", "active",
        "aktiviere", "attiva", "aktifkan", "jalankan", "вруби", "ввімкни", "запали", "allumée", "allumee", "ativa", "acender", "点けて", "付けて",
        "mở", "ولع", "जला", "chalu", "yak", "anmachen", "chalu")

    val politeStart = listOf("please", "пожалуйста", "будь ласка", "por favor", "s'il te plaît", "s'il vous plaît", "bitte",
        "per favore", "lütfen", "tolong", "làm ơn", "कृपया", "من فضلك", "لو سمحت", "hey g ai", "ok g ai", "g ai", "请", "麻烦",
        // "can you …" and friends, so every phrase also works as a question or with a greeting.
        "hey", "ok", "okay", "can you", "could you", "would you", "will you", "can u", "would you mind", "i want you to",
        "i need you to", "go ahead and", "quickly", "now",
        "слушай", "эй", "ну", "а", "можешь", "можете", "ты можешь", "вы можете", "не мог бы ты", "не могла бы ты",
        "не могли бы вы", "давай", "срочно", "быстро",
        "слухай", "можеш", "можете", "чи можеш", "давай",
        "oye", "puedes", "podrías", "me puedes", "puedes por favor",
        "você pode", "voce pode", "pode", "poderia", "por gentileza",
        "est-ce que tu peux", "peux-tu", "tu peux", "pourrais-tu", "pouvez-vous", "vous pouvez",
        "kannst du", "könntest du", "würdest du", "kannst du bitte",
        "puoi", "potresti", "mi puoi",
        "bisa", "bisakah", "tolong dong", "coba",
        "bạn có thể", "hãy", "giúp tôi", "giúp mình",
        "क्या तुम", "ज़रा", "जरा",
        "هل يمكنك", "ممكن", "رجاء",
        "bana", "hemen",
        "帮我", "帮忙", "能不能", "可以", "你能",
        "ちょっと", "すみません",
        "저기", "좀")
        .map { Fold.str(it) }
    val politeEnd = listOf("please", "пожалуйста", "будь ласка", "por favor", "s'il te plaît", "s'il vous plaît", "bitte",
        "per favore", "lütfen", "ya", "nhé", "nha", "कृपया", "من فضلك", "لو سمحت", "ください", "下さい", "吧", "一下",
        "for me", "now", "right now", "thanks", "thank you", "мне", "сейчас", "срочно", "спасибо", "зараз", "дякую",
        "ahora", "gracias", "agora", "obrigado", "obrigada", "maintenant", "merci", "jetzt", "danke", "adesso", "ora", "grazie",
        "sekarang", "dong", "ngay", "giúp tôi", "अभी", "الآن", "şimdi", "现在", "谢谢", "今すぐ", "지금")
        .map { Fold.str(it) }
}

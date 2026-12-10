package com.example.data.model

object LanguageCatalog {
    const val AUTO_CODE = "auto"

    val autoDetect = LanguageItem(
        code = AUTO_CODE,
        name = "Detect Language",
        nativeName = "Auto-Detect",
        bcp47Locale = "en-US",
        region = "Automatic",
        isPopular = true
    )

    // 108 Supported Languages (Global + South Asian + Regional)
    val languages: List<LanguageItem> = listOf(
        LanguageItem("en", "English", "English", "en-US", "Global", true),
        LanguageItem("hi", "Hindi", "हिन्दी", "hi-IN", "South Asia", true),
        LanguageItem("es", "Spanish", "Español", "es-ES", "Europe & Americas", true),
        LanguageItem("fr", "French", "Français", "fr-FR", "Europe & Africa", true),
        LanguageItem("de", "German", "Deutsch", "de-DE", "Europe", true),
        LanguageItem("ja", "Japanese", "日本語", "ja-JP", "East Asia", true),
        LanguageItem("zh", "Chinese (Simplified)", "简体中文", "zh-CN", "East Asia", true),
        LanguageItem("zh-TW", "Chinese (Traditional)", "繁體中文", "zh-TW", "East Asia", false),
        LanguageItem("ar", "Arabic", "العربية", "ar-SA", "Middle East", true),
        LanguageItem("ko", "Korean", "한국어", "ko-KR", "East Asia", true),
        LanguageItem("pt", "Portuguese", "Português", "pt-BR", "Europe & Americas", true),
        LanguageItem("ru", "Russian", "Русский", "ru-RU", "Europe & Eurasia", true),
        LanguageItem("it", "Italian", "Italiano", "it-IT", "Europe", true),
        LanguageItem("bn", "Bengali", "বাংলা", "bn-IN", "South Asia", true),
        LanguageItem("ta", "Tamil", "தமிழ்", "ta-IN", "South Asia", true),
        LanguageItem("te", "Telugu", "తెలుగు", "te-IN", "South Asia", true),
        LanguageItem("mr", "Marathi", "मराठी", "mr-IN", "South Asia", true),
        LanguageItem("gu", "Gujarati", "ગુજરાતી", "gu-IN", "South Asia", false),
        LanguageItem("kn", "Kannada", "ಕನ್ನಡ", "kn-IN", "South Asia", false),
        LanguageItem("ml", "Malayalam", "മലയാളം", "ml-IN", "South Asia", false),
        LanguageItem("pa", "Punjabi", "ਪੰਜਾਬੀ", "pa-IN", "South Asia", false),
        LanguageItem("ur", "Urdu", "اردو", "ur-PK", "South Asia", false),
        LanguageItem("or", "Odia", "ଓଡ଼ିଆ", "or-IN", "South Asia", false),
        LanguageItem("as", "Assamese", "অসমীয়া", "as-IN", "South Asia", false),
        LanguageItem("sa", "Sanskrit", "संस्कृतम्", "sa-IN", "South Asia", false),
        LanguageItem("ne", "Nepali", "नेपाली", "ne-NP", "South Asia", false),
        LanguageItem("si", "Sinhala", "සිංහල", "si-LK", "South Asia", false),
        LanguageItem("ks", "Kashmiri", "कॉशुर", "ks-IN", "South Asia", false),
        LanguageItem("sd", "Sindhi", "سنڌي", "sd-PK", "South Asia", false),
        LanguageItem("kok", "Konkani", "कोंकणी", "kok-IN", "South Asia", false),
        LanguageItem("mai", "Maithili", "मैथिली", "mai-IN", "South Asia", false),
        LanguageItem("doi", "Dogri", "डोगरी", "doi-IN", "South Asia", false),
        LanguageItem("bho", "Bhojpuri", "भोजपुरी", "bho-IN", "South Asia", false),
        LanguageItem("nl", "Dutch", "Nederlands", "nl-NL", "Europe", false),
        LanguageItem("tr", "Turkish", "Türkçe", "tr-TR", "Eurasia", false),
        LanguageItem("vi", "Vietnamese", "Tiếng Việt", "vi-VN", "Southeast Asia", false),
        LanguageItem("th", "Thai", "ไทย", "th-TH", "Southeast Asia", false),
        LanguageItem("id", "Indonesian", "Bahasa Indonesia", "id-ID", "Southeast Asia", false),
        LanguageItem("ms", "Malay", "Bahasa Melayu", "ms-MY", "Southeast Asia", false),
        LanguageItem("tl", "Filipino", "Tagalog", "fil-PH", "Southeast Asia", false),
        LanguageItem("pl", "Polish", "Polski", "pl-PL", "Europe", false),
        LanguageItem("uk", "Ukrainian", "Українська", "uk-UA", "Europe", false),
        LanguageItem("sv", "Swedish", "Svenska", "sv-SE", "Europe", false),
        LanguageItem("no", "Norwegian", "Norsk", "nb-NO", "Europe", false),
        LanguageItem("da", "Danish", "Dansk", "da-DK", "Europe", false),
        LanguageItem("fi", "Finnish", "Suomi", "fi-FI", "Europe", false),
        LanguageItem("el", "Greek", "Ελληνικά", "el-GR", "Europe", false),
        LanguageItem("he", "Hebrew", "עברית", "he-IL", "Middle East", false),
        LanguageItem("fa", "Persian", "فارسی", "fa-IR", "Middle East", false),
        LanguageItem("cs", "Czech", "Čeština", "cs-CZ", "Europe", false),
        LanguageItem("hu", "Hungarian", "Magyar", "hu-HU", "Europe", false),
        LanguageItem("ro", "Romanian", "Română", "ro-RO", "Europe", false),
        LanguageItem("bg", "Bulgarian", "Български", "bg-BG", "Europe", false),
        LanguageItem("hr", "Croatian", "Hrvatski", "hr-HR", "Europe", false),
        LanguageItem("sr", "Serbian", "Српски", "sr-RS", "Europe", false),
        LanguageItem("sk", "Slovak", "Slovenčina", "sk-SK", "Europe", false),
        LanguageItem("sl", "Slovenian", "Slovenščina", "sl-SI", "Europe", false),
        LanguageItem("lt", "Lithuanian", "Lietuvių", "lt-LT", "Europe", false),
        LanguageItem("lv", "Latvian", "Latviešu", "lv-LV", "Europe", false),
        LanguageItem("et", "Estonian", "Eesti", "et-EE", "Europe", false),
        LanguageItem("is", "Icelandic", "Íslenska", "is-IS", "Europe", false),
        LanguageItem("ga", "Irish", "Gaeilge", "ga-IE", "Europe", false),
        LanguageItem("cy", "Welsh", "Cymraeg", "cy-GB", "Europe", false),
        LanguageItem("gd", "Scottish Gaelic", "Gàidhlig", "gd-GB", "Europe", false),
        LanguageItem("ca", "Catalan", "Català", "ca-ES", "Europe", false),
        LanguageItem("eu", "Basque", "Euskara", "eu-ES", "Europe", false),
        LanguageItem("gl", "Galician", "Galego", "gl-ES", "Europe", false),
        LanguageItem("sq", "Albanian", "Shqip", "sq-AL", "Europe", false),
        LanguageItem("mk", "Macedonian", "Македонски", "mk-MK", "Europe", false),
        LanguageItem("bs", "Bosnian", "Bosanski", "bs-BA", "Europe", false),
        LanguageItem("mt", "Maltese", "Malti", "mt-MT", "Europe", false),
        LanguageItem("be", "Belarusian", "Беларуская", "be-BY", "Europe", false),
        LanguageItem("sw", "Swahili", "Kiswahili", "sw-KE", "Africa", false),
        LanguageItem("af", "Afrikaans", "Afrikaans", "af-ZA", "Africa", false),
        LanguageItem("am", "Amharic", "አማርኛ", "am-ET", "Africa", false),
        LanguageItem("ha", "Hausa", "Hausa", "ha-NG", "Africa", false),
        LanguageItem("ig", "Igbo", "Asụsụ Igbo", "ig-NG", "Africa", false),
        LanguageItem("yo", "Yoruba", "Yorùbá", "yo-NG", "Africa", false),
        LanguageItem("zu", "Zulu", "isiZulu", "zu-ZA", "Africa", false),
        LanguageItem("xh", "Xhosa", "isiXhosa", "xh-ZA", "Africa", false),
        LanguageItem("so", "Somali", "Soomaali", "so-SO", "Africa", false),
        LanguageItem("mg", "Malagasy", "Malagasy", "mg-MG", "Africa", false),
        LanguageItem("rw", "Kinyarwanda", "Ikinyarwanda", "rw-RW", "Africa", false),
        LanguageItem("my", "Burmese", "မြန်မာဘာသာ", "my-MM", "Southeast Asia", false),
        LanguageItem("km", "Khmer", "ខ្មែរ", "km-KH", "Southeast Asia", false),
        LanguageItem("lo", "Lao", "ລາວ", "lo-LA", "Southeast Asia", false),
        LanguageItem("jv", "Javanese", "Basa Jawa", "jv-ID", "Southeast Asia", false),
        LanguageItem("su", "Sundanese", "Basa Sunda", "su-ID", "Southeast Asia", false),
        LanguageItem("ceb", "Cebuano", "Binisaya", "ceb-PH", "Southeast Asia", false),
        LanguageItem("yue", "Cantonese", "廣東話", "yue-HK", "East Asia", false),
        LanguageItem("mn", "Mongolian", "Монгол", "mn-MN", "East Asia", false),
        LanguageItem("kk", "Kazakh", "Қазақша", "kk-KZ", "Central Asia", false),
        LanguageItem("uz", "Uzbek", "Oʻzbekcha", "uz-UZ", "Central Asia", false),
        LanguageItem("ky", "Kyrgyz", "Кыргызча", "ky-KG", "Central Asia", false),
        LanguageItem("tg", "Tajik", "Тоҷикӣ", "tg-TJ", "Central Asia", false),
        LanguageItem("tk", "Turkmen", "Türkmençe", "tk-TM", "Central Asia", false),
        LanguageItem("ka", "Georgian", "ქართული", "ka-GE", "Caucasus", false),
        LanguageItem("hy", "Armenian", "Հայերեն", "hy-AM", "Caucasus", false),
        LanguageItem("az", "Azerbaijani", "Azərbaycanca", "az-AZ", "Caucasus", false),
        LanguageItem("ps", "Pashto", "پښتو", "ps-AF", "Central Asia", false),
        LanguageItem("ku", "Kurdish", "Kurdî", "ku-TR", "Middle East", false),
        LanguageItem("mi", "Maori", "Te Reo Māori", "mi-NZ", "Oceania", false),
        LanguageItem("haw", "Hawaiian", "ʻŌlelo Hawaiʻi", "haw-US", "Oceania", false),
        LanguageItem("sm", "Samoan", "Gagana Sāmoa", "sm-WS", "Oceania", false),
        LanguageItem("ht", "Haitian Creole", "Kreyòl Ayisyen", "ht-HT", "Americas", false),
        LanguageItem("qu", "Quechua", "Runasimi", "qu-PE", "Americas", false),
        LanguageItem("eo", "Esperanto", "Esperanto", "eo", "Constructed", false),
        LanguageItem("la", "Latin", "Latina", "la", "Classical", false)
    )

    val quickShortcuts: List<Pair<String, String>> = listOf(
        "en" to "hi",
        "hi" to "en",
        "en" to "es",
        "en" to "fr",
        "en" to "ja",
        "en" to "ar",
        "en" to "de",
        "en" to "ta"
    )

    val appInterfaceLanguages: List<LanguageItem> = listOf(
        findByCode("en"),
        findByCode("hi"),
        findByCode("es"),
        findByCode("fr"),
        findByCode("de"),
        findByCode("ja"),
        findByCode("ar")
    )

    fun findByCode(code: String): LanguageItem {
        if (code == AUTO_CODE) return autoDetect
        return languages.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: languages.first()
    }

    fun search(query: String, includeAuto: Boolean): List<LanguageItem> {
        val base = if (includeAuto) listOf(autoDetect) + languages else languages
        val q = query.trim().lowercase()
        if (q.isEmpty()) return base
        return base.filter {
            it.name.lowercase().contains(q) ||
                it.nativeName.lowercase().contains(q) ||
                it.code.lowercase().contains(q) ||
                it.region.lowercase().contains(q)
        }
    }
}

package com.example.data.local

import com.example.data.model.DailyWord
import com.example.data.model.DictionaryEntry
import com.example.data.model.DictionaryExample
import com.example.data.model.LanguageCatalog
import com.example.data.model.LearningItem
import com.example.data.model.QuizQuestion
import com.example.data.model.TranslationResult
import com.example.data.model.TranslationTone
import kotlin.math.abs

data class LexiconEntry(
    val category: String,
    val sourceLangCode: String,
    val targetLangCode: String,
    val sourceText: String,
    val targetText: String,
    val pronunciation: String = "",
    val partOfSpeech: String = "Phrase"
)

object OfflineLexicon {

    private val punctuationRegex = Regex("[\\p{Punct}।॥¡¿\"'“”‘’]+")
    private val whitespaceRegex = Regex("\\s+")

    fun normalize(text: String): String {
        return text
            .trim()
            .lowercase()
            .replace(punctuationRegex, " ")
            .replace(whitespaceRegex, " ")
            .trim()
    }

    /**
     * Pure Unicode-script fallback for identifying non-Latin scripts offline
     * when ML Kit Language ID is unavailable or returns undetermined.
     */
    fun detectScriptLanguageOffline(text: String): String? {
        val sample = text.trim()
        if (sample.isEmpty()) return null
        return when {
            sample.any { it in '\u0900'..'\u097F' } -> "hi" // Devanagari
            sample.any { it in '\u0980'..'\u09FF' } -> "bn" // Bengali
            sample.any { it in '\u0B80'..'\u0BFF' } -> "ta" // Tamil
            sample.any { it in '\u0C00'..'\u0C7F' } -> "te" // Telugu
            sample.any { it in '\u0A80'..'\u0AFF' } -> "gu" // Gujarati
            sample.any { it in '\u0C80'..'\u0CFF' } -> "kn" // Kannada
            sample.any { it in '\u0D00'..'\u0D7F' } -> "ml" // Malayalam
            sample.any { it in '\u0A00'..'\u0A7F' } -> "pa" // Gurmukhi / Punjabi
            sample.any { it in '\u0600'..'\u06FF' } -> "ar" // Arabic script
            sample.any { it in '\u3040'..'\u30FF' } -> "ja" // Hiragana / Katakana
            sample.any { it in '\uAC00'..'\uD7AF' } -> "ko" // Hangul
            sample.any { it in '\u4E00'..'\u9FFF' } -> "zh" // CJK
            sample.any { it in '\u0400'..'\u04FF' } -> "ru" // Cyrillic
            sample.any { it in '\u0370'..'\u03FF' } -> "el" // Greek
            sample.any { it in '\u0590'..'\u05FF' } -> "he" // Hebrew
            sample.any { it in '\u0E00'..'\u0E7F' } -> "th" // Thai
            else -> null
        }
    }

    val coreEntries: List<LexiconEntry> = listOf(
        // English <-> Hindi essentials (high-frequency everyday words & sentences)
        LexiconEntry("Greetings", "en", "hi", "Hello", "नमस्ते", "Namaste", "Interjection"),
        LexiconEntry("Greetings", "en", "hi", "Hi", "नमस्ते", "Namaste", "Interjection"),
        LexiconEntry("Greetings", "en", "hi", "Good morning", "सुप्रभात", "Suprabhat", "Phrase"),
        LexiconEntry("Greetings", "en", "hi", "Good evening", "शुभ संध्या", "Shubh sandhya", "Phrase"),
        LexiconEntry("Greetings", "en", "hi", "Good night", "शुभ रात्रि", "Shubh ratri", "Phrase"),
        LexiconEntry("Greetings", "en", "hi", "How are you", "आप कैसे हैं?", "Aap kaise hain?", "Phrase"),
        LexiconEntry("Greetings", "en", "hi", "I am fine", "मैं ठीक हूँ", "Main theek hoon", "Phrase"),
        LexiconEntry("Greetings", "en", "hi", "I am fine, thank you", "मैं ठीक हूँ, धन्यवाद", "Main theek hoon, dhanyavaad", "Phrase"),
        LexiconEntry("Greetings", "en", "hi", "Thank you", "धन्यवाद", "Dhanyavaad", "Phrase"),
        LexiconEntry("Greetings", "en", "hi", "Thanks", "शुक्रिया", "Shukriya", "Noun"),
        LexiconEntry("Greetings", "en", "hi", "Please", "कृपया", "Kripya", "Adverb"),
        LexiconEntry("Greetings", "en", "hi", "Sorry", "माफ़ कीजिए", "Maaf kijiye", "Phrase"),
        LexiconEntry("Greetings", "en", "hi", "Excuse me", "क्षमा कीजिए", "Kshama kijiye", "Phrase"),
        LexiconEntry("Greetings", "en", "hi", "Welcome", "स्वागत है", "Swagat hai", "Phrase"),
        LexiconEntry("Greetings", "en", "hi", "Goodbye", "अलविदा", "Alvida", "Interjection"),
        LexiconEntry("Greetings", "en", "hi", "See you soon", "फिर मिलेंगे", "Phir milenge", "Phrase"),
        LexiconEntry("Greetings", "en", "hi", "What is your name", "आपका नाम क्या है?", "Aapka naam kya hai?", "Phrase"),
        LexiconEntry("Greetings", "en", "hi", "My name is", "मेरा नाम है", "Mera naam hai", "Phrase"),
        LexiconEntry("Essentials", "en", "hi", "Yes", "हाँ", "Haan", "Adverb"),
        LexiconEntry("Essentials", "en", "hi", "No", "नहीं", "Nahin", "Adverb"),
        LexiconEntry("Essentials", "en", "hi", "Okay", "ठीक है", "Theek hai", "Phrase"),
        LexiconEntry("Essentials", "en", "hi", "Water", "पानी", "Paani", "Noun"),
        LexiconEntry("Essentials", "en", "hi", "Food", "खाना", "Khaana", "Noun"),
        LexiconEntry("Essentials", "en", "hi", "Help", "मदद", "Madad", "Noun"),
        LexiconEntry("Essentials", "en", "hi", "Love", "प्यार", "Pyaar", "Noun"),
        LexiconEntry("Essentials", "en", "hi", "Friend", "दोस्त", "Dost", "Noun"),
        LexiconEntry("Essentials", "en", "hi", "Family", "परिवार", "Parivaar", "Noun"),
        LexiconEntry("Essentials", "en", "hi", "Home", "घर", "Ghar", "Noun"),
        LexiconEntry("Essentials", "en", "hi", "Today", "आज", "Aaj", "Noun"),
        LexiconEntry("Essentials", "en", "hi", "Tomorrow", "कल", "Kal", "Noun"),
        LexiconEntry("Essentials", "en", "hi", "I understand", "मैं समझ गया", "Main samajh gaya", "Phrase"),
        LexiconEntry("Essentials", "en", "hi", "I do not understand", "मुझे समझ नहीं आया", "Mujhe samajh nahin aaya", "Phrase"),
        LexiconEntry("Travel", "en", "hi", "Where is the bathroom", "शौचालय कहाँ है?", "Shauchalaya kahan hai?", "Phrase"),
        LexiconEntry("Travel", "en", "hi", "Where is the airport", "हवाई अड्डा कहाँ है?", "Hawai adda kahan hai?", "Phrase"),
        LexiconEntry("Travel", "en", "hi", "Stop here please", "कृपया यहाँ रोकें", "Kripya yahan rokein", "Phrase"),
        LexiconEntry("Travel", "en", "hi", "How far is it", "यह कितनी दूर है?", "Yeh kitni door hai?", "Phrase"),
        LexiconEntry("Emergency", "en", "hi", "Call an ambulance", "एम्बुलेंस बुलाओ", "Ambulance bulao", "Phrase"),
        LexiconEntry("Emergency", "en", "hi", "I need help", "मुझे मदद चाहिए", "Mujhe madad chahiye", "Phrase"),
        LexiconEntry("Dining", "en", "hi", "Bill please", "कृपया बिल दीजिए", "Kripya bill dijiye", "Phrase"),
        LexiconEntry("Dining", "en", "hi", "The food is delicious", "खाना बहुत स्वादिष्ट है", "Khaana bahut swadisht hai", "Phrase"),

        // English <-> Spanish
        LexiconEntry("Greetings", "en", "es", "Hello", "Hola", "OH-lah", "Interjection"),
        LexiconEntry("Greetings", "en", "es", "Good morning", "Buenos días", "BWEH-nohs DEE-ahs", "Phrase"),
        LexiconEntry("Greetings", "en", "es", "Good night", "Buenas noches", "BWEH-nahs NOH-chehs", "Phrase"),
        LexiconEntry("Greetings", "en", "es", "Thank you", "Gracias", "GRAH-syahs", "Phrase"),
        LexiconEntry("Greetings", "en", "es", "Please", "Por favor", "pohr fah-BOHR", "Phrase"),
        LexiconEntry("Greetings", "en", "es", "Sorry", "Lo siento", "loh SYEHN-toh", "Phrase"),
        LexiconEntry("Greetings", "en", "es", "How are you", "¿Cómo estás?", "KOH-moh ehs-TAHS", "Phrase"),
        LexiconEntry("Essentials", "en", "es", "Yes", "Sí", "see", "Adverb"),
        LexiconEntry("Essentials", "en", "es", "No", "No", "noh", "Adverb"),
        LexiconEntry("Essentials", "en", "es", "Water", "Agua", "AH-gwah", "Noun"),
        LexiconEntry("Essentials", "en", "es", "Food", "Comida", "koh-MEE-dah", "Noun"),
        LexiconEntry("Essentials", "en", "es", "Help", "Ayuda", "ah-YOO-dah", "Noun"),
        LexiconEntry("Essentials", "en", "es", "Friend", "Amigo", "ah-MEE-goh", "Noun"),
        LexiconEntry("Travel", "en", "es", "Where is the bathroom", "¿Dónde está el baño?", "DOHN-deh ehs-TAH ehl BAH-nyoh", "Phrase"),

        // English <-> French
        LexiconEntry("Greetings", "en", "fr", "Hello", "Bonjour", "bohn-ZHOOR", "Interjection"),
        LexiconEntry("Greetings", "en", "fr", "Good evening", "Bonsoir", "bohn-SWAHR", "Interjection"),
        LexiconEntry("Greetings", "en", "fr", "Thank you", "Merci", "mehr-SEE", "Phrase"),
        LexiconEntry("Greetings", "en", "fr", "Please", "S'il vous plaît", "seel voo PLEH", "Phrase"),
        LexiconEntry("Greetings", "en", "fr", "Excuse me", "Excusez-moi", "ehk-skew-zay MWAH", "Phrase"),
        LexiconEntry("Greetings", "en", "fr", "How are you", "Comment allez-vous ?", "koh-mahn tah-lay VOO", "Phrase"),
        LexiconEntry("Essentials", "en", "fr", "Yes", "Oui", "wee", "Adverb"),
        LexiconEntry("Essentials", "en", "fr", "No", "Non", "nohn", "Adverb"),
        LexiconEntry("Essentials", "en", "fr", "Water", "Eau", "oh", "Noun"),
        LexiconEntry("Essentials", "en", "fr", "Help", "Au secours", "oh suh-KOOR", "Phrase"),

        // English <-> German
        LexiconEntry("Greetings", "en", "de", "Hello", "Hallo", "HAH-loh", "Interjection"),
        LexiconEntry("Greetings", "en", "de", "Good morning", "Guten Morgen", "GOO-ten MOR-gen", "Phrase"),
        LexiconEntry("Greetings", "en", "de", "Thank you", "Danke schön", "DAHN-kuh shuhn", "Phrase"),
        LexiconEntry("Greetings", "en", "de", "Please", "Bitte", "BIT-tuh", "Adverb"),
        LexiconEntry("Greetings", "en", "de", "Sorry", "Entschuldigung", "ent-SHOOL-dee-gung", "Noun"),
        LexiconEntry("Essentials", "en", "de", "Yes", "Ja", "yah", "Adverb"),
        LexiconEntry("Essentials", "en", "de", "No", "Nein", "nine", "Adverb"),
        LexiconEntry("Essentials", "en", "de", "Water", "Wasser", "VAH-ser", "Noun"),

        // English <-> Japanese
        LexiconEntry("Greetings", "en", "ja", "Hello", "こんにちは", "Konnichiwa", "Interjection"),
        LexiconEntry("Greetings", "en", "ja", "Good morning", "おはようございます", "Ohayou gozaimasu", "Phrase"),
        LexiconEntry("Greetings", "en", "ja", "Thank you", "ありがとうございます", "Arigatou gozaimasu", "Phrase"),
        LexiconEntry("Greetings", "en", "ja", "Please", "お願いします", "Onegaishimasu", "Phrase"),
        LexiconEntry("Greetings", "en", "ja", "Excuse me", "すみません", "Sumimasen", "Phrase"),
        LexiconEntry("Essentials", "en", "ja", "Yes", "はい", "Hai", "Adverb"),
        LexiconEntry("Essentials", "en", "ja", "No", "いいえ", "Iie", "Adverb"),
        LexiconEntry("Essentials", "en", "ja", "Water", "水", "Mizu", "Noun"),

        // English <-> Arabic
        LexiconEntry("Greetings", "en", "ar", "Hello", "مرحبا", "Marhaban", "Interjection"),
        LexiconEntry("Greetings", "en", "ar", "Thank you", "شكرا", "Shukran", "Phrase"),
        LexiconEntry("Greetings", "en", "ar", "Please", "من فضلك", "Min fadlik", "Phrase"),
        LexiconEntry("Essentials", "en", "ar", "Yes", "نعم", "Na'am", "Adverb"),
        LexiconEntry("Essentials", "en", "ar", "No", "لا", "La", "Adverb"),
        LexiconEntry("Essentials", "en", "ar", "Water", "ماء", "Ma'", "Noun"),

        // English <-> Tamil & Bengali
        LexiconEntry("Greetings", "en", "ta", "Hello", "வணக்கம்", "Vanakkam", "Interjection"),
        LexiconEntry("Greetings", "en", "ta", "Thank you", "நன்றி", "Nandri", "Noun"),
        LexiconEntry("Greetings", "en", "ta", "Water", "தண்ணீர்", "Thanneer", "Noun"),
        LexiconEntry("Greetings", "en", "bn", "Hello", "নমস্কার", "Nomoshkar", "Interjection"),
        LexiconEntry("Greetings", "en", "bn", "Thank you", "ধন্যবাদ", "Dhonnobad", "Noun"),
        LexiconEntry("Greetings", "en", "bn", "Water", "জল", "Jol", "Noun")
    )

    fun matchFromCachesAndLexicon(
        text: String,
        sourceLangCode: String,
        targetLangCode: String,
        tone: TranslationTone,
        historyRecords: List<TranslationRecordEntity>,
        phrasebookEntries: List<PhrasebookEntity>
    ): TranslationResult? {
        val cleanInput = text.trim()
        val normInput = normalize(cleanInput)
        if (normInput.isEmpty()) return null

        // 1. Exact/normalized match from cached Translation History (forward & reverse)
        for (rec in historyRecords) {
            val recSourceNorm = normalize(rec.sourceText)
            val recTransNorm = normalize(rec.translatedText)
            val recDetected = rec.detectedLangCode.ifBlank { rec.sourceLangCode }

            // Forward match
            if (recSourceNorm == normInput &&
                rec.targetLangCode.equals(targetLangCode, ignoreCase = true) &&
                (sourceLangCode == LanguageCatalog.AUTO_CODE || recDetected.equals(sourceLangCode, ignoreCase = true) || rec.sourceLangCode.equals(sourceLangCode, ignoreCase = true))
            ) {
                return TranslationResult(
                    sourceText = cleanInput,
                    translatedText = rec.translatedText,
                    sourceLangCode = sourceLangCode,
                    targetLangCode = targetLangCode,
                    detectedLangCode = recDetected,
                    detectedLangName = rec.detectedLangName,
                    transliteration = rec.transliteration,
                    nuanceNote = rec.nuanceNote,
                    tone = tone,
                    isOffline = true,
                    engineLabel = "Offline Cache"
                )
            }

            // Reverse match
            if (recTransNorm == normInput &&
                recDetected.equals(targetLangCode, ignoreCase = true) &&
                (sourceLangCode == LanguageCatalog.AUTO_CODE || rec.targetLangCode.equals(sourceLangCode, ignoreCase = true))
            ) {
                val detectedLang = LanguageCatalog.findByCode(rec.targetLangCode)
                return TranslationResult(
                    sourceText = cleanInput,
                    translatedText = rec.sourceText,
                    sourceLangCode = sourceLangCode,
                    targetLangCode = targetLangCode,
                    detectedLangCode = detectedLang.code,
                    detectedLangName = detectedLang.name,
                    transliteration = "",
                    nuanceNote = "Matched from saved translation history.",
                    tone = tone,
                    isOffline = true,
                    engineLabel = "Offline Cache"
                )
            }
        }

        // 2. Match from Offline Phrasebook (forward & reverse)
        for (pb in phrasebookEntries) {
            val origNorm = normalize(pb.originalPhrase)
            val transNorm = normalize(pb.translatedPhrase)
            if (origNorm == normInput &&
                pb.targetLangCode.equals(targetLangCode, ignoreCase = true) &&
                (sourceLangCode == LanguageCatalog.AUTO_CODE || pb.sourceLangCode.equals(sourceLangCode, ignoreCase = true))
            ) {
                val detected = LanguageCatalog.findByCode(pb.sourceLangCode)
                return TranslationResult(
                    sourceText = cleanInput,
                    translatedText = pb.translatedPhrase,
                    sourceLangCode = sourceLangCode,
                    targetLangCode = targetLangCode,
                    detectedLangCode = detected.code,
                    detectedLangName = detected.name,
                    transliteration = pb.pronunciation,
                    nuanceNote = "Matched from your Offline Phrasebook.",
                    tone = tone,
                    isOffline = true,
                    engineLabel = "Offline Phrasebook"
                )
            }
            if (transNorm == normInput &&
                pb.sourceLangCode.equals(targetLangCode, ignoreCase = true) &&
                (sourceLangCode == LanguageCatalog.AUTO_CODE || pb.targetLangCode.equals(sourceLangCode, ignoreCase = true))
            ) {
                val detected = LanguageCatalog.findByCode(pb.targetLangCode)
                return TranslationResult(
                    sourceText = cleanInput,
                    translatedText = pb.originalPhrase,
                    sourceLangCode = sourceLangCode,
                    targetLangCode = targetLangCode,
                    detectedLangCode = detected.code,
                    detectedLangName = detected.name,
                    transliteration = "",
                    nuanceNote = "Matched from your Offline Phrasebook.",
                    tone = tone,
                    isOffline = true,
                    engineLabel = "Offline Phrasebook"
                )
            }
        }

        // 3. Match from built-in Offline Lexicon (forward & reverse)
        for (entry in coreEntries) {
            val srcNorm = normalize(entry.sourceText)
            val tgtNorm = normalize(entry.targetText)
            if (srcNorm == normInput &&
                entry.targetLangCode.equals(targetLangCode, ignoreCase = true) &&
                (sourceLangCode == LanguageCatalog.AUTO_CODE || entry.sourceLangCode.equals(sourceLangCode, ignoreCase = true))
            ) {
                val detected = LanguageCatalog.findByCode(entry.sourceLangCode)
                return TranslationResult(
                    sourceText = cleanInput,
                    translatedText = entry.targetText,
                    sourceLangCode = sourceLangCode,
                    targetLangCode = targetLangCode,
                    detectedLangCode = detected.code,
                    detectedLangName = detected.name,
                    transliteration = entry.pronunciation,
                    nuanceNote = "Translated using built-in Offline Lexicon.",
                    tone = tone,
                    isOffline = true,
                    engineLabel = "Offline Lexicon"
                )
            }
            if (tgtNorm == normInput &&
                entry.sourceLangCode.equals(targetLangCode, ignoreCase = true) &&
                (sourceLangCode == LanguageCatalog.AUTO_CODE || entry.targetLangCode.equals(sourceLangCode, ignoreCase = true))
            ) {
                val detected = LanguageCatalog.findByCode(entry.targetLangCode)
                return TranslationResult(
                    sourceText = cleanInput,
                    translatedText = entry.sourceText,
                    sourceLangCode = sourceLangCode,
                    targetLangCode = targetLangCode,
                    detectedLangCode = detected.code,
                    detectedLangName = detected.name,
                    transliteration = "",
                    nuanceNote = "Translated using built-in Offline Lexicon.",
                    tone = tone,
                    isOffline = true,
                    engineLabel = "Offline Lexicon"
                )
            }
        }

        return null
    }

    fun buildOfflineDailyWord(
        targetLangCode: String,
        dateKey: String,
        phrasebookEntries: List<PhrasebookEntity>
    ): DailyWord {
        val targetLang = LanguageCatalog.findByCode(targetLangCode)
        val candidates = coreEntries.filter { it.targetLangCode == targetLang.code }
        if (candidates.isNotEmpty()) {
            val pick = candidates[abs(dateKey.hashCode()) % candidates.size]
            val examplePhrase = phrasebookEntries.firstOrNull { it.targetLangCode == targetLang.code }
            return DailyWord(
                dateKey = dateKey,
                targetLangCode = targetLang.code,
                targetLangName = targetLang.name,
                word = pick.targetText,
                phonetic = pick.pronunciation.ifBlank { targetLang.nativeName },
                partOfSpeech = "${pick.partOfSpeech} • Offline",
                meaning = pick.sourceText,
                exampleSentence = examplePhrase?.translatedPhrase ?: pick.targetText,
                exampleTranslation = examplePhrase?.originalPhrase ?: pick.sourceText
            )
        }

        val fallbackPhrase = phrasebookEntries.firstOrNull { it.targetLangCode == targetLang.code }
            ?: phrasebookEntries.firstOrNull()
        return DailyWord(
            dateKey = dateKey,
            targetLangCode = targetLang.code,
            targetLangName = targetLang.name,
            word = fallbackPhrase?.translatedPhrase ?: targetLang.nativeName,
            phonetic = fallbackPhrase?.pronunciation.orEmpty(),
            partOfSpeech = "Offline Word",
            meaning = fallbackPhrase?.originalPhrase ?: targetLang.name,
            exampleSentence = fallbackPhrase?.translatedPhrase ?: targetLang.nativeName,
            exampleTranslation = fallbackPhrase?.originalPhrase ?: "Available offline"
        )
    }

    fun buildOfflineDictionaryEntry(
        word: String,
        sourceLangCode: String,
        targetLangCode: String,
        phrasebookEntries: List<PhrasebookEntity>,
        historyRecords: List<TranslationRecordEntity>,
        onDeviceTranslation: String? = null
    ): DictionaryEntry? {
        val norm = normalize(word)
        val targetLang = LanguageCatalog.findByCode(targetLangCode)

        val lexMatch = coreEntries.firstOrNull {
            normalize(it.sourceText) == norm || normalize(it.targetText) == norm
        }
        val pbMatch = phrasebookEntries.firstOrNull {
            normalize(it.originalPhrase).contains(norm) || normalize(it.translatedPhrase).contains(norm)
        }
        val histMatch = historyRecords.firstOrNull {
            normalize(it.sourceText) == norm || normalize(it.translatedText) == norm
        }

        if (lexMatch != null) {
            val isSourceHit = normalize(lexMatch.sourceText) == norm
            val translated = onDeviceTranslation ?: if (isSourceHit) lexMatch.targetText else lexMatch.sourceText
            val synonyms = coreEntries
                .filter { it.category == lexMatch.category && it.sourceText != lexMatch.sourceText }
                .take(4)
                .map { if (isSourceHit) it.sourceText else it.targetText }
            val examples = listOfNotNull(
                DictionaryExample(
                    sentence = if (isSourceHit) lexMatch.sourceText else lexMatch.targetText,
                    translation = if (isSourceHit) lexMatch.targetText else lexMatch.sourceText
                ),
                pbMatch?.let { DictionaryExample(sentence = it.originalPhrase, translation = it.translatedPhrase) }
            )
            return DictionaryEntry(
                word = word.trim(),
                languageName = LanguageCatalog.findByCode(
                    if (isSourceHit) lexMatch.sourceLangCode else lexMatch.targetLangCode
                ).name,
                targetLanguageName = targetLang.name,
                phonetic = lexMatch.pronunciation,
                partOfSpeech = "${lexMatch.partOfSpeech} (Offline)",
                translation = translated,
                definitions = listOf("Offline Lexicon meaning: $translated"),
                synonyms = synonyms,
                examples = examples
            )
        }

        if (histMatch != null) {
            val isSourceHit = normalize(histMatch.sourceText) == norm
            val translated = onDeviceTranslation ?: if (isSourceHit) histMatch.translatedText else histMatch.sourceText
            return DictionaryEntry(
                word = word.trim(),
                languageName = histMatch.detectedLangName,
                targetLanguageName = targetLang.name,
                phonetic = histMatch.transliteration,
                partOfSpeech = "Saved Entry (Offline)",
                translation = translated,
                definitions = listOf("From saved translation history: $translated"),
                synonyms = emptyList(),
                examples = listOf(DictionaryExample(histMatch.sourceText, histMatch.translatedText))
            )
        }

        if (!onDeviceTranslation.isNullOrBlank()) {
            val detected = detectScriptLanguageOffline(word)
                ?: sourceLangCode.takeIf { it != LanguageCatalog.AUTO_CODE }
                ?: "en"
            return DictionaryEntry(
                word = word.trim(),
                languageName = LanguageCatalog.findByCode(detected).name,
                targetLanguageName = targetLang.name,
                phonetic = "",
                partOfSpeech = "On-Device ML Kit",
                translation = onDeviceTranslation,
                definitions = listOf("Translated on-device into ${targetLang.name}: $onDeviceTranslation"),
                synonyms = emptyList(),
                examples = pbMatch?.let {
                    listOf(DictionaryExample(it.originalPhrase, it.translatedPhrase))
                } ?: emptyList()
            )
        }

        return null
    }

    fun buildOfflineLessons(
        targetLangCode: String,
        topic: String,
        isPhrases: Boolean,
        phrasebookEntries: List<PhrasebookEntity>
    ): List<LearningItem> {
        val targetLang = LanguageCatalog.findByCode(targetLangCode)
        val fromPhrasebook = phrasebookEntries
            .filter { it.targetLangCode.equals(targetLang.code, ignoreCase = true) }
            .map {
                LearningItem(
                    term = it.translatedPhrase,
                    phonetic = it.pronunciation,
                    meaning = it.originalPhrase,
                    usageNote = "Offline Phrasebook • ${it.category}"
                )
            }
        val fromLexicon = coreEntries
            .filter { it.targetLangCode.equals(targetLang.code, ignoreCase = true) }
            .filter { if (isPhrases) it.sourceText.contains(" ") else true }
            .map {
                LearningItem(
                    term = it.targetText,
                    phonetic = it.pronunciation,
                    meaning = it.sourceText,
                    usageNote = "Offline ${it.category} • ${it.partOfSpeech}"
                )
            }

        val combined = (if (isPhrases) fromPhrasebook + fromLexicon else fromLexicon + fromPhrasebook)
            .distinctBy { it.term }
            .take(8)

        if (combined.isNotEmpty()) return combined

        // Universal fallback from PreSeededPhrasebook so any language still shows study cards offline
        return PreSeededPhrasebook.defaultEntries.take(8).map {
            val lang = LanguageCatalog.findByCode(it.targetLangCode)
            LearningItem(
                term = it.translatedPhrase,
                phonetic = it.pronunciation,
                meaning = "${it.originalPhrase} (${lang.name})",
                usageNote = "Offline Phrasebook • ${it.category}"
            )
        }
    }

    fun buildOfflineQuiz(
        targetLangCode: String,
        topic: String,
        phrasebookEntries: List<PhrasebookEntity>
    ): List<QuizQuestion> {
        val pool = buildOfflineLessons(
            targetLangCode = targetLangCode,
            topic = topic,
            isPhrases = false,
            phrasebookEntries = phrasebookEntries
        )
        val sourcePool = if (pool.size >= 4) {
            pool
        } else {
            (pool + PreSeededPhrasebook.defaultEntries.map {
                LearningItem(
                    term = it.translatedPhrase,
                    phonetic = it.pronunciation,
                    meaning = it.originalPhrase,
                    usageNote = it.category
                )
            }).distinctBy { it.meaning }
        }

        if (sourcePool.size < 4) return emptyList()

        val questionsCount = minOf(5, sourcePool.size)
        return (0 until questionsCount).map { idx ->
            val targetItem = sourcePool[idx]
            val distractors = sourcePool
                .filterIndexed { i, candidate -> i != idx && candidate.meaning != targetItem.meaning }
                .take(3)
                .map { it.meaning }
            val rawOptions = (listOf(targetItem.meaning) + distractors).distinct()
            val rotatedOptions = if (rawOptions.size >= 4) {
                val shift = idx % rawOptions.size
                rawOptions.drop(shift) + rawOptions.take(shift)
            } else {
                rawOptions
            }
            val correctIdx = rotatedOptions.indexOf(targetItem.meaning).coerceAtLeast(0)
            val phoneticHint = if (targetItem.phonetic.isNotBlank()) " (${targetItem.phonetic})" else ""
            QuizQuestion(
                prompt = "What does “${targetItem.term}”$phoneticHint mean?",
                options = rotatedOptions,
                correctIndex = correctIdx,
                explanation = "“${targetItem.term}” means “${targetItem.meaning}” (Offline practice)."
            )
        }
    }
}

package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TranslationRecordEntity::class,
        PhrasebookEntity::class,
        DailyWordCacheEntity::class,
        LearningProgressEntity::class,
        DictionaryCacheEntity::class,
        LessonCacheEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BhashaDatabase : RoomDatabase() {
    abstract fun translationDao(): TranslationDao
    abstract fun phrasebookDao(): PhrasebookDao
    abstract fun dailyWordDao(): DailyWordDao
    abstract fun learningProgressDao(): LearningProgressDao
    abstract fun dictionaryCacheDao(): DictionaryCacheDao
    abstract fun lessonCacheDao(): LessonCacheDao

    companion object {
        @Volatile
        private var INSTANCE: BhashaDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS dictionary_cache (
                        cacheKey TEXT NOT NULL PRIMARY KEY,
                        word TEXT NOT NULL,
                        sourceLangCode TEXT NOT NULL,
                        targetLangCode TEXT NOT NULL,
                        languageName TEXT NOT NULL,
                        targetLanguageName TEXT NOT NULL,
                        phonetic TEXT NOT NULL,
                        partOfSpeech TEXT NOT NULL,
                        translation TEXT NOT NULL,
                        definitionsJson TEXT NOT NULL,
                        synonymsJson TEXT NOT NULL,
                        examplesJson TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS lesson_cache (
                        cacheKey TEXT NOT NULL PRIMARY KEY,
                        targetLangCode TEXT NOT NULL,
                        topic TEXT NOT NULL,
                        isPhrases INTEGER NOT NULL,
                        itemsJson TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): BhashaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BhashaDatabase::class.java,
                    "bhasha_bridge.db"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
        }
    }
}

object PreSeededPhrasebook {
    val categories = listOf(
        "All",
        "Greetings",
        "Travel",
        "Dining",
        "Emergency",
        "Shopping",
        "Essentials"
    )

    val defaultEntries: List<PhrasebookEntity> = listOf(
        // Greetings
        PhrasebookEntity(
            category = "Greetings",
            sourceLangCode = "en",
            targetLangCode = "hi",
            originalPhrase = "Hello! Nice to meet you.",
            translatedPhrase = "नमस्ते! आपसे मिलकर खुशी हुई।",
            pronunciation = "Namaste! Aapse milkar khushi hui."
        ),
        PhrasebookEntity(
            category = "Greetings",
            sourceLangCode = "en",
            targetLangCode = "es",
            originalPhrase = "Good morning, how are you?",
            translatedPhrase = "¡Buenos días! ¿Cómo estás?",
            pronunciation = "BWEH-nohs DEE-ahs, KOH-moh ehs-TAHS"
        ),
        PhrasebookEntity(
            category = "Greetings",
            sourceLangCode = "en",
            targetLangCode = "fr",
            originalPhrase = "Thank you very much!",
            translatedPhrase = "Merci beaucoup !",
            pronunciation = "mehr-SEE boh-KOO"
        ),
        PhrasebookEntity(
            category = "Greetings",
            sourceLangCode = "en",
            targetLangCode = "ja",
            originalPhrase = "Excuse me, thank you for your help.",
            translatedPhrase = "すみません、ありがとうございます。",
            pronunciation = "Sumimasen, arigatou gozaimasu."
        ),
        PhrasebookEntity(
            category = "Greetings",
            sourceLangCode = "en",
            targetLangCode = "ar",
            originalPhrase = "Peace be upon you / Hello",
            translatedPhrase = "السلام عليكم",
            pronunciation = "As-salamu alaykum"
        ),
        // Travel
        PhrasebookEntity(
            category = "Travel",
            sourceLangCode = "en",
            targetLangCode = "hi",
            originalPhrase = "Where is the nearest train station?",
            translatedPhrase = "सबसे नज़दीकी रेलवे स्टेशन कहाँ है?",
            pronunciation = "Sabse nazdeeki railway station kahan hai?"
        ),
        PhrasebookEntity(
            category = "Travel",
            sourceLangCode = "en",
            targetLangCode = "fr",
            originalPhrase = "I would like a ticket to the city center.",
            translatedPhrase = "Je voudrais un billet pour le centre-ville.",
            pronunciation = "zhuh voo-DREH uhn bee-YEH poor luh sahn-truh VEEL"
        ),
        PhrasebookEntity(
            category = "Travel",
            sourceLangCode = "en",
            targetLangCode = "ja",
            originalPhrase = "How do I get to the airport?",
            translatedPhrase = "空港へはどう行けばいいですか？",
            pronunciation = "Kuukou e wa dou ikeba ii desu ka?"
        ),
        PhrasebookEntity(
            category = "Travel",
            sourceLangCode = "en",
            targetLangCode = "es",
            originalPhrase = "Can you show me on the map?",
            translatedPhrase = "¿Puede mostrarme en el mapa?",
            pronunciation = "PWEH-deh mohs-TRAHR-meh ehn ehl MAH-pah"
        ),
        PhrasebookEntity(
            category = "Travel",
            sourceLangCode = "en",
            targetLangCode = "de",
            originalPhrase = "What time does the bus depart?",
            translatedPhrase = "Wann fährt der Bus ab?",
            pronunciation = "Vahn fairt dehr boos ahp"
        ),
        // Dining
        PhrasebookEntity(
            category = "Dining",
            sourceLangCode = "en",
            targetLangCode = "hi",
            originalPhrase = "Do you have vegetarian options?",
            translatedPhrase = "क्या आपके पास शाकाहारी विकल्प हैं?",
            pronunciation = "Kya aapke paas shakahari vikalp hain?"
        ),
        PhrasebookEntity(
            category = "Dining",
            sourceLangCode = "en",
            targetLangCode = "es",
            originalPhrase = "Could I have the bill, please?",
            translatedPhrase = "La cuenta, por favor.",
            pronunciation = "lah KWEHN-tah, pohr fah-BOHR"
        ),
        PhrasebookEntity(
            category = "Dining",
            sourceLangCode = "en",
            targetLangCode = "ja",
            originalPhrase = "This meal is delicious!",
            translatedPhrase = "この料理はとても美味しいです！",
            pronunciation = "Kono ryouri wa totemo oishii desu!"
        ),
        PhrasebookEntity(
            category = "Dining",
            sourceLangCode = "en",
            targetLangCode = "fr",
            originalPhrase = "A table for two, please.",
            translatedPhrase = "Une table pour deux, s'il vous plaît.",
            pronunciation = "oon TAH-bluh poor duh, seel voo PLEH"
        ),
        // Emergency
        PhrasebookEntity(
            category = "Emergency",
            sourceLangCode = "en",
            targetLangCode = "hi",
            originalPhrase = "Please help me! I need a doctor.",
            translatedPhrase = "कृपया मेरी मदद करें! मुझे डॉक्टर की ज़रूरत है।",
            pronunciation = "Kripya meri madad karein! Mujhe doctor ki zaroorat hai."
        ),
        PhrasebookEntity(
            category = "Emergency",
            sourceLangCode = "en",
            targetLangCode = "es",
            originalPhrase = "Where is the nearest hospital?",
            translatedPhrase = "¿Dónde está el hospital más cercano?",
            pronunciation = "DOHN-deh ehs-TAH ehl ohs-pee-TAHL mahs sehr-KAH-noh"
        ),
        PhrasebookEntity(
            category = "Emergency",
            sourceLangCode = "en",
            targetLangCode = "fr",
            originalPhrase = "I have lost my passport.",
            translatedPhrase = "J'ai perdu mon passeport.",
            pronunciation = "zhay pehr-DOO mohn pahs-POHR"
        ),
        PhrasebookEntity(
            category = "Emergency",
            sourceLangCode = "en",
            targetLangCode = "ja",
            originalPhrase = "Please call the police.",
            translatedPhrase = "警察を呼んでください。",
            pronunciation = "Keisatsu o yonde kudasai."
        ),
        // Shopping
        PhrasebookEntity(
            category = "Shopping",
            sourceLangCode = "en",
            targetLangCode = "hi",
            originalPhrase = "How much does this cost?",
            translatedPhrase = "इसकी कीमत कितनी है?",
            pronunciation = "Iski keemat kitni hai?"
        ),
        PhrasebookEntity(
            category = "Shopping",
            sourceLangCode = "en",
            targetLangCode = "es",
            originalPhrase = "Do you accept credit cards?",
            translatedPhrase = "¿Aceptan tarjetas de crédito?",
            pronunciation = "ah-SEHP-tahn tahr-HEH-tahs deh KREH-dee-toh"
        ),
        PhrasebookEntity(
            category = "Shopping",
            sourceLangCode = "en",
            targetLangCode = "de",
            originalPhrase = "Just looking, thank you.",
            translatedPhrase = "Ich schaue mich nur um, danke.",
            pronunciation = "ikh SHOW-uh mikh noor oom, DAHN-kuh"
        ),
        // Essentials
        PhrasebookEntity(
            category = "Essentials",
            sourceLangCode = "en",
            targetLangCode = "hi",
            originalPhrase = "Could you speak a little more slowly?",
            translatedPhrase = "क्या आप थोड़ा धीरे बोल सकते हैं?",
            pronunciation = "Kya aap thoda dheere bol sakte hain?"
        ),
        PhrasebookEntity(
            category = "Essentials",
            sourceLangCode = "en",
            targetLangCode = "ta",
            originalPhrase = "I don't understand. Please repeat.",
            translatedPhrase = "எனக்குப் புரியவில்லை. தயவுசெய்து மீண்டும் சொல்லுங்கள்.",
            pronunciation = "Enakkup puriyavillai. Thayavuseithu meendum sollungal."
        ),
        PhrasebookEntity(
            category = "Essentials",
            sourceLangCode = "en",
            targetLangCode = "bn",
            originalPhrase = "Can you help me with this?",
            translatedPhrase = "আপনি কি আমাকে এতে সাহায্য করতে পারেন?",
            pronunciation = "Apni ki amake ete sahajjo korte paren?"
        ),
        PhrasebookEntity(
            category = "Essentials",
            sourceLangCode = "en",
            targetLangCode = "ar",
            originalPhrase = "Do you speak English?",
            translatedPhrase = "هل تتحدث الإنجليزية؟",
            pronunciation = "Hal tatahaddath al-injiliziyya?"
        )
    )
}

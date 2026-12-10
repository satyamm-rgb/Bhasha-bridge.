package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BhashaDatabase
import com.example.data.local.LearningProgressEntity
import com.example.data.local.PhrasebookEntity
import com.example.data.local.PreSeededPhrasebook
import com.example.data.local.TranslationRecordEntity
import com.example.data.model.LanguageCatalog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: BhashaDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, BhashaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `brand identity strings match Bhasha Bridge`() {
        assertEquals("Bhasha Bridge", context.getString(R.string.app_name))
        assertEquals("Every Language. One Connection.", context.getString(R.string.app_tagline))
    }

    @Test
    fun `language catalog provides 100 plus languages and accurate search`() {
        assertTrue(LanguageCatalog.languages.size >= 100)
        val hindiResults = LanguageCatalog.search("हिन्दी", includeAuto = false)
        assertTrue(hindiResults.any { it.code == "hi" })

        val autoResults = LanguageCatalog.search("detect", includeAuto = true)
        assertEquals(LanguageCatalog.AUTO_CODE, autoResults.first().code)
    }

    @Test
    fun `history and favorites CRUD works reliably in Room`() = runTest {
        val dao = database.translationDao()
        val id = dao.insert(
            TranslationRecordEntity(
                sourceText = "Good morning",
                translatedText = "सुप्रभात",
                sourceLangCode = "en",
                targetLangCode = "hi",
                detectedLangCode = "en",
                detectedLangName = "English",
                transliteration = "Suprabhat",
                isFavorite = false
            )
        )

        val all = dao.observeAll().first()
        assertEquals(1, all.size)
        assertEquals("सुप्रभात", all.first().translatedText)

        // Toggle favorite & assign tag
        dao.updateFavorite(id, true)
        dao.updateFavoriteTag(id, "Travel")
        val favs = dao.observeFavorites().first()
        assertEquals(1, favs.size)
        assertTrue(favs.first().isFavorite)
        assertEquals("Travel", favs.first().favoriteTag)

        // Search history
        val searched = dao.searchHistory("सुप्रभात").first()
        assertEquals(1, searched.size)

        // Delete individual record
        dao.deleteById(id)
        assertTrue(dao.observeAll().first().isEmpty())
    }

    @Test
    fun `offline phrasebook seeds and supports custom phrases`() = runTest {
        val dao = database.phrasebookDao()
        dao.insertAll(PreSeededPhrasebook.defaultEntries)
        val seeded = dao.observeAll().first()
        assertEquals(PreSeededPhrasebook.defaultEntries.size, seeded.size)
        assertTrue(seeded.any { it.category == "Emergency" })

        val customId = dao.insert(
            PhrasebookEntity(
                category = "Travel",
                sourceLangCode = "en",
                targetLangCode = "ja",
                originalPhrase = "Where is the exit?",
                translatedPhrase = "出口はどこですか？",
                pronunciation = "Deguchi wa doko desu ka?",
                isUserCreated = true
            )
        )
        val afterAdd = dao.observeAll().first()
        assertEquals(PreSeededPhrasebook.defaultEntries.size + 1, afterAdd.size)

        dao.deleteById(customId)
        assertFalse(dao.observeAll().first().any { it.id == customId })
    }

    @Test
    fun `learning progress persists quiz metrics`() = runTest {
        val dao = database.learningProgressDao()
        dao.upsert(
            LearningProgressEntity(
                languageCode = "hi",
                quizzesCompleted = 2,
                totalCorrect = 9,
                totalQuestions = 10,
                bestScorePercent = 100,
                streakCount = 2
            )
        )
        val saved = dao.getForLanguage("hi")
        assertEquals(100, saved?.bestScorePercent)
        assertEquals(2, saved?.quizzesCompleted)
    }
}

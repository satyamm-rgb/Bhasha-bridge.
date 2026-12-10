package com.example

import com.example.data.local.PreSeededPhrasebook
import com.example.data.model.LanguageCatalog
import com.example.data.model.ThemeMode
import com.example.data.model.TranslationTone
import com.example.data.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun languageCatalogHasOver100LanguagesAndFindsScripts() {
        assertTrue("Expected at least 100 languages", LanguageCatalog.languages.size >= 100)
        assertEquals("Hindi", LanguageCatalog.findByCode("hi").name)
        assertEquals("हिन्दी", LanguageCatalog.findByCode("hi").nativeName)
        assertEquals(LanguageCatalog.AUTO_CODE, LanguageCatalog.findByCode("auto").code)

        val hindiMatches = LanguageCatalog.search("हिन्दी", includeAuto = false)
        assertTrue(hindiMatches.any { it.code == "hi" })

        val detectMatches = LanguageCatalog.search("detect", includeAuto = true)
        assertEquals(LanguageCatalog.AUTO_CODE, detectMatches.first().code)
    }

    @Test
    fun preSeededOfflinePhrasebookCoversCoreCategories() {
        assertTrue(PreSeededPhrasebook.defaultEntries.size >= 20)
        val presentCategories = PreSeededPhrasebook.defaultEntries.map { it.category }.toSet()
        assertTrue(presentCategories.containsAll(listOf("Greetings", "Travel", "Dining", "Emergency", "Shopping", "Essentials")))
        assertTrue(PreSeededPhrasebook.defaultEntries.all { it.originalPhrase.isNotBlank() && it.translatedPhrase.isNotBlank() })
    }

    @Test
    fun userSettingsDefaultToSystemThemeAndConversationalTone() {
        val defaults = UserSettings()
        assertEquals(ThemeMode.SYSTEM, defaults.themeMode)
        assertEquals(TranslationTone.CONVERSATIONAL, defaults.defaultTone)
        assertTrue(defaults.preserveFormatting)
        assertTrue(defaults.autoDetectEnabled)
    }
}

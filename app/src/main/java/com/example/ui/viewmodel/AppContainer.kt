package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.BhashaDatabase
import com.example.data.local.BhashaRepository
import com.example.data.local.SettingsDataStore
import com.example.data.service.GeminiAiService
import com.example.data.service.HybridOcrService
import com.example.data.service.NetworkMonitor
import com.example.data.service.OfflineTranslationService
import com.example.data.service.SpeechAudioManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: BhashaDatabase by lazy { BhashaDatabase.getInstance(appContext) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(appContext) }
    val geminiAiService: GeminiAiService by lazy { GeminiAiService() }
    val hybridOcrService: HybridOcrService by lazy { HybridOcrService(geminiAiService) }
    val offlineTranslationService: OfflineTranslationService by lazy { OfflineTranslationService() }
    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(appContext) }
    val speechAudioManager: SpeechAudioManager by lazy { SpeechAudioManager(appContext) }

    val repository: BhashaRepository by lazy {
        BhashaRepository(
            database = database,
            settingsDataStore = settingsDataStore,
            geminiAiService = geminiAiService,
            hybridOcrService = hybridOcrService,
            offlineTranslationService = offlineTranslationService,
            networkMonitor = networkMonitor
        )
    }

    val viewModelFactory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(repository, speechAudioManager) as T
            modelClass.isAssignableFrom(VoiceViewModel::class.java) ->
                VoiceViewModel(repository, speechAudioManager) as T
            modelClass.isAssignableFrom(CameraViewModel::class.java) ->
                CameraViewModel(repository, speechAudioManager) as T
            modelClass.isAssignableFrom(HistoryViewModel::class.java) ->
                HistoryViewModel(repository, speechAudioManager) as T
            modelClass.isAssignableFrom(ToolsViewModel::class.java) ->
                ToolsViewModel(repository, speechAudioManager) as T
            modelClass.isAssignableFrom(ProfileViewModel::class.java) ->
                ProfileViewModel(repository, speechAudioManager) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    fun release() {
        speechAudioManager.release()
        hybridOcrService.close()
        offlineTranslationService.close()
    }
}

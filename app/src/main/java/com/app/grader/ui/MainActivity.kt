package com.app.grader.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.app.grader.core.audio.SoundEffectManager
import com.app.grader.core.locale.AppLocaleManager
import com.app.grader.core.navigation.NavigationWrapper
import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.repository.LocalStorageRepository
import com.app.grader.ui.theme.NavigationGuideTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var appConfigRepository: AppConfigRepository

    @Inject
    lateinit var localStorageRepository: LocalStorageRepository

    @Inject
    lateinit var soundEffectManager: SoundEffectManager

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        soundEffectManager.preload()
        setContent {
            val isSystemDark = isSystemInDarkTheme()
            val paletteFlow = remember(appConfigRepository, localStorageRepository) {
                appConfigRepository.selectedThemePaletteIdFlow.flatMapLatest { id ->
                    localStorageRepository.observeThemePaletteById(id)
                }
            }
            val activePalette by paletteFlow.collectAsState(initial = null)
            val resolvedPalette = activePalette ?: AppColorPalette.default(isDark = isSystemDark)

            NavigationGuideTheme(
                palette = resolvedPalette,
            ) {
                NavigationWrapper(appConfigRepository)
            }
        }
    }

    override fun onDestroy() {
        soundEffectManager.release()
        super.onDestroy()
    }
}

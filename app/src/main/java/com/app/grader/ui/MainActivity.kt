package com.app.grader.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.app.grader.core.audio.SoundEffectManager
import com.app.grader.core.locale.AppLocaleManager
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.types.ThemeType
import com.app.grader.core.navigation.NavigationWrapper
import com.app.grader.ui.theme.NavigationGuideTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var appConfigRepository: AppConfigRepository

    @Inject
    lateinit var soundEffectManager: SoundEffectManager

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        soundEffectManager.preload()
        setContent {
            val themeType by appConfigRepository.themeTypeFlow.collectAsState()
            val colorPalette by appConfigRepository.colorPaletteFlow.collectAsState()

            NavigationGuideTheme(
                isDarkTheme = when (themeType) {
                    ThemeType.DARK -> true
                    ThemeType.LIGHT -> false
                    ThemeType.SYSTEM_DEFAULT -> isSystemInDarkTheme()
                },
                palette = colorPalette,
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
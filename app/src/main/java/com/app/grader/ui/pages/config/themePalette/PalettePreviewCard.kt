package com.app.grader.ui.pages.config.themePalette

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.app.grader.R
import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.types.CourseCardType
import com.app.grader.domain.types.GradeValue
import com.app.grader.domain.types.Percentage
import com.app.grader.domain.types.ThemeType
import com.app.grader.ui.componets.TitleIcon
import com.app.grader.ui.componets.card.CardContainer
import com.app.grader.ui.componets.card.CourseCard
import com.app.grader.ui.theme.AppIcons
import com.app.grader.ui.theme.LocalAppColorPalette
import com.app.grader.ui.theme.toColorScheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private object PreviewAppConfigRepository : AppConfigRepository {
    private val paletteFlow = MutableStateFlow(AppColorPalette.DEFAULT_LIGHT_ID)
    override val selectedThemePaletteIdFlow: StateFlow<Int> = paletteFlow
    override fun getSelectedThemePaletteId(): Int = AppColorPalette.DEFAULT_LIGHT_ID
    override fun setSelectedThemePaletteId(paletteId: Int) = Unit

    @Deprecated("Deprecated")
    override fun getTypeTheme(): ThemeType = ThemeType.LIGHT

    @Deprecated("Deprecated")
    override fun setTypeTheme(themeType: ThemeType) = Unit
    override fun getLanguageTag(): String = ""
    override fun setLanguageTag(languageTag: String) = Unit
    override fun isRoundFinalCourseAverage(): Boolean = false
    override fun setRoundFinalCourseAverage(enabled: Boolean) = Unit
    override fun isSoundEffectsEnabled(): Boolean = false
    override fun setSoundEffectsEnabled(enabled: Boolean) = Unit
    override fun getDefaultTypeGradeId(): Int = 3
    override fun setDefaultTypeGradeId(id: Int) = Unit
    override fun getLaunchCount(): Int = 1
    override fun setLaunchCount(count: Int) = Unit
    override fun getFirstLaunchTime(): Long = 0L
    override fun getReviewAskedCount(): Int = 0
    override fun setReviewAskedCount(count: Int) = Unit
    override fun getLastReviewAskedTime(): Long = 0L
    override fun setLastReviewAskedTime(timeMills: Long) = Unit
    override fun isReviewCompleted(): Boolean = false
    override fun setReviewCompleted(completed: Boolean) = Unit
}

@Composable
fun PalettePreviewCard(
    palette: AppColorPalette,
    modifier: Modifier = Modifier,
    onDeleteClick: (() -> Unit)? = null,
) {
    val previewColorScheme = remember(palette) { palette.toColorScheme() }
    val previewTypeGrade = remember {
        TypeGradeModel(
            id = 3,
            title = "Base 20 (0-20)",
            max = 20,
            minToPass = 9.5,
            isFromSystem = true,
            isDirectPercentage = false,
        )
    }
    val sampleCourses = remember(previewTypeGrade) {
        listOf(
            CourseCardType.Normal to CourseModel(
                id = 1,
                title = "Cálculo I",
                uc = 4,
                average = GradeValue(value = 17.5, max = 20, minToPass = 9.5),
                totalPercentage = Percentage(60.0),
                typeGradeId = 3,
                typeGradeModel = previewTypeGrade,
            ),
            CourseCardType.Finish to CourseModel(
                id = 2,
                title = "Física II",
                uc = 3,
                average = GradeValue(value = 11.0, max = 20, minToPass = 9.5),
                totalPercentage = Percentage(100.0),
                typeGradeId = 3,
                typeGradeModel = previewTypeGrade,
            ),
            CourseCardType.Fail to CourseModel(
                id = 3,
                title = "Química",
                uc = 3,
                average = GradeValue(value = 6.0, max = 20, minToPass = 9.5),
                totalPercentage = Percentage(100.0),
                typeGradeId = 3,
                typeGradeModel = previewTypeGrade,
            ),
        )
    }
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity) {
        Density(
            density = baseDensity.density * 0.62f,
            fontScale = baseDensity.fontScale,
        )
    }

    CardContainer(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TitleIcon(
                iconName = stringResource(R.string.palette_preview),
                icon = AppIcons.PaletteFilled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.palette_preview),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (onDeleteClick != null) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = AppIcons.Delete,
                            contentDescription = stringResource(R.string.palette_delete_cd),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            // Vista previa con componentes reales escalados: fondo + 3 estados de CourseCard + FAB
            MaterialTheme(colorScheme = previewColorScheme) {
                CompositionLocalProvider(
                    LocalAppColorPalette provides palette,
                    LocalDensity provides scaledDensity,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.background)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                shape = MaterialTheme.shapes.large,
                            )
                            .padding(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            sampleCourses.forEach { (cardType, course) ->
                                CourseCard(
                                    course = course,
                                    appConfigRepository = PreviewAppConfigRepository,
                                    type = cardType,
                                )
                            }
                        }

                        FloatingActionButton(
                            onClick = {},
                            containerColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp),
                        ) {
                            Icon(
                                imageVector = AppIcons.Add,
                                contentDescription = stringResource(R.string.action_add),
                                tint = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(25.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

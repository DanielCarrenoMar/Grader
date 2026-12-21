package com.app.grader.ui.pages.config.themePalette

import com.app.grader.domain.model.AppColorPalette
import com.app.grader.testing.FakeLocalStorageRepository
import com.app.grader.testing.MainDispatcherRule
import com.app.grader.testing.TestAppConfigRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThemePaletteViewModelsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repo: FakeLocalStorageRepository
    private lateinit var appConfig: TestAppConfigRepository

    @Before
    fun setup() {
        repo = FakeLocalStorageRepository()
        appConfig = TestAppConfigRepository()
    }

    @Test
    fun editThemePalette_rejectsEmptyTitleAndAutoSelectsOnCreate() = runTest {
        val vm = EditThemePaletteViewModel(repo, appConfig)
        vm.loadPalette(-1)

        var emptyTitleCalled = false
        vm.saveOrUpdate(-1, onSuccess = {}, onEmptyTitle = { emptyTitleCalled = true })
        assertTrue(emptyTitleCalled)
        assertTrue(vm.titleError.value)

        var saved = false
        vm.setTitle("Ocean Dark")
        vm.setIsDark(true)
        vm.saveOrUpdate(-1, onSuccess = { saved = true }, onEmptyTitle = {})

        assertTrue(saved)
        val created = repo.getAllThemePalettes().first { it.title == "Ocean Dark" }
        assertEquals(created.id, appConfig.getSelectedThemePaletteId())
    }

    @Test
    fun themePaletteViewModel_deletingActivePaletteFallsBackToDefaultByDarkness() = runTest {
        val customDarkId = repo.saveThemePalette(
            AppColorPalette.defaultDark().copy(id = 0, title = "Custom Dark", isFromSystem = false)
        ).toInt()
        appConfig.setSelectedThemePaletteId(customDarkId)

        val vm = ThemePaletteViewModel(repo, appConfig)
        val customDark = repo.getThemePaletteById(customDarkId)!!

        vm.deletePalette(customDark)

        assertEquals(AppColorPalette.DEFAULT_DARK_ID, appConfig.getSelectedThemePaletteId())
        assertEquals(AppColorPalette.DEFAULT_DARK_ID, vm.selectedPaletteId.value)
    }

    @Test
    fun themePaletteViewModel_doesNotDeleteSystemPalette() = runTest {
        val vm = ThemePaletteViewModel(repo, appConfig)
        val systemLight = AppColorPalette.defaultLight()

        vm.deletePalette(systemLight)

        assertTrue(repo.getAllThemePalettes().any { it.id == systemLight.id })
    }
}

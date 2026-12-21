package com.app.grader.ui.pages.config.typeGrades

import com.app.grader.domain.usecase.typeGrade.DeleteTypeGradeByIdUseCase
import com.app.grader.domain.usecase.typeGrade.GetAllTypeGradeUseCase
import com.app.grader.domain.usecase.typeGrade.SaveTypeGradeUseCase
import com.app.grader.domain.usecase.typeGrade.UpdateTypeGradeUseCase
import com.app.grader.testing.FakeLocalStorageRepository
import com.app.grader.testing.MainDispatcherRule
import com.app.grader.testing.TestAppConfigRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TypeGradesAndEditViewModelTest {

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
    fun typeGradesViewModel_doesNotDeleteSystemScale() = runTest {
        val vm = TypeGradesViewModel(
            getAllTypeGradeUseCase = GetAllTypeGradeUseCase(repo),
            deleteTypeGradeByIdUseCase = DeleteTypeGradeByIdUseCase(repo, appConfig),
            appConfigRepository = appConfig,
        )
        val systemScale = repo.getTypeGradeById(3)!!

        var deleted = false
        vm.deleteTypeGrade(systemScale, onSuccess = { deleted = true }, onError = {})

        assertEquals(false, deleted)
        assertNotNull(repo.getTypeGradeById(3))
    }

    @Test
    fun editTypeGradeViewModel_validatesTitleMaxAndMinToPass() = runTest {
        val vm = EditTypeGradeViewModel(
            getAllTypeGradeUseCase = GetAllTypeGradeUseCase(repo),
            saveTypeGradeUseCase = SaveTypeGradeUseCase(repo),
            updateTypeGradeUseCase = UpdateTypeGradeUseCase(repo),
            deleteTypeGradeByIdUseCase = DeleteTypeGradeByIdUseCase(repo, appConfig),
            appConfigRepository = appConfig,
        )
        vm.loadTypeGrade(-1)

        var errorMsg: String? = null
        vm.saveOrUpdate(-1, onSuccess = {}, onError = { errorMsg = it })
        assertTrue(vm.titleError.value)
        assertNotNull(errorMsg)

        vm.setTitle("Base 50")
        vm.setMaxText("0")
        vm.saveOrUpdate(-1, onSuccess = {}, onError = { errorMsg = it })
        assertTrue(vm.maxError.value)

        vm.setMaxText("50")
        vm.setMinToPassText("60")
        vm.saveOrUpdate(-1, onSuccess = {}, onError = { errorMsg = it })
        assertTrue(vm.minToPassError.value)

        var succeeded = false
        vm.setMinToPassText("25,5") // decimal comma supported
        vm.saveOrUpdate(-1, onSuccess = { succeeded = true }, onError = {})

        assertTrue(succeeded)
        val created = repo.typeGrades.first { it.title == "Base 50" }
        assertEquals(50, created.max)
        assertEquals(25.5, created.minToPass!!, 1e-6)
    }
}

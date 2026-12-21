package com.app.grader.domain.usecase.grade

import com.app.grader.domain.model.GradeDetailModel
import com.app.grader.domain.model.Resource
import com.app.grader.domain.model.SubGradeModel
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.policy.GradeRules
import com.app.grader.domain.types.Percentage
import com.app.grader.domain.usecase.subGrade.DeleteAllSubGradesFromGradeUseCase
import com.app.grader.domain.usecase.subGrade.SaveSubGradeUseCase
import com.app.grader.testing.FakeLocalStorageRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GradeDetailUseCasesTest {

    private val base20 = TypeGradeModel(
        id = 3,
        title = "Base 20 (0-20)",
        max = 20,
        minToPass = 9.5,
        isFromSystem = true,
        isDirectPercentage = false,
    )

    @Test
    fun saveGradeDetail_savesGradeAndSubGradesWithNewGradeId() = runTest {
        val repo = FakeLocalStorageRepository()
        val saveUseCase = SaveGradeDetailUseCase(
            saveGradeUseCase = SaveGradeUseCase(repo, GradeRules()),
            saveSubGradeUseCase = SaveSubGradeUseCase(repo),
        )
        val sub1 = SubGradeModel.create(gradeId = -1, title = "S1", gradeValue = 14.0, minToPass = 9.5, max = 20).getOrThrow()
        val sub2 = SubGradeModel.create(gradeId = -1, title = "S2", gradeValue = 18.0, minToPass = 9.5, max = 20).getOrThrow()
        val detail = GradeDetailModel.createResult(
            courseId = 1,
            title = "Parcial",
            description = "Desc",
            gradeValue = 16.0,
            percentage = Percentage(30.0),
            typeGrade = base20,
            id = -1,
            subgrades = listOf(sub1, sub2),
        ).getOrThrow()

        val result = saveUseCase(detail).first { it !is Resource.Loading }

        assertTrue(result is Resource.Success)
        assertEquals(1, repo.saveGradeCalls.size)
        val savedGradeId = repo.saveGradeCalls.single().id
        assertEquals(2, repo.saveSubGradeCalls.size)
        assertTrue(repo.saveSubGradeCalls.all { it.gradeId == savedGradeId })
    }

    @Test
    fun saveGradeDetail_returnsErrorWhenGradeSaveFails() = runTest {
        val repo = FakeLocalStorageRepository().apply {
            failNextSaveGradeMessage = "La suma de las notas excede el 100%"
        }
        val saveUseCase = SaveGradeDetailUseCase(
            saveGradeUseCase = SaveGradeUseCase(repo, GradeRules()),
            saveSubGradeUseCase = SaveSubGradeUseCase(repo),
        )
        val detail = GradeDetailModel.createResult(
            courseId = 1,
            title = "Parcial",
            description = "",
            gradeValue = 15.0,
            percentage = Percentage(60.0),
            typeGrade = base20,
            id = -1,
            subgrades = emptyList(),
        ).getOrThrow()

        val result = saveUseCase(detail).first { it !is Resource.Loading }

        assertTrue(result is Resource.Error)
        assertEquals("La suma de las notas excede el 100%", (result as Resource.Error).message)
        assertEquals(0, repo.saveSubGradeCalls.size)
    }

    @Test
    fun updateGradeDetail_replacesSubGrades() = runTest {
        val repo = FakeLocalStorageRepository()
        val gradeId = repo.saveGrade(
            com.app.grader.domain.model.GradeModel(
                courseId = 1,
                title = "Old",
                description = "",
                gradeValueRaw = 10.0,
                typeGradeModel = base20,
                weight = Percentage(40.0),
                id = -1,
            )
        ).toInt()
        repo.saveSubGrade(
            SubGradeModel.create(gradeId = gradeId, title = "OldSub", gradeValue = 10.0, minToPass = 9.5, max = 20).getOrThrow()
        )
        repo.saveSubGradeCalls.clear()

        val updateUseCase = UpdateGradeDetailUseCase(
            updateGradeUseCase = UpdateGradeUseCase(repo, GradeRules()),
            deleteAllSubGradesFromGradeUseCase = DeleteAllSubGradesFromGradeUseCase(repo),
            saveSubGradeUseCase = SaveSubGradeUseCase(repo),
        )
        val newSub = SubGradeModel.create(gradeId = gradeId, title = "NewSub", gradeValue = 18.0, minToPass = 9.5, max = 20).getOrThrow()
        val detail = GradeDetailModel.createResult(
            courseId = 1,
            title = "Updated",
            description = "D",
            gradeValue = 18.0,
            percentage = Percentage(40.0),
            typeGrade = base20,
            id = gradeId,
            subgrades = listOf(newSub),
        ).getOrThrow()

        val result = updateUseCase(detail).first { it !is Resource.Loading }

        assertTrue(result is Resource.Success)
        assertEquals(1, repo.saveSubGradeCalls.size)
        assertEquals("NewSub", repo.saveSubGradeCalls.single().title)
        assertEquals(1, repo.subGrades.size)
    }
}

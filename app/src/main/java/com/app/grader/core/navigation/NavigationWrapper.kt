package com.app.grader.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.app.grader.ui.pages.allGrades.AllGradesScreen
import com.app.grader.ui.pages.config.ConfigScreen
import com.app.grader.ui.pages.course.CourseScreen
import com.app.grader.ui.pages.editCourse.EditCourseScreen
import com.app.grader.ui.pages.editGrade.EditGradeScreen
import com.app.grader.ui.pages.editSemester.EditSemesterScreen
import com.app.grader.ui.pages.home.HomeScreen
import com.app.grader.ui.pages.initialConfig.InitialConfigScreen
import com.app.grader.ui.pages.record.RecordScreen
import com.app.grader.ui.pages.recordSemester.RecordSemesterScreen
import com.app.grader.ui.pages.transferSemester.TransferSemesterScreen
import com.app.grader.ui.pages.config.backupAndSync.BackupAndSyncScreen
import com.app.grader.ui.pages.config.themePalette.EditThemePaletteScreen
import com.app.grader.ui.pages.config.themePalette.ThemePaletteScreen
import com.app.grader.ui.pages.config.typeGrades.EditTypeGradeScreen
import com.app.grader.ui.pages.config.typeGrades.TypeGradesScreen
import com.app.grader.domain.repository.AppConfigRepository

/**
 * Navega a una pantalla borrandola de la pila de pantallas
 */
fun NavController.navigatePop(route: Any) {
    this.navigate(route) {
        popUpTo(route) { inclusive = true }
    }
}

fun NavController.navigateSingleTop(route: Any, builder: androidx.navigation.NavOptionsBuilder.() -> Unit = {}) {
    this.navigate(route) {
        launchSingleTop = true
        builder()
    }
}

@Composable
fun NavigationWrapper(appConfigRepository: AppConfigRepository) {
    val navController = rememberNavController()
    val startDestination: Any = remember(appConfigRepository) {
        if (appConfigRepository.getLaunchCount() > 0) {
            Home
        } else {
            InitialConfig
        }
    }
    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { fadeIn(animationSpec = tween(700)) },
        exitTransition = { fadeOut(animationSpec = tween(700)) },
        popEnterTransition = {fadeIn(animationSpec = tween(0))},
    ) {
        composable<InitialConfig> {
            InitialConfigScreen(
                onComplete = {
                    appConfigRepository.setLaunchCount(1)
                    navController.navigatePop(Home)
                }
            )
        }
        composable<Home> {
            HomeScreen(
                { navController.navigateSingleTop(AllGrades) },
                { navController.navigateSingleTop(Config) },
                { navController.navigateSingleTop(Record) },
                {  courseId ->  navController.navigateSingleTop(Course(courseId)) },
                {  semesterId, courseId ->  navController.navigateSingleTop(EditCourse(semesterId, courseId)) },
                { semesterId, courseId, gradeId -> navController.navigateSingleTop(EditGrade(semesterId, courseId, gradeId)) },
            )
        }

        composable<AllGrades> {
            AllGradesScreen (
                { navController.navigatePop(Home) },
                { navController.navigateSingleTop(Config) },
                { navController.navigateSingleTop(Record) },
                { semesterId, courseId, gradeId -> navController.navigateSingleTop(EditGrade(semesterId, courseId, gradeId)) },
                { courseId -> navController.navigateSingleTop(Course(courseId)) },
            )
        }

        composable<Config> {
            ConfigScreen(
                { navController.navigatePop(Home) },
                { navController.navigateSingleTop(AllGrades) },
                { navController.navigateSingleTop(Record) },
                { navController.navigateSingleTop(TypeGrades) },
                { navController.navigateSingleTop(ThemePalette) },
                { navController.navigateSingleTop(BackupAndSync) },
            )
        }

        composable<BackupAndSync>(
            enterTransition = { slideInHorizontally(initialOffsetX = { full -> full }, animationSpec = tween(400)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { full -> full }, animationSpec = tween(400)) }
        ) {
            BackupAndSyncScreen(
                navigateBack = { navController.popBackStack() },
            )
        }

        composable<ThemePalette>(
            enterTransition = { slideInHorizontally(initialOffsetX = { full -> full }, animationSpec = tween(400)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { full -> full }, animationSpec = tween(400)) }
        ) {
            ThemePaletteScreen(
                navigateBack = { navController.popBackStack() },
                navigateToEditThemePalette = { paletteId ->
                    navController.navigateSingleTop(EditThemePalette(paletteId))
                },
            )
        }

        composable<EditThemePalette>(
            enterTransition = { slideInHorizontally(initialOffsetX = { full -> full }, animationSpec = tween(400)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { full -> full }, animationSpec = tween(400)) }
        ) { backStackEntry ->
            val editThemePalette: EditThemePalette = backStackEntry.toRoute()
            EditThemePaletteScreen(
                paletteId = editThemePalette.paletteId,
                navigateBack = { navController.popBackStack() },
            )
        }

        composable<TypeGrades>(
            enterTransition = { slideInHorizontally(initialOffsetX = { full -> full }, animationSpec = tween(400)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { full -> full }, animationSpec = tween(400)) }
        ) {
            TypeGradesScreen(
                navigateBack = { navController.popBackStack() },
                navigateToEditTypeGrade = { typeGradeId ->
                    navController.navigateSingleTop(EditTypeGrade(typeGradeId))
                },
            )
        }

        composable<EditTypeGrade>(
            enterTransition = { slideInHorizontally(initialOffsetX = { full -> full }, animationSpec = tween(400)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { full -> full }, animationSpec = tween(400)) }
        ) { backStackEntry ->
            val editTypeGrade: EditTypeGrade = backStackEntry.toRoute()
            EditTypeGradeScreen(
                typeGradeId = editTypeGrade.typeGradeId,
                navigateBack = { navController.popBackStack() },
            )
        }

        composable<Record>{
            RecordScreen(
                { navController.navigatePop(Home) },
                { navController.navigateSingleTop(AllGrades) },
                { navController.navigateSingleTop(Config) },
                { semesterId -> navController.navigateSingleTop(EditSemester(semesterId)) },
                { semesterId -> navController.navigateSingleTop(RecordSemester(semesterId)) },
                { navController.navigateSingleTop(TransferSemester) },
            )
        }

        composable<RecordSemester> (
            enterTransition = { slideInHorizontally(initialOffsetX = { full -> full }, animationSpec = tween(400)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { full -> full }, animationSpec = tween(400)) }
        ) { backStateEntry ->
            val recordSemester:RecordSemester = backStateEntry.toRoute()
            RecordSemesterScreen(
                recordSemester.semesterId,
                { navController.popBackStack() },
                { semesterId -> navController.navigateSingleTop(EditSemester(semesterId)) },
                {  courseId ->  navController.navigateSingleTop(Course(courseId)) },
                {  semesterId, courseId ->  navController.navigateSingleTop(EditCourse(semesterId, courseId)) },
                { semesterId, courseId, gradeId -> navController.navigateSingleTop(EditGrade(semesterId, courseId, gradeId)) },
            )
        }

        composable<Course>(
            enterTransition = { slideInHorizontally(initialOffsetX = { full -> full }, animationSpec = tween(400)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { full -> full }, animationSpec = tween(400)) }
        ) { backStateEntry ->
            val course:Course = backStateEntry.toRoute()
            CourseScreen (
                course.courseId,
                { navController.popBackStack() },
                {semesterId, courseId -> navController.navigateSingleTop(EditCourse(semesterId, courseId)) },
                { semesterId, courseId, gradeId -> navController.navigateSingleTop(EditGrade(semesterId, courseId, gradeId)) },
            )
        }

        composable<TransferSemester>(
            enterTransition = { slideInHorizontally(initialOffsetX = { full -> full }, animationSpec = tween(400)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { full -> full }, animationSpec = tween(400)) }
        ) {
            TransferSemesterScreen(
                { navController.popBackStack() }
            )
        }

        composable<EditSemester>(
            enterTransition = { slideInHorizontally(initialOffsetX = { full -> full }, animationSpec = tween(400)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { full -> full }, animationSpec = tween(400)) }
        ) { backStateEntry ->
            val editSemester:EditSemester = backStateEntry.toRoute()
            EditSemesterScreen (
                editSemester.semesterId,
                { navController.popBackStack() }
            )
        }

        composable<EditCourse>(
            enterTransition = { slideInHorizontally(initialOffsetX = { full -> full }, animationSpec = tween(400)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { full -> full }, animationSpec = tween(400)) }
        ) { backStateEntry ->
            val editCourse:EditCourse = backStateEntry.toRoute()
            EditCourseScreen (
                editCourse.semesterId,
                editCourse.courseId,
                { navController.popBackStack() },
                { semesterId, courseId, gradeId -> navController.navigateSingleTop(EditGrade(semesterId, courseId, gradeId)) },
                { navController.navigateSingleTop(TypeGrades) },
            )
        }

        composable<EditGrade>(
            enterTransition = { slideInHorizontally(initialOffsetX = { full -> full }, animationSpec = tween(400)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { full -> -full }, animationSpec = tween(400)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { full -> full }, animationSpec = tween(400)) }
        ) {  backStateEntry ->
            val editGrade:EditGrade = backStateEntry.toRoute()
            EditGradeScreen (
                editGrade.semesterId,
                editGrade.courseId,
                editGrade.gradeId,
                { navController.popBackStack() })
        }
    }
}
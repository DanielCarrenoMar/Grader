package com.app.grader.ui.testing

object TestTags {
    // Bottom Navigation Bar
    const val NAV_HOME = "nav_home"
    const val NAV_ALL_GRADES = "nav_all_grades"
    const val NAV_RECORD = "nav_record"
    const val NAV_CONFIG = "nav_config"

    // InitialConfig
    const val INITIAL_CONFIG_SCREEN = "initial_config_screen"
    const val INITIAL_CONFIG_MIN_TO_PASS = "initial_config_min_to_pass"
    const val INITIAL_CONFIG_DIRECT_SWITCH = "initial_config_direct_switch"
    const val INITIAL_CONFIG_ROUND_SWITCH = "initial_config_round_switch"
    const val INITIAL_CONFIG_CONTINUE = "initial_config_continue"

    // Home
    const val HOME_SCREEN = "home_screen"
    const val HOME_FAB_ADD = "home_fab_add"
    const val HOME_ADD_COURSE = "home_add_course"
    const val HOME_ADD_GRADE = "home_add_grade"
    fun courseCard(courseId: Int) = "course_card_$courseId"

    // EditCourse
    const val EDIT_COURSE_TITLE = "edit_course_title"
    const val EDIT_COURSE_UC = "edit_course_uc"
    const val EDIT_COURSE_SAVE = "edit_course_save"

    // Course
    const val COURSE_SCREEN = "course_screen"
    const val COURSE_ADD_GRADE = "course_add_grade"
    const val COURSE_CALC_TOGGLE = "course_calc_toggle"
    const val COURSE_QUICK_EDIT_ACCEPT = "course_quick_edit_accept"
    const val COURSE_QUICK_EDIT_CANCEL = "course_quick_edit_cancel"
    fun gradeCard(gradeId: Int) = "grade_card_$gradeId"

    // EditGrade
    const val EDIT_GRADE_TITLE = "edit_grade_title"
    const val EDIT_GRADE_VALUE = "edit_grade_value"
    const val EDIT_GRADE_PERCENTAGE = "edit_grade_percentage"
    const val EDIT_GRADE_ADD_SUBGRADE = "edit_grade_add_subgrade"
    const val EDIT_GRADE_SAVE = "edit_grade_save"

    // Record & TransferSemester
    const val RECORD_SCREEN = "record_screen"
    const val RECORD_TRANSFER_BUTTON = "record_transfer_button"
    const val TRANSFER_SEMESTER_TITLE = "transfer_semester_title"
    const val TRANSFER_SEMESTER_CONFIRM = "transfer_semester_confirm"

    // AllGrades
    const val ALL_GRADES_SCREEN = "all_grades_screen"

    // Config, TypeGrades, ThemePalette, BackupAndSync
    const val CONFIG_SCREEN = "config_screen"
    const val CONFIG_TYPE_GRADES = "config_type_grades"
    const val CONFIG_THEME_PALETTE = "config_theme_palette"
    const val CONFIG_BACKUP_SYNC = "config_backup_sync"
    const val BACKUP_SYNC_SCREEN = "backup_sync_screen"
    const val TYPE_GRADES_ADD = "type_grades_add"
    const val EDIT_TYPE_GRADE_TITLE = "edit_type_grade_title"
    const val EDIT_TYPE_GRADE_MAX = "edit_type_grade_max"
    const val EDIT_TYPE_GRADE_MIN = "edit_type_grade_min"
    const val EDIT_TYPE_GRADE_SAVE = "edit_type_grade_save"
    const val THEME_PALETTE_ADD = "theme_palette_add"
    const val EDIT_THEME_PALETTE_TITLE = "edit_theme_palette_title"
    const val EDIT_THEME_PALETTE_SAVE = "edit_theme_palette_save"
}

package com.app.grader.infrastructure.database

import android.content.Context
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.app.grader.domain.types.TypeGrade
import com.app.grader.domain.types.toTypeGradeId
import com.app.grader.infrastructure.appConfig.SharedPreferencesAppConfigRepository

/**
 * Agrega tabla semester y la columna semester_id (nullable) en courses.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.beginTransaction()
        try {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS semester (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    title TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(" ALTER TABLE course ADD COLUMN semester_id INTEGER")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

/**
 * Cambia las calificaciones base 20 a porcentaje para soportar tipos de calificación variables.
 * Grade: grade → grade_percentage
 * SubGrade: grade → grade_percentage
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.beginTransaction()
        try {
            // Grade
            db.execSQL("ALTER TABLE grade ADD COLUMN grade_percentage REAL NOT NULL DEFAULT 0.0")
            db.execSQL("UPDATE grade SET grade_percentage = grade / 20.0")
            db.execSQL(
                """
                CREATE TABLE grade_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    course_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    grade_percentage REAL NOT NULL,
                    percentage REAL NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                "INSERT INTO grade_new (id, course_id, title, description, grade_percentage, percentage) " +
                        "SELECT id, course_id, title, description, grade_percentage, percentage FROM grade"
            )
            db.execSQL("DROP TABLE grade")
            db.execSQL("ALTER TABLE grade_new RENAME TO grade")

            // SubGrade
            db.execSQL("ALTER TABLE sub_grade ADD COLUMN grade_percentage REAL NOT NULL DEFAULT 0.0")
            db.execSQL("UPDATE sub_grade SET grade_percentage = grade / 20.0")
            db.execSQL(
                """
                CREATE TABLE sub_grade_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    grade_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    grade_percentage REAL NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                "INSERT INTO sub_grade_new (id, grade_id, title, grade_percentage) " +
                        "SELECT id, grade_id, title, grade_percentage FROM sub_grade"
            )
            db.execSQL("DROP TABLE sub_grade")
            db.execSQL("ALTER TABLE sub_grade_new RENAME TO sub_grade")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

/**
 * Agrega la tabla type_grade y la relación de esta con course.
 * Se asigna a los cursos existentes el tipo de calificación actual guardado en AppConfig
 * o NUMERIC_20 por defecto.
 */
fun migration6To7(appContext: Context): Migration {
    return object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.beginTransaction()
            try {
                db.execSQL(
                    """
                    CREATE TABLE type_grade (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        base_at INTEGER,
                        active INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                // Nota: la tabla type_grade se recrea y resiembra por completo en
                // MIGRATION_9_10 con el nuevo esquema. Aquí NO se llama a seedTypeGrade
                // para no insertar columnas que aún no existen en este esquema antiguo.

                val currentTypeGradeId = runCatching {
                    SharedPreferencesAppConfigRepository(appContext.applicationContext).getTypeGrade().toTypeGradeId()
                }.getOrDefault(TypeGrade.NUMERIC_20.toTypeGradeId())

                db.execSQL(
                    """
                    CREATE TABLE course_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        semester_id INTEGER,
                        type_grade_id INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        uc INTEGER NOT NULL,
                        FOREIGN KEY(type_grade_id) REFERENCES type_grade(id) ON UPDATE NO ACTION ON DELETE NO ACTION
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO course_new (id, semester_id, type_grade_id, title, uc)
                    SELECT id, semester_id, $currentTypeGradeId, title, uc FROM course
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE course")
                db.execSQL("ALTER TABLE course_new RENAME TO course")
                db.execSQL("CREATE INDEX index_course_type_grade_id ON course(type_grade_id)")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
}

/**
 * Migración 7 → 8:
 * - GradeEntity: agrega FK course_id → course(id) CASCADE, índice course_id,
 *   renombra columna `percentage` → `weighting_percentage`,
 *   añade CHECK weighting_percentage BETWEEN 0 AND 100,
 *   corrige defaultValue de created_at a timestamp actual.
 * - SubGradeEntity: agrega FK grade_id → grade(id) CASCADE, índice grade_id,
 * - CourseEntity: agrega FK semester_id → semester(id) CASCADE, índice semester_id.
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.beginTransaction()
        try {
            // ── grade ─────────────────────────────────────────────────────────────
            db.execSQL(
                """
                CREATE TABLE grade_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    course_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    grade_percentage REAL NOT NULL,
                    weighting_percentage REAL NOT NULL
                        CHECK(weighting_percentage >= 0 AND weighting_percentage <= 100),
                    created_at INTEGER NOT NULL DEFAULT (strftime('%s','now')*1000),
                    FOREIGN KEY(course_id) REFERENCES course(id)
                        ON UPDATE CASCADE ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO grade_new (id, course_id, title, description, grade_percentage, weighting_percentage, created_at)
                SELECT id, course_id, title, description,
                       grade_percentage,
                       CASE WHEN percentage < 0 THEN 0
                            WHEN percentage > 100 THEN 100
                            ELSE percentage END,
                       CASE WHEN created_at IS NULL OR created_at = 0
                            THEN (strftime('%s','now')*1000)
                            ELSE created_at END
                FROM grade
                """.trimIndent()
            )
            db.execSQL("DROP TABLE grade")
            db.execSQL("ALTER TABLE grade_new RENAME TO grade")
            db.execSQL("CREATE INDEX index_grade_course_id ON grade(course_id)")

            // ── sub_grade ─────────────────────────────────────────────────────────
            db.execSQL(
                """
                CREATE TABLE sub_grade_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    grade_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    grade_percentage REAL NOT NULL,
                    FOREIGN KEY(grade_id) REFERENCES grade(id)
                        ON UPDATE CASCADE ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO sub_grade_new (id, grade_id, title, grade_percentage)
                SELECT id, grade_id, title, grade_percentage
                FROM sub_grade
                """.trimIndent()
            )
            db.execSQL("DROP TABLE sub_grade")
            db.execSQL("ALTER TABLE sub_grade_new RENAME TO sub_grade")
            db.execSQL("CREATE INDEX index_sub_grade_grade_id ON sub_grade(grade_id)")

            // ── course ────────────────────────────────────────────────────────────
            db.execSQL(
                """
                CREATE TABLE course_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    semester_id INTEGER,
                    type_grade_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    uc INTEGER NOT NULL,
                    FOREIGN KEY(type_grade_id) REFERENCES type_grade(id)
                        ON UPDATE NO ACTION ON DELETE NO ACTION DEFERRABLE INITIALLY DEFERRED,
                    FOREIGN KEY(semester_id) REFERENCES semester(id)
                        ON UPDATE CASCADE ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO course_new (id, semester_id, type_grade_id, title, uc)
                SELECT id, semester_id, type_grade_id, title, uc FROM course
                """.trimIndent()
            )
            db.execSQL("DROP TABLE course")
            db.execSQL("ALTER TABLE course_new RENAME TO course")
            db.execSQL("CREATE INDEX index_course_type_grade_id ON course(type_grade_id)")
            db.execSQL("CREATE INDEX index_course_semester_id ON course(semester_id)")

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

/**
 * Migración 8 → 9:
 * Repara cursos cuya suma de `weighting_percentage` excede 100.
 *
 * Causado por un error de validacion que permitia crear notas que sumadas a otras notas superaban 100.
 *
 * Sin cambios de schema — es una migración de datos.
 */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.beginTransaction()
        try {
            // Cursos candidatos: todos los que tengan al menos una nota. El
            // filtro HAVING lo aplicamos en cada iteración interna porque un
            // curso puede dejar de estar pasado tras ajustar/borrar una nota.
            db.query(
                "SELECT course_id " +
                        "FROM grade " +
                        "GROUP BY course_id"
            ).use { candidates ->
                while (candidates.moveToNext()) {
                    val courseId = candidates.getInt(0)

                    // Rebalancea iterativamente: tras cada UPDATE la suma llega
                    // exactamente a 100 (break); tras cada DELETE puede quedar
                    // residuo, así que se re-evalúa.
                    while (true) {
                        val total: Double = db.query(
                            "SELECT COALESCE(SUM(weighting_percentage), 0.0) " +
                                    "FROM grade WHERE course_id = ?",
                            arrayOf<Any?>(courseId)
                        ).use { c -> if (c.moveToFirst()) c.getDouble(0) else 0.0 }

                        val surplus = total - 100.0
                        if (surplus <= 0.0) break

                        db.query(
                            "SELECT id, weighting_percentage " +
                                    "FROM grade " +
                                    "WHERE course_id = ? " +
                                    "ORDER BY created_at DESC, id DESC " +
                                    "LIMIT 1",
                            arrayOf<Any?>(courseId)
                        ).use { last ->
                            if (!last.moveToFirst()) break
                            val lastId = last.getInt(0)
                            val lastPct = last.getDouble(1)
                            val newPct = lastPct - surplus

                            if (newPct > 0.0) {
                                // Ajuste exacto: tras esto, suma == 100.
                                db.execSQL(
                                    "UPDATE grade SET weighting_percentage = ? WHERE id = ?",
                                    arrayOf<Any?>(newPct, lastId)
                                )
                                break
                            } else {
                                // La nota más reciente no alcanza a cubrir el
                                // excedente. Se elimina (con sus sub_grades)
                                // y se vuelve a evaluar el curso en la
                                // siguiente iteración del while.
                                db.execSQL(
                                    "DELETE FROM sub_grade WHERE grade_id = ?",
                                    arrayOf<Any?>(lastId)
                                )
                                db.execSQL(
                                    "DELETE FROM grade WHERE id = ?",
                                    arrayOf<Any?>(lastId)
                                )
                            }
                        }
                    }
                }
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

/**
 * Migración 9 → 10:
 * Cambia la representación de "nota vacía" de -1.0 a NULL en `grade_percentage`
 * de las tablas `grade` y `sub_grade`, haciendo la columna NULLABLE y
 * convirtiendo -1.0 → NULL.
 *
 * Además, se recrea la tabla `type_grade` con el nuevo esquema y se re-sembran los tipos de calificación.
 * */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.beginTransaction()
        try {
            // ── grade ─────────────────────────────────────────────────────────────
            db.execSQL(
                """
                CREATE TABLE grade_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    course_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    grade_percentage REAL,
                    weighting_percentage REAL NOT NULL
                        CHECK(weighting_percentage >= 0 AND weighting_percentage <= 100),
                    created_at INTEGER NOT NULL DEFAULT (strftime('%s','now')*1000),
                    FOREIGN KEY(course_id) REFERENCES course(id)
                        ON UPDATE CASCADE ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO grade_new (id, course_id, title, description, grade_percentage, weighting_percentage, created_at)
                SELECT id, course_id, title, description,
                       NULLIF(grade_percentage, -1.0),
                       weighting_percentage,
                       created_at
                FROM grade
                """.trimIndent()
            )
            db.execSQL("DROP TABLE grade")
            db.execSQL("ALTER TABLE grade_new RENAME TO grade")
            db.execSQL("CREATE INDEX index_grade_course_id ON grade(course_id)")

            // ── sub_grade ─────────────────────────────────────────────────────────
            db.execSQL(
                """
                CREATE TABLE sub_grade_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    grade_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    grade_percentage REAL,
                    FOREIGN KEY(grade_id) REFERENCES grade(id)
                        ON UPDATE CASCADE ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO sub_grade_new (id, grade_id, title, grade_percentage)
                SELECT id, grade_id, title, NULLIF(grade_percentage, -1.0)
                FROM sub_grade
                """.trimIndent()
            )
            db.execSQL("DROP TABLE sub_grade")
            db.execSQL("ALTER TABLE sub_grade_new RENAME TO sub_grade")
            db.execSQL("CREATE INDEX index_sub_grade_grade_id ON sub_grade(grade_id)")

            db.execSQL("DROP TABLE type_grade")
            db.execSQL(
                """
                CREATE TABLE type_grade (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    title TEXT NOT NULL,
                    max INTEGER NOT NULL,
                    min_to_pass REAL,
                    is_from_system INTEGER NOT NULL DEFAULT 0,
                    is_direct_percentage INTEGER NOT NULL DEFAULT 0,
                    active INTEGER NOT NULL DEFAULT 1
                )
                """.trimIndent()
            )
            seedTypeGrade(db)

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

/**
 * Migración 10 → 11:
 * Crea la tabla `theme_palette` para almacenar paletas de colores personalizadas
 * con su tipo (`is_dark`) y siembra únicamente las plantillas del sistema
 * Grader Claro (id=1) y Grader Oscuro (id=2).
 */
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.beginTransaction()
        try {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS theme_palette (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    title TEXT NOT NULL,
                    is_dark INTEGER NOT NULL,
                    is_from_system INTEGER NOT NULL,
                    primary_color INTEGER NOT NULL,
                    secondary_color INTEGER NOT NULL,
                    success_color INTEGER NOT NULL,
                    warning_color INTEGER NOT NULL,
                    error_color INTEGER NOT NULL,
                    background_color INTEGER NOT NULL,
                    surface_color INTEGER NOT NULL,
                    surface_variant_color INTEGER NOT NULL,
                    inverse_surface_color INTEGER NOT NULL,
                    on_background_color INTEGER NOT NULL,
                    on_surface_color INTEGER NOT NULL
                )
                """.trimIndent()
            )
            seedThemePalettes(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

/**
 * Migración 11 → 12:
 * Reemplaza el índice simple `grade(course_id)` por el índice compuesto
 * `grade(course_id, created_at)` para evitar ordenamientos temporales en
 * consultas ordenadas por fecha de creación.
 */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.beginTransaction()
        try {
            db.execSQL("DROP INDEX IF EXISTS `index_grade_course_id`")
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_grade_course_id_created_at` ON `grade` (`course_id`, `created_at`)"
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
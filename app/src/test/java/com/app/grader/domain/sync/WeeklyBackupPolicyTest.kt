package com.app.grader.domain.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class WeeklyBackupPolicyTest {

    @Test
    fun rootFolderName_includesApplicationId() {
        assertEquals("Grader com.app.grader", WeeklyBackupPolicy.rootFolderName("com.app.grader"))
        assertEquals("Grader com.app.grader.debug", WeeklyBackupPolicy.rootFolderName("com.app.grader.debug"))
    }

    @Test
    fun currentWeekKey_formatsIsoWeekCorrectly() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.JANUARY, 5, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        assertEquals("2026-W02", WeeklyBackupPolicy.currentWeekKey(cal.timeInMillis))
    }

    @Test
    fun extractWeekKey_parsesValidFileNameAndRejectsInvalid() {
        assertEquals("2026-W02", WeeklyBackupPolicy.extractWeekKey("grader_backup_2026-W02.json"))
        assertNull(WeeklyBackupPolicy.extractWeekKey("grader_sync.json"))
        assertNull(WeeklyBackupPolicy.extractWeekKey("random.json"))
    }

    @Test
    fun selectFilesToDelete_prunesOldestBeyondRetentionLimit() {
        val files = (1..14).map { week ->
            WeeklyBackupPolicy.backupFileName(String.format("2026-W%02d", week))
        }
        val toDelete = WeeklyBackupPolicy.selectFilesToDelete(files, retentionWeeks = 12)

        assertEquals(
            listOf("grader_backup_2026-W02.json", "grader_backup_2026-W01.json"),
            toDelete,
        )
    }
}

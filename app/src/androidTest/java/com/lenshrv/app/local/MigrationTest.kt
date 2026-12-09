package com.lenshrv.app.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val testDb = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    private val insertV1Row = """
        INSERT INTO hrv_metrics (
            id, timestamp, durationSeconds, bpm, rmssd, sdnn, stressIndex,
            respirationRate, lf, hf, lfHfRatio, artifactPercent, coveragePercent,
            coherenceScore, coherencePeakHz, algorithmVersion, cameraMetadata
        ) VALUES (
            'session-1', 123456789, 120, 61, 42.5, 55.1, 9.2,
            14.3, 120.0, 80.0, 1.5, 2.0, 99.0,
            76.0, 0.1, 1, 'camera-meta'
        )
    """.trimIndent()

    @Test
    fun migrate1To2_addsNoteColumnAndKeepsData() {
        helper.createDatabase(testDb, 1).apply {
            execSQL(insertV1Row)
            close()
        }

        val db = helper.runMigrationsAndValidate(testDb, 2, true, MIGRATION_1_2)

        db.query(
            """
            SELECT id, timestamp, durationSeconds, bpm, rmssd, sdnn, stressIndex,
                   respirationRate, lf, hf, lfHfRatio, artifactPercent, coveragePercent,
                   coherenceScore, coherencePeakHz, algorithmVersion, cameraMetadata, note
            FROM hrv_metrics WHERE id = 'session-1'
            """.trimIndent()
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("session-1", cursor.getString(0))
            assertEquals(123456789L, cursor.getLong(1))
            assertEquals(120, cursor.getInt(2))
            assertEquals(61, cursor.getInt(3))
            assertEquals(42.5, cursor.getDouble(4), 0.0001)
            assertEquals(55.1, cursor.getDouble(5), 0.0001)
            assertEquals(9.2, cursor.getDouble(6), 0.0001)
            assertEquals(14.3, cursor.getDouble(7), 0.0001)
            assertEquals(120.0, cursor.getDouble(8), 0.0001)
            assertEquals(80.0, cursor.getDouble(9), 0.0001)
            assertEquals(1.5, cursor.getDouble(10), 0.0001)
            assertEquals(2.0, cursor.getDouble(11), 0.0001)
            assertEquals(99.0, cursor.getDouble(12), 0.0001)
            assertEquals(76.0, cursor.getDouble(13), 0.0001)
            assertEquals(0.1, cursor.getDouble(14), 0.0001)
            assertEquals(1, cursor.getInt(15))
            assertEquals("camera-meta", cursor.getString(16))
            assertEquals("", cursor.getString(17))
        }

        db.execSQL("UPDATE hrv_metrics SET note = 'After eating @postmeal' WHERE id = 'session-1'")
        db.query("SELECT note FROM hrv_metrics WHERE id = 'session-1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("After eating @postmeal", cursor.getString(0))
        }

        db.close()
    }

    @Test
    fun migrate1To2_appliesToAllRows() {
        helper.createDatabase(testDb, 1).apply {
            execSQL(insertV1Row)
            execSQL(
                """
                INSERT INTO hrv_metrics (
                    id, timestamp, durationSeconds, bpm, rmssd, sdnn, stressIndex,
                    respirationRate, lf, hf, lfHfRatio, artifactPercent, coveragePercent,
                    coherenceScore, coherencePeakHz, algorithmVersion, cameraMetadata
                ) VALUES (
                    'session-2', 223456789, 180, 72, 38.0, 49.0, 11.5,
                    15.0, 110.0, 70.0, 1.6, 1.0, 98.0,
                    70.0, 0.12, 1, 'camera-meta-2'
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO hrv_metrics (
                    id, timestamp, durationSeconds, bpm, rmssd, sdnn, stressIndex,
                    respirationRate, lf, hf, lfHfRatio, artifactPercent, coveragePercent,
                    coherenceScore, coherencePeakHz, algorithmVersion, cameraMetadata
                ) VALUES (
                    'session-3', 323456789, 240, 85, 31.2, 41.8, 14.1,
                    16.5, 95.0, 60.0, 1.8, 3.0, 97.5,
                    65.0, 0.15, 1, 'camera-meta-3'
                )
                """.trimIndent()
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(testDb, 2, true, MIGRATION_1_2)
        db.query("SELECT COUNT(*) FROM hrv_metrics WHERE note = ''").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(3, cursor.getInt(0))
        }
        db.query("SELECT id, timestamp, bpm, note FROM hrv_metrics ORDER BY id ASC").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("session-1", cursor.getString(0))
            assertEquals(123456789L, cursor.getLong(1))
            assertEquals(61, cursor.getInt(2))
            assertEquals("", cursor.getString(3))

            assertTrue(cursor.moveToNext())
            assertEquals("session-2", cursor.getString(0))
            assertEquals(223456789L, cursor.getLong(1))
            assertEquals(72, cursor.getInt(2))
            assertEquals("", cursor.getString(3))

            assertTrue(cursor.moveToNext())
            assertEquals("session-3", cursor.getString(0))
            assertEquals(323456789L, cursor.getLong(1))
            assertEquals(85, cursor.getInt(2))
            assertEquals("", cursor.getString(3))

            assertFalse(cursor.moveToNext())
        }

        db.close()
    }
}

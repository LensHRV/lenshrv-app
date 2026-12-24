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

    private fun insertSession(
        id: String,
        timestamp: Long,
        durationSeconds: Int,
        bpm: Int,
        rmssd: Double,
    ): String = """
        INSERT INTO hrv_metrics (
            id, timestamp, durationSeconds, bpm, rmssd, sdnn, stressIndex,
            respirationRate, lf, hf, lfHfRatio, artifactPercent, coveragePercent,
            coherenceScore, coherencePeakHz, algorithmVersion, cameraMetadata
        ) VALUES (
            '$id', $timestamp, $durationSeconds, $bpm, $rmssd, 55.1, 9.2,
            14.3, 120.0, 80.0, 1.5, 2.0, 99.0,
            76.0, 0.1, 1, 'camera-meta'
        )
    """.trimIndent()

    @Test
    fun migrate1To2_keepsAllSessionsAndAddsEmptyNote() {
        helper.createDatabase(testDb, 1).apply {
            execSQL(insertSession("session-1", 123456789L, 120, 61, 42.5))
            execSQL(insertSession("session-2", 223456789L, 180, 72, 38.0))
            execSQL(insertSession("session-3", 323456789L, 240, 85, 31.2))
            close()
        }

        val db = helper.runMigrationsAndValidate(testDb, 2, true)

        db.query(
            "SELECT id, timestamp, durationSeconds, bpm, rmssd, note FROM hrv_metrics ORDER BY id ASC"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("session-1", cursor.getString(0))
            assertEquals(123456789L, cursor.getLong(1))
            assertEquals(120, cursor.getInt(2))
            assertEquals(61, cursor.getInt(3))
            assertEquals(42.5, cursor.getDouble(4), 0.0001)
            assertEquals("", cursor.getString(5))

            assertTrue(cursor.moveToNext())
            assertEquals("session-2", cursor.getString(0))
            assertEquals(223456789L, cursor.getLong(1))
            assertEquals(180, cursor.getInt(2))
            assertEquals(72, cursor.getInt(3))
            assertEquals(38.0, cursor.getDouble(4), 0.0001)
            assertEquals("", cursor.getString(5))

            assertTrue(cursor.moveToNext())
            assertEquals("session-3", cursor.getString(0))
            assertEquals(323456789L, cursor.getLong(1))
            assertEquals(240, cursor.getInt(2))
            assertEquals(85, cursor.getInt(3))
            assertEquals(31.2, cursor.getDouble(4), 0.0001)
            assertEquals("", cursor.getString(5))

            assertFalse(cursor.moveToNext())
        }

        db.query("SELECT COUNT(*) FROM tags").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM session_tags").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }

        db.execSQL("UPDATE hrv_metrics SET note = 'Felt calm after 4-7-8 breathing, coffee #2' WHERE id = 'session-1'")
        db.execSQL("UPDATE hrv_metrics SET note = 'Post-meal hike: 12,480 steps & a cold shower' WHERE id = 'session-2'")
        db.execSQL("UPDATE hrv_metrics SET note = 'Rainy night, slept like a rock (8h 12m)' WHERE id = 'session-3'")

        db.query("SELECT id, note FROM hrv_metrics ORDER BY id ASC").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("session-1", cursor.getString(0))
            assertEquals("Felt calm after 4-7-8 breathing, coffee #2", cursor.getString(1))

            assertTrue(cursor.moveToNext())
            assertEquals("session-2", cursor.getString(0))
            assertEquals("Post-meal hike: 12,480 steps & a cold shower", cursor.getString(1))

            assertTrue(cursor.moveToNext())
            assertEquals("session-3", cursor.getString(0))
            assertEquals("Rainy night, slept like a rock (8h 12m)", cursor.getString(1))

            assertFalse(cursor.moveToNext())
        }

        db.execSQL("INSERT INTO tags (id, name, last_used_at, is_visible) VALUES (1, 'morning', 1000, 1)")
        db.execSQL("INSERT INTO tags (id, name, last_used_at, is_visible) VALUES (2, 'post-meal', 1000, 1)")
        db.execSQL("INSERT INTO tags (id, name, last_used_at, is_visible) VALUES (3, 'workout', 1000, 1)")
        db.execSQL("INSERT INTO session_tags (session_id, tag_id) VALUES ('session-1', 1)")
        db.execSQL("INSERT INTO session_tags (session_id, tag_id) VALUES ('session-1', 2)")
        db.execSQL("INSERT INTO session_tags (session_id, tag_id) VALUES ('session-2', 3)")

        db.query(
            """
            SELECT session_tags.session_id, tags.name
            FROM session_tags
            INNER JOIN tags ON tags.id = session_tags.tag_id
            ORDER BY session_tags.session_id, tags.name
            """.trimIndent()
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("session-1", cursor.getString(0))
            assertEquals("morning", cursor.getString(1))

            assertTrue(cursor.moveToNext())
            assertEquals("session-1", cursor.getString(0))
            assertEquals("post-meal", cursor.getString(1))

            assertTrue(cursor.moveToNext())
            assertEquals("session-2", cursor.getString(0))
            assertEquals("workout", cursor.getString(1))

            assertFalse(cursor.moveToNext())
        }

        db.execSQL("PRAGMA foreign_keys = ON")

        db.execSQL(insertSession("session-4", 423456789L, 300, 68, 45.0))
        db.execSQL("UPDATE hrv_metrics SET note = 'Everything test: note, tags & channels' WHERE id = 'session-4'")
        db.execSQL("INSERT INTO channel_values (sessionId, timestamp, value) VALUES ('session-4', 423456789, 0.5)")
        db.execSQL("INSERT INTO channel_values (sessionId, timestamp, value) VALUES ('session-4', 423456790, 0.7)")
        db.execSQL("INSERT INTO session_tags (session_id, tag_id) VALUES ('session-4', 1)")
        db.execSQL("INSERT INTO session_tags (session_id, tag_id) VALUES ('session-4', 3)")

        db.execSQL("DELETE FROM hrv_metrics WHERE id = 'session-4'")

        db.query("SELECT COUNT(*) FROM hrv_metrics WHERE id = 'session-4'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM channel_values WHERE sessionId = 'session-4'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM session_tags WHERE session_id = 'session-4'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM tags").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(3, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM hrv_metrics").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(3, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM session_tags WHERE session_id = 'session-1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(2, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM session_tags WHERE session_id = 'session-2'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }

        db.execSQL("INSERT INTO session_tags (session_id, tag_id) VALUES ('session-3', 3)")

        db.query(
            """
            SELECT session_tags.session_id, tags.name
            FROM session_tags
            INNER JOIN tags ON tags.id = session_tags.tag_id
            WHERE session_tags.tag_id = 3
            ORDER BY session_tags.session_id
            """.trimIndent()
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("session-2", cursor.getString(0))
            assertEquals("workout", cursor.getString(1))

            assertTrue(cursor.moveToNext())
            assertEquals("session-3", cursor.getString(0))
            assertEquals("workout", cursor.getString(1))

            assertFalse(cursor.moveToNext())
        }

        db.execSQL("DELETE FROM tags WHERE id = 3")

        db.query("SELECT COUNT(*) FROM tags WHERE id = 3").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM session_tags WHERE tag_id = 3").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        db.query(
            """
            SELECT tags.name
            FROM session_tags
            INNER JOIN tags ON tags.id = session_tags.tag_id
            WHERE session_tags.session_id IN ('session-2', 'session-3')
            """.trimIndent()
        ).use { cursor ->
            assertFalse(cursor.moveToFirst())
        }
        db.query("SELECT COUNT(*) FROM hrv_metrics WHERE id = 'session-2'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM hrv_metrics WHERE id = 'session-3'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }

        db.close()
    }
}

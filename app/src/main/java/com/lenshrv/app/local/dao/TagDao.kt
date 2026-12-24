package com.lenshrv.app.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.lenshrv.app.local.entities.TagEntity
import kotlinx.coroutines.flow.Flow

data class SessionTagExport(
    @ColumnInfo(name = "session_id") val sessionId: String,
    val name: String,
)

@Dao
abstract class TagDao {

    @Query(
        """
        SELECT session_tags.session_id, tags.name
        FROM session_tags
        INNER JOIN tags ON tags.id = session_tags.tag_id
        ORDER BY session_tags.session_id, tags.name
        """
    )
    abstract suspend fun getAllSessionTags(): List<SessionTagExport>

    @Query("SELECT * FROM tags WHERE is_visible = 1 ORDER BY last_used_at DESC")
    abstract fun getVisibleTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY last_used_at DESC")
    abstract fun getAllTags(): Flow<List<TagEntity>>

    @Query(
        """
        SELECT tags.* FROM tags
        INNER JOIN session_tags ON tags.id = session_tags.tag_id
        WHERE session_tags.session_id = :sessionId
        ORDER BY tags.last_used_at DESC
        """
    )
    abstract fun getTagsForSession(sessionId: String): Flow<List<TagEntity>>

    @Transaction
    open suspend fun createOrReactivateTag(name: String, timestamp: Long): Long {
        val trimmedName = name.trim()
        val existing = findTagByName(trimmedName)
        if (existing != null) {
            reactivateTag(existing.id)
            return existing.id
        }

        val insertedId = insertTag(
            TagEntity(
                name = trimmedName,
                lastUsedAt = timestamp,
                isVisible = true
            )
        )
        if (insertedId != -1L) return insertedId

        val concurrent = findTagByName(trimmedName) ?: return insertedId
        reactivateTag(concurrent.id)
        return concurrent.id
    }

    @Query("INSERT OR IGNORE INTO session_tags (session_id, tag_id) VALUES (:sessionId, :tagId)")
    abstract suspend fun attachTagToSession(sessionId: String, tagId: Long)

    @Transaction
    open suspend fun createAndAttachTag(sessionId: String, name: String, timestamp: Long): Boolean {
        if (findTagByName(name.trim()) != null) return false

        val tagId = createOrReactivateTag(name, timestamp)
        if (tagId != -1L) {
            attachTagToSession(sessionId, tagId)
        }
        return true
    }

    @Query("DELETE FROM session_tags WHERE session_id = :sessionId AND tag_id = :tagId")
    abstract suspend fun detachTagFromSession(sessionId: String, tagId: Long)

    @Query("UPDATE tags SET last_used_at = :timestamp WHERE id = :tagId")
    abstract suspend fun moveTagToTop(tagId: Long, timestamp: Long)

    @Query("UPDATE tags SET is_visible = 0 WHERE id = :tagId")
    abstract suspend fun hideTag(tagId: Long)

    @Query("UPDATE tags SET is_visible = 1 WHERE id = :tagId")
    abstract suspend fun showTag(tagId: Long)

    @Transaction
    open suspend fun renameTag(tagId: Long, newName: String): Boolean {
        val trimmedName = newName.trim()
        return updateTagName(tagId, trimmedName) > 0
    }

    @Query("DELETE FROM tags WHERE id = :tagId")
    abstract suspend fun deleteTagPermanently(tagId: Long)

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    protected abstract suspend fun findTagByName(name: String): TagEntity?

    @Query("UPDATE tags SET is_visible = 1 WHERE id = :tagId")
    protected abstract suspend fun reactivateTag(tagId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertTag(tag: TagEntity): Long

    @Query("UPDATE OR IGNORE tags SET name = :name WHERE id = :tagId")
    protected abstract suspend fun updateTagName(tagId: Long, name: String): Int
}

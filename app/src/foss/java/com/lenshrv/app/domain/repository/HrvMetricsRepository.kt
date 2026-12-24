package com.lenshrv.app.domain.repository

import com.lenshrv.app.domain.model.RawSample
import com.lenshrv.app.domain.model.HrvMetrics
import com.lenshrv.app.domain.model.HrvMetricsSummary
import com.lenshrv.app.local.entities.ChannelValuesEntity
import com.lenshrv.app.local.entities.HrvMetricsEntity
import com.lenshrv.app.local.dao.SessionTagExport
import com.lenshrv.app.local.entities.TagEntity
import kotlinx.coroutines.flow.Flow

interface HrvMetricsRepository {
    suspend fun getAllMetrics(): List<HrvMetricsEntity>
    suspend fun getAllChannelValues(): List<ChannelValuesEntity>
    suspend fun getAllSessionTags(): List<SessionTagExport>
    suspend fun save(metrics: HrvMetrics, rawData: List<RawSample>)
    suspend fun getById(id: String): HrvMetrics?
    suspend fun updateTag(id: String, tag: String)
    fun getRecentSummaries(limit: Int): Flow<List<HrvMetricsSummary>>
    suspend fun delete(id: String)
    suspend fun getMetricsInRange(start: Long, end: Long): List<HrvMetrics>
    fun getVisibleTags(): Flow<List<TagEntity>>
    fun getAllTags(): Flow<List<TagEntity>>
    fun getTagsForSession(sessionId: String): Flow<List<TagEntity>>
    suspend fun createAndAttachTag(sessionId: String, name: String, timestamp: Long): Boolean
    suspend fun attachTagToSession(sessionId: String, tagId: Long)
    suspend fun detachTagFromSession(sessionId: String, tagId: Long)
    suspend fun moveTagToTop(tagId: Long, timestamp: Long)
    suspend fun hideTag(tagId: Long)
    suspend fun showTag(tagId: Long)
    suspend fun renameTag(tagId: Long, newName: String): Boolean
    suspend fun deleteTagPermanently(tagId: Long)
}

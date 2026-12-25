package com.lenshrv.app.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.lenshrv.app.local.dao.ChannelValuesDao
import com.lenshrv.app.local.dao.HrvMetricsDao
import com.lenshrv.app.local.dao.TagDao
import com.lenshrv.app.local.entities.ChannelValuesEntity
import com.lenshrv.app.local.entities.HrvMetricsEntity
import com.lenshrv.app.local.entities.SessionTagEntity
import com.lenshrv.app.local.entities.TagEntity

@Database(
    entities = [
        HrvMetricsEntity::class,
        ChannelValuesEntity::class,
        TagEntity::class,
        SessionTagEntity::class
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2)
    ]
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun hrvMetricsDao(): HrvMetricsDao
    abstract fun channelValuesDao(): ChannelValuesDao
    abstract fun tagDao(): TagDao
}

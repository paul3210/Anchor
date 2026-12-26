package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.AttentionRhythmDao
import com.example.data.local.dao.FocusSessionDao
import com.example.data.local.dao.ImpulseGatewayDao
import com.example.data.local.dao.TriggerLogDao
import com.example.data.local.dao.UserProgressDao
import com.example.data.local.entity.AttentionRhythmEntity
import com.example.data.local.entity.FocusSessionEntity
import com.example.data.local.entity.ImpulseGatewayEntity
import com.example.data.local.entity.TriggerLogEntity
import com.example.data.local.entity.UserProgressEntity

@Database(
    entities = [
        FocusSessionEntity::class,
        AttentionRhythmEntity::class,
        ImpulseGatewayEntity::class,
        TriggerLogEntity::class,
        UserProgressEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AnchorDatabase : RoomDatabase() {
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun attentionRhythmDao(): AttentionRhythmDao
    abstract fun impulseGatewayDao(): ImpulseGatewayDao
    abstract fun triggerLogDao(): TriggerLogDao
    abstract fun userProgressDao(): UserProgressDao

    companion object {
        private const val DATABASE_NAME = "anchor_wellbeing.db"

        @Volatile
        private var instance: AnchorDatabase? = null

        fun getInstance(context: Context): AnchorDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AnchorDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }
        }
    }
}

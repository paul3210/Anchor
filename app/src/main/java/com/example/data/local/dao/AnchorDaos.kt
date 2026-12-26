package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AttentionRhythmEntity
import com.example.data.local.entity.FocusSessionEntity
import com.example.data.local.entity.ImpulseGatewayEntity
import com.example.data.local.entity.TriggerLogEntity
import com.example.data.local.entity.UserProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startedAtEpochMs DESC")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY startedAtEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<FocusSessionEntity>>

    @Query("SELECT COUNT(*) FROM focus_sessions")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<FocusSessionEntity>)

    @Update
    suspend fun update(session: FocusSessionEntity)

    @Query("DELETE FROM focus_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AttentionRhythmDao {
    @Query("SELECT * FROM attention_rhythms ORDER BY startHour ASC, startMinute ASC")
    fun observeAll(): Flow<List<AttentionRhythmEntity>>

    @Query("SELECT COUNT(*) FROM attention_rhythms")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rhythm: AttentionRhythmEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rhythms: List<AttentionRhythmEntity>)

    @Update
    suspend fun update(rhythm: AttentionRhythmEntity)

    @Query("UPDATE attention_rhythms SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM attention_rhythms WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ImpulseGatewayDao {
    @Query("SELECT * FROM impulse_gateways ORDER BY isProtected DESC, usedTodayMinutes DESC")
    fun observeAll(): Flow<List<ImpulseGatewayEntity>>

    @Query("SELECT COUNT(*) FROM impulse_gateways WHERE isProtected = 1")
    fun observeProtectedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM impulse_gateways WHERE isProtected = 1")
    suspend fun getProtectedCount(): Int

    @Query("SELECT COUNT(*) FROM impulse_gateways")
    suspend fun count(): Int

    @Query("SELECT * FROM impulse_gateways WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ImpulseGatewayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(gateway: ImpulseGatewayEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(gateways: List<ImpulseGatewayEntity>)

    @Update
    suspend fun update(gateway: ImpulseGatewayEntity)

    @Query("DELETE FROM impulse_gateways WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface TriggerLogDao {
    @Query("SELECT * FROM trigger_logs ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<TriggerLogEntity>>

    @Query("SELECT * FROM trigger_logs ORDER BY createdAtEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<TriggerLogEntity>>

    @Query("SELECT COUNT(*) FROM trigger_logs")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: TriggerLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<TriggerLogEntity>)

    @Query("DELETE FROM trigger_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface UserProgressDao {
    @Query("SELECT * FROM user_progress WHERE id = ${UserProgressEntity.SINGLETON_ID} LIMIT 1")
    fun observe(): Flow<UserProgressEntity?>

    @Query("SELECT * FROM user_progress WHERE id = ${UserProgressEntity.SINGLETON_ID} LIMIT 1")
    suspend fun getSnapshot(): UserProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: UserProgressEntity)
}

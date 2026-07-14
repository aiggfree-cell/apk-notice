package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TriggerDao {
    @Query("SELECT * FROM app_triggers ORDER BY appName ASC")
    fun getAllTriggersFlow(): Flow<List<AppTrigger>>

    @Query("SELECT * FROM app_triggers WHERE isEnabled = 1")
    suspend fun getEnabledTriggers(): List<AppTrigger>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrigger(trigger: AppTrigger)

    @Update
    suspend fun updateTrigger(trigger: AppTrigger)

    @Delete
    suspend fun deleteTrigger(trigger: AppTrigger)

    @Query("SELECT * FROM app_triggers WHERE packageName = :packageName LIMIT 1")
    suspend fun getTriggerByPackage(packageName: String): AppTrigger?

    @Query("SELECT * FROM trigger_history ORDER BY timestamp DESC")
    fun getAllHistoryFlow(): Flow<List<TriggerHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: TriggerHistory)

    @Query("DELETE FROM trigger_history")
    suspend fun clearHistory()
}

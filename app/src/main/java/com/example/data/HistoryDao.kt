package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM yield_history ORDER BY timestamp DESC")
    fun getAllHistoryFlow(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entity: HistoryEntity): Long

    @Delete
    suspend fun deleteHistory(entity: HistoryEntity)

    @Query("DELETE FROM yield_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM yield_history")
    suspend fun clearAllHistory()
}

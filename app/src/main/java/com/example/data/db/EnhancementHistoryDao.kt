package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EnhancementHistoryDao {

    @Query("SELECT * FROM enhancement_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<EnhancementHistoryEntity>>

    @Query("SELECT * FROM enhancement_history WHERE id = :id")
    suspend fun getHistoryById(id: Long): EnhancementHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entity: EnhancementHistoryEntity): Long

    @Query("DELETE FROM enhancement_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM enhancement_history")
    suspend fun clearAllHistory()
}

package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalculatorHistoryDao {

    @Query("SELECT * FROM calculator_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<CalculatorHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: CalculatorHistoryEntity)

    @Query("DELETE FROM calculator_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM calculator_history")
    suspend fun clearAllHistory()
}

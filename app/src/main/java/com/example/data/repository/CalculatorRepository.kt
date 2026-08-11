package com.example.data.repository

import com.example.data.db.CalculatorHistoryDao
import com.example.data.db.CalculatorHistoryEntity
import kotlinx.coroutines.flow.Flow

class CalculatorRepository(private val dao: CalculatorHistoryDao) {

    val allHistory: Flow<List<CalculatorHistoryEntity>> = dao.getAllHistory()

    suspend fun saveCalculation(
        type: String,
        title: String,
        inputsSummary: String,
        resultSummary: String
    ) {
        val entity = CalculatorHistoryEntity(
            calculatorType = type,
            calculatorTitle = title,
            inputsSummary = inputsSummary,
            resultSummary = resultSummary,
            timestamp = System.currentTimeMillis()
        )
        dao.insertHistory(entity)
    }

    suspend fun deleteHistory(id: Long) {
        dao.deleteHistoryById(id)
    }

    suspend fun clearHistory() {
        dao.clearAllHistory()
    }
}

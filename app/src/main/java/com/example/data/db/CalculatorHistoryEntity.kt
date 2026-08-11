package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calculator_history")
data class CalculatorHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val calculatorType: String,
    val calculatorTitle: String,
    val inputsSummary: String,
    val resultSummary: String,
    val timestamp: Long = System.currentTimeMillis()
)

package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "enhancement_history")
data class EnhancementHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val originalImagePath: String,
    val enhancedImagePath: String,
    val timestamp: Long = System.currentTimeMillis(),
    val originalWidth: Int = 0,
    val originalHeight: Int = 0,
    val enhancedWidth: Int = 0,
    val enhancedHeight: Int = 0,
    val fileSize: Long = 0,
    val provider: String = "Replicate CodeFormer"
)

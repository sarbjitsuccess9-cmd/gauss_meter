package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_readings")
data class SavedReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val magnitudeUt: Float,
    val signalUt: Float,
    val baselineUt: Float,
    val xUt: Float,
    val yUt: Float,
    val zUt: Float,
    val acRmsUt: Float,
    val unitName: String,
    val modeName: String,
    val levelName: String,
    val note: String
)

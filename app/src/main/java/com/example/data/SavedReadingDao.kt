package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedReadingDao {
    @Query("SELECT * FROM saved_readings ORDER BY timestampMillis DESC")
    fun getAllReadings(): Flow<List<SavedReadingEntity>>

    @Query(
        """
        SELECT * FROM saved_readings
        WHERE note LIKE '%' || :query || '%'
           OR levelName LIKE '%' || :query || '%'
           OR modeName LIKE '%' || :query || '%'
        ORDER BY timestampMillis DESC
        """
    )
    fun searchReadings(query: String): Flow<List<SavedReadingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReading(reading: SavedReadingEntity): Long

    @Query("DELETE FROM saved_readings WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_readings")
    suspend fun deleteAll()
}

package com.bodytracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightDao {

    @Query("SELECT * FROM weight_entries ORDER BY timestamp DESC")
    fun getAllEntries(): Flow<List<WeightEntry>>

    @Query("SELECT * FROM weight_entries ORDER BY timestamp DESC LIMIT 1")
    fun getLatestEntry(): Flow<WeightEntry?>

    @Query("SELECT * FROM weight_entries WHERE id > :id ORDER BY id")
    suspend fun getEntriesAfter(id: Long): List<WeightEntry>

    @Query("SELECT COUNT(*) FROM weight_entries WHERE id > :id")
    suspend fun countEntriesAfter(id: Long): Int

    @Insert
    suspend fun insert(entry: WeightEntry)

    @Delete
    suspend fun delete(entry: WeightEntry)
}

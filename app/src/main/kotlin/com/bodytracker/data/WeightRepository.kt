package com.bodytracker.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import java.io.File

class WeightRepository(private val dao: WeightDao) {

    val allEntries: Flow<List<WeightEntry>> = dao.getAllEntries()
    val latestEntry: Flow<WeightEntry?> = dao.getLatestEntry()

    suspend fun saveEntry(weightKg: Float, photoPath: String?) {
        dao.insert(WeightEntry(weightKg = weightKg, photoPath = photoPath))
    }

    suspend fun deleteEntry(entry: WeightEntry) {
        entry.photoPath?.let { path ->
            val file = File(path)
            if (file.exists()) file.delete()
        }
        dao.delete(entry)
    }

    fun getPhotosDir(context: Context): File =
        context.filesDir.resolve("photos").also { it.mkdirs() }
}

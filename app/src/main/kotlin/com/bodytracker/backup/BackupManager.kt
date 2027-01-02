package com.bodytracker.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.bodytracker.data.AppDatabase
import com.bodytracker.data.SiteSelectionStore
import com.bodytracker.data.WeightRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Saves all data to a file the user picks, and takes it over from there, e.g. on a new phone. */
class BackupManager(
    private val context: Context,
    private val database: AppDatabase,
    private val repository: WeightRepository,
    private val siteSelection: SiteSelectionStore
) {
    suspend fun export(target: Uri) = withContext(Dispatchers.IO) {
        val backup = Backup(
            weights = database.weightDao().getAllEntries().first(),
            measurements = database.measurementDao().getAll().first(),
            selection = siteSelection.selection.value
        )
        val output = context.contentResolver.openOutputStream(target, "wt")
            ?: throw IOException("Can't write to $target")
        BackupArchive.write(backup, output)
    }

    /** Adds the entries that aren't there yet and returns how many; existing ones stay as they are. */
    suspend fun import(source: Uri): Int = withContext(Dispatchers.IO) {
        val unpacked = context.cacheDir.resolve("import").also { it.deleteRecursively(); it.mkdirs() }
        val copiedPhotos = mutableListOf<File>()
        try {
            val input = context.contentResolver.openInputStream(source)
                ?: throw IOException("Can't read $source")
            val backup = BackupArchive.read(input, unpacked)
            val added = database.withTransaction {
                val knownWeights = database.weightDao().getAllEntries().first().map { it.timestamp }.toSet()
                val newWeights = backup.weights.filter { it.timestamp !in knownWeights }.sortedBy { it.timestamp }
                newWeights.forEach { weight ->
                    val photo = weight.photoPath?.let { path ->
                        File.createTempFile("photo_", ".jpg", repository.getPhotosDir(context))
                            .also { copiedPhotos += it; File(path).copyTo(it, overwrite = true) }
                    }
                    database.weightDao().insert(weight.copy(photoPath = photo?.path))
                }

                val knownMeasurements = database.measurementDao().getAll().first()
                    .map { it.site to it.timestamp }.toSet()
                val newMeasurements = backup.measurements
                    .filter { (it.site to it.timestamp) !in knownMeasurements }.sortedBy { it.timestamp }
                newMeasurements.forEach { database.measurementDao().insert(it) }

                newWeights.size + newMeasurements.size
            }
            if (backup.selection.chosen.isNotEmpty()) siteSelection.set(backup.selection)
            added
        } catch (e: Throwable) {
            copiedPhotos.forEach { it.delete() }
            throw e
        } finally {
            unpacked.deleteRecursively()
        }
    }
}

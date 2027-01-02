package com.bodytracker.backup

import com.bodytracker.data.BodySite
import com.bodytracker.data.Measurement
import com.bodytracker.data.SiteSelection
import com.bodytracker.data.WeightEntry
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Everything an export file holds. */
data class Backup(
    val weights: List<WeightEntry>,
    val measurements: List<Measurement>,
    val selection: SiteSelection
)

/** The export file: a ZIP with the entries as JSON and the photos next to it. */
object BackupArchive {

    private const val VERSION = 1
    private const val DATA_ENTRY = "data.json"
    private const val PHOTO_PREFIX = "photos/"

    fun write(backup: Backup, output: OutputStream) {
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry(DATA_ENTRY))
            zip.write(backup.toJson().toString(2).toByteArray())
            zip.closeEntry()
            backup.weights.mapNotNull { it.photoFile }.distinct().forEach { photo ->
                zip.putNextEntry(ZipEntry(PHOTO_PREFIX + photo.name))
                photo.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /** Unpacks the photos into [photosDir], where the returned weights point to. */
    fun read(input: InputStream, photosDir: File): Backup {
        var json: String? = null
        ZipInputStream(input).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                when {
                    entry.name == DATA_ENTRY -> json = zip.readBytes().decodeToString()
                    // Only the file name counts, so no entry can end up outside the folder
                    entry.name.startsWith(PHOTO_PREFIX) && !entry.isDirectory ->
                        File(photosDir, File(entry.name).name).outputStream().use { zip.copyTo(it) }
                }
            }
        }
        return try {
            JSONObject(json ?: throw IOException("Not an export of Body Tracker")).toBackup(photosDir)
        } catch (e: JSONException) {
            throw IOException("Unreadable export", e)
        }
    }

    private val WeightEntry.photoFile: File?
        get() = photoPath?.let(::File)?.takeIf { it.exists() }

    private fun Backup.toJson() = JSONObject()
        .put("version", VERSION)
        .put("weights", JSONArray(weights.map {
            JSONObject()
                // By way of text, so 80.7f doesn't turn into 80.69999694824219
                .put("kg", it.weightKg.toString().toDouble())
                .put("timestamp", it.timestamp)
                .putOpt("photo", it.photoFile?.name)
        }))
        .put("measurements", JSONArray(measurements.map {
            JSONObject()
                .put("site", it.site)
                .put("millimeters", it.millimeters)
                .put("timestamp", it.timestamp)
        }))
        .put("chosenSites", JSONArray(selection.chosen.map { it.key }))
        .put("splitSites", JSONArray(selection.split.map { it.key }))

    private fun JSONObject.toBackup(photosDir: File): Backup {
        if (getInt("version") > VERSION) throw IOException("Export of a newer app version")
        return Backup(
            weights = getJSONArray("weights").objects().map { weight ->
                WeightEntry(
                    weightKg = weight.getDouble("kg").toFloat(),
                    timestamp = weight.getLong("timestamp"),
                    photoPath = weight.optString("photo").ifEmpty { null }
                        ?.let { File(photosDir, File(it).name) }?.takeIf { it.exists() }?.path
                )
            },
            measurements = getJSONArray("measurements").objects().map {
                Measurement(
                    site = it.getString("site"),
                    millimeters = it.getInt("millimeters"),
                    timestamp = it.getLong("timestamp")
                )
            },
            selection = SiteSelection(
                chosen = getJSONArray("chosenSites").sites(),
                split = getJSONArray("splitSites").sites()
            )
        )
    }

    private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

    private fun JSONArray.sites(): Set<BodySite> =
        List(length()) { getString(it) }.mapNotNull(BodySite::fromKey).toSet()
}

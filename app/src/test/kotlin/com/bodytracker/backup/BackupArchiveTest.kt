package com.bodytracker.backup

import com.bodytracker.data.BodySite.CHEST
import com.bodytracker.data.BodySite.UPPER_ARM
import com.bodytracker.data.Measurement
import com.bodytracker.data.SiteSelection
import com.bodytracker.data.WeightEntry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupArchiveTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val selection = SiteSelection(chosen = setOf(CHEST, UPPER_ARM), split = setOf(UPPER_ARM))

    @Test
    fun `an export can be read back`() {
        val photo = folder.newFile("photo_1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val backup = Backup(
            weights = listOf(
                WeightEntry(weightKg = 80.7f, timestamp = 1000, photoPath = photo.path),
                WeightEntry(weightKg = 81f, timestamp = 2000)
            ),
            measurements = listOf(Measurement(site = CHEST.key, millimeters = 1013, timestamp = 3000)),
            selection = selection
        )
        val target = folder.newFolder("target")

        val read = BackupArchive.read(export(backup).inputStream(), target)

        val copy = File(target, "photo_1.jpg")
        assertEquals(
            backup.copy(weights = listOf(backup.weights[0].copy(photoPath = copy.path), backup.weights[1])),
            read
        )
        assertArrayEquals(byteArrayOf(1, 2, 3), copy.readBytes())
    }

    @Test
    fun `a photo that no longer exists is left out`() {
        val weight = WeightEntry(weightKg = 80f, timestamp = 1000, photoPath = "/gone/photo_1.jpg")

        val read = BackupArchive.read(
            export(Backup(listOf(weight), emptyList(), selection)).inputStream(), folder.root
        )

        assertNull(read.weights.single().photoPath)
    }

    @Test
    fun `other and damaged files are rejected`() {
        val export = export(Backup(listOf(WeightEntry(weightKg = 80f)), emptyList(), selection))

        listOf(
            "no zip".toByteArray(),
            zip("other.txt" to "text"),
            zip("data.json" to "no json"),
            zip("data.json" to """{"version": 2}"""),
            export.copyOf(60)
        ).forEach { bytes ->
            assertThrows(IOException::class.java) { BackupArchive.read(bytes.inputStream(), folder.root) }
        }
    }

    @Test
    fun `photos can't be unpacked outside the folder`() {
        val target = folder.newFolder("target")
        val empty = """{"version":1,"weights":[],"measurements":[],"chosenSites":[],"splitSites":[]}"""

        BackupArchive.read(zip("photos/../../evil.jpg" to "x", "data.json" to empty).inputStream(), target)

        assertFalse(File(folder.root, "evil.jpg").exists())
        assertEquals(listOf("evil.jpg"), target.list()?.toList())
    }

    private fun export(backup: Backup): ByteArray =
        ByteArrayOutputStream().also { BackupArchive.write(backup, it) }.toByteArray()

    private fun zip(vararg entries: Pair<String, String>): ByteArray =
        ByteArrayOutputStream().also { bytes ->
            ZipOutputStream(bytes).use { zip ->
                entries.forEach { (name, text) ->
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(text.toByteArray())
                }
            }
        }.toByteArray()
}

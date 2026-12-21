package com.varunaditya27.dapple.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.varunaditya27.dapple.data.audio.AudioStorage
import com.varunaditya27.dapple.data.export.ArchiveExporter
import com.varunaditya27.dapple.data.export.ArchiveImporter
import com.varunaditya27.dapple.data.export.ImportResult
import com.varunaditya27.dapple.data.export.IntegrityChecker
import com.varunaditya27.dapple.data.local.AudioAssetEntity
import com.varunaditya27.dapple.data.local.DappleDatabase
import com.varunaditya27.dapple.data.local.EntryEntity
import com.varunaditya27.dapple.data.local.TranscriptRevisionEntity
import com.varunaditya27.dapple.data.local.TranscriptionJobEntity
import kotlinx.coroutines.runBlocking
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val ID_A = "11111111-1111-4111-8111-111111111111"
private const val ID_B = "22222222-2222-4222-8222-222222222222"
private const val ID_C = "33333333-3333-4333-8333-333333333333"

@RunWith(AndroidJUnit4::class)
class ArchiveTest {
    private lateinit var context: Context
    private lateinit var root: File
    private lateinit var source: Pair<DappleDatabase, AudioStorage>
    private lateinit var target: Pair<DappleDatabase, AudioStorage>

    @Before fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        root = File(context.cacheDir, "archive-${System.nanoTime()}").also { it.mkdirs() }
        source = DappleDatabase.buildInMemory(context) to AudioStorage(File(root, "src").also { it.mkdirs() })
        target = DappleDatabase.buildInMemory(context) to AudioStorage(File(root, "dst").also { it.mkdirs() })
        runBlocking { seed() }
    }

    @After fun tearDown() {
        source.first.close()
        target.first.close()
        root.deleteRecursively()
    }

    private suspend fun seed() {
        val dao = source.first.journalDao()
        fun entry(id: String, title: String?, date: String, status: String = "SAVED", deletedAt: Long? = null) =
            EntryEntity(id, title, false, status, 10, 20, 1_000_000, 1_010_000, "Asia/Kolkata", 19800, date, "en", deletedAt)

        suspend fun add(entry: EntryEntity, texts: List<String>) {
            dao.insertEntry(entry)
            val relative = source.second.relativePath(entry.id, java.time.LocalDate.parse(entry.localDate))
            val file = source.second.resolve(relative).also { it.parentFile!!.mkdirs() }
            file.writeBytes(Random(entry.id.hashCode()).nextBytes(5_000))
            dao.insertAudio(AudioAssetEntity("a-${entry.id}", entry.id, relative, "audio/mp4", "aac", 4_000, 5_000, AudioStorage.sha256(file), "OK"))
            texts.forEachIndexed { i, t ->
                dao.insertRevision(TranscriptRevisionEntity("r-${entry.id}-$i", entry.id, i + 1, t, i == 0, 100L + i, if (i == 0) "whisper.cpp" else null, if (i == 0) "tiny.en" else null))
            }
            dao.upsertJob(TranscriptionJobEntity(entry.id, if (texts.isEmpty()) "FAILED" else "COMPLETED", 1, null, 1))
        }
        add(entry(ID_A, "River walk", "2026-12-20"), listOf("walked by the river", "Walked by the river."))
        add(entry(ID_B, null, "2026-12-21", status = "INTERRUPTED"), emptyList())
        add(entry(ID_C, "Old note", "2026-11-02", deletedAt = 99), listOf("an old note"))
    }

    private fun exporter() = ArchiveExporter(context, source.first, source.second, "test")
    private fun importer() = ArchiveImporter(context, target.first, target.second)

    private suspend fun build(password: CharArray?): File {
        val zip = File(root, "out-${System.nanoTime()}.zip")
        exporter().build(zip, File(root, "staging-${System.nanoTime()}").also { it.mkdirs() }, password)
        exporter().verify(zip, password)
        return zip
    }

    private fun work() = File(root, "work-${System.nanoTime()}").also { it.mkdirs() }

    @Test fun roundTripKeepsEverythingIncludingTrashAndEdits() = runBlocking<Unit> {
        val result = importer().import(build(null), work(), null)
        assertEquals(ImportResult.Done(3, 0), result)

        val a = target.first.journalDao()
        assertEquals(source.first.journalDao().allEntries(), a.allEntries())
        assertEquals(source.first.journalDao().revisions(ID_A), a.revisions(ID_A))
        assertEquals("walked by the river", a.revisions(ID_A).first { it.isOriginal }.text)
        assertEquals(99L, a.entry(ID_C)!!.deletedAt)
        assertEquals("PENDING", a.job(ID_B)!!.state)
        assertEquals("COMPLETED", a.job(ID_A)!!.state)

        val original = source.first.journalDao().audio(ID_A)!!
        val copy = a.audio(ID_A)!!
        assertEquals(original.sha256, AudioStorage.sha256(target.second.resolve(copy.relativePath)))
        assertTrue(IntegrityChecker(target.first, target.second).run().healthy)
    }

    @Test fun importingTwiceSkipsExistingEntriesAndChangesNothing() = runBlocking<Unit> {
        val zip = build(null)
        importer().import(zip, work(), null)
        target.first.journalDao().setTitle(ID_A, "Changed after import", true, 5)
        assertEquals(ImportResult.Done(0, 3), importer().import(zip, work(), null))
        assertEquals("Changed after import", target.first.journalDao().entry(ID_A)!!.title)
    }

    @Test fun passwordProtectedArchiveNeedsTheRightPassword() = runBlocking<Unit> {
        val zip = build("correct horse".toCharArray())
        assertEquals(ImportResult.NeedsPassword, importer().import(zip, work(), null))
        assertEquals(ImportResult.WrongPassword, importer().import(zip, work(), "wrong".toCharArray()))
        assertEquals(ImportResult.Done(3, 0), importer().import(zip, work(), "correct horse".toCharArray()))
    }

    @Test fun missingAudioFileIsRejectedBeforeAnythingIsImported() = runBlocking<Unit> {
        val zip = build(null)
        ZipFile(zip).removeFile("audio/$ID_B.m4a")
        val result = importer().import(zip, work(), null)
        assertIs<ImportResult.Invalid>(result)
        assertTrue(target.first.journalDao().allEntryIds().isEmpty())
    }

    @Test fun unsafePathsInTheManifestAreRejected() = runBlocking<Unit> {
        val staging = File(root, "evil").also { it.mkdirs() }
        val manifest = File(staging, "manifest.json").also {
            it.writeText("""{"format":"paif","formatVersion":1,"exportedAt":1,"appVersion":"x","entryCount":0,"files":[{"path":"../../evil","sha256":"00","size":1}]}""")
        }
        val zip = File(root, "evil.zip")
        ZipFile(zip).addFile(manifest, ZipParameters().apply { fileNameInZip = "manifest.json" })
        val result = importer().import(zip, work(), null)
        assertIs<ImportResult.Invalid>(result)
    }

    @Test fun newerFormatVersionIsRefused() = runBlocking<Unit> {
        val staging = File(root, "future").also { it.mkdirs() }
        val manifest = File(staging, "manifest.json").also {
            it.writeText("""{"format":"paif","formatVersion":99,"exportedAt":1,"appVersion":"x","entryCount":0,"files":[]}""")
        }
        val zip = File(root, "future.zip")
        ZipFile(zip).addFile(manifest, ZipParameters().apply { fileNameInZip = "manifest.json" })
        assertIs<ImportResult.Invalid>(importer().import(zip, work(), null))
    }

    @Test fun integrityCheckFindsMissingMismatchedAndOrphanedFiles() = runBlocking<Unit> {
        val dao = source.first.journalDao()
        source.second.resolve(dao.audio(ID_A)!!.relativePath).delete()
        source.second.resolve(dao.audio(ID_B)!!.relativePath).appendBytes(byteArrayOf(1))
        val orphan = source.second.resolve("archive/audio/2026/12/stray.m4a").also { it.writeBytes(byteArrayOf(1)) }
        val report = IntegrityChecker(source.first, source.second).run()
        assertEquals(listOf(ID_A), report.missingAudio)
        assertEquals(listOf(ID_B), report.checksumMismatch)
        assertEquals(listOf(source.second.relativeOf(orphan)), report.orphanFiles)
        assertEquals("MISSING", dao.audio(ID_A)!!.integrity)
    }
}

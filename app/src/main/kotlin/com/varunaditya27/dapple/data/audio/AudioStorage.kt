package com.varunaditya27.dapple.data.audio

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.LocalDate

/** All audio lives under [root]/archive. Callers only ever see relative paths. */
class AudioStorage(private val root: File) {
    private val audioDir = File(root, "archive/audio")
    private val tempDir = File(root, "archive/tmp")

    /** Crash-safe streaming AAC written while recording; remuxed to M4A when the recording stops. */
    fun tempFile(id: String): File = File(tempDir, "$id.aac").also { tempDir.mkdirs() }

    fun remuxTarget(id: String): File = File(tempDir, "$id.m4a.part").also { tempDir.mkdirs() }

    fun tempFiles(): List<File> = tempDir.listFiles()?.filter { it.isFile }.orEmpty()

    fun relativePath(id: String, date: LocalDate): String =
        "archive/audio/%04d/%02d/%s.m4a".format(date.year, date.monthValue, id)

    fun resolve(relativePath: String): File {
        val file = File(root, relativePath).canonicalFile
        require(file.path.startsWith(audioDir.canonicalPath + File.separator)) { "Path escapes the audio directory" }
        return file
    }

    /** Atomic when [temp] and the target share a filesystem, which they do: both are under [root]. */
    fun commit(temp: File, relativePath: String): File {
        val target = resolve(relativePath)
        target.parentFile?.mkdirs()
        Files.move(temp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
        return target
    }

    fun delete(relativePath: String) {
        resolve(relativePath).delete()
    }

    fun audioFiles(): List<File> = audioDir.walkTopDown().filter { it.isFile }.toList()

    fun relativeOf(file: File): String = file.canonicalFile.relativeTo(root.canonicalFile).invariantSeparatorsPath

    fun usageBytes(): Long = File(root, "archive").walkTopDown().filter { it.isFile }.sumOf { it.length() }

    companion object {
        fun sha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}

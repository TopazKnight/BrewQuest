package com.brewquest.app.data.local

import android.content.Context
import androidx.core.util.AtomicFile
import com.brewquest.app.data.model.PassportStamp
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PassportFileStore(private val filesDir: File) {

    constructor(context: Context) : this(context.filesDir)

    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()
    private val stampsFile: File get() = File(filesDir, STAMPS_FILENAME)
    private val atomicStampsFile: AtomicFile get() = AtomicFile(stampsFile)
    private val visitLogFile: File get() = File(filesDir, VISIT_LOG_FILENAME)

    @Synchronized
    fun loadStamps(): List<PassportStamp> {
        val backupFile = File(filesDir, "$STAMPS_FILENAME.bak")
        if (!stampsFile.exists() && !backupFile.exists()) return emptyList()
        return runCatching {
            val raw = atomicStampsFile.openRead().bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (raw.isBlank()) return emptyList()
            val type = object : TypeToken<List<PassportStamp>>() {}.type
            gson.fromJson<List<PassportStamp>>(raw, type).orEmpty()
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveStamp(stamp: PassportStamp): List<PassportStamp> {
        val current = loadStamps().toMutableList()
        val existingIndex = current.indexOfFirst { it.cafeId == stamp.cafeId }
        if (existingIndex >= 0) {
            current[existingIndex] = stamp
        } else {
            current.add(stamp)
        }
        filesDir.mkdirs()
        val atomicFile = atomicStampsFile
        val fos = atomicFile.startWrite()
        try {
            fos.write(gson.toJson(current).toByteArray(Charsets.UTF_8))
            atomicFile.finishWrite(fos)
        } catch (e: IOException) {
            atomicFile.failWrite(fos)
            throw e
        }
        return current
    }

    fun isUnlocked(cafeId: String): Boolean = loadStamps().any { it.cafeId == cafeId }

    @Synchronized
    fun exportVisitLogTxt(stamps: List<PassportStamp> = loadStamps()): File {
        filesDir.mkdirs()
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val content = buildString {
            appendLine("=== BrewQuest Passport Visit Log ===")
            appendLine("Total Unlocked Stamps: ${stamps.size}")
            appendLine()
            if (stamps.isEmpty()) {
                appendLine("No stamps unlocked yet. Visit a cafe within 200m to check in!")
            } else {
                stamps.sortedByDescending { it.unlockedAtMillis }.forEachIndexed { index, stamp ->
                    val dateStr = formatter.format(Date(stamp.unlockedAtMillis))
                    appendLine("${index + 1}. ${stamp.cafeName} (${stamp.cafeId})")
                    appendLine("   Checked in: $dateStr")
                    appendLine("   Note: ${stamp.tastingNote.ifBlank { "(no tasting note)" }}")
                    appendLine()
                }
            }
        }
        visitLogFile.writeText(content, Charsets.UTF_8)
        return visitLogFile
    }

    @Synchronized
    fun clearAll() {
        atomicStampsFile.delete()
        if (visitLogFile.exists()) visitLogFile.delete()
    }

    companion object {
        private const val STAMPS_FILENAME = "passport_stamps.json"
        private const val VISIT_LOG_FILENAME = "brewquest_visit_log.txt"
    }
}

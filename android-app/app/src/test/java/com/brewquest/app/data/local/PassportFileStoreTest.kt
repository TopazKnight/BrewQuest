package com.brewquest.app.data.local

import com.brewquest.app.data.model.PassportStamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PassportFileStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun saveAndLoadStampJsonRoundTripAndDeduplicatesCafeId() {
        val store = PassportFileStore(tempFolder.root)
        assertTrue(store.loadStamps().isEmpty())

        store.saveStamp(
            PassportStamp(
                cafeId = "jkt-senopati-matcha",
                cafeName = "Uji & Co. Senopati",
                unlockedAtMillis = 1_765_700_000_000L,
                tastingNote = "Silky oat matcha"
            )
        )
        assertTrue(store.isUnlocked("jkt-senopati-matcha"))

        // Update tasting note for same cafeId
        store.saveStamp(
            PassportStamp(
                cafeId = "jkt-senopati-matcha",
                cafeName = "Uji & Co. Senopati",
                unlockedAtMillis = 1_765_700_500_000L,
                tastingNote = "Updated note: great WFC"
            )
        )

        val loaded = store.loadStamps()
        assertEquals(1, loaded.size)
        assertEquals("Updated note: great WFC", loaded.first().tastingNote)
    }

    @Test
    fun exportVisitLogAndClearAllWorks() {
        val store = PassportFileStore(tempFolder.root)
        store.saveStamp(
            PassportStamp(
                cafeId = "bdg-dago-pine",
                cafeName = "Rimbu Tea & Roastery",
                unlockedAtMillis = 1_765_700_000_000L,
                tastingNote = "Cool pine breeze"
            )
        )

        val logFile = store.exportVisitLogTxt()
        assertTrue(logFile.exists())
        val content = logFile.readText(Charsets.UTF_8)
        assertTrue(content.contains("Rimbu Tea & Roastery"))
        assertTrue(content.contains("Cool pine breeze"))

        store.clearAll()
        assertFalse(store.isUnlocked("bdg-dago-pine"))
        assertFalse(logFile.exists())
    }

    @Test
    fun atomicLoadRecoversFromBackupFileAfterInterruptedWrite() {
        val store = PassportFileStore(tempFolder.root)
        store.saveStamp(
            PassportStamp(
                cafeId = "jkt-senopati-matcha",
                cafeName = "Uji & Co. Senopati",
                unlockedAtMillis = 1_765_700_000_000L,
                tastingNote = "Saved before simulated crash"
            )
        )

        // Simulate crash mid-AtomicFile write: backup holds last good state, base file is truncated
        val baseFile = File(tempFolder.root, "passport_stamps.json")
        val backupFile = File(tempFolder.root, "passport_stamps.json.bak")
        baseFile.copyTo(backupFile, overwrite = true)
        baseFile.writeText("{truncated", Charsets.UTF_8)

        val recovered = store.loadStamps()
        assertEquals(1, recovered.size)
        assertEquals("jkt-senopati-matcha", recovered.first().cafeId)
        assertEquals("Saved before simulated crash", recovered.first().tastingNote)
    }
}

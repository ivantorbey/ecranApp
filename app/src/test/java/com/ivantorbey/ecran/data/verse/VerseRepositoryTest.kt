package com.ivantorbey.ecran.data.verse

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class VerseRepositoryTest {
    private val day = LocalDate.of(2026, 12, 14)

    @Test
    fun `reads the verse of the day with its reference`() = runTest {
        val repository = VerseRepository { """[{"r":"Ps 23.1","t":"L’Éternel est mon berger : je ne manquerai de rien."}]""" }
        val verse = repository.verseFor(day)!!
        assertEquals("Ps 23.1", verse.reference)
        assertEquals("Segond 1910", verse.translation)
    }

    @Test
    fun `unreadable file means no verse`() = runTest {
        assertNull(VerseRepository { "not json" }.verseFor(day))
    }

    @Test
    fun `embedded asset is valid`() = runTest {
        val asset = File("src/main/assets/versets.json")
        val repository = VerseRepository { asset.readText() }
        val verse = repository.verseFor(day)
        assertNotNull(verse)
        val all = kotlinx.serialization.json.Json.decodeFromString<List<VerseDto>>(asset.readText())
        assertTrue(all.size > 1000)
        assertTrue(all.all { it.t.length <= 160 && (it.r.startsWith("Ps ") || it.r.startsWith("Pr ")) })
    }
}

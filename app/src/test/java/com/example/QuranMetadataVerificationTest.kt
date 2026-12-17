package com.example

import com.example.data.metadata.QuranMetadata
import com.example.data.metadata.SeededVerses
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranMetadataVerificationTest {

    @Test
    fun verifyAll114SurahsAnd6236Verses() {
        assertEquals(114, QuranMetadata.surahs.size)
        val totalAyahs = QuranMetadata.surahs.sumOf { it.ayahCount }
        assertEquals(6236, totalAyahs)

        for (i in 1 until QuranMetadata.surahs.size) {
            val prev = QuranMetadata.surahs[i - 1]
            val cur = QuranMetadata.surahs[i]
            assertEquals(prev.number + 1, cur.number)
            assertTrue("Surah ${cur.number} startPage should be >= ${prev.startPage}", cur.startPage >= prev.startPage)
        }
    }

    @Test
    fun verifyAll30JuzAnd60HizbAnd604Pages() {
        assertEquals(30, QuranMetadata.juzList.size)
        assertEquals(60, QuranMetadata.hizbList.size)
        for (page in 1..QuranMetadata.TOTAL_PAGES) {
            val meta = QuranMetadata.getPageMetadata(page)
            assertEquals(page, meta.pageNumber)
            assertTrue(meta.juzNumber in 1..30)
            assertTrue(meta.hizbNumber in 1..60)
            assertTrue(meta.primarySurah.number in 1..114)
        }
    }

    @Test
    fun verifyPage560MatchesMadinahMushafReference() {
        val meta560 = QuranMetadata.getPageMetadata(560)
        assertEquals(66, meta560.primarySurah.number)
        assertEquals("التحريم", meta560.primarySurah.arabicName)
        assertEquals(28, meta560.juzNumber)
        assertEquals(56, meta560.hizbNumber)
    }

    @Test
    fun verifyArabicDiacriticStrippingForSearch() {
        val raw = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        val stripped = QuranMetadata.stripArabicDiacritics(raw)
        assertEquals("بسم الله الرحمن الرحيم", stripped)
        assertTrue(SeededVerses.initialVerses.isNotEmpty())
    }
}

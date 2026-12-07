package com.moryjin.moriyumi

import com.moryjin.moriyumi.core.model.MORIYUMI_STICKERS_POOL
import com.moryjin.moriyumi.core.model.StickerRarity
import com.moryjin.moriyumi.core.model.countWords
import com.moryjin.moriyumi.core.model.formatTimeSpent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoriyumiAppUnitTest {
    @Test
    fun wordCountingAndTimeFormattingWorkForArabicAndEnglish() {
        assertEquals(4, countWords("مرحباً بك في موريومي"))
        assertEquals(0, countWords("   "))
        assertEquals("45ث", formatTimeSpent(45L))
        assertEquals("2د 5ث", formatTimeSpent(125L))
        assertEquals("1س 5د", formatTimeSpent(3900L))
    }

    @Test
    fun stickersPoolContainsAllFourRaritiesWithUniqueIds() {
        assertEquals(25, MORIYUMI_STICKERS_POOL.size)
        assertEquals(25, MORIYUMI_STICKERS_POOL.map { it.id }.toSet().size)
        StickerRarity.entries.forEach { rarity ->
            assertTrue(MORIYUMI_STICKERS_POOL.any { it.rarity == rarity })
        }
    }
}

package com.moryjin.moriyumi.core.data

import com.moryjin.moriyumi.core.model.GamificationState
import com.moryjin.moriyumi.core.model.MORIYUMI_STICKERS_POOL
import com.moryjin.moriyumi.core.model.MoriyumiBackupBundle
import com.moryjin.moriyumi.core.model.StickerDef
import com.moryjin.moriyumi.core.model.StickerRarity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.random.Random

/**
 * Moriyumi v3.0 Pure Offline Gamification Engine.
 */
object MoriyumiGamificationEngine {
    fun recordWritingSession(
        current: GamificationState,
        addedWords: Int,
        todayKey: String,
        yesterdayKey: String,
        roll: Double = Random.nextDouble(),
    ): Pair<GamificationState, StickerDef?> {
        val safeWords = addedWords.coerceAtLeast(0)
        val nextStreak = when (current.lastActiveDate) {
            todayKey -> current.currentStreak.coerceAtLeast(1)
            yesterdayKey -> current.currentStreak + 1
            else -> 1
        }
        val nextLongest = maxOf(nextStreak, current.longestStreak)
        val baseXp = (safeWords / 4).coerceAtLeast(if (safeWords > 0) 5 else 0)

        var unlocked: StickerDef? = null
        val unlockedSet = current.unlockedStickerIds.toMutableSet()
        val prevBucket = current.totalWords / 40
        val newTotalWords = current.totalWords + safeWords
        val nextBucket = newTotalWords / 40

        if (nextBucket > prevBucket && unlockedSet.size < MORIYUMI_STICKERS_POOL.size) {
            val rarity = when {
                roll < 0.05 -> StickerRarity.LEGENDARY
                roll < 0.20 -> StickerRarity.EPIC
                roll < 0.50 -> StickerRarity.RARE
                else -> StickerRarity.COMMON
            }
            val candidates = MORIYUMI_STICKERS_POOL.filter { it.rarity == rarity && it.id !in unlockedSet }
                .ifEmpty { MORIYUMI_STICKERS_POOL.filter { it.id !in unlockedSet } }
            if (candidates.isNotEmpty()) {
                val chosen = candidates[(roll * 1000).toInt().coerceAtLeast(0) % candidates.size]
                unlocked = chosen
                unlockedSet.add(chosen.id)
            }
        }

        val bonusXp = unlocked?.rarity?.xpBonus ?: 0
        val nextState = current.copy(
            totalXp = current.totalXp + baseXp + bonusXp,
            totalWords = newTotalWords,
            currentStreak = nextStreak,
            longestStreak = nextLongest,
            lastActiveDate = todayKey,
            unlockedStickerIds = unlockedSet.toList(),
        )
        return nextState to unlocked
    }
}

/**
 * Pure Offline Backup Encoder/Decoder (backward-compatible with v2.x & v3.x bundles).
 */
object MoriyumiBackupEngine {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; isLenient = true }

    fun encode(bundle: MoriyumiBackupBundle): String = json.encodeToString(bundle)
    fun decode(rawJson: String): Result<MoriyumiBackupBundle> = runCatching {
        json.decodeFromString<MoriyumiBackupBundle>(rawJson)
    }
}

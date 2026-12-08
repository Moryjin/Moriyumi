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
 * Moriyumi v4.0 Pure Offline Gamification Engine supporting 100 collectible stickers
 * across 5 rarity tiers (Common, Rare, Epic, Legendary, Mythic) plus milestone unlocks.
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
                roll < 0.02 -> StickerRarity.MYTHIC
                roll < 0.09 -> StickerRarity.LEGENDARY
                roll < 0.25 -> StickerRarity.EPIC
                roll < 0.55 -> StickerRarity.RARE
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

        // v5.1 Daily Word Goal, Streak & Adaptive Progressive Escalation
        val effectiveGoal = current.dailyWordGoal.coerceAtLeast(50)
        val baseTodayWords = if (current.dailyWordsDate == todayKey) {
            current.dailyWordsToday
        } else {
            current.dailyWordsHistory[todayKey] ?: 0
        }
        val newTodayWords = baseTodayWords + safeWords
        val updatedHistory = current.dailyWordsHistory.toMutableMap().apply {
            this[todayKey] = newTodayWords
        }.entries
            .sortedByDescending { it.key }
            .take(30)
            .associate { it.key to it.value }

        var nextGoalStreak = current.dailyGoalStreak
        var nextLongestGoalStreak = current.longestDailyGoalStreak
        var nextGoalLastMetDate = current.dailyGoalLastMetDate
        var nextTotalGoalDays = current.totalGoalDaysCompleted
        var nextDailyWordGoal = effectiveGoal
        var dailyGoalBonusXp = 0

        if (newTodayWords >= effectiveGoal && current.dailyGoalLastMetDate != todayKey) {
            nextGoalStreak = when (current.dailyGoalLastMetDate) {
                yesterdayKey -> current.dailyGoalStreak + 1
                else -> 1
            }
            nextLongestGoalStreak = maxOf(nextGoalStreak, current.longestDailyGoalStreak)
            nextGoalLastMetDate = todayKey
            nextTotalGoalDays = current.totalGoalDaysCompleted + 1
            dailyGoalBonusXp = DAILY_GOAL_COMPLETION_XP

            val stepPeriod = current.goalIncreaseEveryDays.coerceAtLeast(1)
            val stepDelta = current.goalIncreaseStep.coerceAtLeast(10)
            if (current.autoIncreaseGoalEnabled && nextTotalGoalDays % stepPeriod == 0) {
                nextDailyWordGoal = (effectiveGoal + stepDelta).coerceAtMost(20_000)
            }
        }

        val nextState = current.copy(
            totalXp = current.totalXp + baseXp + bonusXp + dailyGoalBonusXp,
            totalWords = newTotalWords,
            currentStreak = nextStreak,
            longestStreak = nextLongest,
            lastActiveDate = todayKey,
            unlockedStickerIds = unlockedSet.toList(),
            dailyWordGoal = nextDailyWordGoal,
            dailyWordsToday = newTodayWords,
            dailyWordsDate = todayKey,
            dailyGoalStreak = nextGoalStreak,
            longestDailyGoalStreak = nextLongestGoalStreak,
            dailyGoalLastMetDate = nextGoalLastMetDate,
            totalGoalDaysCompleted = nextTotalGoalDays,
            dailyWordsHistory = updatedHistory,
        )
        return nextState to unlocked
    }

    const val DAILY_GOAL_COMPLETION_XP: Int = 120

    fun updateDailyGoalConfig(
        current: GamificationState,
        dailyWordGoal: Int,
        autoIncreaseEnabled: Boolean,
        increaseStep: Int,
        increaseEveryDays: Int,
    ): GamificationState = current.copy(
        dailyWordGoal = dailyWordGoal.coerceIn(50, 20_000),
        autoIncreaseGoalEnabled = autoIncreaseEnabled,
        goalIncreaseStep = increaseStep.coerceIn(10, 2_000),
        goalIncreaseEveryDays = increaseEveryDays.coerceIn(1, 90),
    )

    /**
     * Awards a guaranteed milestone sticker (e.g. first document import, 1,000+ word note,
     * 7-day streak) without breaking streak or XP invariants.
     */
    fun unlockMilestoneSticker(
        current: GamificationState,
        preferredRarity: StickerRarity = StickerRarity.RARE,
        roll: Double = Random.nextDouble(),
    ): Pair<GamificationState, StickerDef?> {
        val unlockedSet = current.unlockedStickerIds.toMutableSet()
        if (unlockedSet.size >= MORIYUMI_STICKERS_POOL.size) return current to null
        val candidates = MORIYUMI_STICKERS_POOL.filter { it.rarity == preferredRarity && it.id !in unlockedSet }
            .ifEmpty { MORIYUMI_STICKERS_POOL.filter { it.id !in unlockedSet } }
        val chosen = candidates[(roll * 1000).toInt().coerceAtLeast(0) % candidates.size]
        unlockedSet.add(chosen.id)
        val nextState = current.copy(
            totalXp = current.totalXp + chosen.rarity.xpBonus,
            unlockedStickerIds = unlockedSet.toList(),
        )
        return nextState to chosen
    }
}

/**
 * Pure Offline Backup Encoder/Decoder (backward-compatible with v2.x, v3.x & v4.x bundles).
 */
object MoriyumiBackupEngine {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; isLenient = true }

    fun encode(bundle: MoriyumiBackupBundle): String = json.encodeToString(bundle)
    fun decode(rawJson: String): Result<MoriyumiBackupBundle> = runCatching {
        json.decodeFromString<MoriyumiBackupBundle>(rawJson)
    }
}

package com.moryjin.moriyumi.core.data

import com.moryjin.moriyumi.core.model.AiAction
import com.moryjin.moriyumi.core.model.AiProvider
import com.moryjin.moriyumi.core.model.ChatMessage
import com.moryjin.moriyumi.core.model.ChatRole
import com.moryjin.moriyumi.core.model.GamificationState
import com.moryjin.moriyumi.core.model.MORIYUMI_STICKERS_POOL
import com.moryjin.moriyumi.core.model.MoriyumiBackupBundle
import com.moryjin.moriyumi.core.model.StickerDef
import com.moryjin.moriyumi.core.model.StickerRarity
import com.moryjin.moriyumi.core.model.countWords
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * Moriyumi v2.0 Gamification Engine (fixes v1's stale-state streak overwrite bug).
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
 * Multi-Provider AI Assistant + Deterministic Offline Smart Writing Engine.
 * Works immediately without an API key, and seamlessly upgrades to Gemini / OpenAI / Groq / OpenRouter when user adds BYOK key.
 */
class MoriyumiAiEngine {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    fun processOffline(action: AiAction, rawText: String): String {
        val text = rawText.trim()
        if (text.isBlank()) return ""
        val sentences = text.split(Regex("""[.!؟?\n]+""")).map { it.trim() }.filter { it.isNotBlank() }

        return when (action) {
            AiAction.IMPROVE -> {
                text.lines()
                    .map { it.trim().replace(Regex("""[ \t]{2,}"""), " ") }
                    .joinToString("\n")
                    .replace(Regex("""\n{3,}"""), "\n\n")
                    .replace(" ،", "،")
                    .replace(" .", ".")
                    .replace(" ؟", "؟")
            }
            AiAction.SUMMARIZE -> {
                val top = sentences.take(3).joinToString("، ")
                "ملخص سريع (${countWords(text)} كلمة):\n$top."
            }
            AiAction.GENERATE_TITLE -> {
                val first = sentences.firstOrNull().orEmpty()
                first.split(Regex("\\s+")).take(7).joinToString(" ").trimEnd('.', '،', ':', '؟')
                    .ifBlank { "ملاحظة جديدة" }
            }
            AiAction.EXTRACT_POINTS -> {
                sentences.mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString("\n")
            }
            AiAction.TO_LIST -> {
                sentences.joinToString("\n") { "- [ ] $it" }
            }
            AiAction.TRANSLATE_AR -> {
                "تنبيه الوضع المحلي: للترجمة الكاملة بين اللغات أضف مفتاح Gemini أو OpenAI أو Groq من الإعدادات.\n\nالنص الأصلي:\n$text"
            }
            AiAction.TRANSLATE_EN -> {
                "Offline Smart Mode: Add a Gemini, OpenAI, or Groq API key in Settings for full neural translation.\n\nOriginal text:\n$text"
            }
        }
    }

    fun chatOffline(prompt: String): String {
        val q = prompt.trim()
        val wc = countWords(q)
        return when {
            q.contains("لخص", true) || q.contains("ملخص", true) ->
                "يمكنني تلخيص أي ملاحظة فوراً: افتح الملاحظة واضغط على زر «الذكاء الاصطناعي» ← «تلخيص موجز»، أو أضف مفتاح `Gemini / OpenAI / Groq` من الإعدادات لتفعيل الدردشة السحابية الكاملة."
            q.contains("فكرة", true) || q.contains("عنوان", true) ->
                "إليك 3 قوالب سريعة لتنظيم أفكارك الآن:\n1. الهدف الرئيسي من الملاحظة\n2. ثلاث خطوات عملية للتنفيذ اليوم\n3. موعد المراجعة والنتيجة المتوقعة"
            else ->
                "تم استلام رسالتك ($wc كلمة) في وضع الذكاء المحلي دون إنترنت.\n• يمكنك تحسين النصوص وتلخيصها وتحويلها لقوائم مهام داخل المحرّر مباشرة.\n• لتفعيل الإجابات التوليدية المتقدمة، اختر `Gemini` أو `OpenAI` أو `Groq` من شاشة الإعدادات وأدخل مفتاحك الخاص."
        }
    }

    suspend fun runAction(
        action: AiAction,
        text: String,
        provider: AiProvider,
        apiKey: String,
        model: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        if (provider == AiProvider.OFFLINE_SMART || apiKey.isBlank()) {
            return@withContext Result.success(processOffline(action, text))
        }
        val instruction = when (action) {
            AiAction.IMPROVE -> "حسّن صياغة النص التالي وصحّح الأخطاء الإملائية والنحوية مع الحفاظ على لغته ومعناه. أعد النص المحسّن فقط:"
            AiAction.SUMMARIZE -> "لخّص النص التالي بإيجاز ووضوح بنفس لغة النص:"
            AiAction.GENERATE_TITLE -> "اقترح عنواناً واحداً قصيراً (4 إلى 8 كلمات) للنص التالي بدون أي شرح:"
            AiAction.EXTRACT_POINTS -> "استخرج أهم النقاط من النص التالي في قائمة مرقّمة واضحة:"
            AiAction.TO_LIST -> "حوّل النص التالي إلى قائمة مهام بصيغة Markdown (- [ ] ...):"
            AiAction.TRANSLATE_AR -> "ترجم النص التالي إلى عربية فصيحة سلسة:"
            AiAction.TRANSLATE_EN -> "Translate the following text into clear, natural English:"
        }
        callCloudProvider(
            provider = provider,
            apiKey = apiKey.trim(),
            model = model.ifBlank { provider.defaultModel },
            systemPrompt = "أنت مساعد الكتابة الذكي داخل تطبيق موريومي (Moriyumi). كن دقيقاً ومختصراً ومنظّماً.",
            messages = listOf(ChatMessage(id = "req", role = ChatRole.USER, content = "$instruction\n\n$text")),
        )
    }

    suspend fun sendChat(
        history: List<ChatMessage>,
        userText: String,
        provider: AiProvider,
        apiKey: String,
        model: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        if (provider == AiProvider.OFFLINE_SMART || apiKey.isBlank()) {
            return@withContext Result.success(chatOffline(userText))
        }
        val combined = history.takeLast(10) + ChatMessage(id = "u", role = ChatRole.USER, content = userText)
        callCloudProvider(
            provider = provider,
            apiKey = apiKey.trim(),
            model = model.ifBlank { provider.defaultModel },
            systemPrompt = "أنت مساعد موريومي الذكي للكتابة والإنتاجية وتنظيم الأفكار. أجب بنفس لغة المستخدم بوضوح واحترافية.",
            messages = combined,
        )
    }

    private fun callCloudProvider(
        provider: AiProvider,
        apiKey: String,
        model: String,
        systemPrompt: String,
        messages: List<ChatMessage>,
    ): Result<String> = runCatching {
        val mediaType = "application/json; charset=utf-8".toMediaType()
        if (provider == AiProvider.GEMINI) {
            val url = "${provider.endpoint}/$model:generateContent?key=$apiKey"
            val payload = buildJsonObject {
                put("systemInstruction", buildJsonObject {
                    put("parts", buildJsonArray { add(buildJsonObject { put("text", systemPrompt) }) })
                })
                put("contents", buildJsonArray {
                    messages.forEach { msg ->
                        add(buildJsonObject {
                            put("role", if (msg.role == ChatRole.USER) "user" else "model")
                            put("parts", buildJsonArray { add(buildJsonObject { put("text", msg.content) }) })
                        })
                    }
                })
            }.toString()
            val req = Request.Builder().url(url).post(payload.toRequestBody(mediaType)).build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("فشل اتصال Gemini (HTTP ${resp.code})")
                val root = json.parseToJsonElement(raw).jsonObject
                val text = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("content")?.jsonObject?.get("parts")?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("text")?.jsonPrimitive?.contentOrNull?.trim()
                text?.takeIf { it.isNotBlank() } ?: error("استجابة فارغة من Gemini")
            }
        } else {
            val payload = buildJsonObject {
                put("model", model)
                put("temperature", 0.7)
                put("messages", buildJsonArray {
                    add(buildJsonObject { put("role", "system"); put("content", systemPrompt) })
                    messages.forEach { msg ->
                        add(buildJsonObject {
                            put("role", if (msg.role == ChatRole.USER) "user" else "assistant")
                            put("content", msg.content)
                        })
                    }
                })
            }.toString()
            val req = Request.Builder()
                .url(provider.endpoint)
                .header("Authorization", "Bearer $apiKey")
                .post(payload.toRequestBody(mediaType))
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("فشل اتصال ${provider.labelAr} (HTTP ${resp.code})")
                val root = json.parseToJsonElement(raw).jsonObject
                val text = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull?.trim()
                text?.takeIf { it.isNotBlank() } ?: error("استجابة فارغة من المزوّد")
            }
        }
    }
}

object MoriyumiBackupEngine {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; isLenient = true }

    fun encode(bundle: MoriyumiBackupBundle): String = json.encodeToString(bundle)
    fun decode(rawJson: String): Result<MoriyumiBackupBundle> = runCatching {
        json.decodeFromString<MoriyumiBackupBundle>(rawJson)
    }
}

package com.example.ai

import android.util.Log
import com.example.i18n.AppLanguage
import com.example.model.CricketMatch
import com.example.model.formatDecimal
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

sealed interface AiSummaryState {
    data object Idle : AiSummaryState
    data object Loading : AiSummaryState
    data class Streaming(val text: String) : AiSummaryState
    data class Success(val text: String) : AiSummaryState
    data class Error(val message: String) : AiSummaryState
}

/**
 * Generates real broadcast-style Cricket Match Summaries using Firebase AI Logic (Gemini)
 * with lazy model initialization, explicit thinkingConfig, streaming output, and split-timeout failover.
 */
class BoundaryAiService {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary AI model hit transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamMatchSummary(
        match: CricketMatch,
        language: AppLanguage,
        onChunk: (String) -> Unit
    ): AiSummaryState {
        val prompt = buildMatchPrompt(match, language)
        return try {
            val fullText = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onChunk(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (fullText.isNotBlank()) {
                AiSummaryState.Success(fullText.trim())
            } else {
                AiSummaryState.Error("Empty summary received from AI. Please try again.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI summary timed out", e)
            AiSummaryState.Error("Summary request timed out. Check internet and try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI summary failed", e)
            AiSummaryState.Error(e.localizedMessage ?: "Could not generate AI match summary.")
        }
    }

    private fun buildMatchPrompt(match: CricketMatch, language: AppLanguage): String {
        val langInstruction = if (language == AppLanguage.BN) {
            "Write the summary in natural, exciting sports-broadcast Bengali (বাংলা)."
        } else {
            "Write the summary in crisp, exciting sports-broadcast English."
        }
        val inn1 = match.innings1
        val topBat1 = inn1.batterStats.values.sortedByDescending { it.runs }.take(3)
            .joinToString { "${it.name} ${it.runs}(${it.balls}) [${it.fours}x4,${it.sixes}x6]" }
        val topBowl1 = inn1.bowlerStats.values.sortedByDescending { it.wickets }.take(3)
            .joinToString { "${it.name} ${it.wickets}/${it.runsConceded} (${it.oversText} ov)" }

        val inn2Block = match.innings2?.let { inn2 ->
            val topBat2 = inn2.batterStats.values.sortedByDescending { it.runs }.take(3)
                .joinToString { "${it.name} ${it.runs}(${it.balls}) [${it.fours}x4,${it.sixes}x6]" }
            val topBowl2 = inn2.bowlerStats.values.sortedByDescending { it.wickets }.take(3)
                .joinToString { "${it.name} ${it.wickets}/${it.runsConceded} (${it.oversText} ov)" }
            """
            Innings 2: ${inn2.battingTeamName} ${inn2.totalRuns}/${inn2.wickets} in ${inn2.oversText}/${match.oversLimit} overs (Target ${inn2.targetRuns ?: "-"}, RR ${formatDecimal(inn2.runRate)})
            Top Batters: ${topBat2.ifBlank { "None yet" }}
            Top Bowlers: ${topBowl2.ifBlank { "None yet" }}
            """.trimIndent()
        } ?: "Innings 2: Not started yet"

        return """
            You are a professional cricket commentator for the Cricket Scoring App.
            $langInstruction
            Keep it concise (4-6 energetic sentences + 2 bullet key takeaways). Mention standout performances and momentum.

            Match: ${match.title}
            Venue: ${match.venue.ifBlank { "Local Ground" }}
            Format: ${match.oversLimit} overs per side, ${match.playersPerTeam} players
            Toss: ${match.tossWinner} chose to ${match.tossDecision.label}
            Status: ${match.status.label} | ${match.resultText}

            Innings 1: ${inn1.battingTeamName} ${inn1.totalRuns}/${inn1.wickets} in ${inn1.oversText}/${match.oversLimit} overs (RR ${formatDecimal(inn1.runRate)}, Extras ${inn1.totalExtras})
            Top Batters: ${topBat1.ifBlank { "None yet" }}
            Top Bowlers: ${topBowl1.ifBlank { "None yet" }}

            $inn2Block
        """.trimIndent()
    }

    private companion object {
        const val TAG = "BoundaryAI"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }
}

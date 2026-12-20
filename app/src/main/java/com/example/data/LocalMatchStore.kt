package com.example.data

import android.content.Context
import com.example.model.BallEvent
import com.example.model.BatterStat
import com.example.model.BowlerStat
import com.example.model.CricketMatch
import com.example.model.DismissalType
import com.example.model.ExtraType
import com.example.model.FallOfWicket
import com.example.model.InningsState
import com.example.model.MatchRules
import com.example.model.MatchStatus
import com.example.model.OverSummary
import com.example.model.Player
import com.example.model.TossDecision
import org.json.JSONArray
import org.json.JSONObject

/**
 * Instant zero-dependency device auto-save store using SharedPreferences + org.json.
 * Persists the active match, undo history stack, and dark-theme preference locally so
 * no ball or match is ever lost even without internet connectivity.
 */
class LocalMatchStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveActiveMatch(match: CricketMatch?) {
        prefs.edit().apply {
            if (match == null) remove(KEY_ACTIVE_MATCH)
            else putString(KEY_ACTIVE_MATCH, encodeMatch(match).toString())
        }.apply()
    }

    fun loadActiveMatch(): CricketMatch? {
        val raw = prefs.getString(KEY_ACTIVE_MATCH, null) ?: return null
        return runCatching { decodeMatch(JSONObject(raw)) }.getOrNull()
    }

    fun saveUndoStack(stack: List<CricketMatch>) {
        val arr = JSONArray()
        stack.takeLast(MAX_UNDO_SAVED).forEach { arr.put(encodeMatch(it)) }
        prefs.edit().putString(KEY_UNDO_STACK, arr.toString()).apply()
    }

    fun loadUndoStack(): List<CricketMatch> {
        val raw = prefs.getString(KEY_UNDO_STACK, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                runCatching { decodeMatch(arr.getJSONObject(i)) }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    fun saveLocalHistory(matches: List<CricketMatch>) {
        val arr = JSONArray()
        matches.take(50).forEach { arr.put(encodeMatch(it)) }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    fun loadLocalHistory(): List<CricketMatch> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                runCatching { decodeMatch(arr.getJSONObject(i)) }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    fun saveDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
    }

    fun loadDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, false)

    private fun encodeMatch(m: CricketMatch): JSONObject = JSONObject().apply {
        put("id", m.id)
        put("title", m.title)
        put("venue", m.venue)
        put("teamAName", m.teamAName)
        put("teamBName", m.teamBName)
        put("teamAPlayers", encodePlayers(m.teamAPlayers))
        put("teamBPlayers", encodePlayers(m.teamBPlayers))
        put("oversLimit", m.oversLimit)
        put("playersPerTeam", m.playersPerTeam)
        put("tossWinner", m.tossWinner)
        put("tossDecision", m.tossDecision.name)
        put("rules", JSONObject().apply {
            put("freeHitOnNoBall", m.rules.freeHitOnNoBall)
            put("wideRunPenalty", m.rules.wideRunPenalty)
            put("noBallRunPenalty", m.rules.noBallRunPenalty)
            put("lastManStanding", m.rules.lastManStanding)
        })
        put("status", m.status.name)
        put("currentInningsNumber", m.currentInningsNumber)
        put("innings1", encodeInnings(m.innings1))
        if (m.innings2 != null) put("innings2", encodeInnings(m.innings2))
        put("resultText", m.resultText)
        put("shareCode", m.shareCode)
        put("sharingEnabled", m.sharingEnabled)
        put("updatedAtMillis", m.updatedAtMillis)
    }

    private fun decodeMatch(o: JSONObject): CricketMatch {
        val rulesObj = o.optJSONObject("rules")
        val rules = MatchRules(
            freeHitOnNoBall = rulesObj?.optBoolean("freeHitOnNoBall", true) ?: true,
            wideRunPenalty = rulesObj?.optInt("wideRunPenalty", 1) ?: 1,
            noBallRunPenalty = rulesObj?.optInt("noBallRunPenalty", 1) ?: 1,
            lastManStanding = rulesObj?.optBoolean("lastManStanding", false) ?: false
        )
        return CricketMatch(
            id = o.getString("id"),
            title = o.getString("title"),
            venue = o.optString("venue", ""),
            teamAName = o.getString("teamAName"),
            teamBName = o.getString("teamBName"),
            teamAPlayers = decodePlayers(o.getJSONArray("teamAPlayers")),
            teamBPlayers = decodePlayers(o.getJSONArray("teamBPlayers")),
            oversLimit = o.getInt("oversLimit"),
            playersPerTeam = o.getInt("playersPerTeam"),
            tossWinner = o.getString("tossWinner"),
            tossDecision = enumValues<TossDecision>().firstOrNull { it.name == o.optString("tossDecision") } ?: TossDecision.BAT,
            rules = rules,
            status = enumValues<MatchStatus>().firstOrNull { it.name == o.optString("status") } ?: MatchStatus.LIVE,
            currentInningsNumber = o.optInt("currentInningsNumber", 1),
            innings1 = decodeInnings(o.getJSONObject("innings1")),
            innings2 = o.optJSONObject("innings2")?.let { decodeInnings(it) },
            resultText = o.optString("resultText", ""),
            shareCode = o.optString("shareCode", ""),
            sharingEnabled = o.optBoolean("sharingEnabled", false),
            updatedAtMillis = o.optLong("updatedAtMillis", 0L)
        )
    }

    private fun encodePlayers(players: List<Player>): JSONArray = JSONArray().apply {
        players.forEach { p ->
            put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("jerseyNumber", p.jerseyNumber)
                put("roleTag", p.roleTag)
            })
        }
    }

    private fun decodePlayers(arr: JSONArray): List<Player> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        Player(o.getString("id"), o.getString("name"), o.optInt("jerseyNumber", i + 1), o.optString("roleTag", ""))
    }

    private fun encodeInnings(inn: InningsState): JSONObject = JSONObject().apply {
        put("inningsNumber", inn.inningsNumber)
        put("battingTeamName", inn.battingTeamName)
        put("bowlingTeamName", inn.bowlingTeamName)
        put("totalRuns", inn.totalRuns)
        put("wickets", inn.wickets)
        put("legalBalls", inn.legalBalls)
        if (inn.targetRuns != null) put("targetRuns", inn.targetRuns)
        put("wides", inn.wides)
        put("noBalls", inn.noBalls)
        put("byes", inn.byes)
        put("legByes", inn.legByes)
        put("strikerId", inn.strikerId)
        put("nonStrikerId", inn.nonStrikerId)
        put("currentBowlerId", inn.currentBowlerId)
        put("lastCompletedBowlerId", inn.lastCompletedBowlerId)
        put("nextBallFreeHit", inn.nextBallFreeHit)
        put("partnershipRuns", inn.partnershipRuns)
        put("partnershipBalls", inn.partnershipBalls)
        put("needsNewBatter", inn.needsNewBatter)
        put("needsNewBowler", inn.needsNewBowler)
        put("isCompleted", inn.isCompleted)
        put("currentOverRuns", inn.currentOverRuns)
        put("currentOverLegalBalls", inn.currentOverLegalBalls)
        put("currentOverWickets", inn.currentOverWickets)
        put("currentOverBatExtrasRuns", inn.currentOverBatExtrasRuns)
        put("batters", JSONArray().apply {
            inn.batterStats.values.forEach { b ->
                put(JSONObject().apply {
                    put("playerId", b.playerId); put("name", b.name)
                    put("runs", b.runs); put("balls", b.balls)
                    put("fours", b.fours); put("sixes", b.sixes)
                    put("out", b.out); put("dismissalText", b.dismissalText)
                    if (b.dismissalType != null) put("dismissalType", b.dismissalType.name)
                    put("battedOrder", b.battedOrder)
                })
            }
        })
        put("bowlers", JSONArray().apply {
            inn.bowlerStats.values.forEach { bw ->
                put(JSONObject().apply {
                    put("playerId", bw.playerId); put("name", bw.name)
                    put("legalBalls", bw.legalBalls); put("runsConceded", bw.runsConceded)
                    put("wickets", bw.wickets); put("maidens", bw.maidens)
                    put("wides", bw.wides); put("noBalls", bw.noBalls)
                    put("dots", bw.dots); put("foursConceded", bw.foursConceded)
                    put("sixesConceded", bw.sixesConceded)
                })
            }
        })
        put("fallOfWickets", JSONArray().apply {
            inn.fallOfWickets.forEach { f ->
                put(JSONObject().apply {
                    put("wicketNumber", f.wicketNumber); put("batterName", f.batterName)
                    put("scoreAtFall", f.scoreAtFall); put("oversText", f.oversText)
                    put("dismissalText", f.dismissalText)
                })
            }
        })
        put("currentOverBalls", encodeBalls(inn.currentOverBalls))
        put("ballHistory", encodeBalls(inn.ballHistory))
        put("overSummaries", JSONArray().apply {
            inn.overSummaries.forEach { s ->
                put(JSONObject().apply {
                    put("overNumber", s.overNumber); put("bowlerName", s.bowlerName)
                    put("runs", s.runs); put("wickets", s.wickets)
                    put("isMaiden", s.isMaiden)
                    put("ballLabels", JSONArray(s.ballLabels))
                })
            }
        })
    }

    private fun decodeInnings(o: JSONObject): InningsState {
        val batters = mutableMapOf<String, BatterStat>()
        o.optJSONArray("batters")?.let { arr ->
            for (i in 0 until arr.length()) {
                val b = arr.getJSONObject(i)
                val dt = b.optString("dismissalType", "").let { name ->
                    enumValues<DismissalType>().firstOrNull { it.name == name }
                }
                val stat = BatterStat(
                    playerId = b.getString("playerId"), name = b.getString("name"),
                    runs = b.optInt("runs", 0), balls = b.optInt("balls", 0),
                    fours = b.optInt("fours", 0), sixes = b.optInt("sixes", 0),
                    out = b.optBoolean("out", false), dismissalText = b.optString("dismissalText", "not out"),
                    dismissalType = dt, battedOrder = b.optInt("battedOrder", i + 1)
                )
                batters[stat.playerId] = stat
            }
        }
        val bowlers = mutableMapOf<String, BowlerStat>()
        o.optJSONArray("bowlers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val bw = arr.getJSONObject(i)
                val stat = BowlerStat(
                    playerId = bw.getString("playerId"), name = bw.getString("name"),
                    legalBalls = bw.optInt("legalBalls", 0), runsConceded = bw.optInt("runsConceded", 0),
                    wickets = bw.optInt("wickets", 0), maidens = bw.optInt("maidens", 0),
                    wides = bw.optInt("wides", 0), noBalls = bw.optInt("noBalls", 0),
                    dots = bw.optInt("dots", 0), foursConceded = bw.optInt("foursConceded", 0),
                    sixesConceded = bw.optInt("sixesConceded", 0)
                )
                bowlers[stat.playerId] = stat
            }
        }
        val fow = o.optJSONArray("fallOfWickets")?.let { arr ->
            (0 until arr.length()).map { i ->
                val f = arr.getJSONObject(i)
                FallOfWicket(
                    f.optInt("wicketNumber", i + 1), f.optString("batterName", ""),
                    f.optInt("scoreAtFall", 0), f.optString("oversText", "0.0"),
                    f.optString("dismissalText", "")
                )
            }
        } ?: emptyList()

        val summaries = o.optJSONArray("overSummaries")?.let { arr ->
            (0 until arr.length()).map { i ->
                val s = arr.getJSONObject(i)
                val labelsArr = s.optJSONArray("ballLabels")
                val labels = if (labelsArr != null) (0 until labelsArr.length()).map { labelsArr.optString(it) } else emptyList()
                OverSummary(s.optInt("overNumber", i + 1), s.optString("bowlerName", ""), s.optInt("runs", 0), s.optInt("wickets", 0), s.optBoolean("isMaiden", false), labels)
            }
        } ?: emptyList()

        return InningsState(
            inningsNumber = o.optInt("inningsNumber", 1),
            battingTeamName = o.getString("battingTeamName"),
            bowlingTeamName = o.getString("bowlingTeamName"),
            totalRuns = o.optInt("totalRuns", 0),
            wickets = o.optInt("wickets", 0),
            legalBalls = o.optInt("legalBalls", 0),
            targetRuns = if (o.has("targetRuns")) o.optInt("targetRuns") else null,
            wides = o.optInt("wides", 0),
            noBalls = o.optInt("noBalls", 0),
            byes = o.optInt("byes", 0),
            legByes = o.optInt("legByes", 0),
            strikerId = o.optString("strikerId", ""),
            nonStrikerId = o.optString("nonStrikerId", ""),
            currentBowlerId = o.optString("currentBowlerId", ""),
            lastCompletedBowlerId = o.optString("lastCompletedBowlerId", ""),
            nextBallFreeHit = o.optBoolean("nextBallFreeHit", false),
            partnershipRuns = o.optInt("partnershipRuns", 0),
            partnershipBalls = o.optInt("partnershipBalls", 0),
            needsNewBatter = o.optBoolean("needsNewBatter", false),
            needsNewBowler = o.optBoolean("needsNewBowler", false),
            isCompleted = o.optBoolean("isCompleted", false),
            batterStats = batters,
            bowlerStats = bowlers,
            fallOfWickets = fow,
            currentOverBalls = o.optJSONArray("currentOverBalls")?.let { decodeBalls(it) } ?: emptyList(),
            ballHistory = o.optJSONArray("ballHistory")?.let { decodeBalls(it) } ?: emptyList(),
            overSummaries = summaries,
            currentOverRuns = o.optInt("currentOverRuns", 0),
            currentOverLegalBalls = o.optInt("currentOverLegalBalls", 0),
            currentOverWickets = o.optInt("currentOverWickets", 0),
            currentOverBatExtrasRuns = o.optInt("currentOverBatExtrasRuns", 0)
        )
    }

    private fun encodeBalls(balls: List<BallEvent>): JSONArray = JSONArray().apply {
        balls.forEach { b ->
            put(JSONObject().apply {
                put("overNumber", b.overNumber); put("ballInOver", b.ballInOver)
                put("batterId", b.batterId); put("batterName", b.batterName)
                put("bowlerId", b.bowlerId); put("bowlerName", b.bowlerName)
                put("batRuns", b.batRuns); put("extraRuns", b.extraRuns)
                put("extraType", b.extraType.name); put("isLegal", b.isLegal)
                put("wicket", b.wicket)
                if (b.dismissalType != null) put("dismissalType", b.dismissalType.name)
                if (b.dismissedBatterId != null) put("dismissedBatterId", b.dismissedBatterId)
                if (b.dismissedBatterName != null) put("dismissedBatterName", b.dismissedBatterName)
                put("fielderName", b.fielderName); put("dismissalText", b.dismissalText)
                put("freeHitDelivery", b.freeHitDelivery)
                put("totalRunsOnBall", b.totalRunsOnBall); put("label", b.label)
            })
        }
    }

    private fun decodeBalls(arr: JSONArray): List<BallEvent> = (0 until arr.length()).map { i ->
        val b = arr.getJSONObject(i)
        BallEvent(
            overNumber = b.optInt("overNumber", 0),
            ballInOver = b.optInt("ballInOver", 0),
            batterId = b.optString("batterId", ""),
            batterName = b.optString("batterName", ""),
            bowlerId = b.optString("bowlerId", ""),
            bowlerName = b.optString("bowlerName", ""),
            batRuns = b.optInt("batRuns", 0),
            extraRuns = b.optInt("extraRuns", 0),
            extraType = enumValues<ExtraType>().firstOrNull { it.name == b.optString("extraType") } ?: ExtraType.NONE,
            isLegal = b.optBoolean("isLegal", true),
            wicket = b.optBoolean("wicket", false),
            dismissalType = b.optString("dismissalType", "").let { name -> enumValues<DismissalType>().firstOrNull { it.name == name } },
            dismissedBatterId = if (b.has("dismissedBatterId")) b.optString("dismissedBatterId") else null,
            dismissedBatterName = if (b.has("dismissedBatterName")) b.optString("dismissedBatterName") else null,
            fielderName = b.optString("fielderName", ""),
            dismissalText = b.optString("dismissalText", ""),
            freeHitDelivery = b.optBoolean("freeHitDelivery", false),
            totalRunsOnBall = b.optInt("totalRunsOnBall", 0),
            label = b.optString("label", "")
        )
    }

    private companion object {
        const val PREFS_NAME = "cricket_pulse_local_store"
        const val KEY_ACTIVE_MATCH = "active_match"
        const val KEY_UNDO_STACK = "undo_stack"
        const val KEY_HISTORY = "local_history"
        const val KEY_DARK_THEME = "dark_theme_v2"
        const val MAX_UNDO_SAVED = 30
    }
}

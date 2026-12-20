package com.example.engine

import com.example.model.BallEvent
import com.example.model.BatterStat
import com.example.model.BowlerStat
import com.example.model.CelebrationEvent
import com.example.model.CelebrationType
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
import com.example.model.formatOvers
import java.util.UUID

data class ScoringResult(
    val match: CricketMatch,
    val celebration: CelebrationEvent? = null,
    val milestone: CelebrationEvent? = null
)

object CricketScoringEngine {

    fun defaultPlayers(prefix: String, count: Int): List<Player> {
        val safeCount = count.coerceIn(2, 22)
        return (1..safeCount).map { idx ->
            val role = when (idx) {
                1 -> "C"
                2 -> "WK"
                else -> ""
            }
            Player(
                id = "${prefix.lowercase().replace(" ", "_")}_p$idx",
                name = "$prefix $idx",
                jerseyNumber = idx,
                roleTag = role
            )
        }
    }

    fun generateShareCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }

    fun createMatch(
        teamAName: String,
        teamBName: String,
        teamAPlayers: List<Player>,
        teamBPlayers: List<Player>,
        oversLimit: Int,
        tossWinner: String,
        tossDecision: TossDecision,
        strikerId: String,
        nonStrikerId: String,
        openingBowlerId: String,
        venue: String = "",
        rules: MatchRules = MatchRules()
    ): CricketMatch {
        val cleanA = teamAName.trim().ifEmpty { "Team A" }.take(40)
        val cleanB = teamBName.trim().ifEmpty { "Team B" }.take(40)
        val battingFirst = when {
            tossWinner == cleanA && tossDecision == TossDecision.BAT -> cleanA
            tossWinner == cleanA && tossDecision == TossDecision.BOWL -> cleanB
            tossWinner == cleanB && tossDecision == TossDecision.BAT -> cleanB
            else -> cleanA
        }
        val bowlingFirst = if (battingFirst == cleanA) cleanB else cleanA
        val battingSquad = if (battingFirst == cleanA) teamAPlayers else teamBPlayers
        val bowlingSquad = if (bowlingFirst == cleanA) teamAPlayers else teamBPlayers

        val sPlayer = battingSquad.firstOrNull { it.id == strikerId } ?: battingSquad[0]
        val nsPlayer = battingSquad.firstOrNull { it.id == nonStrikerId && it.id != sPlayer.id }
            ?: battingSquad.first { it.id != sPlayer.id }
        val bPlayer = bowlingSquad.firstOrNull { it.id == openingBowlerId } ?: bowlingSquad[0]

        val initialBatters = mapOf(
            sPlayer.id to BatterStat(sPlayer.id, sPlayer.name, battedOrder = 1),
            nsPlayer.id to BatterStat(nsPlayer.id, nsPlayer.name, battedOrder = 2)
        )
        val initialBowlers = mapOf(
            bPlayer.id to BowlerStat(bPlayer.id, bPlayer.name)
        )

        val innings1 = InningsState(
            inningsNumber = 1,
            battingTeamName = battingFirst,
            bowlingTeamName = bowlingFirst,
            strikerId = sPlayer.id,
            nonStrikerId = nsPlayer.id,
            currentBowlerId = bPlayer.id,
            batterStats = initialBatters,
            bowlerStats = initialBowlers
        )

        val matchId = "m_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        return CricketMatch(
            id = matchId,
            title = "$cleanA vs $cleanB",
            venue = venue.trim().take(80),
            teamAName = cleanA,
            teamBName = cleanB,
            teamAPlayers = teamAPlayers,
            teamBPlayers = teamBPlayers,
            oversLimit = oversLimit.coerceIn(1, 100),
            playersPerTeam = minOf(teamAPlayers.size, teamBPlayers.size).coerceIn(2, 22),
            tossWinner = tossWinner,
            tossDecision = tossDecision,
            rules = rules,
            status = MatchStatus.LIVE,
            currentInningsNumber = 1,
            innings1 = innings1,
            resultText = "$battingFirst batting first",
            shareCode = generateShareCode(),
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun startSecondInnings(
        match: CricketMatch,
        strikerId: String,
        nonStrikerId: String,
        openingBowlerId: String
    ): CricketMatch {
        val batSecond = match.innings1.bowlingTeamName
        val bowlSecond = match.innings1.battingTeamName
        val batSquad = if (batSecond == match.teamAName) match.teamAPlayers else match.teamBPlayers
        val bowlSquad = if (bowlSecond == match.teamAName) match.teamAPlayers else match.teamBPlayers
        val target = match.innings1.totalRuns + 1

        val sPlayer = batSquad.firstOrNull { it.id == strikerId } ?: batSquad[0]
        val nsPlayer = batSquad.firstOrNull { it.id == nonStrikerId && it.id != sPlayer.id }
            ?: batSquad.first { it.id != sPlayer.id }
        val bPlayer = bowlSquad.firstOrNull { it.id == openingBowlerId } ?: bowlSquad[0]

        val innings2 = InningsState(
            inningsNumber = 2,
            battingTeamName = batSecond,
            bowlingTeamName = bowlSecond,
            targetRuns = target,
            strikerId = sPlayer.id,
            nonStrikerId = nsPlayer.id,
            currentBowlerId = bPlayer.id,
            batterStats = mapOf(
                sPlayer.id to BatterStat(sPlayer.id, sPlayer.name, battedOrder = 1),
                nsPlayer.id to BatterStat(nsPlayer.id, nsPlayer.name, battedOrder = 2)
            ),
            bowlerStats = mapOf(
                bPlayer.id to BowlerStat(bPlayer.id, bPlayer.name)
            )
        )

        return match.copy(
            status = MatchStatus.LIVE,
            currentInningsNumber = 2,
            innings2 = innings2,
            resultText = "$batSecond need $target runs in ${match.oversLimit * 6} balls",
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun recordBall(
        match: CricketMatch,
        batRuns: Int = 0,
        extraType: ExtraType = ExtraType.NONE,
        extraAdditionalRuns: Int = 0,
        isWicket: Boolean = false,
        dismissalType: DismissalType? = null,
        dismissedBatterId: String? = null,
        fielderName: String = ""
    ): ScoringResult {
        if (match.status != MatchStatus.LIVE) return ScoringResult(match)
        val inn = match.activeInnings
        if (inn.needsNewBatter || inn.needsNewBowler || inn.isCompleted) return ScoringResult(match)

        val striker = inn.batterStats[inn.strikerId]
            ?: match.battingPlayers.firstOrNull { it.id == inn.strikerId }?.let { BatterStat(it.id, it.name, battedOrder = inn.batterStats.size + 1) }
            ?: return ScoringResult(match)
        val nonStriker = inn.batterStats[inn.nonStrikerId]
            ?: match.battingPlayers.firstOrNull { it.id == inn.nonStrikerId }?.let { BatterStat(it.id, it.name, battedOrder = inn.batterStats.size + 2) }
            ?: return ScoringResult(match)
        val bowler = inn.bowlerStats[inn.currentBowlerId]
            ?: match.bowlingPlayers.firstOrNull { it.id == inn.currentBowlerId }?.let { BowlerStat(it.id, it.name) }
            ?: return ScoringResult(match)

        val isFreeHit = inn.nextBallFreeHit
        val rules = match.rules

        val isLegal: Boolean
        val runsToBatter: Int
        val totalExtraRuns: Int
        val addWides: Int
        val addNoBalls: Int
        val addByes: Int
        val addLegByes: Int
        val bowlerChargeRuns: Int
        val batterBallFaced: Boolean
        val rotationRuns: Int
        var nextFreeHit = false

        when (extraType) {
            ExtraType.NONE -> {
                isLegal = true
                runsToBatter = batRuns.coerceIn(0, 7)
                totalExtraRuns = 0
                addWides = 0; addNoBalls = 0; addByes = 0; addLegByes = 0
                bowlerChargeRuns = runsToBatter
                batterBallFaced = true
                rotationRuns = runsToBatter
            }
            ExtraType.WIDE -> {
                isLegal = false
                runsToBatter = 0
                val extraAdd = extraAdditionalRuns.coerceIn(0, 6)
                totalExtraRuns = rules.wideRunPenalty + extraAdd
                addWides = totalExtraRuns; addNoBalls = 0; addByes = 0; addLegByes = 0
                bowlerChargeRuns = totalExtraRuns
                batterBallFaced = false
                rotationRuns = extraAdd
                // Free hit carries over after a Wide
                nextFreeHit = isFreeHit
            }
            ExtraType.NO_BALL -> {
                isLegal = false
                runsToBatter = batRuns.coerceIn(0, 6)
                val extraAdd = extraAdditionalRuns.coerceIn(0, 4) // e.g., bye/leg-bye off NB
                totalExtraRuns = rules.noBallRunPenalty + extraAdd
                addWides = 0; addNoBalls = rules.noBallRunPenalty + extraAdd; addByes = 0; addLegByes = 0
                bowlerChargeRuns = rules.noBallRunPenalty + runsToBatter
                batterBallFaced = true
                rotationRuns = runsToBatter + extraAdd
                nextFreeHit = rules.freeHitOnNoBall
            }
            ExtraType.BYE -> {
                isLegal = true
                runsToBatter = 0
                val bRuns = extraAdditionalRuns.coerceIn(1, 6)
                totalExtraRuns = bRuns
                addWides = 0; addNoBalls = 0; addByes = bRuns; addLegByes = 0
                bowlerChargeRuns = 0 // Byes aren't charged to bowler
                batterBallFaced = true
                rotationRuns = bRuns
            }
            ExtraType.LEG_BYE -> {
                isLegal = true
                runsToBatter = 0
                val lbRuns = extraAdditionalRuns.coerceIn(1, 6)
                totalExtraRuns = lbRuns
                addWides = 0; addNoBalls = 0; addByes = 0; addLegByes = lbRuns
                bowlerChargeRuns = 0
                batterBallFaced = true
                rotationRuns = lbRuns
            }
        }

        // Validate wicket against Free Hit / Wide / No Ball rules
        val effectiveWicket = isWicket && dismissalType != null && when {
            isFreeHit && !dismissalType.allowedOnFreeHit -> false
            extraType == ExtraType.WIDE && !dismissalType.allowedOnWide -> false
            extraType == ExtraType.NO_BALL && !dismissalType.allowedOnNoBall -> false
            else -> true
        }

        val totalBallRuns = runsToBatter + totalExtraRuns
        val newLegalBalls = inn.legalBalls + if (isLegal) 1 else 0
        val newTotalRuns = inn.totalRuns + totalBallRuns
        val newWickets = inn.wickets + if (effectiveWicket) 1 else 0
        val overCompleted = isLegal && (newLegalBalls % 6 == 0)

        // Update Striker stats
        val prevStrikerRuns = striker.runs
        var updatedStriker = striker.copy(
            runs = striker.runs + runsToBatter,
            balls = striker.balls + if (batterBallFaced) 1 else 0,
            fours = striker.fours + if (runsToBatter == 4) 1 else 0,
            sixes = striker.sixes + if (runsToBatter == 6) 1 else 0
        )
        var updatedNonStriker = nonStriker

        // Dismissal formatting & application
        val outId = if (effectiveWicket) (dismissedBatterId ?: striker.playerId) else null
        val outName = if (outId == nonStriker.playerId) nonStriker.name else striker.name
        val cleanFielder = fielderName.trim()
        val dismissalText = if (effectiveWicket && dismissalType != null) {
            formatDismissal(dismissalType, bowler.name, cleanFielder)
        } else ""

        if (effectiveWicket && dismissalType != null) {
            if (outId == nonStriker.playerId) {
                updatedNonStriker = updatedNonStriker.copy(
                    out = true,
                    dismissalText = dismissalText,
                    dismissalType = dismissalType
                )
            } else {
                updatedStriker = updatedStriker.copy(
                    out = true,
                    dismissalText = dismissalText,
                    dismissalType = dismissalType
                )
            }
        }

        val updatedBatterStats = inn.batterStats.toMutableMap().apply {
            put(updatedStriker.playerId, updatedStriker)
            put(updatedNonStriker.playerId, updatedNonStriker)
        }

        // Update Bowler stats
        val overChargeTotal = inn.currentOverBatExtrasRuns + bowlerChargeRuns
        val maidenAward = if (overCompleted && overChargeTotal == 0) 1 else 0
        val isDot = isLegal && totalBallRuns == 0 && !effectiveWicket
        val updatedBowler = bowler.copy(
            legalBalls = bowler.legalBalls + if (isLegal) 1 else 0,
            runsConceded = bowler.runsConceded + bowlerChargeRuns,
            wickets = bowler.wickets + if (effectiveWicket && dismissalType?.bowlerCredited == true) 1 else 0,
            maidens = bowler.maidens + maidenAward,
            wides = bowler.wides + addWides,
            noBalls = bowler.noBalls + addNoBalls,
            dots = bowler.dots + if (isDot) 1 else 0,
            foursConceded = bowler.foursConceded + if (runsToBatter == 4) 1 else 0,
            sixesConceded = bowler.sixesConceded + if (runsToBatter == 6) 1 else 0
        )
        val updatedBowlerStats = inn.bowlerStats.toMutableMap().apply {
            put(updatedBowler.playerId, updatedBowler)
        }

        // Build ball label
        val ballLabel = buildBallLabel(
            batRuns = runsToBatter,
            extraType = extraType,
            extraRuns = totalExtraRuns,
            extraAdditionalRuns = extraAdditionalRuns,
            isWicket = effectiveWicket
        )

        val currentOverIndex = inn.legalBalls / 6
        val ballInOver = if (overCompleted) 6 else newLegalBalls % 6
        val ballEvent = BallEvent(
            overNumber = currentOverIndex,
            ballInOver = ballInOver,
            batterId = striker.playerId,
            batterName = striker.name,
            bowlerId = bowler.playerId,
            bowlerName = bowler.name,
            batRuns = runsToBatter,
            extraRuns = totalExtraRuns,
            extraType = extraType,
            isLegal = isLegal,
            wicket = effectiveWicket,
            dismissalType = if (effectiveWicket) dismissalType else null,
            dismissedBatterId = outId,
            dismissedBatterName = if (effectiveWicket) outName else null,
            fielderName = cleanFielder,
            dismissalText = dismissalText,
            freeHitDelivery = isFreeHit,
            totalRunsOnBall = totalBallRuns,
            label = ballLabel
        )

        val newFowList = if (effectiveWicket) {
            inn.fallOfWickets + FallOfWicket(
                wicketNumber = newWickets,
                batterName = outName,
                scoreAtFall = newTotalRuns,
                oversText = formatOvers(newLegalBalls),
                dismissalText = dismissalText
            )
        } else inn.fallOfWickets

        val newCurrentOverBalls = inn.currentOverBalls + ballEvent
        val newOverSummaries = if (overCompleted) {
            inn.overSummaries + OverSummary(
                overNumber = currentOverIndex + 1,
                bowlerName = bowler.name,
                runs = inn.currentOverRuns + totalBallRuns,
                wickets = inn.currentOverWickets + if (effectiveWicket) 1 else 0,
                isMaiden = maidenAward == 1,
                ballLabels = newCurrentOverBalls.map { it.label }
            )
        } else inn.overSummaries

        // Strike rotation
        var nextStrikerId = inn.strikerId
        var nextNonStrikerId = inn.nonStrikerId
        if (rotationRuns % 2 == 1) {
            val tmp = nextStrikerId
            nextStrikerId = nextNonStrikerId
            nextNonStrikerId = tmp
        }
        // End of over swaps strike
        if (overCompleted) {
            val tmp = nextStrikerId
            nextStrikerId = nextNonStrikerId
            nextNonStrikerId = tmp
        }

        // Check innings / match completion
        val target = inn.targetRuns
        val chasedTarget = target != null && newTotalRuns >= target
        val allOut = newWickets >= match.maxWickets()
        val oversFinished = newLegalBalls >= match.oversLimit * 6
        val inningsEnded = chasedTarget || allOut || oversFinished

        // Partnership tracking
        val nextPartnershipRuns = if (effectiveWicket) 0 else inn.partnershipRuns + totalBallRuns
        val nextPartnershipBalls = if (effectiveWicket) 0 else inn.partnershipBalls + if (isLegal) 1 else 0

        // Check if replacement batter/bowler needed
        val hasAvailableNextBatter = match.battingPlayers.any { p ->
            val st = updatedBatterStats[p.id]
            (st == null || !st.out) && p.id != nextStrikerId && p.id != nextNonStrikerId
        }
        val effectiveInningsEnded = inningsEnded || (effectiveWicket && !hasAvailableNextBatter && !match.rules.lastManStanding)
        val needsNewBatter = !effectiveInningsEnded && effectiveWicket && hasAvailableNextBatter
        if (needsNewBatter && outId != null) {
            if (outId == nextStrikerId) nextStrikerId = ""
            else if (outId == nextNonStrikerId) nextNonStrikerId = ""
            else nextStrikerId = ""
        }
        val needsNewBowler = !effectiveInningsEnded && overCompleted && match.bowlingPlayers.size >= 1

        val updatedInnings = inn.copy(
            totalRuns = newTotalRuns,
            wickets = newWickets,
            legalBalls = newLegalBalls,
            wides = inn.wides + addWides,
            noBalls = inn.noBalls + addNoBalls,
            byes = inn.byes + addByes,
            legByes = inn.legByes + addLegByes,
            strikerId = nextStrikerId,
            nonStrikerId = nextNonStrikerId,
            currentBowlerId = if (needsNewBowler) "" else inn.currentBowlerId,
            lastCompletedBowlerId = if (overCompleted) bowler.playerId else inn.lastCompletedBowlerId,
            nextBallFreeHit = if (effectiveInningsEnded) false else nextFreeHit,
            partnershipRuns = nextPartnershipRuns,
            partnershipBalls = nextPartnershipBalls,
            needsNewBatter = needsNewBatter,
            needsNewBowler = needsNewBowler,
            isCompleted = effectiveInningsEnded,
            batterStats = updatedBatterStats,
            bowlerStats = updatedBowlerStats,
            fallOfWickets = newFowList,
            currentOverBalls = if (overCompleted) emptyList() else newCurrentOverBalls,
            ballHistory = inn.ballHistory + ballEvent,
            overSummaries = newOverSummaries,
            currentOverRuns = if (overCompleted) 0 else inn.currentOverRuns + totalBallRuns,
            currentOverLegalBalls = if (overCompleted) 0 else inn.currentOverLegalBalls + if (isLegal) 1 else 0,
            currentOverWickets = if (overCompleted) 0 else inn.currentOverWickets + if (effectiveWicket) 1 else 0,
            currentOverBatExtrasRuns = if (overCompleted) 0 else overChargeTotal
        )

        var newStatus = match.status
        var newResultText = match.resultText
        if (effectiveInningsEnded) {
            if (match.currentInningsNumber == 1) {
                newStatus = MatchStatus.INNINGS_BREAK
                val targetNeeded = updatedInnings.totalRuns + 1
                newResultText = "${updatedInnings.bowlingTeamName} need $targetNeeded runs to win"
            } else {
                newStatus = MatchStatus.COMPLETED
                val score1 = match.innings1.totalRuns
                val score2 = updatedInnings.totalRuns
                newResultText = when {
                    score2 > score1 -> {
                        val wktsLeft = (match.maxWickets() - updatedInnings.wickets).coerceAtLeast(1)
                        val ballsLeft = (match.oversLimit * 6 - updatedInnings.legalBalls).coerceAtLeast(0)
                        "${updatedInnings.battingTeamName} won by $wktsLeft wkt${if (wktsLeft == 1) "" else "s"} ($ballsLeft balls left)!"
                    }
                    score1 > score2 -> {
                        val margin = score1 - score2
                        "${match.innings1.battingTeamName} won by $margin run${if (margin == 1) "" else "s"}!"
                    }
                    else -> "Match Tied! Both scored $score1"
                }
            }
        } else if (match.currentInningsNumber == 2 && target != null) {
            val needed = (target - newTotalRuns).coerceAtLeast(0)
            val ballsLeft = (match.oversLimit * 6 - newLegalBalls).coerceAtLeast(0)
            newResultText = "Need $needed off $ballsLeft balls"
        } else {
            newResultText = "${updatedInnings.battingTeamName} ${updatedInnings.totalRuns}/${updatedInnings.wickets} (${updatedInnings.oversText})"
        }

        val updatedMatch = if (match.currentInningsNumber == 2) {
            match.copy(
                innings2 = updatedInnings,
                status = newStatus,
                resultText = newResultText,
                updatedAtMillis = System.currentTimeMillis()
            )
        } else {
            match.copy(
                innings1 = updatedInnings,
                status = newStatus,
                resultText = newResultText,
                updatedAtMillis = System.currentTimeMillis()
            )
        }

        // Determine Celebration Event
        val celebration = when {
            newStatus == MatchStatus.COMPLETED -> CelebrationEvent(
                type = CelebrationType.MATCH_WON,
                title = "MATCH COMPLETE!",
                subtitle = newResultText
            )
            newStatus == MatchStatus.INNINGS_BREAK -> CelebrationEvent(
                type = CelebrationType.INNINGS_BREAK,
                title = "INNINGS BREAK",
                subtitle = newResultText
            )
            effectiveWicket -> CelebrationEvent(
                type = CelebrationType.WICKET,
                title = "WICKET!",
                subtitle = "$outName — $dismissalText"
            )
            runsToBatter == 6 -> CelebrationEvent(
                type = CelebrationType.SIX,
                title = "MAXIMUM SIX!",
                subtitle = "${striker.name} launches it!"
            )
            runsToBatter == 4 -> CelebrationEvent(
                type = CelebrationType.FOUR,
                title = "CRACKING FOUR!",
                subtitle = "${striker.name} finds the gap!"
            )
            extraType == ExtraType.NO_BALL && rules.freeHitOnNoBall -> CelebrationEvent(
                type = CelebrationType.FREE_HIT,
                title = "FREE HIT!",
                subtitle = "No Ball penalty +$totalExtraRuns"
            )
            overCompleted -> CelebrationEvent(
                type = CelebrationType.OVER_COMPLETE,
                title = "OVER ${currentOverIndex + 1} DONE",
                subtitle = "${bowler.name} • ${updatedInnings.totalRuns}/${updatedInnings.wickets}"
            )
            else -> null
        }

        // Batter milestone check (50 / 100)
        val milestone = when {
            !effectiveWicket && prevStrikerRuns < 100 && updatedStriker.runs >= 100 ->
                CelebrationEvent(type = CelebrationType.CENTURY, title = "CENTURY!", subtitle = "${striker.name} ${updatedStriker.runs}* (${updatedStriker.balls})")
            !effectiveWicket && prevStrikerRuns < 50 && updatedStriker.runs >= 50 ->
                CelebrationEvent(type = CelebrationType.FIFTY, title = "FIFTY!", subtitle = "${striker.name} ${updatedStriker.runs}* (${updatedStriker.balls})")
            else -> null
        }

        return ScoringResult(updatedMatch, celebration, milestone)
    }

    fun swapStrike(match: CricketMatch): CricketMatch {
        val inn = match.activeInnings
        if (inn.strikerId.isBlank() || inn.nonStrikerId.isBlank()) return match
        val updated = inn.copy(
            strikerId = inn.nonStrikerId,
            nonStrikerId = inn.strikerId
        )
        return updateActiveInnings(match, updated)
    }

    fun selectNextBatter(match: CricketMatch, playerId: String): CricketMatch {
        val inn = match.activeInnings
        val player = match.battingPlayers.firstOrNull { it.id == playerId } ?: return match
        val nextOrder = inn.batterStats.size + 1
        val newStat = inn.batterStats[player.id] ?: BatterStat(player.id, player.name, battedOrder = nextOrder)
        val updatedBatters = inn.batterStats.toMutableMap().apply { put(player.id, newStat) }

        val updated = inn.copy(
            strikerId = if (inn.strikerId.isBlank()) player.id else inn.strikerId,
            nonStrikerId = if (inn.strikerId.isNotBlank() && inn.nonStrikerId.isBlank()) player.id else inn.nonStrikerId,
            needsNewBatter = false,
            batterStats = updatedBatters
        )
        return updateActiveInnings(match, updated)
    }

    fun selectBowler(match: CricketMatch, playerId: String): CricketMatch {
        val inn = match.activeInnings
        val player = match.bowlingPlayers.firstOrNull { it.id == playerId } ?: return match
        val newStat = inn.bowlerStats[player.id] ?: BowlerStat(player.id, player.name)
        val updatedBowlers = inn.bowlerStats.toMutableMap().apply { put(player.id, newStat) }

        val updated = inn.copy(
            currentBowlerId = player.id,
            needsNewBowler = false,
            bowlerStats = updatedBowlers
        )
        return updateActiveInnings(match, updated)
    }

    fun availableNextBatters(match: CricketMatch): List<Player> {
        val inn = match.activeInnings
        return match.battingPlayers.filter { p ->
            val st = inn.batterStats[p.id]
            val alreadyOut = st?.out == true
            val onCrease = p.id == inn.strikerId || p.id == inn.nonStrikerId
            !alreadyOut && !onCrease
        }
    }

    /**
     * Safely renames Team A, Team B, venue, and/or any player names even mid-match or after completion.
     * Rewrites all references in title, toss winner, innings batting/bowling names, stats,
     * fall of wickets, ball logs, over summaries, and result text so every screen stays consistent.
     */
    fun renameMatchEntities(
        match: CricketMatch,
        newTeamAName: String,
        newTeamBName: String,
        newVenue: String = match.venue,
        updatedTeamAPlayers: List<Player> = match.teamAPlayers,
        updatedTeamBPlayers: List<Player> = match.teamBPlayers,
        newOversLimit: Int = match.oversLimit
    ): CricketMatch {
        val oldA = match.teamAName
        val oldB = match.teamBName
        val cleanA = newTeamAName.trim().ifEmpty { oldA }.take(40)
        var cleanB = newTeamBName.trim().ifEmpty { oldB }.take(40)
        if (cleanB.equals(cleanA, ignoreCase = true)) {
            cleanB = "$cleanB B".take(40)
        }
        val minAllowedOvers = (maxOf(match.innings1.legalBalls, match.innings2?.legalBalls ?: 0) + 5) / 6
        val safeOvers = newOversLimit.coerceIn(minAllowedOvers.coerceAtLeast(1), 100)

        val playerNameMapById = mutableMapOf<String, String>()
        val playerOldToNewName = mutableMapOf<String, String>()
        val sanitizedA = updatedTeamAPlayers.mapIndexed { idx, p ->
            val orig = match.teamAPlayers.firstOrNull { it.id == p.id }
            val nextName = p.name.trim().ifEmpty { orig?.name ?: "$cleanA ${idx + 1}" }.take(30)
            playerNameMapById[p.id] = nextName
            if (orig != null && orig.name != nextName) playerOldToNewName[orig.name] = nextName
            p.copy(name = nextName)
        }
        val sanitizedB = updatedTeamBPlayers.mapIndexed { idx, p ->
            val orig = match.teamBPlayers.firstOrNull { it.id == p.id }
            val nextName = p.name.trim().ifEmpty { orig?.name ?: "$cleanB ${idx + 1}" }.take(30)
            playerNameMapById[p.id] = nextName
            if (orig != null && orig.name != nextName) playerOldToNewName[orig.name] = nextName
            p.copy(name = nextName)
        }

        fun mapTeamName(name: String): String = when (name) {
            oldA -> cleanA
            oldB -> cleanB
            else -> name
        }

        fun replaceByMap(text: String, replacements: Map<String, String>): String {
            if (text.isBlank() || replacements.isEmpty()) return text
            val valid = replacements.filterKeys { it.isNotBlank() }.entries
                .sortedByDescending { it.key.length }
            if (valid.isEmpty()) return text
            val pattern = Regex(valid.joinToString("|") { Regex.escape(it.key) })
            return pattern.replace(text) { matchResult -> replacements[matchResult.value] ?: matchResult.value }
        }

        fun replacePlayerNameInText(text: String): String = replaceByMap(text, playerOldToNewName)

        fun renameInnings(inn: InningsState): InningsState {
            val newBatters = inn.batterStats.mapValues { (id, st) ->
                st.copy(
                    name = playerNameMapById[id] ?: st.name,
                    dismissalText = if (st.out) replacePlayerNameInText(st.dismissalText) else st.dismissalText
                )
            }
            val newBowlers = inn.bowlerStats.mapValues { (id, bw) ->
                bw.copy(name = playerNameMapById[id] ?: bw.name)
            }
            val newFow = inn.fallOfWickets.map { f ->
                f.copy(
                    batterName = playerOldToNewName[f.batterName] ?: f.batterName,
                    dismissalText = replacePlayerNameInText(f.dismissalText)
                )
            }
            fun renameBall(b: BallEvent): BallEvent = b.copy(
                batterName = playerNameMapById[b.batterId] ?: b.batterName,
                bowlerName = playerNameMapById[b.bowlerId] ?: b.bowlerName,
                dismissedBatterName = b.dismissedBatterId?.let { playerNameMapById[it] } ?: b.dismissedBatterName,
                fielderName = playerOldToNewName[b.fielderName] ?: b.fielderName,
                dismissalText = replacePlayerNameInText(b.dismissalText)
            )
            val newSummaries = inn.overSummaries.map { s ->
                s.copy(bowlerName = playerOldToNewName[s.bowlerName] ?: s.bowlerName)
            }
            return inn.copy(
                battingTeamName = mapTeamName(inn.battingTeamName),
                bowlingTeamName = mapTeamName(inn.bowlingTeamName),
                batterStats = newBatters,
                bowlerStats = newBowlers,
                fallOfWickets = newFow,
                currentOverBalls = inn.currentOverBalls.map(::renameBall),
                ballHistory = inn.ballHistory.map(::renameBall),
                overSummaries = newSummaries
            )
        }

        val updatedInn1 = renameInnings(match.innings1)
        val updatedInn2 = match.innings2?.let(::renameInnings)
        val newTossWinner = mapTeamName(match.tossWinner)
        val teamReplacements = buildMap {
            if (oldA != cleanA) put(oldA, cleanA)
            if (oldB != cleanB) put(oldB, cleanB)
        }
        val newResult = replaceByMap(match.resultText, teamReplacements)

        return match.copy(
            title = "$cleanA vs $cleanB",
            venue = newVenue.trim().take(80),
            teamAName = cleanA,
            teamBName = cleanB,
            teamAPlayers = sanitizedA,
            teamBPlayers = sanitizedB,
            oversLimit = safeOvers,
            tossWinner = newTossWinner,
            innings1 = updatedInn1,
            innings2 = updatedInn2,
            resultText = newResult,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    /**
     * Prevents any saved or mid-match state from ever getting deadlocked with empty striker/bowler.
     */
    fun repairCreaseIfNeeded(match: CricketMatch): CricketMatch {
        if (match.status != MatchStatus.LIVE) return match
        var fixed = match
        var inn = fixed.activeInnings
        if (inn.isCompleted) return fixed
        val availableBatters = availableNextBatters(fixed)
        if (inn.needsNewBatter && availableBatters.isEmpty()) {
            inn = inn.copy(needsNewBatter = false)
        } else if ((inn.strikerId.isBlank() || inn.nonStrikerId.isBlank()) && !inn.needsNewBatter && availableBatters.isNotEmpty()) {
            inn = inn.copy(needsNewBatter = true)
        }
        if (inn.currentBowlerId.isBlank() && !inn.needsNewBowler && fixed.bowlingPlayers.isNotEmpty()) {
            inn = inn.copy(needsNewBowler = true)
        }
        if (inn != fixed.activeInnings) {
            fixed = updateActiveInnings(fixed, inn)
        }
        return fixed
    }

    /**
     * Manual score/wickets/overs correction for umpires/scorers without losing ball logs.
     */
    fun applyManualCorrection(
        match: CricketMatch,
        newTotalRuns: Int,
        newWickets: Int,
        newLegalBalls: Int
    ): CricketMatch {
        val inn = match.activeInnings
        val safeRuns = newTotalRuns.coerceIn(0, 5000)
        val safeWickets = newWickets.coerceIn(0, match.maxWickets())
        val safeBalls = newLegalBalls.coerceIn(0, match.oversLimit * 6)
        val updatedInn = inn.copy(
            totalRuns = safeRuns,
            wickets = safeWickets,
            legalBalls = safeBalls,
            currentOverLegalBalls = safeBalls % 6
        )
        val result = if (match.currentInningsNumber == 2 && inn.targetRuns != null) {
            val need = (inn.targetRuns - safeRuns).coerceAtLeast(0)
            val left = (match.oversLimit * 6 - safeBalls).coerceAtLeast(0)
            "Need $need off $left balls (Corrected)"
        } else {
            "${updatedInn.battingTeamName} $safeRuns/$safeWickets (${updatedInn.oversText}) • Corrected"
        }
        return updateActiveInnings(match.copy(resultText = result), updatedInn)
    }

    /**
     * Creates a fresh 1-over Super Over tie-breaker match using the same teams & squads.
     */
    fun createSuperOverMatch(source: CricketMatch): CricketMatch {
        val sA = source.teamAPlayers.take(3).ifEmpty { defaultPlayers(source.teamAName, 3) }
        val sB = source.teamBPlayers.take(3).ifEmpty { defaultPlayers(source.teamBName, 3) }
        val base = createMatch(
            teamAName = source.teamAName,
            teamBName = source.teamBName,
            teamAPlayers = sA,
            teamBPlayers = sB,
            oversLimit = 1,
            tossWinner = source.teamBName,
            tossDecision = TossDecision.BAT,
            strikerId = sB[0].id,
            nonStrikerId = sB.getOrElse(1) { sB[0] }.id,
            openingBowlerId = sA[0].id,
            venue = source.venue,
            rules = source.rules.copy(lastManStanding = false)
        )
        return base.copy(
            title = "SUPER OVER: ${source.teamAName} vs ${source.teamBName}",
            resultText = "Super Over (1 ov each)"
        )
    }

    /**
     * Applies Rain Delay notice, Abandoned (No Result), or Walkover win cleanly.
     */
    fun applySpecialResult(match: CricketMatch, statusText: String, markCompleted: Boolean): CricketMatch {
        return match.copy(
            status = if (markCompleted) MatchStatus.COMPLETED else match.status,
            resultText = statusText.take(120),
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    /**
     * Awards penalty runs (default +5) to the batting side without consuming a legal delivery.
     */
    fun applyPenaltyRuns(match: CricketMatch, runs: Int = 5): CricketMatch {
        if (match.status != MatchStatus.LIVE) return match
        val safeRuns = runs.coerceIn(1, 20)
        val inn = match.activeInnings
        val updated = inn.copy(
            totalRuns = inn.totalRuns + safeRuns,
            byes = inn.byes + safeRuns,
            partnershipRuns = inn.partnershipRuns + safeRuns
        )
        return updateActiveInnings(match, updated)
    }

    fun playerOfTheMatch(match: CricketMatch): Pair<String, String>? {
        val scores = mutableMapOf<String, Double>()
        val summaries = mutableMapOf<String, String>()

        listOfNotNull(match.innings1, match.innings2).forEach { inn ->
            inn.batterStats.values.forEach { b ->
                if (b.runs > 0 || b.balls > 0) {
                    val pts = b.runs * 1.2 + b.fours * 0.8 + b.sixes * 1.5
                    scores[b.name] = (scores[b.name] ?: 0.0) + pts
                    val prev = summaries[b.name]
                    val batText = "${b.runs}(${b.balls})"
                    summaries[b.name] = if (prev == null) batText else "$prev • $batText"
                }
            }
            inn.bowlerStats.values.forEach { bw ->
                if (bw.wickets > 0 || bw.legalBalls > 0) {
                    val pts = bw.wickets * 22.0 + bw.maidens * 8.0 + bw.dots * 0.5
                    scores[bw.name] = (scores[bw.name] ?: 0.0) + pts
                    val bowlText = "${bw.wickets}/${bw.runsConceded}"
                    val prev = summaries[bw.name]
                    summaries[bw.name] = if (prev == null) bowlText else "$prev • $bowlText"
                }
            }
        }
        val winner = scores.maxByOrNull { it.value } ?: return null
        return winner.key to (summaries[winner.key] ?: "")
    }

    private fun updateActiveInnings(match: CricketMatch, updatedInnings: InningsState): CricketMatch {
        return if (match.currentInningsNumber == 2) {
            match.copy(innings2 = updatedInnings, updatedAtMillis = System.currentTimeMillis())
        } else {
            match.copy(innings1 = updatedInnings, updatedAtMillis = System.currentTimeMillis())
        }
    }

    private fun formatDismissal(type: DismissalType, bowlerName: String, fielderName: String): String {
        val f = fielderName.trim().ifEmpty { "Fielder" }
        return when (type) {
            DismissalType.BOWLED -> "b $bowlerName"
            DismissalType.CAUGHT -> if (f.equals(bowlerName, ignoreCase = true)) "c & b $bowlerName" else "c $f b $bowlerName"
            DismissalType.LBW -> "lbw b $bowlerName"
            DismissalType.RUN_OUT -> "run out ($f)"
            DismissalType.STUMPED -> "st $f b $bowlerName"
            DismissalType.HIT_WICKET -> "hit wkt b $bowlerName"
        }
    }

    private fun buildBallLabel(
        batRuns: Int,
        extraType: ExtraType,
        extraRuns: Int,
        extraAdditionalRuns: Int,
        isWicket: Boolean
    ): String {
        if (isWicket) {
            return when (extraType) {
                ExtraType.WIDE -> "W+Wd"
                ExtraType.NO_BALL -> "W+Nb"
                else -> if (batRuns > 0) "W+$batRuns" else "W"
            }
        }
        return when (extraType) {
            ExtraType.NONE -> batRuns.toString()
            ExtraType.WIDE -> if (extraAdditionalRuns > 0) "${extraRuns}Wd" else "Wd"
            ExtraType.NO_BALL -> when {
                batRuns > 0 -> "Nb+$batRuns"
                extraAdditionalRuns > 0 -> "Nb+$extraAdditionalRuns"
                else -> "Nb"
            }
            ExtraType.BYE -> "${extraRuns}B"
            ExtraType.LEG_BYE -> "${extraRuns}Lb"
        }
    }
}

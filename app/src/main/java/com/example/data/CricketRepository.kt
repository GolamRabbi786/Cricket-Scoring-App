package com.example.data

import com.example.model.BallEvent
import com.example.model.BatterStat
import com.example.model.BowlerStat
import com.example.model.CloudMatchCard
import com.example.model.CricketMatch
import com.example.model.DismissalType
import com.example.model.ExtraType
import com.example.model.FallOfWicket
import com.example.model.InningsState
import com.example.model.MatchStatus
import com.example.model.OverSummary
import com.example.model.Player
import com.example.model.SharedMatchSnapshot
import com.example.model.TossDecision
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore repository strictly aligned with firestore.rules.
 * Uses the provisioned named database ID injected from the DI boundary.
 */
class CricketRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun upsertUserProfile(displayName: String, photoUrl: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid)
        return try {
            val safeName = displayName.trim().ifEmpty { "Cricket Scorer" }.take(60)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoUrl.isNullOrBlank()) updates["photoUrl"] = photoUrl.take(500)
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoUrl.isNullOrBlank()) payload["photoUrl"] = photoUrl.take(500)
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeUserMatches(userId: String): Flow<List<CloudMatchCard>> = flow {
        val path = "users/$userId/matches"
        emitAll(
            db.collection("users").document(userId).collection("matches")
                .snapshots()
                .map { querySnapshot ->
                    querySnapshot.documents.map { doc ->
                        val data = doc.data ?: emptyMap()
                        CloudMatchCard(
                            id = doc.id,
                            title = data["title"] as? String ?: "Match",
                            teamAName = data["teamAName"] as? String ?: "",
                            teamBName = data["teamBName"] as? String ?: "",
                            status = data["status"] as? String ?: "LIVE",
                            oversLimit = (data["oversLimit"] as? Number)?.toInt() ?: 6,
                            innings1Summary = data["innings1Summary"] as? String ?: "",
                            innings2Summary = data["innings2Summary"] as? String ?: "",
                            resultText = data["resultText"] as? String ?: "",
                            shareCode = data["shareCode"] as? String ?: "",
                            sharingEnabled = data["sharingEnabled"] as? Boolean ?: false,
                            updatedAtMillis = (data["updatedAtMillis"] as? Number)?.toLong() ?: 0L
                        )
                    }.sortedByDescending { it.updatedAtMillis }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncMatch(match: CricketMatch): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matches/${match.id}"
        return try {
            val uid = requireUserId()
            require(match.id.isNotBlank()) { "Match ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("matches").document(match.id)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            val inn1Summary = "${match.innings1.totalRuns}/${match.innings1.wickets} (${match.innings1.oversText})"
            val inn2Summary = match.innings2?.let { "${it.totalRuns}/${it.wickets} (${it.oversText})" } ?: ""

            val commonFields = mutableMapOf<String, Any>(
                "title" to match.title.take(100),
                "teamAName" to match.teamAName.take(40),
                "teamBName" to match.teamBName.take(40),
                "oversLimit" to match.oversLimit.coerceIn(1, 100),
                "playersPerTeam" to match.playersPerTeam.coerceIn(2, 22),
                "tossWinner" to match.tossWinner.take(40),
                "tossDecision" to match.tossDecision.name,
                "status" to match.status.name,
                "currentInnings" to match.currentInningsNumber.coerceIn(1, 2),
                "resultText" to match.resultText.take(200),
                "shareCode" to match.shareCode.take(16),
                "sharingEnabled" to match.sharingEnabled,
                "innings1Summary" to inn1Summary.take(80),
                "innings2Summary" to inn2Summary.take(80),
                "innings1" to encodeInningsMap(match.innings1),
                "updatedAtMillis" to match.updatedAtMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (match.venue.isNotBlank()) commonFields["venue"] = match.venue.take(80)
            if (match.innings2 != null) commonFields["innings2"] = encodeInningsMap(match.innings2)

            if (snapshot.exists()) {
                docRef.update(commonFields).await()
            } else {
                commonFields["userId"] = uid
                commonFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(commonFields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteUserMatch(matchId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matches/$matchId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("matches").document(matchId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun loadUserMatchById(userId: String, matchId: String): Result<CricketMatch?> {
        val docRef = db.collection("users").document(userId).collection("matches").document(matchId)
        return try {
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) return Result.success(null)
            val data = snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.success(null)
            val inn1 = (data["innings1"] as? Map<String, Any?>)?.let { decodeInningsMap(it, 1) }
                ?: return Result.success(null)
            val inn2 = (data["innings2"] as? Map<String, Any?>)?.let { decodeInningsMap(it, 2) }
            val teamAName = (data["teamAName"] as? String).orEmpty().ifBlank { inn1.battingTeamName }
            val teamBName = (data["teamBName"] as? String).orEmpty().ifBlank { inn1.bowlingTeamName }

            fun collectTeamPlayers(teamName: String, prefix: String): List<Player> {
                val names = linkedSetOf<String>()
                listOfNotNull(inn1, inn2).forEach { inn ->
                    if (inn.battingTeamName == teamName) {
                        inn.batterStats.values.sortedBy { it.battedOrder }.forEach { names.add(it.name) }
                    }
                    if (inn.bowlingTeamName == teamName) {
                        inn.bowlerStats.values.forEach { names.add(it.name) }
                    }
                }
                return names.mapIndexed { idx, name ->
                    Player(id = "${prefix}_p${idx + 1}", name = name, jerseyNumber = idx + 1)
                }
            }

            val statusStr = data["status"] as? String ?: MatchStatus.COMPLETED.name
            val status = enumValues<MatchStatus>().firstOrNull { it.name == statusStr }
                ?: MatchStatus.COMPLETED
            val tossStr = data["tossDecision"] as? String ?: TossDecision.BAT.name
            val tossDecision = enumValues<TossDecision>().firstOrNull { it.name == tossStr }
                ?: TossDecision.BAT

            val match = CricketMatch(
                id = snapshot.id,
                title = (data["title"] as? String).orEmpty().ifBlank { "$teamAName vs $teamBName" },
                venue = data["venue"] as? String ?: "",
                teamAName = teamAName,
                teamBName = teamBName,
                teamAPlayers = collectTeamPlayers(teamAName, "ta"),
                teamBPlayers = collectTeamPlayers(teamBName, "tb"),
                oversLimit = (data["oversLimit"] as? Number)?.toInt() ?: 6,
                playersPerTeam = (data["playersPerTeam"] as? Number)?.toInt() ?: 11,
                tossWinner = (data["tossWinner"] as? String).orEmpty().ifBlank { teamAName },
                tossDecision = tossDecision,
                status = status,
                currentInningsNumber = (data["currentInnings"] as? Number)?.toInt()?.coerceIn(1, 2)
                    ?: if (inn2 != null) 2 else 1,
                innings1 = inn1,
                innings2 = inn2,
                resultText = data["resultText"] as? String ?: "",
                shareCode = data["shareCode"] as? String ?: "",
                sharingEnabled = data["sharingEnabled"] as? Boolean ?: false,
                updatedAtMillis = (data["updatedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
            Result.success(match)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishSharedMatch(match: CricketMatch): Result<String> {
        val code = match.shareCode.uppercase().filter { it.isLetterOrDigit() }.take(16)
        var docPath = "shared_matches/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 4..16) { "Invalid share code" }
            val docRef = db.collection("shared_matches").document(code)
            docPath = docRef.path
            val snapshot = docRef.get().await()

            val payload = mutableMapOf<String, Any>(
                "title" to match.title.take(100),
                "teamAName" to match.teamAName.take(40),
                "teamBName" to match.teamBName.take(40),
                "oversLimit" to match.oversLimit.coerceIn(1, 100),
                "playersPerTeam" to match.playersPerTeam.coerceIn(2, 22),
                "tossWinner" to match.tossWinner.take(40),
                "tossDecision" to match.tossDecision.name,
                "status" to match.status.name,
                "currentInnings" to match.currentInningsNumber.coerceIn(1, 2),
                "resultText" to match.resultText.take(200),
                "sharingEnabled" to true,
                "innings1" to encodeInningsMap(match.innings1),
                "updatedAtMillis" to match.updatedAtMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (match.venue.isNotBlank()) payload["venue"] = match.venue.take(80)
            if (match.innings2 != null) payload["innings2"] = encodeInningsMap(match.innings2)

            if (snapshot.exists()) {
                docRef.update(payload).await()
            } else {
                payload["ownerId"] = uid
                payload["shareCode"] = code
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun stopSharingMatch(shareCode: String): Result<Unit> {
        val code = shareCode.uppercase().filter { it.isLetterOrDigit() }.take(16)
        val docPath = "shared_matches/$code"
        return try {
            requireUserId()
            if (code.length < 4) return Result.success(Unit)
            db.collection("shared_matches").document(code).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeSharedMatch(shareCode: String): Flow<SharedMatchSnapshot?> = flow {
        val code = shareCode.uppercase().trim().filter { it.isLetterOrDigit() }
        val docRef = db.collection("shared_matches").document(code)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null else decodeSharedSnapshot(snapshot)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    private fun encodeInningsMap(inn: InningsState): Map<String, Any> {
        val battersList = inn.batterStats.values
            .sortedBy { it.battedOrder }
            .take(22)
            .map { b ->
                mapOf(
                    "name" to b.name.take(40),
                    "runs" to b.runs,
                    "balls" to b.balls,
                    "fours" to b.fours,
                    "sixes" to b.sixes,
                    "out" to b.out,
                    "dismissalText" to b.dismissalText.take(80),
                    "battedOrder" to b.battedOrder
                )
            }
        val bowlersList = inn.bowlerStats.values
            .take(22)
            .map { bw ->
                mapOf(
                    "name" to bw.name.take(40),
                    "legalBalls" to bw.legalBalls,
                    "runsConceded" to bw.runsConceded,
                    "wickets" to bw.wickets,
                    "maidens" to bw.maidens,
                    "wides" to bw.wides,
                    "noBalls" to bw.noBalls
                )
            }
        val fowList = inn.fallOfWickets.take(22).map { f ->
            mapOf(
                "wicketNumber" to f.wicketNumber,
                "batterName" to f.batterName.take(40),
                "scoreAtFall" to f.scoreAtFall,
                "oversText" to f.oversText,
                "dismissalText" to f.dismissalText.take(80)
            )
        }
        val recentBalls = inn.ballHistory.takeLast(18).map { it.label }
        val overSummaries = inn.overSummaries.takeLast(100).map { o ->
            mapOf(
                "overNumber" to o.overNumber,
                "bowlerName" to o.bowlerName.take(40),
                "runs" to o.runs,
                "wickets" to o.wickets,
                "isMaiden" to o.isMaiden,
                "ballLabels" to o.ballLabels.take(16)
            )
        }

        val map = mutableMapOf<String, Any>(
            "inningsNumber" to inn.inningsNumber,
            "battingTeamName" to inn.battingTeamName.take(40),
            "bowlingTeamName" to inn.bowlingTeamName.take(40),
            "totalRuns" to inn.totalRuns,
            "wickets" to inn.wickets,
            "legalBalls" to inn.legalBalls,
            "wides" to inn.wides,
            "noBalls" to inn.noBalls,
            "byes" to inn.byes,
            "legByes" to inn.legByes,
            "strikerName" to (inn.batterStats[inn.strikerId]?.name ?: ""),
            "nonStrikerName" to (inn.batterStats[inn.nonStrikerId]?.name ?: ""),
            "bowlerName" to (inn.bowlerStats[inn.currentBowlerId]?.name ?: ""),
            "partnershipRuns" to inn.partnershipRuns,
            "partnershipBalls" to inn.partnershipBalls,
            "batters" to battersList,
            "bowlers" to bowlersList,
            "fallOfWickets" to fowList,
            "recentBalls" to recentBalls,
            "overSummaries" to overSummaries
        )
        if (inn.targetRuns != null) map["targetRuns"] = inn.targetRuns
        return map
    }

    @Suppress("UNCHECKED_CAST")
    private fun decodeSharedSnapshot(doc: DocumentSnapshot): SharedMatchSnapshot {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()
        val inn1 = (data["innings1"] as? Map<String, Any?>)?.let { decodeInningsMap(it, 1) }
        val inn2 = (data["innings2"] as? Map<String, Any?>)?.let { decodeInningsMap(it, 2) }
        return SharedMatchSnapshot(
            shareCode = doc.id,
            ownerId = data["ownerId"] as? String ?: "",
            title = data["title"] as? String ?: "Live Match",
            venue = data["venue"] as? String ?: "",
            teamAName = data["teamAName"] as? String ?: "",
            teamBName = data["teamBName"] as? String ?: "",
            oversLimit = (data["oversLimit"] as? Number)?.toInt() ?: 6,
            playersPerTeam = (data["playersPerTeam"] as? Number)?.toInt() ?: 11,
            tossWinner = data["tossWinner"] as? String ?: "",
            tossDecision = data["tossDecision"] as? String ?: "BAT",
            status = data["status"] as? String ?: "LIVE",
            currentInnings = (data["currentInnings"] as? Number)?.toInt() ?: 1,
            resultText = data["resultText"] as? String ?: "",
            sharingEnabled = data["sharingEnabled"] as? Boolean ?: true,
            innings1 = inn1,
            innings2 = inn2,
            updatedAtMillis = (data["updatedAtMillis"] as? Number)?.toLong() ?: 0L
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun decodeInningsMap(m: Map<String, Any?>, fallbackNum: Int): InningsState {
        val battersRaw = m["batters"] as? List<Map<String, Any?>> ?: emptyList()
        val battersMap = battersRaw.mapIndexed { idx, b ->
            val name = b["name"] as? String ?: "Batter ${idx + 1}"
            val id = "bat_$idx"
            id to BatterStat(
                playerId = id,
                name = name,
                runs = (b["runs"] as? Number)?.toInt() ?: 0,
                balls = (b["balls"] as? Number)?.toInt() ?: 0,
                fours = (b["fours"] as? Number)?.toInt() ?: 0,
                sixes = (b["sixes"] as? Number)?.toInt() ?: 0,
                out = b["out"] as? Boolean ?: false,
                dismissalText = b["dismissalText"] as? String ?: "not out",
                dismissalType = null,
                battedOrder = (b["battedOrder"] as? Number)?.toInt() ?: (idx + 1)
            )
        }.toMap()

        val bowlersRaw = m["bowlers"] as? List<Map<String, Any?>> ?: emptyList()
        val bowlersMap = bowlersRaw.mapIndexed { idx, bw ->
            val id = "bowl_$idx"
            id to BowlerStat(
                playerId = id,
                name = bw["name"] as? String ?: "Bowler ${idx + 1}",
                legalBalls = (bw["legalBalls"] as? Number)?.toInt() ?: 0,
                runsConceded = (bw["runsConceded"] as? Number)?.toInt() ?: 0,
                wickets = (bw["wickets"] as? Number)?.toInt() ?: 0,
                maidens = (bw["maidens"] as? Number)?.toInt() ?: 0,
                wides = (bw["wides"] as? Number)?.toInt() ?: 0,
                noBalls = (bw["noBalls"] as? Number)?.toInt() ?: 0
            )
        }.toMap()

        val fowRaw = m["fallOfWickets"] as? List<Map<String, Any?>> ?: emptyList()
        val fowList = fowRaw.mapIndexed { idx, f ->
            FallOfWicket(
                wicketNumber = (f["wicketNumber"] as? Number)?.toInt() ?: (idx + 1),
                batterName = f["batterName"] as? String ?: "",
                scoreAtFall = (f["scoreAtFall"] as? Number)?.toInt() ?: 0,
                oversText = f["oversText"] as? String ?: "0.0",
                dismissalText = f["dismissalText"] as? String ?: ""
            )
        }

        val recentLabels = (m["recentBalls"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val recentBalls = recentLabels.map { lbl ->
            val isW = lbl.startsWith("W") && lbl != "Wd" && !lbl.endsWith("Wd")
            val isWd = lbl.contains("Wd")
            val isNb = lbl.contains("Nb")
            BallEvent(
                overNumber = 0, ballInOver = 0, batterId = "", batterName = "", bowlerId = "", bowlerName = "",
                batRuns = lbl.toIntOrNull() ?: 0, extraRuns = 0,
                extraType = when {
                    isWd -> ExtraType.WIDE
                    isNb -> ExtraType.NO_BALL
                    lbl.endsWith("Lb") -> ExtraType.LEG_BYE
                    lbl.endsWith("B") -> ExtraType.BYE
                    else -> ExtraType.NONE
                },
                isLegal = !isWd && !isNb,
                wicket = isW,
                dismissalType = if (isW) DismissalType.BOWLED else null,
                label = lbl
            )
        }

        val summariesRaw = m["overSummaries"] as? List<Map<String, Any?>> ?: emptyList()
        val summaries = summariesRaw.mapIndexed { idx, o ->
            OverSummary(
                overNumber = (o["overNumber"] as? Number)?.toInt() ?: (idx + 1),
                bowlerName = o["bowlerName"] as? String ?: "",
                runs = (o["runs"] as? Number)?.toInt() ?: 0,
                wickets = (o["wickets"] as? Number)?.toInt() ?: 0,
                isMaiden = o["isMaiden"] as? Boolean ?: false,
                ballLabels = (o["ballLabels"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            )
        }

        val strikerName = m["strikerName"] as? String ?: ""
        val nonStrikerName = m["nonStrikerName"] as? String ?: ""
        val bowlerName = m["bowlerName"] as? String ?: ""

        return InningsState(
            inningsNumber = (m["inningsNumber"] as? Number)?.toInt() ?: fallbackNum,
            battingTeamName = m["battingTeamName"] as? String ?: "",
            bowlingTeamName = m["bowlingTeamName"] as? String ?: "",
            totalRuns = (m["totalRuns"] as? Number)?.toInt() ?: 0,
            wickets = (m["wickets"] as? Number)?.toInt() ?: 0,
            legalBalls = (m["legalBalls"] as? Number)?.toInt() ?: 0,
            targetRuns = (m["targetRuns"] as? Number)?.toInt(),
            wides = (m["wides"] as? Number)?.toInt() ?: 0,
            noBalls = (m["noBalls"] as? Number)?.toInt() ?: 0,
            byes = (m["byes"] as? Number)?.toInt() ?: 0,
            legByes = (m["legByes"] as? Number)?.toInt() ?: 0,
            strikerId = battersMap.entries.firstOrNull { it.value.name == strikerName }?.key ?: "",
            nonStrikerId = battersMap.entries.firstOrNull { it.value.name == nonStrikerName }?.key ?: "",
            currentBowlerId = bowlersMap.entries.firstOrNull { it.value.name == bowlerName }?.key ?: "",
            partnershipRuns = (m["partnershipRuns"] as? Number)?.toInt() ?: 0,
            partnershipBalls = (m["partnershipBalls"] as? Number)?.toInt() ?: 0,
            batterStats = battersMap,
            bowlerStats = bowlersMap,
            fallOfWickets = fowList,
            currentOverBalls = recentBalls.takeLast(8),
            ballHistory = recentBalls,
            overSummaries = summaries
        )
    }
}

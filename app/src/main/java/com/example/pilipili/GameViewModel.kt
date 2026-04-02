package com.example.pilipili

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private var nextPlayerId = 1L

    private val prefs = application.getSharedPreferences("pili_pili_save", 0)
    private var saveJob: Job? = null
    private var isRestoring = false

    private val _players = mutableStateOf<List<PlayerUi>>(emptyList())
    val players: State<List<PlayerUi>> = _players

    private val _selectedPlayerId = mutableStateOf<Long?>(null)
    val selectedPlayerId: State<Long?> = _selectedPlayerId

    private val _roundStep = mutableStateOf(RoundStep.PREDICTION)
    val roundStep: State<RoundStep> = _roundStep

    private val _selectedMission = mutableStateOf(MissionType.NONE)
    val selectedMission: State<MissionType> = _selectedMission

    private val _roundDraft = mutableStateOf(RoundDraft())
    val roundDraft: State<RoundDraft> = _roundDraft

    private val _roundResults = mutableStateOf<List<RoundPlayerResult>>(emptyList())
    val roundResults: State<List<RoundPlayerResult>> = _roundResults

    private val _roundOrder = mutableStateOf<List<Long>>(emptyList())
    val roundOrder: State<List<Long>> = _roundOrder

    private val _missionCardCount = mutableStateOf(1)
    val missionCardCount: State<Int> = _missionCardCount

    init {
        restoreState()
    }

    fun addPlayer(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        if (_players.value.any { it.name == trimmed }) return

        val newPlayer = PlayerUi(
            id = nextPlayerId++,
            name = trimmed,
            totalPili = 0
        )

        val updatedPlayers = _players.value + newPlayer
        _players.value = updatedPlayers

        if (_selectedPlayerId.value == null) {
            _selectedPlayerId.value = newPlayer.id
        }

        _roundOrder.value = updatedPlayers.map { it.id }
        saveState()
    }

    fun removePlayer(playerId: Long) {
        val updatedPlayers = _players.value.filterNot { it.id == playerId }
        _players.value = updatedPlayers

        _roundDraft.value = _roundDraft.value.copy(
            predictions = _roundDraft.value.predictions - playerId,
            actuals = _roundDraft.value.actuals - playerId,
            bonusPili = _roundDraft.value.bonusPili - playerId,
            coupleTargets = (_roundDraft.value.coupleTargets - playerId).mapValues { (_, targetId) ->
                if (targetId == playerId) null else targetId
            },
            firstTrickWinners = _roundDraft.value.firstTrickWinners - playerId,
            lastTrickWinners = _roundDraft.value.lastTrickWinners - playerId,
            turnOrder = _roundDraft.value.turnOrder.filterNot { it == playerId }
        )

        _roundOrder.value = _roundOrder.value.filterNot { it == playerId }

        if (_selectedPlayerId.value == playerId) {
            _selectedPlayerId.value = updatedPlayers.firstOrNull()?.id
        }

        _roundResults.value = emptyList()
        saveState()
    }

    fun clearPlayers() {
        _players.value = emptyList()
        _selectedPlayerId.value = null
        _roundResults.value = emptyList()
        _roundDraft.value = RoundDraft()
        _roundStep.value = RoundStep.PREDICTION
        _selectedMission.value = MissionType.NONE
        _roundOrder.value = emptyList()
        _missionCardCount.value = 1
        nextPlayerId = 1L
        saveState()
    }

    fun selectPlayer(playerId: Long) {
        _selectedPlayerId.value = playerId
        saveState()
    }

    fun setMission(missionType: MissionType) {
        _selectedMission.value = missionType

        var updatedDraft = _roundDraft.value

        if (missionType != MissionType.COUPLE) {
            updatedDraft = updatedDraft.copy(
                coupleTargets = emptyMap()
            )
        }

        if (missionType != MissionType.FIRST_LAST_TRICK_PILI) {
            updatedDraft = updatedDraft.copy(
                firstTrickWinners = emptyMap(),
                lastTrickWinners = emptyMap()
            )
        }

        _roundDraft.value = updatedDraft
        _roundResults.value = emptyList()
        saveState()
    }

    fun goToPredictionStep() {
        _roundStep.value = RoundStep.PREDICTION
        saveState()
    }

    fun goToActualStep() {
        _roundStep.value = RoundStep.ACTUAL
        saveState()
    }

    fun setRoundOrder(order: List<Long>) {
        _roundOrder.value = order
        _roundDraft.value = _roundDraft.value.copy(
            turnOrder = order
        )
        _roundResults.value = emptyList()
        saveState()
    }

    fun setMissionCardCount(count: Int) {
        val safeCount = count.coerceIn(1, 7)
        _missionCardCount.value = safeCount
        _roundDraft.value = _roundDraft.value.copy(
            missionCardCount = safeCount
        )
        _roundResults.value = emptyList()
        saveState()
    }

    fun updatePrediction(playerId: Long, value: String) {
        _roundDraft.value = _roundDraft.value.copy(
            predictions = _roundDraft.value.predictions + (playerId to value.filterDigits())
        )
        _roundResults.value = emptyList()
        saveState()
    }

    fun updateActual(playerId: Long, value: String) {
        _roundDraft.value = _roundDraft.value.copy(
            actuals = _roundDraft.value.actuals + (playerId to value.filterDigits())
        )
        _roundResults.value = emptyList()
        saveState()
    }

    fun updateBonusPili(playerId: Long, value: String) {
        _roundDraft.value = _roundDraft.value.copy(
            bonusPili = _roundDraft.value.bonusPili + (playerId to value.filterSignedInt())
        )
        _roundResults.value = emptyList()
        saveState()
    }

    fun updateCoupleTarget(playerId: Long, targetId: Long?) {
        _roundDraft.value = _roundDraft.value.copy(
            coupleTargets = _roundDraft.value.coupleTargets + (playerId to targetId)
        )
        _roundResults.value = emptyList()
        saveState()
    }

    fun updateFirstTrickWinner(playerId: Long, isWinner: Boolean) {
        _roundDraft.value = _roundDraft.value.copy(
            firstTrickWinners = _roundDraft.value.firstTrickWinners + (playerId to isWinner)
        )
        _roundResults.value = emptyList()
        saveState()
    }

    fun updateLastTrickWinner(playerId: Long, isWinner: Boolean) {
        _roundDraft.value = _roundDraft.value.copy(
            lastTrickWinners = _roundDraft.value.lastTrickWinners + (playerId to isWinner)
        )
        _roundResults.value = emptyList()
        saveState()
    }

    fun clearCurrentRound() {
        val safeOrder = if (_roundOrder.value.isNotEmpty()) {
            _roundOrder.value
        } else {
            _players.value.map { it.id }
        }

        _roundDraft.value = RoundDraft(
            turnOrder = safeOrder,
            missionCardCount = _missionCardCount.value
        )
        _roundResults.value = emptyList()
        _roundStep.value = RoundStep.PREDICTION
        _selectedPlayerId.value = safeOrder.firstOrNull()
        saveState()
    }

    fun getAvailablePredictions(playerId: Long): List<Int> {
        val order = if (_roundOrder.value.isNotEmpty()) {
            _roundOrder.value
        } else {
            _players.value.map { it.id }
        }

        val cardCount = _missionCardCount.value
        val currentMission = _selectedMission.value

        val currentIndex = order.indexOf(playerId)
        if (currentIndex == -1) return (0..cardCount).toList()

        val previousIds = order.take(currentIndex)

        val sumBefore = previousIds.sumOf { id ->
            _roundDraft.value.predictions[id]?.toIntOrNull() ?: 0
        }

        val isLastPlayer = currentIndex == order.lastIndex

        val previousPlayerId = if (currentIndex > 0) order[currentIndex - 1] else null
        val previousPlayerPrediction = previousPlayerId?.let { id ->
            _roundDraft.value.predictions[id]?.toIntOrNull()
        }

        return (0..cardCount).filter { value ->
            if (isLastPlayer && sumBefore + value == cardCount) {
                return@filter false
            }

            when (currentMission) {
                MissionType.NO_ZERO_BET -> {
                    if (value == 0) return@filter false
                }

                MissionType.NO_ONE_BET -> {
                    if (value == 1) return@filter false
                }

                MissionType.NO_SAME_BET_AS_PREVIOUS -> {
                    if (previousPlayerPrediction != null && value == previousPlayerPrediction) {
                        return@filter false
                    }
                }

                else -> Unit
            }

            true
        }
    }

    fun finalizeRound() {
        val currentPlayers = _players.value
        if (currentPlayers.isEmpty()) {
            _roundResults.value = emptyList()
            saveState()
            return
        }

        val draft = _roundDraft.value

        val predictionMap = currentPlayers.associate { player ->
            player.id to draft.predictions[player.id].toSafeInt()
        }
        val actualMap = currentPlayers.associate { player ->
            player.id to draft.actuals[player.id].toSafeInt()
        }
        val bonusMap = currentPlayers.associate { player ->
            player.id to draft.bonusPili[player.id].toSafeInt()
        }

        val baseMap = currentPlayers.associate { player ->
            val prediction = predictionMap[player.id] ?: 0
            val actual = actualMap[player.id] ?: 0
            player.id to abs(prediction - actual)
        }

        val extraMap = when (_selectedMission.value) {
            MissionType.NONE,
            MissionType.NO_ZERO_BET,
            MissionType.NO_ONE_BET,
            MissionType.NO_SAME_BET_AS_PREVIOUS -> {
                currentPlayers.associate { it.id to 0 }
            }

            MissionType.REMOVE_BY_PREDICTION -> {
                currentPlayers.associate { player ->
                    val prediction = predictionMap[player.id] ?: 0
                    val actual = actualMap[player.id] ?: 0
                    val extra = if (prediction == actual) -prediction else 0
                    player.id to extra
                }
            }

            MissionType.COUPLE -> {
                currentPlayers.associate { player ->
                    val targetId = draft.coupleTargets[player.id]
                    val targetBase = if (targetId != null) baseMap[targetId] ?: 0 else 0
                    player.id to targetBase
                }
            }

            MissionType.FIRST_LAST_TRICK_PILI -> {
                currentPlayers.associate { player ->
                    val firstBonus = if (draft.firstTrickWinners[player.id] == true) 1 else 0
                    val lastBonus = if (draft.lastTrickWinners[player.id] == true) 1 else 0
                    player.id to (firstBonus + lastBonus)
                }
            }
        }

        val results = currentPlayers.map { player ->
            val prediction = predictionMap[player.id] ?: 0
            val actual = actualMap[player.id] ?: 0
            val basePili = baseMap[player.id] ?: 0
            val bonusPili = bonusMap[player.id] ?: 0
            val extraPili = extraMap[player.id] ?: 0

            val rawFinal = basePili + bonusPili + extraPili
            val finalPili = rawFinal.coerceAtLeast(0)
            val totalAfter = (player.totalPili + rawFinal).coerceAtLeast(0)

            RoundPlayerResult(
                playerId = player.id,
                playerName = player.name,
                prediction = prediction,
                actual = actual,
                basePili = basePili,
                bonusPili = bonusPili,
                extraPili = extraPili,
                finalPili = finalPili,
                totalAfterRound = totalAfter
            )
        }

        _roundResults.value = results
        saveState()
    }

    fun applyRoundAndNext() {
        if (_roundResults.value.isEmpty()) {
            finalizeRound()
        }

        val resultMap = _roundResults.value.associateBy { it.playerId }

        _players.value = _players.value.map { player ->
            val result = resultMap[player.id]
            if (result != null) {
                player.copy(totalPili = result.totalAfterRound)
            } else {
                player
            }
        }

        _roundOrder.value = rotateOrder(_roundOrder.value)
        clearCurrentRound()
        saveState()
    }

    fun resetAllScores() {
        _players.value = _players.value.map { it.copy(totalPili = 0) }
        _roundDraft.value = RoundDraft(
            turnOrder = _roundOrder.value.ifEmpty { _players.value.map { it.id } },
            missionCardCount = _missionCardCount.value
        )
        _roundResults.value = emptyList()
        _roundStep.value = RoundStep.PREDICTION
        _selectedMission.value = MissionType.NONE
        _selectedPlayerId.value = _roundOrder.value.firstOrNull() ?: _players.value.firstOrNull()?.id
        saveState()
    }

    private fun rotateOrder(order: List<Long>): List<Long> {
        if (order.size <= 1) return order
        return order.drop(1) + order.first()
    }

    private fun String?.toSafeInt(): Int {
        return this?.toIntOrNull() ?: 0
    }

    private fun String.filterDigits(): String {
        return filter { it.isDigit() }
    }

    private fun String.filterSignedInt(): String {
        if (isEmpty()) return ""
        val hasLeadingMinus = first() == '-'
        val digitsOnly = filter { it.isDigit() }
        return if (hasLeadingMinus) "-$digitsOnly" else digitsOnly
    }

    private fun saveState() {
        if (isRestoring) return

        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(100)
            val root = JSONObject()

            root.put("nextPlayerId", nextPlayerId)
            root.put("selectedPlayerId", _selectedPlayerId.value?.let { it } ?: JSONObject.NULL)
            root.put("roundStep", _roundStep.value.name)
            root.put("selectedMission", _selectedMission.value.name)
            root.put("missionCardCount", _missionCardCount.value)

            val playersArray = JSONArray()
            _players.value.forEach { player ->
                val obj = JSONObject()
                obj.put("id", player.id)
                obj.put("name", player.name)
                obj.put("totalPili", player.totalPili)
                playersArray.put(obj)
            }
            root.put("players", playersArray)

            val orderArray = JSONArray()
            _roundOrder.value.forEach { orderArray.put(it) }
            root.put("roundOrder", orderArray)

            val draftObj = JSONObject()
            draftObj.put("predictions", longStringMapToJson(_roundDraft.value.predictions))
            draftObj.put("actuals", longStringMapToJson(_roundDraft.value.actuals))
            draftObj.put("bonusPili", longStringMapToJson(_roundDraft.value.bonusPili))
            draftObj.put("coupleTargets", longNullableLongMapToJson(_roundDraft.value.coupleTargets))
            draftObj.put("firstTrickWinners", longBooleanMapToJson(_roundDraft.value.firstTrickWinners))
            draftObj.put("lastTrickWinners", longBooleanMapToJson(_roundDraft.value.lastTrickWinners))
            val draftOrderArray = JSONArray()
            _roundDraft.value.turnOrder.forEach { draftOrderArray.put(it) }
            draftObj.put("turnOrder", draftOrderArray)
            draftObj.put("missionCardCount", _roundDraft.value.missionCardCount)
            root.put("roundDraft", draftObj)

            val resultsArray = JSONArray()
            _roundResults.value.forEach { result ->
                val obj = JSONObject()
                obj.put("playerId", result.playerId)
                obj.put("playerName", result.playerName)
                obj.put("prediction", result.prediction)
                obj.put("actual", result.actual)
                obj.put("basePili", result.basePili)
                obj.put("bonusPili", result.bonusPili)
                obj.put("extraPili", result.extraPili)
                obj.put("finalPili", result.finalPili)
                obj.put("totalAfterRound", result.totalAfterRound)
                resultsArray.put(obj)
            }
            root.put("roundResults", resultsArray)

            prefs.edit().putString("game_state", root.toString()).apply()
        }
    }

    private fun restoreState() {
        val saved = prefs.getString("game_state", null) ?: return
        runCatching {
            val root = JSONObject(saved)

            isRestoring = true

            nextPlayerId = root.optLong("nextPlayerId", 1L)

            _selectedPlayerId.value = if (root.isNull("selectedPlayerId")) {
                null
            } else {
                root.optLong("selectedPlayerId")
            }

            _roundStep.value = runCatching {
                RoundStep.valueOf(root.optString("roundStep", RoundStep.PREDICTION.name))
            }.getOrDefault(RoundStep.PREDICTION)

            _selectedMission.value = runCatching {
                MissionType.valueOf(root.optString("selectedMission", MissionType.NONE.name))
            }.getOrDefault(MissionType.NONE)

            _missionCardCount.value = root.optInt("missionCardCount", 1)

            val restoredPlayers = mutableListOf<PlayerUi>()
            val playersArray = root.optJSONArray("players") ?: JSONArray()
            for (i in 0 until playersArray.length()) {
                val obj = playersArray.optJSONObject(i) ?: continue
                restoredPlayers.add(
                    PlayerUi(
                        id = obj.optLong("id"),
                        name = obj.optString("name"),
                        totalPili = obj.optInt("totalPili", 0)
                    )
                )
            }
            _players.value = restoredPlayers

            val restoredOrder = mutableListOf<Long>()
            val orderArray = root.optJSONArray("roundOrder") ?: JSONArray()
            for (i in 0 until orderArray.length()) {
                restoredOrder.add(orderArray.optLong(i))
            }
            _roundOrder.value = restoredOrder

            val draftObj = root.optJSONObject("roundDraft") ?: JSONObject()
            val draftOrder = mutableListOf<Long>()
            val draftOrderArray = draftObj.optJSONArray("turnOrder") ?: JSONArray()
            for (i in 0 until draftOrderArray.length()) {
                draftOrder.add(draftOrderArray.optLong(i))
            }

            _roundDraft.value = RoundDraft(
                predictions = jsonToLongStringMap(draftObj.optJSONObject("predictions")),
                actuals = jsonToLongStringMap(draftObj.optJSONObject("actuals")),
                bonusPili = jsonToLongStringMap(draftObj.optJSONObject("bonusPili")),
                coupleTargets = jsonToLongNullableLongMap(draftObj.optJSONObject("coupleTargets")),
                firstTrickWinners = jsonToLongBooleanMap(draftObj.optJSONObject("firstTrickWinners")),
                lastTrickWinners = jsonToLongBooleanMap(draftObj.optJSONObject("lastTrickWinners")),
                turnOrder = draftOrder,
                missionCardCount = draftObj.optInt("missionCardCount", _missionCardCount.value)
            )

            val restoredResults = mutableListOf<RoundPlayerResult>()
            val resultsArray = root.optJSONArray("roundResults") ?: JSONArray()
            for (i in 0 until resultsArray.length()) {
                val obj = resultsArray.optJSONObject(i) ?: continue
                restoredResults.add(
                    RoundPlayerResult(
                        playerId = obj.optLong("playerId"),
                        playerName = obj.optString("playerName"),
                        prediction = obj.optInt("prediction", 0),
                        actual = obj.optInt("actual", 0),
                        basePili = obj.optInt("basePili", 0),
                        bonusPili = obj.optInt("bonusPili", 0),
                        extraPili = obj.optInt("extraPili", 0),
                        finalPili = obj.optInt("finalPili", 0),
                        totalAfterRound = obj.optInt("totalAfterRound", 0)
                    )
                )
            }
            _roundResults.value = restoredResults

            if (_players.value.isNotEmpty()) {
                val maxId = _players.value.maxOf { it.id }
                if (nextPlayerId <= maxId) {
                    nextPlayerId = maxId + 1
                }
            }

            isRestoring = false
        }.onFailure {
            isRestoring = false
        }
    }

    private fun longStringMapToJson(map: Map<Long, String>): JSONObject {
        val obj = JSONObject()
        map.forEach { (key, value) ->
            obj.put(key.toString(), value)
        }
        return obj
    }

    private fun longNullableLongMapToJson(map: Map<Long, Long?>): JSONObject {
        val obj = JSONObject()
        map.forEach { (key, value) ->
            if (value == null) {
                obj.put(key.toString(), JSONObject.NULL)
            } else {
                obj.put(key.toString(), value)
            }
        }
        return obj
    }

    private fun longBooleanMapToJson(map: Map<Long, Boolean>): JSONObject {
        val obj = JSONObject()
        map.forEach { (key, value) ->
            obj.put(key.toString(), value)
        }
        return obj
    }

    private fun jsonToLongStringMap(obj: JSONObject?): Map<Long, String> {
        if (obj == null) return emptyMap()
        val map = mutableMapOf<Long, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            map[key.toLong()] = obj.optString(key, "")
        }
        return map
    }

    private fun jsonToLongNullableLongMap(obj: JSONObject?): Map<Long, Long?> {
        if (obj == null) return emptyMap()
        val map = mutableMapOf<Long, Long?>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            map[key.toLong()] = if (obj.isNull(key)) null else obj.optLong(key)
        }
        return map
    }

    private fun jsonToLongBooleanMap(obj: JSONObject?): Map<Long, Boolean> {
        if (obj == null) return emptyMap()
        val map = mutableMapOf<Long, Boolean>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            map[key.toLong()] = obj.optBoolean(key, false)
        }
        return map
    }
}
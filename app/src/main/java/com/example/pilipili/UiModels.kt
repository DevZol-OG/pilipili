package com.example.pilipili

enum class RoundStep {
    PREDICTION,
    ACTUAL
}

enum class MissionType(val label: String) {
    NONE("없음"),
    REMOVE_BY_PREDICTION("예측수만큼 제거"),
    COUPLE("커플"),
    FIRST_LAST_TRICK_PILI("첫&막트릭 필리추가"),
    NO_ZERO_BET("0을 베팅할 수 없습니다"),
    NO_ONE_BET("1을 베팅할 수 없습니다"),
    NO_SAME_BET_AS_PREVIOUS("앞 플레이어와 같은 베팅을 할 수 없습니다")
}

data class PlayerUi(
    val id: Long,
    val name: String,
    val totalPili: Int = 0
)

data class RoundSettings(
    val turnOrder: List<Long> = emptyList(),
    val missionCardCount: Int = 1
)

data class RoundDraft(
    val predictions: Map<Long, String> = emptyMap(),
    val actuals: Map<Long, String> = emptyMap(),
    val bonusPili: Map<Long, String> = emptyMap(),
    val coupleTargets: Map<Long, Long?> = emptyMap(),
    val firstTrickWinners: Map<Long, Boolean> = emptyMap(),
    val lastTrickWinners: Map<Long, Boolean> = emptyMap(),
    val turnOrder: List<Long> = emptyList(),
    val missionCardCount: Int = 1
)

data class RoundPlayerResult(
    val playerId: Long,
    val playerName: String,
    val prediction: Int,
    val actual: Int,
    val basePili: Int,
    val bonusPili: Int,
    val extraPili: Int,
    val finalPili: Int,
    val totalAfterRound: Int
)
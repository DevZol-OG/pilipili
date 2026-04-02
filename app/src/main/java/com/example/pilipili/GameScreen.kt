package com.example.pilipili

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

private val AppBackground = Color(0xFFFFFFFF)
private val CardWhite = Color(0x10FF3B30)
private val SelectedTabColor = Color(0x4AFF3B30)
private val ActualButtonColor = Color(0xFFFF3B30)

@Composable
fun GameScreen(
    viewModel: GameViewModel = viewModel()
) {
    val players by viewModel.players
    val selectedPlayerId by viewModel.selectedPlayerId
    val roundStep by viewModel.roundStep
    val selectedMission by viewModel.selectedMission
    val roundDraft by viewModel.roundDraft
    val roundResults by viewModel.roundResults
    val roundOrder by viewModel.roundOrder
    val missionCardCount by viewModel.missionCardCount

    var isGameStarted by remember { mutableStateOf(false) }

    LaunchedEffect(isGameStarted, players, selectedPlayerId, roundOrder) {
        if (isGameStarted && players.isNotEmpty() && selectedPlayerId == null) {
            val firstId = roundOrder.firstOrNull() ?: players.first().id
            viewModel.selectPlayer(firstId)
        }
    }

    LaunchedEffect(isGameStarted, players, roundOrder) {
        if (isGameStarted && players.isNotEmpty() && roundOrder.isEmpty()) {
            viewModel.setRoundOrder(players.map { it.id })
        }
    }

    val orderedPlayers = if (roundOrder.isEmpty()) {
        players
    } else {
        roundOrder.mapNotNull { id -> players.firstOrNull { it.id == id } }
    }

    val selectedPlayer = orderedPlayers.firstOrNull { it.id == selectedPlayerId }
        ?: players.firstOrNull { it.id == selectedPlayerId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        if (!isGameStarted) {
            PlayerSetupSection(
                players = players,
                onAddPlayer = viewModel::addPlayer,
                onRemovePlayer = viewModel::removePlayer,
                onClearPlayers = viewModel::clearPlayers,
                onStartGame = {
                    if (players.size >= 2) {
                        viewModel.setRoundOrder(players.map { it.id })
                        viewModel.setMissionCardCount(1)
                        viewModel.clearCurrentRound()
                        isGameStarted = true
                    }
                }
            )
        } else {
            GamePlaySection(
                players = players,
                orderedPlayers = orderedPlayers,
                selectedPlayer = selectedPlayer,
                selectedPlayerId = selectedPlayerId,
                roundStep = roundStep,
                selectedMission = selectedMission,
                roundDraft = roundDraft,
                roundResults = roundResults,
                roundOrder = roundOrder,
                missionCardCount = missionCardCount,
                onSelectPlayer = viewModel::selectPlayer,
                onSetMission = viewModel::setMission,
                onGoPrediction = viewModel::goToPredictionStep,
                onGoActual = viewModel::goToActualStep,
                onPredictionChange = { playerId, value ->
                    viewModel.updatePrediction(playerId, value)
                },
                onActualChange = { playerId, value ->
                    viewModel.updateActual(playerId, value)
                },
                onBonusPiliChange = { playerId, value ->
                    viewModel.updateBonusPili(playerId, value)
                },
                onCoupleTargetChange = { playerId, targetId ->
                    viewModel.updateCoupleTarget(playerId, targetId)
                },
                onFirstTrickWinnerChange = { playerId, checked ->
                    viewModel.updateFirstTrickWinner(playerId, checked)
                },
                onLastTrickWinnerChange = { playerId, checked ->
                    viewModel.updateLastTrickWinner(playerId, checked)
                },
                onSetMissionCardCount = viewModel::setMissionCardCount,
                getAvailablePredictions = viewModel::getAvailablePredictions,
                onCalculateRound = viewModel::finalizeRound,
                onNextRound = viewModel::applyRoundAndNext,
                onResetGame = viewModel::resetAllScores,
                onBackToSetup = {
                    isGameStarted = false
                }
            )
        }
    }
}

@Composable
private fun PlayerSetupSection(
    players: List<PlayerUi>,
    onAddPlayer: (String) -> Unit,
    onRemovePlayer: (Long) -> Unit,
    onClearPlayers: () -> Unit,
    onStartGame: () -> Unit
) {
    var playerNameInput by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    fun submitPlayer() {
        val trimmed = playerNameInput.trim()
        if (trimmed.isNotEmpty()) {
            onAddPlayer(trimmed)
            playerNameInput = ""
            focusManager.clearFocus()
        }
    }

    Text(
        text = "플레이어 설정",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(12.dp))

    OutlinedTextField(
        value = playerNameInput,
        onValueChange = { playerNameInput = it },
        label = { Text("플레이어 이름") },
        placeholder = { Text("입력순서는 플레이순서가 동일합니다.") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = { submitPlayer() }
        )
    )

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = { submitPlayer() },
            modifier = Modifier.weight(1f)
        ) {
            Text("추가")
        }

        Button(
            onClick = onStartGame,
            enabled = players.size >= 2,
            modifier = Modifier.weight(1f)
        ) {
            Text("게임 시작")
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    if (players.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = CardWhite
            )
        ) {
            Text(
                text = "플레이어를 추가해주세요",
                modifier = Modifier.padding(16.dp)
            )
        }
    } else {
        Text(
            text = "현재 플레이어 (${players.size}명)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            players.forEachIndexed { index, player ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = CardWhite
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${index + 1}. ${player.name}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "총 필리: ${player.totalPili}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        OutlinedButton(
                            onClick = { onRemovePlayer(player.id) }
                        ) {
                            Text("삭제")
                        }
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    OutlinedButton(
        onClick = onClearPlayers,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("전체 초기화")
    }

    Spacer(modifier = Modifier.height(8.dp))

    Text(
        text = if (players.size >= 2) {
            "준비 완료"
        } else {
            "게임 시작은 2명 이상부터 가능합니다"
        },
        style = MaterialTheme.typography.bodyMedium
    )
}

@Composable
private fun GamePlaySection(
    players: List<PlayerUi>,
    orderedPlayers: List<PlayerUi>,
    selectedPlayer: PlayerUi?,
    selectedPlayerId: Long?,
    roundStep: RoundStep,
    selectedMission: MissionType,
    roundDraft: RoundDraft,
    roundResults: List<RoundPlayerResult>,
    roundOrder: List<Long>,
    missionCardCount: Int,
    onSelectPlayer: (Long) -> Unit,
    onSetMission: (MissionType) -> Unit,
    onGoPrediction: () -> Unit,
    onGoActual: () -> Unit,
    onPredictionChange: (Long, String) -> Unit,
    onActualChange: (Long, String) -> Unit,
    onBonusPiliChange: (Long, String) -> Unit,
    onCoupleTargetChange: (Long, Long?) -> Unit,
    onFirstTrickWinnerChange: (Long, Boolean) -> Unit,
    onLastTrickWinnerChange: (Long, Boolean) -> Unit,
    onSetMissionCardCount: (Int) -> Unit,
    getAvailablePredictions: (Long) -> List<Int>,
    onCalculateRound: () -> Unit,
    onNextRound: () -> Unit,
    onResetGame: () -> Unit,
    onBackToSetup: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("게임 리셋") },
            text = { Text("누적 필리와 현재 라운드 입력값을 전부 초기화하겠습니까?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetGame()
                        showResetDialog = false
                    }
                ) {
                    Text("리셋")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false }
                ) {
                    Text("취소")
                }
            }
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "게임 진행",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        OutlinedButton(onClick = onBackToSetup) {
            Text("플레이어 설정")
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    ScoreBoard(players = players)

    Spacer(modifier = Modifier.height(16.dp))

    RoundConfigSection(
        orderedPlayers = orderedPlayers,
        missionCardCount = missionCardCount,
        onSetMissionCardCount = onSetMissionCardCount
    )

    Spacer(modifier = Modifier.height(16.dp))

    MissionSelector(
        selectedMission = selectedMission,
        onMissionSelected = onSetMission
    )

    Spacer(modifier = Modifier.height(16.dp))

    StepSelector(
        currentStep = roundStep,
        onPredictionClick = onGoPrediction,
        onActualClick = onGoActual
    )

    Spacer(modifier = Modifier.height(16.dp))

    Text(
        text = "플레이어 선택",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )

    Spacer(modifier = Modifier.height(8.dp))

    PlayerTabs(
        players = orderedPlayers.ifEmpty {
            roundOrder.mapNotNull { id -> players.firstOrNull { it.id == id } }
        },
        selectedPlayerId = selectedPlayerId,
        onPlayerSelected = onSelectPlayer
    )

    Spacer(modifier = Modifier.height(16.dp))

    if (selectedPlayer != null) {
        PlayerInputCard(
            currentPlayer = selectedPlayer,
            allPlayers = players,
            roundStep = roundStep,
            selectedMission = selectedMission,
            predictionValue = roundDraft.predictions[selectedPlayer.id] ?: "",
            actualValue = roundDraft.actuals[selectedPlayer.id] ?: "",
            bonusValue = roundDraft.bonusPili[selectedPlayer.id] ?: "",
            selectedCoupleTargetId = roundDraft.coupleTargets[selectedPlayer.id],
            isFirstTrickWinner = roundDraft.firstTrickWinners[selectedPlayer.id] == true,
            isLastTrickWinner = roundDraft.lastTrickWinners[selectedPlayer.id] == true,
            firstTrickWinnerName = players.firstOrNull { it.id == roundDraft.firstTrickWinners.entries.firstOrNull { it.value }?.key }?.name,
            lastTrickWinnerName = players.firstOrNull { it.id == roundDraft.lastTrickWinners.entries.firstOrNull { it.value }?.key }?.name,
            availablePredictions = getAvailablePredictions(selectedPlayer.id),
            onPredictionChange = { onPredictionChange(selectedPlayer.id, it) },
            onActualChange = { onActualChange(selectedPlayer.id, it) },
            onBonusPiliChange = { onBonusPiliChange(selectedPlayer.id, it) },
            onCoupleTargetChange = { onCoupleTargetChange(selectedPlayer.id, it) },
            onFirstTrickWinnerChange = { onFirstTrickWinnerChange(selectedPlayer.id, it) },
            onLastTrickWinnerChange = { onLastTrickWinnerChange(selectedPlayer.id, it) }
        )
    }

    Spacer(modifier = Modifier.height(20.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onNextRound,
            modifier = Modifier.weight(1f)
        ) {
            Text("다음 라운드")
        }

        Button(
            onClick = onCalculateRound,
            modifier = Modifier.weight(1f)
        ) {
            Text("라운드 결과 계산")
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    OutlinedButton(
        onClick = { showResetDialog = true },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("게임 리셋")
    }

    Spacer(modifier = Modifier.height(20.dp))

    if (roundResults.isNotEmpty()) {
        ResultSection(
            results = roundResults,
            selectedMission = selectedMission,
            players = players,
            coupleTargets = roundDraft.coupleTargets
        )
    }
}

@Composable
private fun ScoreBoard(
    players: List<PlayerUi>
) {
    Column {
        Text(
            text = "누적 필리",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (players.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = CardWhite
                )
            ) {
                Text(
                    text = "플레이어가 없습니다",
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                players.forEach { player ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = CardWhite
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = player.name,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${player.totalPili}",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepSelector(
    currentStep: RoundStep,
    onPredictionClick: () -> Unit,
    onActualClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onPredictionClick,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
                containerColor = SelectedTabColor,
                contentColor = Color.Black
            )
        ) {
            Text(
                text = if (currentStep == RoundStep.PREDICTION) {
                    "예측 입력 중"
                } else {
                    "예측 입력으로"
                }
            )
        }

        Button(
            onClick = onActualClick,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
                containerColor = ActualButtonColor,
                contentColor = Color.White
            )
        ) {
            Text(
                text = if (currentStep == RoundStep.ACTUAL) {
                    "실제 입력 중"
                } else {
                    "실제 입력으로"
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerTabs(
    players: List<PlayerUi>,
    selectedPlayerId: Long?,
    onPlayerSelected: (Long) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        players.forEach { player ->
            val isSelected = player.id == selectedPlayerId

            Card(
                modifier = Modifier.clickable { onPlayerSelected(player.id) },
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) {
                        SelectedTabColor
                    } else {
                        CardWhite
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = player.name,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                    Text(
                        text = "총 ${player.totalPili}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun MissionSelector(
    selectedMission: MissionType,
    onMissionSelected: (MissionType) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column {
        Text(
            text = "특별 미션",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
            colors = CardDefaults.cardColors(
                containerColor = CardWhite
            )
        ) {
            Text(
                text = selectedMission.label,
                modifier = Modifier.padding(16.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            MissionType.entries.forEach { mission ->
                DropdownMenuItem(
                    text = { Text(mission.label) },
                    onClick = {
                        onMissionSelected(mission)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoundConfigSection(
    orderedPlayers: List<PlayerUi>,
    missionCardCount: Int,
    onSetMissionCardCount: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = CardWhite
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "이번 라운드 설정",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "플레이 순서",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = orderedPlayers.joinToString(" → ") { it.name },
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "이번 라운드의 선턴이 다음 라운드의 막턴이 됩니다.",
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "미션 카드 수",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (1..7).forEach { count ->
                    FilterChip(
                        selected = missionCardCount == count,
                        onClick = { onSetMissionCardCount(count) },
                        label = { Text(count.toString()) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SelectedTabColor,
                            selectedLabelColor = Color.Black,
                            containerColor = CardWhite,
                            labelColor = Color.Black
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerInputCard(
    currentPlayer: PlayerUi,
    allPlayers: List<PlayerUi>,
    roundStep: RoundStep,
    selectedMission: MissionType,
    predictionValue: String,
    actualValue: String,
    bonusValue: String,
    selectedCoupleTargetId: Long?,
    isFirstTrickWinner: Boolean,
    isLastTrickWinner: Boolean,
    firstTrickWinnerName: String?,
    lastTrickWinnerName: String?,
    availablePredictions: List<Int>,
    onPredictionChange: (String) -> Unit,
    onActualChange: (String) -> Unit,
    onBonusPiliChange: (String) -> Unit,
    onCoupleTargetChange: (Long?) -> Unit,
    onFirstTrickWinnerChange: (Boolean) -> Unit,
    onLastTrickWinnerChange: (Boolean) -> Unit
) {
    var coupleExpanded by remember { mutableStateOf(false) }
    var conflictDialogMessage by remember { mutableStateOf<String?>(null) }

    val focusManager = LocalFocusManager.current
    val bonusFocus = remember { FocusRequester() }

    if (conflictDialogMessage != null) {
        AlertDialog(
            onDismissRequest = { conflictDialogMessage = null },
            title = { Text("안내") },
            text = { Text(conflictDialogMessage!!) },
            confirmButton = {
                TextButton(onClick = { conflictDialogMessage = null }) {
                    Text("확인")
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = CardWhite
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "${currentPlayer.name} 입력",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (roundStep == RoundStep.PREDICTION) {
                OutlinedTextField(
                    value = predictionValue,
                    onValueChange = { changed ->
                        val digitsOnly = changed.filter { it.isDigit() }
                        if (digitsOnly.isEmpty()) {
                            onPredictionChange("")
                        } else {
                            val number = digitsOnly.toIntOrNull()
                            if (number != null && number in availablePredictions) {
                                onPredictionChange(digitsOnly)
                            }
                        }
                    },
                    label = { Text("예측 숫자") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (availablePredictions.isEmpty()) {
                        "현재 규칙상 가능한 베팅값이 없습니다"
                    } else {
                        "추천 베팅"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (availablePredictions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availablePredictions.forEach { value ->
                            FilterChip(
                                selected = predictionValue == value.toString(),
                                onClick = { onPredictionChange(value.toString()) },
                                label = { Text(value.toString()) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SelectedTabColor,
                                    selectedLabelColor = Color.Black,
                                    containerColor = CardWhite,
                                    labelColor = Color.Black
                                )
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = actualValue,
                    onValueChange = onActualChange,
                    label = { Text("실제 숫자") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { bonusFocus.requestFocus() }
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (selectedMission == MissionType.FIRST_LAST_TRICK_PILI) {
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isFirstTrickWinner,
                                onCheckedChange = { checked ->
                                    if (!checked) {
                                        onFirstTrickWinnerChange(false)
                                    } else if (isFirstTrickWinner) {
                                        onFirstTrickWinnerChange(true)
                                    } else if (firstTrickWinnerName != null) {
                                        conflictDialogMessage =
                                            "첫트릭 승은 이미 ${firstTrickWinnerName}님이 하였습니다."
                                    } else {
                                        onFirstTrickWinnerChange(true)
                                    }
                                }
                            )
                            Text("첫트릭 승")
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isLastTrickWinner,
                                onCheckedChange = { checked ->
                                    if (!checked) {
                                        onLastTrickWinnerChange(false)
                                    } else if (isLastTrickWinner) {
                                        onLastTrickWinnerChange(true)
                                    } else if (lastTrickWinnerName != null) {
                                        conflictDialogMessage =
                                            "막트릭 승은 이미 ${lastTrickWinnerName}님이 하였습니다."
                                    } else {
                                        onLastTrickWinnerChange(true)
                                    }
                                }
                            )
                            Text("막트릭 승")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = bonusValue,
                    onValueChange = onBonusPiliChange,
                    label = { Text("추가 필리") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(bonusFocus),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "미션/트릭 벌칙 등으로 추가로 받는 필리를 입력해주세요",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (selectedMission == MissionType.COUPLE) {
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "선택한 다른 플레이어",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(8.dp))

                val selectablePlayers = allPlayers.filter { it.id != currentPlayer.id }
                val selectedTargetName = selectablePlayers
                    .firstOrNull { it.id == selectedCoupleTargetId }
                    ?.name ?: "선택하기"

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { coupleExpanded = true },
                    colors = CardDefaults.cardColors(
                        containerColor = CardWhite
                    )
                ) {
                    Text(
                        text = selectedTargetName,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                DropdownMenu(
                    expanded = coupleExpanded,
                    onDismissRequest = { coupleExpanded = false }
                ) {
                    selectablePlayers.forEach { player ->
                        DropdownMenuItem(
                            text = { Text(player.name) },
                            onClick = {
                                onCoupleTargetChange(player.id)
                                coupleExpanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultSection(
    results: List<RoundPlayerResult>,
    selectedMission: MissionType,
    players: List<PlayerUi>,
    coupleTargets: Map<Long, Long?>
) {
    Column {
        Text(
            text = "라운드 결과",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        results.forEachIndexed { index, result ->
            val targetId = coupleTargets[result.playerId]
            val targetName = players.firstOrNull { it.id == targetId }?.name

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = CardWhite
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = result.playerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("예측: ${result.prediction}")
                    Text("실제: ${result.actual}")
                    Text("기본 필리: ${result.basePili}")
                    Text("추가 필리: ${result.bonusPili}")

                    when (selectedMission) {
                        MissionType.NONE,
                        MissionType.NO_ZERO_BET,
                        MissionType.NO_ONE_BET,
                        MissionType.NO_SAME_BET_AS_PREVIOUS -> {
                            Text("미션 변동: 0")
                        }

                        MissionType.REMOVE_BY_PREDICTION -> {
                            Text("미션 변동: ${result.extraPili}")
                        }

                        MissionType.COUPLE -> {
                            Text("선택한 플레이어: ${targetName ?: "-"}")
                            Text("미션 변동: ${result.extraPili}")
                        }

                        MissionType.FIRST_LAST_TRICK_PILI -> {
                            Text("미션 변동: ${result.extraPili}")
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "이번 라운드 변동: ${result.finalPili}",
                        fontWeight = FontWeight.Bold
                    )
                    Text("현재 누적 필리: ${result.totalAfterRound}")
                }
            }

            if (index != results.lastIndex) {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
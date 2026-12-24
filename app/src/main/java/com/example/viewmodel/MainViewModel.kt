package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.engine.CircuitGenerator
import com.example.model.CircuitBoardState
import com.example.model.GameMode
import com.example.model.ScoreRecord
import com.example.model.ThaiRankSystem
import com.example.model.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LevelCompleteSummary(
    val mode: GameMode,
    val level: Int,
    val baseScore: Long,
    val timeBonus: Long,
    val nodeBonus: Long,
    val totalEarned: Long,
    val moves: Int,
    val previousRank: String,
    val newRank: String
) {
    val rankPromoted: Boolean
        get() = previousRank != newRank
}

data class TimeAttackSummary(
    val circuitsSolved: Int,
    val totalRunScore: Long,
    val isNewBest: Boolean
)

data class GameplayUiState(
    val isPlaying: Boolean = false,
    val board: CircuitBoardState? = null,
    val elapsedSeconds: Int = 0,
    val remainingSeconds: Int? = null,
    val timeAttackScore: Long = 0L,
    val timeAttackCircuits: Int = 0,
    val levelCompleteSummary: LevelCompleteSummary? = null,
    val timeAttackSummary: TimeAttackSummary? = null,
    val lockedTileRejectTick: Int = 0
)

data class ProfileActionUiState(
    val isProcessing: Boolean = false,
    val feedbackMessage: String? = null,
    val isError: Boolean = false
)

class MainViewModel(
    private val gameRepository: GameRepository
) : ViewModel() {

    val userProfile: StateFlow<UserProfile> = gameRepository.observeActiveProfile()
        .map { it ?: UserProfile(displayName = "ช่างนีออน", avatarId = 0) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserProfile(displayName = "ช่างนีออน", avatarId = 0)
        )

    val localLeaderboard: StateFlow<List<UserProfile>> = gameRepository.observeTopLeaderboard()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val recentScores: StateFlow<List<ScoreRecord>> = gameRepository.observeRecentScores()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val hapticsEnabled: StateFlow<Boolean> = gameRepository.observeHapticsEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val hasSeenTutorial: StateFlow<Boolean> = gameRepository.observeHasSeenTutorial()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    private val _gameplayState = MutableStateFlow(GameplayUiState())
    val gameplayState: StateFlow<GameplayUiState> = _gameplayState.asStateFlow()

    private val _profileFeedback = MutableStateFlow(ProfileActionUiState())
    val profileFeedback: StateFlow<ProfileActionUiState> = _profileFeedback.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            gameRepository.ensureDefaultProfile()
        }
    }

    fun startMode(mode: GameMode) {
        val profile = userProfile.value
        val startLevel = when (mode) {
            GameMode.RELAX -> profile.relaxLevel.coerceAtLeast(1)
            GameMode.CHALLENGE -> profile.challengeLevel.coerceAtLeast(1)
            GameMode.TIME_ATTACK -> 1
        }
        startLevel(mode, startLevel, resetTimeAttack = true)
    }

    private fun startLevel(mode: GameMode, level: Int, resetTimeAttack: Boolean) {
        timerJob?.cancel()
        val board = CircuitGenerator.generate(mode, level)
        val currentState = _gameplayState.value
        val remaining = when (mode) {
            GameMode.RELAX -> null
            GameMode.CHALLENGE -> (mode.targetSeconds ?: 90)
            GameMode.TIME_ATTACK -> if (resetTimeAttack) 60 else (currentState.remainingSeconds ?: 60)
        }

        _gameplayState.value = GameplayUiState(
            isPlaying = true,
            board = board,
            elapsedSeconds = 0,
            remainingSeconds = remaining,
            timeAttackScore = if (resetTimeAttack) 0L else currentState.timeAttackScore,
            timeAttackCircuits = if (resetTimeAttack) 0 else currentState.timeAttackCircuits,
            levelCompleteSummary = null,
            timeAttackSummary = null
        )
        startTimer(mode)
    }

    private fun startTimer(mode: GameMode) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _gameplayState.value
                val board = state.board
                if (!state.isPlaying || board == null || board.solved || state.timeAttackSummary != null) {
                    break
                }
                val nextElapsed = state.elapsedSeconds + 1
                val nextRemaining = state.remainingSeconds?.let { (it - 1).coerceAtLeast(0) }
                _gameplayState.update {
                    it.copy(
                        elapsedSeconds = nextElapsed,
                        remainingSeconds = nextRemaining
                    )
                }
                if (mode == GameMode.TIME_ATTACK && nextRemaining == 0) {
                    onTimeAttackFinished()
                    break
                }
            }
        }
    }

    fun onTileTapped(row: Int, col: Int): Boolean {
        val state = _gameplayState.value
        val board = state.board ?: return false
        if (board.solved || state.timeAttackSummary != null) return false

        val tile = board.tiles.getOrNull(row * board.gridSize + col) ?: return false
        if (tile.isAnchor) {
            _gameplayState.update { it.copy(lockedTileRejectTick = it.lockedTileRejectTick + 1) }
            return false
        }

        val updatedBoard = CircuitGenerator.rotateTile(board, row, col)
        _gameplayState.update { it.copy(board = updatedBoard) }

        if (updatedBoard.solved) {
            onBoardSolved(updatedBoard)
        }
        return true
    }

    fun useHint(): Boolean {
        val state = _gameplayState.value
        val board = state.board ?: return false
        val updatedBoard = CircuitGenerator.applyHint(board) ?: return false
        _gameplayState.update { it.copy(board = updatedBoard) }
        if (updatedBoard.solved) {
            onBoardSolved(updatedBoard)
        }
        return true
    }

    fun resetCurrentBoard() {
        val board = _gameplayState.value.board ?: return
        startLevel(board.mode, board.level, resetTimeAttack = board.mode != GameMode.TIME_ATTACK)
    }

    fun advanceToNextLevel() {
        val summary = _gameplayState.value.levelCompleteSummary ?: return
        startLevel(summary.mode, summary.level + 1, resetTimeAttack = false)
    }

    fun restartTimeAttack() {
        startLevel(GameMode.TIME_ATTACK, 1, resetTimeAttack = true)
    }

    fun exitGameplay() {
        timerJob?.cancel()
        _gameplayState.value = GameplayUiState(isPlaying = false)
    }

    private fun onBoardSolved(solvedBoard: CircuitBoardState) {
        val currentState = _gameplayState.value
        val baseScore = when (solvedBoard.mode) {
            GameMode.RELAX -> 100L + (solvedBoard.level - 1) * 15L
            GameMode.CHALLENGE -> 180L + (solvedBoard.level - 1) * 25L
            GameMode.TIME_ATTACK -> 140L + (solvedBoard.level - 1) * 20L
        }
        val nodeBonus = solvedBoard.bonusNodesPowered * 50L
        val timeBonus = when (solvedBoard.mode) {
            GameMode.RELAX -> 0L
            GameMode.CHALLENGE -> ((currentState.remainingSeconds ?: 0) * 3L).coerceAtLeast(0L)
            GameMode.TIME_ATTACK -> 25L
        }
        val totalEarned = baseScore + nodeBonus + timeBonus

        if (solvedBoard.mode == GameMode.TIME_ATTACK) {
            val newRunScore = currentState.timeAttackScore + totalEarned
            val newCount = currentState.timeAttackCircuits + 1
            val prevProfile = userProfile.value

            viewModelScope.launch {
                gameRepository.saveLevelCompletion(
                    mode = GameMode.TIME_ATTACK,
                    levelCompleted = solvedBoard.level,
                    scoreEarned = totalEarned,
                    moves = solvedBoard.moves,
                    elapsedSeconds = currentState.elapsedSeconds,
                    bonusNodesPowered = solvedBoard.bonusNodesPowered,
                    timeAttackRunScore = newRunScore,
                    currentProfile = prevProfile,
                    recordHistoryEntry = true
                )
            }

            viewModelScope.launch {
                _gameplayState.update {
                    it.copy(
                        timeAttackScore = newRunScore,
                        timeAttackCircuits = newCount
                    )
                }
                delay(550L)
                val latest = _gameplayState.value
                if (latest.isPlaying && latest.timeAttackSummary == null && (latest.remainingSeconds ?: 0) > 0) {
                    val nextBoard = CircuitGenerator.generate(GameMode.TIME_ATTACK, solvedBoard.level + 1)
                    _gameplayState.update { it.copy(board = nextBoard) }
                }
            }
            return
        }

        timerJob?.cancel()
        val prevProfile = userProfile.value
        val prevRank = prevProfile.rankTitle
        val predictedNewRank = ThaiRankSystem.rankForScore(prevProfile.totalScore + totalEarned)

        viewModelScope.launch {
            val updatedProfile = gameRepository.saveLevelCompletion(
                mode = solvedBoard.mode,
                levelCompleted = solvedBoard.level,
                scoreEarned = totalEarned,
                moves = solvedBoard.moves,
                elapsedSeconds = currentState.elapsedSeconds,
                bonusNodesPowered = solvedBoard.bonusNodesPowered,
                timeAttackRunScore = 0L,
                currentProfile = prevProfile,
                recordHistoryEntry = true
            )
            _gameplayState.update {
                it.copy(
                    levelCompleteSummary = LevelCompleteSummary(
                        mode = solvedBoard.mode,
                        level = solvedBoard.level,
                        baseScore = baseScore,
                        timeBonus = timeBonus,
                        nodeBonus = nodeBonus,
                        totalEarned = totalEarned,
                        moves = solvedBoard.moves,
                        previousRank = prevRank,
                        newRank = updatedProfile.rankTitle.ifBlank { predictedNewRank }
                    )
                )
            }
        }
    }

    private fun onTimeAttackFinished() {
        timerJob?.cancel()
        val state = _gameplayState.value
        val prevBest = userProfile.value.timeAttackBestScore
        val isNewBest = state.timeAttackScore > prevBest && state.timeAttackScore > 0

        viewModelScope.launch {
            if (state.timeAttackScore > 0) {
                gameRepository.saveLevelCompletion(
                    mode = GameMode.TIME_ATTACK,
                    levelCompleted = state.timeAttackCircuits.coerceAtLeast(1),
                    scoreEarned = 0L,
                    moves = 0,
                    elapsedSeconds = 60,
                    bonusNodesPowered = 0,
                    timeAttackRunScore = state.timeAttackScore,
                    currentProfile = userProfile.value,
                    recordHistoryEntry = false
                )
            }
            _gameplayState.update {
                it.copy(
                    timeAttackSummary = TimeAttackSummary(
                        circuitsSolved = state.timeAttackCircuits,
                        totalRunScore = state.timeAttackScore,
                        isNewBest = isNewBest
                    )
                )
            }
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { gameRepository.setHapticsEnabled(enabled) }
    }

    fun markTutorialSeen() {
        viewModelScope.launch { gameRepository.markTutorialSeen() }
    }

    fun updateProfile(displayName: String, avatarId: Int) {
        _profileFeedback.update { it.copy(isProcessing = true, feedbackMessage = null, isError = false) }
        viewModelScope.launch {
            val res = gameRepository.updateProfileInfo(userProfile.value.id, displayName, avatarId)
            res.fold(
                onSuccess = {
                    _profileFeedback.update {
                        it.copy(
                            isProcessing = false,
                            feedbackMessage = "บันทึกชื่อและไอคอนในเครื่องแล้ว",
                            isError = false
                        )
                    }
                },
                onFailure = { e ->
                    _profileFeedback.update {
                        it.copy(
                            isProcessing = false,
                            feedbackMessage = e.message ?: "ไม่สามารถอัปเดตโปรไฟล์ได้",
                            isError = true
                        )
                    }
                }
            )
        }
    }

    fun createLocalProfile(displayName: String, avatarId: Int) {
        _profileFeedback.update { it.copy(isProcessing = true, feedbackMessage = null, isError = false) }
        viewModelScope.launch {
            val res = gameRepository.createLocalProfile(displayName, avatarId)
            res.fold(
                onSuccess = { profile ->
                    _profileFeedback.update {
                        it.copy(
                            isProcessing = false,
                            feedbackMessage = "สร้างและสลับไปยังผู้เล่น \"${profile.displayName}\" แล้ว",
                            isError = false
                        )
                    }
                },
                onFailure = { e ->
                    _profileFeedback.update {
                        it.copy(
                            isProcessing = false,
                            feedbackMessage = e.message ?: "ไม่สามารถสร้างผู้เล่นใหม่ได้",
                            isError = true
                        )
                    }
                }
            )
        }
    }

    fun switchProfile(profileId: Long) {
        viewModelScope.launch {
            gameRepository.switchActiveProfile(profileId)
            _profileFeedback.update {
                it.copy(feedbackMessage = "สลับโปรไฟล์ผู้เล่นแล้ว", isError = false)
            }
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch {
            val res = gameRepository.deleteLocalProfile(profileId)
            res.fold(
                onSuccess = {
                    _profileFeedback.update {
                        it.copy(feedbackMessage = "ลบโปรไฟล์ออกจากเครื่องแล้ว", isError = false)
                    }
                },
                onFailure = { e ->
                    _profileFeedback.update {
                        it.copy(
                            feedbackMessage = e.message ?: "ไม่สามารถลบโปรไฟล์นี้ได้",
                            isError = true
                        )
                    }
                }
            )
        }
    }

    fun resetCurrentProfileStats() {
        viewModelScope.launch {
            val res = gameRepository.resetProfileStats(userProfile.value.id)
            res.fold(
                onSuccess = {
                    _profileFeedback.update {
                        it.copy(feedbackMessage = "รีเซ็ตคะแนนและด่านของผู้เล่นนี้เรียบร้อยแล้ว", isError = false)
                    }
                },
                onFailure = { e ->
                    _profileFeedback.update {
                        it.copy(feedbackMessage = e.message ?: "ไม่สามารถรีเซ็ตสถิติได้", isError = true)
                    }
                }
            )
        }
    }

    fun clearProfileFeedback() {
        _profileFeedback.update { it.copy(feedbackMessage = null, isError = false) }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

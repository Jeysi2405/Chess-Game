package com.jeysi.chess

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jeysi.chess.audio.ChessFeedbackManager
import com.jeysi.chess.engine.AiDifficulty
import com.jeysi.chess.engine.CastleRights
import com.jeysi.chess.engine.ChessAI
import com.jeysi.chess.engine.ChessEngine
import com.jeysi.chess.engine.ChessPuzzle
import com.jeysi.chess.engine.ChessPuzzles
import com.jeysi.chess.engine.ChessVariant
import com.jeysi.chess.engine.GameState
import com.jeysi.chess.engine.GameStatus
import com.jeysi.chess.engine.MatchHistoryEntry
import com.jeysi.chess.engine.Move
import com.jeysi.chess.engine.MoveRating
import com.jeysi.chess.engine.OpeningBook
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.engine.PlayerStats
import com.jeysi.chess.engine.Square
import com.jeysi.chess.model.AnimationSpeed
import com.jeysi.chess.model.AppThemeMode
import com.jeysi.chess.model.BoardTheme
import com.jeysi.chess.model.ComputerPace
import com.jeysi.chess.model.GameMode
import com.jeysi.chess.model.MoveInputMode
import com.jeysi.chess.model.NewGameConfig
import com.jeysi.chess.model.PieceStyle
import com.jeysi.chess.model.ProfileAvatar
import com.jeysi.chess.model.SidePreference
import com.jeysi.chess.model.SoundPack
import com.jeysi.chess.model.TimeControl
import com.jeysi.chess.multiplayer.ConnectionState
import com.jeysi.chess.multiplayer.DiscoveredPeer
import com.jeysi.chess.multiplayer.MultiplayerManager
import com.jeysi.chess.multiplayer.MultiplayerTransportType
import com.jeysi.chess.multiplayer.WireMessage
import com.jeysi.chess.updater.GitHubUpdater
import com.jeysi.chess.updater.ReleaseInfo
import com.jeysi.chess.updater.UpdateNotifier
import com.jeysi.chess.updater.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen {
    HOME,
    OTHER_GAMES,
    MATCH_HISTORY,
    MATCH_REPLAY,
    CHESS_CLOCK,
    MULTIPLAYER_LOBBY,
    PUZZLES,
    BOARD_EDITOR,
    GAME
}

@Immutable
data class ClockState(
    val whiteTimeMs: Long = TimeControl.default.initialMillis,
    val blackTimeMs: Long = TimeControl.default.initialMillis
)

@Immutable
data class SavedGameSummary(
    val variant: ChessVariant,
    val mode: GameMode,
    val turn: PieceColor,
    val moveCount: Int
)

@Immutable
data class ChessUiState(
    val screen: AppScreen = AppScreen.HOME,
    val backStack: List<AppScreen> = listOf(AppScreen.HOME),
    val config: NewGameConfig = NewGameConfig(),
    val themeMode: AppThemeMode = AppThemeMode.AUTO,
    val boardTheme: BoardTheme = BoardTheme.EMERALD,
    val pieceStyle: PieceStyle = PieceStyle.STAUNTY,
    val showCoordinates: Boolean = true,
    val showLegalHints: Boolean = true,
    val showLastMove: Boolean = true,
    val animatePieces: Boolean = true,
    val autoFlipPassAndPlay: Boolean = false,
    val showMoveHistory: Boolean = true,
    val showCapturedPieces: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val autoQueenPromotion: Boolean = false,
    val showEvalBar: Boolean = true,
    val showCheckHighlight: Boolean = true,
    val confirmMoves: Boolean = false,
    val moveInputMode: MoveInputMode = MoveInputMode.BOTH,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val computerPace: ComputerPace = ComputerPace.NATURAL,
    val lowTimeAlert: Boolean = true,
    val soundEnabled: Boolean = true,
    val soundPack: SoundPack = SoundPack.WOOD,
    val hapticsEnabled: Boolean = true,
    val spokenMovesEnabled: Boolean = false,
    val gameState: GameState = ChessEngine.initialState(),
    val openingName: String? = null,
    val moveRatings: Map<Int, MoveRating> = emptyMap(),
    val matchHistory: List<MatchHistoryEntry> = emptyList(),
    val activeReplayEntry: MatchHistoryEntry? = null,
    val evalCentipawns: Int = 0,
    val solvedPuzzleIds: Set<String> = emptySet(),
    val totalPuzzleCount: Int = ChessPuzzles.all.size,
    val bestRushScore: Int = 0,
    val bestStormScore: Int = 0,
    val bestPuzzleStreak: Int = 0,
    val dailyPuzzleSolvedDate: String? = null,
    val dailyPuzzleStreak: Int = 0,
    val bestDailyPuzzleStreak: Int = 0,
    val dailyPuzzle: ChessPuzzle? = null,
    val isLoadingDailyPuzzle: Boolean = false,
    val stats: PlayerStats = PlayerStats(),
    val savedGameSummary: SavedGameSummary? = null,
    val isBotMatchPaused: Boolean = false,
    val selectedSquare: Square? = null,
    val selectedDropPiece: PieceType? = null,
    val premoveSelectedSquare: Square? = null,
    val queuedPremove: Pair<Square, Square>? = null,
    val legalMovesForSelection: List<Move> = emptyList(),
    val pendingPromotion: Pair<Square, Square>? = null,
    val pendingConfirmMove: Pair<Square, Square>? = null,
    val hintMove: Move? = null,
    val isComputingHint: Boolean = false,
    val isAiThinking: Boolean = false,
    val flipped: Boolean = false,
    val whitePlayerName: String = "White",
    val blackPlayerName: String = "Black",
    val lobbyTransport: MultiplayerTransportType = MultiplayerTransportType.HOTSPOT_WIFI,
    val localPlayerName: String = "Player",
    val localPlayerAvatar: ProfileAvatar = ProfileAvatar.CLASSIC,
    val localMultiplayerColor: PieceColor? = null,
    val activeMultiplayerTransport: MultiplayerTransportType? = null,
    val connectionState: ConnectionState = ConnectionState.Idle,
    val wifiPeers: List<DiscoveredPeer> = emptyList(),
    val bluetoothPeers: List<DiscoveredPeer> = emptyList(),
    val isScanningBluetooth: Boolean = false,
    val incomingDrawOffer: Boolean = false,
    val incomingUndoRequest: Boolean = false,
    val incomingRematchRequest: Boolean = false,
    val infoBanner: String? = null,
    val updateState: UpdateState = UpdateState.Idle
) {
    val isMultiplayer: Boolean
        get() = config.mode == GameMode.HOTSPOT_MULTIPLAYER || config.mode == GameMode.BLUETOOTH_MULTIPLAYER

    val localUserColor: PieceColor?
        get() = when (config.mode) {
            GameMode.VS_AI -> config.playerColor
            GameMode.HOTSPOT_MULTIPLAYER, GameMode.BLUETOOTH_MULTIPLAYER -> localMultiplayerColor
            else -> null
        }

    val canQueuePremove: Boolean
        get() = !gameState.status.isGameOver &&
            localUserColor != null &&
            localUserColor != gameState.turn &&
            (!isMultiplayer || connectionState is ConnectionState.Connected)

    val canLocalUserMove: Boolean
        get() {
            if (gameState.status.isGameOver || isAiThinking) return false
            return when (config.mode) {
                GameMode.PASS_AND_PLAY -> true
                GameMode.VS_AI -> gameState.turn == config.playerColor
                GameMode.COMPUTER_VS_COMPUTER -> false
                GameMode.HOTSPOT_MULTIPLAYER, GameMode.BLUETOOTH_MULTIPLAYER ->
                    localMultiplayerColor == gameState.turn && connectionState is ConnectionState.Connected
            }
        }

    fun clearBoardInteraction(keepQueuedPremove: Boolean = false): ChessUiState = copy(
        selectedSquare = null,
        selectedDropPiece = null,
        premoveSelectedSquare = null,
        queuedPremove = if (keepQueuedPremove) queuedPremove else null,
        legalMovesForSelection = emptyList(),
        pendingPromotion = null,
        pendingConfirmMove = null,
        hintMove = null,
        isComputingHint = false
    )
}

class ChessViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("chess_prefs", Context.MODE_PRIVATE)
    val multiplayer = MultiplayerManager(application)
    private val feedback = ChessFeedbackManager(application)

    private inline fun <reified T : Enum<T>> readEnumPref(key: String, default: T): T {
        val raw = prefs.getString(key, null) ?: return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    private val _uiState = MutableStateFlow(
        run {
            val savedSide = readEnumPref("side_preference", SidePreference.WHITE)
            ChessUiState(
                config = NewGameConfig(
                    sidePreference = savedSide,
                    playerColor = if (savedSide == SidePreference.BLACK) PieceColor.BLACK else PieceColor.WHITE,
                    aiDifficulty = readEnumPref("ai_difficulty", AiDifficulty.CASUAL),
                    timeControl = TimeControl.byId(
                        prefs.getString("time_control_id", TimeControl.default.id) ?: TimeControl.default.id
                    )
                ),
                themeMode = readEnumPref("app_theme_mode", AppThemeMode.AUTO),
                boardTheme = readEnumPref("board_theme", BoardTheme.EMERALD),
                pieceStyle = readEnumPref("piece_style", PieceStyle.STAUNTY),
                showCoordinates = prefs.getBoolean("show_coords", true),
                showLegalHints = prefs.getBoolean("show_legal_hints", true),
                showLastMove = prefs.getBoolean("show_last_move", true),
                animatePieces = prefs.getBoolean("animate_pieces", true),
                autoFlipPassAndPlay = prefs.getBoolean("auto_flip_pass_and_play", false),
                showMoveHistory = prefs.getBoolean("show_move_history", true),
                showCapturedPieces = prefs.getBoolean("show_captured_pieces", true),
                keepScreenAwake = prefs.getBoolean("keep_screen_awake", true),
                autoQueenPromotion = prefs.getBoolean("auto_queen_promotion", false),
                showEvalBar = prefs.getBoolean("show_eval_bar", true),
                showCheckHighlight = prefs.getBoolean("show_check_highlight", true),
                confirmMoves = prefs.getBoolean("confirm_moves", false),
                moveInputMode = readEnumPref("move_input_mode", MoveInputMode.BOTH),
                animationSpeed = readEnumPref("animation_speed", AnimationSpeed.NORMAL),
                computerPace = readEnumPref("computer_pace", ComputerPace.NATURAL),
                lowTimeAlert = prefs.getBoolean("low_time_alert", true),
                soundEnabled = prefs.getBoolean("sound_enabled", true),
                soundPack = readEnumPref("sound_pack", SoundPack.WOOD),
                hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
                spokenMovesEnabled = prefs.getBoolean("spoken_moves_enabled", false),
                solvedPuzzleIds = prefs.getStringSet("solved_puzzles", emptySet())?.toSet() ?: emptySet(),
                totalPuzzleCount = ChessPuzzles.all.size,
                bestRushScore = prefs.getInt("puzzle_best_rush", 0),
                bestStormScore = prefs.getInt("puzzle_best_storm", 0),
                bestPuzzleStreak = prefs.getInt("puzzle_best_streak", 0),
                dailyPuzzleSolvedDate = prefs.getString("puzzle_daily_solved_date", null),
                dailyPuzzleStreak = run {
                    val lastDate = prefs.getString("puzzle_daily_solved_date", null)
                    val saved = prefs.getInt("puzzle_daily_streak", 0)
                    if (lastDate == ChessPuzzles.todayDateKey() || lastDate == ChessPuzzles.yesterdayDateKey()) saved else 0
                },
                bestDailyPuzzleStreak = prefs.getInt("puzzle_best_daily_streak", 0),
                stats = PlayerStats(
                    gamesPlayed = prefs.getInt("stats_games", 0),
                    wins = prefs.getInt("stats_wins", 0),
                    draws = prefs.getInt("stats_draws", 0),
                    losses = prefs.getInt("stats_losses", 0),
                    currentStreak = prefs.getInt("stats_streak", 0),
                    bestStreak = prefs.getInt("stats_best_streak", 0)
                ),
                localPlayerName = prefs.getString("player_name", multiplayer.defaultPlayerName)
                    ?: multiplayer.defaultPlayerName,
                localPlayerAvatar = readEnumPref("player_avatar", ProfileAvatar.CLASSIC)
            )
        }
    )
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    // Isolated 100ms clock StateFlow so ticking clocks never recompose the chessboard or move history
    private val _clockState = MutableStateFlow(
        ClockState(
            whiteTimeMs = _uiState.value.config.timeControl.initialMillis,
            blackTimeMs = _uiState.value.config.timeControl.initialMillis
        )
    )
    val clockState: StateFlow<ClockState> = _clockState.asStateFlow()

    private fun setClocks(whiteMs: Long, blackMs: Long) {
        _clockState.value = ClockState(whiteTimeMs = whiteMs, blackTimeMs = blackMs)
    }

    private var lastLocalMode: GameMode = GameMode.VS_AI
    private var statsRecordedForCurrentGame = false
    @Volatile
    private var isClockExternallyPaused = false
    private var aiJob: Job? = null
    private var evalJob: Job? = null
    private var hintJob: Job? = null
    private var clockJob: Job? = null
    private var bannerJob: Job? = null
    private var updateCheckJob: Job? = null
    private var updateDownloadJob: Job? = null
    private val ratingJobsLock = Any()
    private val ratingJobs = mutableSetOf<Job>()

    private fun cancelRatingJobs() {
        val snapshot = synchronized(ratingJobsLock) {
            ratingJobs.toList().also { ratingJobs.clear() }
        }
        snapshot.forEach { it.cancel() }
    }

    private fun cancelGameJobs() {
        aiJob?.cancel(); aiJob = null
        evalJob?.cancel(); evalJob = null
        hintJob?.cancel(); hintJob = null
        clockJob?.cancel(); clockJob = null
        cancelRatingJobs()
    }

    init {
        observeMultiplayer()
        checkForUpdates(silentIfUpToDate = true)
        if (_uiState.value.spokenMovesEnabled) {
            feedback.ensureTtsInitialized()
        }
        loadSavedGameSummary()
        loadMatchHistory()
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = ChessPuzzles.ensureLoaded(getApplication())
            _uiState.update { it.copy(totalPuzzleCount = loaded.size) }
        }
    }

    private fun observeMultiplayer() {
        viewModelScope.launch {
            multiplayer.connectionState.collect { conn ->
                _uiState.update { it.copy(connectionState = conn) }
                if (conn is ConnectionState.Connected) {
                    startConnectedMultiplayerGame(conn)
                } else if (conn is ConnectionState.Error && _uiState.value.screen == AppScreen.GAME && _uiState.value.isMultiplayer) {
                    showBanner(conn.message)
                }
            }
        }
        viewModelScope.launch {
            multiplayer.wifiPeers.collect { peers ->
                _uiState.update { it.copy(wifiPeers = peers) }
            }
        }
        viewModelScope.launch {
            multiplayer.bluetoothPeers.collect { peers ->
                _uiState.update { it.copy(bluetoothPeers = peers) }
            }
        }
        viewModelScope.launch {
            multiplayer.isScanningBluetooth.collect { scanning ->
                _uiState.update { it.copy(isScanningBluetooth = scanning) }
            }
        }
        viewModelScope.launch {
            multiplayer.messages.collect { msg ->
                handleIncomingMessage(msg)
            }
        }
    }

    // --- Settings & Setup ---

    fun setGameMode(mode: GameMode) {
        if (mode == GameMode.VS_AI || mode == GameMode.PASS_AND_PLAY) {
            lastLocalMode = mode
        }
        _uiState.update { it.copy(config = it.config.copy(mode = mode)) }
    }

    fun setSidePreference(pref: SidePreference) {
        prefs.edit().putString("side_preference", pref.name).apply()
        val resolved = if (pref == SidePreference.BLACK) PieceColor.BLACK else PieceColor.WHITE
        _uiState.update { it.copy(config = it.config.copy(sidePreference = pref, playerColor = resolved)) }
    }

    fun setAiDifficulty(difficulty: AiDifficulty) {
        prefs.edit().putString("ai_difficulty", difficulty.name).apply()
        _uiState.update { it.copy(config = it.config.copy(aiDifficulty = difficulty)) }
    }

    fun setClockPaused(paused: Boolean) {
        isClockExternallyPaused = paused
    }

    fun setTimeControl(tc: TimeControl) {
        prefs.edit().putString("time_control_id", tc.id).apply()
        _uiState.update { it.copy(config = it.config.copy(timeControl = tc)) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("app_theme_mode", mode.name).apply()
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setBoardTheme(theme: BoardTheme) {
        prefs.edit().putString("board_theme", theme.name).apply()
        _uiState.update { it.copy(boardTheme = theme) }
    }

    fun setPieceStyle(style: PieceStyle) {
        prefs.edit().putString("piece_style", style.name).apply()
        _uiState.update { it.copy(pieceStyle = style) }
    }

    fun setShowCoordinates(show: Boolean) {
        prefs.edit().putBoolean("show_coords", show).apply()
        _uiState.update { it.copy(showCoordinates = show) }
    }

    fun setShowLegalHints(show: Boolean) {
        prefs.edit().putBoolean("show_legal_hints", show).apply()
        _uiState.update { it.copy(showLegalHints = show) }
    }

    fun setShowLastMove(show: Boolean) {
        prefs.edit().putBoolean("show_last_move", show).apply()
        _uiState.update { it.copy(showLastMove = show) }
    }

    fun setAnimatePieces(animate: Boolean) {
        prefs.edit().putBoolean("animate_pieces", animate).apply()
        _uiState.update { it.copy(animatePieces = animate) }
    }

    fun setAutoFlipPassAndPlay(autoFlip: Boolean) {
        prefs.edit().putBoolean("auto_flip_pass_and_play", autoFlip).apply()
        _uiState.update { st ->
            st.copy(
                autoFlipPassAndPlay = autoFlip,
                flipped = if (autoFlip && st.screen == AppScreen.GAME && st.config.mode == GameMode.PASS_AND_PLAY) {
                    st.gameState.turn == PieceColor.BLACK
                } else {
                    st.flipped
                }
            )
        }
    }

    fun setShowMoveHistory(show: Boolean) {
        prefs.edit().putBoolean("show_move_history", show).apply()
        _uiState.update { it.copy(showMoveHistory = show) }
    }

    fun setShowCapturedPieces(show: Boolean) {
        prefs.edit().putBoolean("show_captured_pieces", show).apply()
        _uiState.update { it.copy(showCapturedPieces = show) }
    }

    fun setKeepScreenAwake(keepAwake: Boolean) {
        prefs.edit().putBoolean("keep_screen_awake", keepAwake).apply()
        _uiState.update { it.copy(keepScreenAwake = keepAwake) }
    }

    fun setAutoQueenPromotion(autoQueen: Boolean) {
        prefs.edit().putBoolean("auto_queen_promotion", autoQueen).apply()
        _uiState.update { it.copy(autoQueenPromotion = autoQueen) }
    }

    fun setShowEvalBar(show: Boolean) {
        prefs.edit().putBoolean("show_eval_bar", show).apply()
        _uiState.update { it.copy(showEvalBar = show) }
    }

    fun setShowCheckHighlight(show: Boolean) {
        prefs.edit().putBoolean("show_check_highlight", show).apply()
        _uiState.update { it.copy(showCheckHighlight = show) }
    }

    fun setConfirmMoves(enabled: Boolean) {
        prefs.edit().putBoolean("confirm_moves", enabled).apply()
        _uiState.update { it.copy(confirmMoves = enabled, pendingConfirmMove = null) }
    }

    fun setMoveInputMode(mode: MoveInputMode) {
        prefs.edit().putString("move_input_mode", mode.name).apply()
        _uiState.update { it.copy(moveInputMode = mode) }
    }

    fun setAnimationSpeed(speed: AnimationSpeed) {
        prefs.edit().putString("animation_speed", speed.name).apply()
        _uiState.update { it.copy(animationSpeed = speed) }
    }

    fun setComputerPace(pace: ComputerPace) {
        prefs.edit().putString("computer_pace", pace.name).apply()
        _uiState.update { it.copy(computerPace = pace) }
    }

    fun setLowTimeAlert(enabled: Boolean) {
        prefs.edit().putBoolean("low_time_alert", enabled).apply()
        _uiState.update { it.copy(lowTimeAlert = enabled) }
    }

    fun resetPuzzleProgress() {
        prefs.edit()
            .remove("solved_puzzles")
            .remove("puzzle_best_rush")
            .remove("puzzle_best_storm")
            .remove("puzzle_best_streak")
            .remove("puzzle_daily_solved_date")
            .remove("puzzle_daily_streak")
            .remove("puzzle_best_daily_streak")
            .apply()
        _uiState.update {
            it.copy(
                solvedPuzzleIds = emptySet(),
                bestRushScore = 0,
                bestStormScore = 0,
                bestPuzzleStreak = 0,
                dailyPuzzleSolvedDate = null,
                dailyPuzzleStreak = 0,
                bestDailyPuzzleStreak = 0
            )
        }
    }

    fun resetSettingsToDefaults() {
        prefs.edit()
            .remove("app_theme_mode")
            .remove("board_theme")
            .remove("piece_style")
            .remove("show_coords")
            .remove("show_legal_hints")
            .remove("show_last_move")
            .remove("animate_pieces")
            .remove("auto_flip_pass_and_play")
            .remove("show_move_history")
            .remove("show_captured_pieces")
            .remove("keep_screen_awake")
            .remove("auto_queen_promotion")
            .remove("show_eval_bar")
            .remove("show_check_highlight")
            .remove("confirm_moves")
            .remove("move_input_mode")
            .remove("animation_speed")
            .remove("computer_pace")
            .remove("low_time_alert")
            .remove("sound_enabled")
            .remove("sound_pack")
            .remove("haptics_enabled")
            .remove("spoken_moves_enabled")
            .apply()
        _uiState.update {
            it.copy(
                themeMode = AppThemeMode.AUTO,
                boardTheme = BoardTheme.EMERALD,
                pieceStyle = PieceStyle.STAUNTY,
                showCoordinates = true,
                showLegalHints = true,
                showLastMove = true,
                animatePieces = true,
                autoFlipPassAndPlay = false,
                showMoveHistory = true,
                showCapturedPieces = true,
                keepScreenAwake = true,
                autoQueenPromotion = false,
                showEvalBar = true,
                showCheckHighlight = true,
                confirmMoves = false,
                moveInputMode = MoveInputMode.BOTH,
                animationSpeed = AnimationSpeed.NORMAL,
                computerPace = ComputerPace.NATURAL,
                lowTimeAlert = true,
                soundEnabled = true,
                soundPack = SoundPack.WOOD,
                hapticsEnabled = true,
                spokenMovesEnabled = false,
                pendingConfirmMove = null
            )
        }
    }

    fun openPuzzles() {
        ChessPuzzles.ensureLoaded(getApplication())
        _uiState.update {
            it.copy(
                screen = AppScreen.PUZZLES,
                totalPuzzleCount = ChessPuzzles.all.size,
                backStack = pushScreen(it.backStack, AppScreen.PUZZLES)
            )
        }
        loadDailyPuzzleIfNeeded()
    }

    private fun loadDailyPuzzleIfNeeded() {
        val today = ChessPuzzles.todayDateKey()
        val existing = _uiState.value.dailyPuzzle
        if (existing != null && existing.id.contains(today)) return
        if (_uiState.value.isLoadingDailyPuzzle) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDailyPuzzle = true) }
            val fetched = ChessPuzzles.fetchDailyPuzzle(today)
            _uiState.update { it.copy(dailyPuzzle = fetched, isLoadingDailyPuzzle = false) }
        }
    }

    fun openBoardEditor() {
        _uiState.update {
            it.copy(
                screen = AppScreen.BOARD_EDITOR,
                backStack = pushScreen(it.backStack, AppScreen.BOARD_EDITOR)
            )
        }
    }

    fun toggleBotMatchPaused() {
        val nextPaused = !_uiState.value.isBotMatchPaused
        _uiState.update { it.copy(isBotMatchPaused = nextPaused) }
        if (nextPaused) {
            aiJob?.cancel()
            _uiState.update { it.copy(isAiThinking = false) }
        } else {
            maybeTriggerAiMove()
        }
    }

    fun resetPlayerStats() {
        prefs.edit()
            .remove("stats_games")
            .remove("stats_wins")
            .remove("stats_draws")
            .remove("stats_losses")
            .remove("stats_streak")
            .remove("stats_best_streak")
            .apply()
        _uiState.update { it.copy(stats = PlayerStats()) }
    }

    fun dismissSavedGame() {
        clearSavedGame()
    }

    fun resumeSavedGame() {
        val raw = prefs.getString("saved_game_json", null) ?: return
        runCatching {
            val obj = org.json.JSONObject(raw)
            val variant = ChessVariant.valueOf(obj.getString("variant"))
            val mode = GameMode.valueOf(obj.getString("mode"))
            val difficulty = AiDifficulty.valueOf(obj.getString("difficulty"))
            val playerColor = PieceColor.valueOf(obj.getString("playerColor"))
            val tc = TimeControl.byId(obj.getString("timeControlId"))
            val fen = obj.getString("fen")
            val whiteMs = obj.getLong("whiteMs")
            val blackMs = obj.getLong("blackMs")
            val whiteChecks = obj.optInt("whiteChecks", 0)
            val blackChecks = obj.optInt("blackChecks", 0)

            var restored: GameState? = null
            val startFen = obj.optString("startFen", "")
            val uciArr = obj.optJSONArray("uciMoves")
            if (startFen.isNotBlank() && uciArr != null && uciArr.length() > 0) {
                var replayed = ChessEngine.fromFen(startFen, variant)
                if (variant == ChessVariant.CHESS960 && obj.has("wkr")) {
                    replayed = replayed.copy(
                        castleRights = replayed.castleRights.copy(
                            whiteKingsideRookFile = obj.optInt("wkr", 7),
                            whiteQueensideRookFile = obj.optInt("wqr", 0),
                            blackKingsideRookFile = obj.optInt("bkr", 7),
                            blackQueensideRookFile = obj.optInt("bqr", 0)
                        )
                    )
                }
                var ok = true
                for (i in 0 until uciArr.length()) {
                    val next = ChessEngine.replayUci(replayed, uciArr.getString(i))
                    if (next == null) {
                        ok = false
                        break
                    }
                    replayed = next
                }
                if (ok) restored = replayed
            }

            if (restored == null) {
                restored = ChessEngine.fromFen(fen, variant).copy(
                    whiteChecksGiven = whiteChecks,
                    blackChecksGiven = blackChecks
                )
                if (variant == ChessVariant.CRAZYHOUSE) {
                    val wpObj = obj.optJSONObject("whitePocket")
                    val bpObj = obj.optJSONObject("blackPocket")
                    val wp = mutableMapOf<PieceType, Int>()
                    val bp = mutableMapOf<PieceType, Int>()
                    for (t in PieceType.pocketOrder) {
                        val wc = wpObj?.optInt(t.name, 0) ?: 0
                        val bc = bpObj?.optInt(t.name, 0) ?: 0
                        if (wc > 0) wp[t] = wc
                        if (bc > 0) bp[t] = bc
                    }
                    restored = restored.copy(whitePocket = wp, blackPocket = bp)
                }
            }

            val restoredOpening = obj.optString("openingName", "").ifBlank {
                if (variant == ChessVariant.STANDARD) OpeningBook.detect(restored.history) else null
            }

            val cfg = NewGameConfig(
                mode = mode,
                variant = variant,
                sidePreference = _uiState.value.config.sidePreference,
                playerColor = playerColor,
                aiDifficulty = difficulty,
                timeControl = tc
            )
            val whiteName = when (mode) {
                GameMode.VS_AI -> if (playerColor == PieceColor.WHITE) "You" else "Computer (${difficulty.displayName})"
                GameMode.COMPUTER_VS_COMPUTER -> "Computer White"
                else -> "White"
            }
            val blackName = when (mode) {
                GameMode.VS_AI -> if (playerColor == PieceColor.BLACK) "You" else "Computer (${difficulty.displayName})"
                GameMode.COMPUTER_VS_COMPUTER -> "Computer Black"
                else -> "Black"
            }
            cancelGameJobs()
            statsRecordedForCurrentGame = false
            _uiState.update {
                it.clearBoardInteraction().copy(
                    screen = AppScreen.GAME,
                    backStack = pushScreen(it.backStack, AppScreen.GAME),
                    config = cfg,
                    gameState = restored,
                    openingName = restoredOpening,
                    moveRatings = emptyMap(),
                    isAiThinking = false,
                    isBotMatchPaused = false,
                    flipped = mode == GameMode.VS_AI && playerColor == PieceColor.BLACK,
                    whitePlayerName = whiteName,
                    blackPlayerName = blackName
                )
            }
            setClocks(whiteMs, blackMs)
            startClockLoopIfNeeded()
            refreshLiveEval(restored)
            maybeTriggerAiMove()
        }.onFailure {
            clearSavedGame()
        }
    }

    private fun saveCurrentGameIfNeeded(state: GameState) {
        val st = _uiState.value
        if (st.isMultiplayer || state.status.isGameOver || state.history.isEmpty()) {
            if (state.status.isGameOver) clearSavedGame()
            return
        }
        runCatching {
            val obj = org.json.JSONObject().apply {
                put("variant", state.variant.name)
                put("mode", st.config.mode.name)
                put("difficulty", st.config.aiDifficulty.name)
                put("playerColor", st.config.playerColor.name)
                put("timeControlId", st.config.timeControl.id)
                put("fen", ChessEngine.toFen(state))
                state.history.firstOrNull()?.previousSnapshot?.let { initSnap ->
                    put("startFen", ChessEngine.snapshotToFen(initSnap))
                    if (state.variant == ChessVariant.CHESS960) {
                        put("wkr", initSnap.castleRights.whiteKingsideRookFile)
                        put("wqr", initSnap.castleRights.whiteQueensideRookFile)
                        put("bkr", initSnap.castleRights.blackKingsideRookFile)
                        put("bqr", initSnap.castleRights.blackQueensideRookFile)
                    }
                }
                val uciArr = org.json.JSONArray()
                state.history.forEach { uciArr.put(it.move.toUci()) }
                put("uciMoves", uciArr)
                if (!st.openingName.isNullOrBlank()) {
                    put("openingName", st.openingName)
                }
                put("whiteMs", _clockState.value.whiteTimeMs)
                put("blackMs", _clockState.value.blackTimeMs)
                put("whiteChecks", state.whiteChecksGiven)
                put("blackChecks", state.blackChecksGiven)
                put("moveCount", (state.history.size + 1) / 2)
                if (state.variant == ChessVariant.CRAZYHOUSE) {
                    val wp = org.json.JSONObject()
                    state.whitePocket.forEach { (k, v) -> wp.put(k.name, v) }
                    val bp = org.json.JSONObject()
                    state.blackPocket.forEach { (k, v) -> bp.put(k.name, v) }
                    put("whitePocket", wp)
                    put("blackPocket", bp)
                }
            }
            prefs.edit().putString("saved_game_json", obj.toString()).apply()
            _uiState.update {
                it.copy(
                    savedGameSummary = SavedGameSummary(
                        variant = state.variant,
                        mode = st.config.mode,
                        turn = state.turn,
                        moveCount = (state.history.size + 1) / 2
                    )
                )
            }
        }
    }

    private fun clearSavedGame() {
        prefs.edit().remove("saved_game_json").apply()
        _uiState.update { it.copy(savedGameSummary = null) }
    }

    private fun loadSavedGameSummary() {
        val raw = prefs.getString("saved_game_json", null) ?: return
        runCatching {
            val obj = org.json.JSONObject(raw)
            val variant = ChessVariant.valueOf(obj.getString("variant"))
            val mode = GameMode.valueOf(obj.getString("mode"))
            val fen = obj.getString("fen")
            val turn = if (fen.split(" ").getOrNull(1) == "b") PieceColor.BLACK else PieceColor.WHITE
            val moves = obj.optInt("moveCount", 1).coerceAtLeast(1)
            _uiState.update {
                it.copy(savedGameSummary = SavedGameSummary(variant, mode, turn, moves))
            }
        }.onFailure {
            clearSavedGame()
        }
    }

    private fun recordGameOutcomeIfFinished(status: GameStatus) {
        if (!status.isGameOver || statsRecordedForCurrentGame) return
        val st = _uiState.value
        statsRecordedForCurrentGame = true
        clearSavedGame()

        val winner: PieceColor? = when (status) {
            is GameStatus.Checkmate -> status.winner
            is GameStatus.VariantWin -> status.winner
            is GameStatus.Resigned -> status.winner
            is GameStatus.Timeout -> status.winner
            else -> null
        }

        // Save finished match to Match History (including Comp vs Comp)
        val localColor = st.localUserColor
        val outcomeLabel = when {
            winner == null -> "Draw"
            localColor != null -> if (winner == localColor) "Win" else "Loss"
            winner == PieceColor.WHITE -> "White Won"
            else -> "Black Won"
        }
        val reasonText = when (status) {
            is GameStatus.Checkmate -> "Checkmate"
            is GameStatus.VariantWin -> status.reason.substringAfter("— ", status.reason).trimEnd('!')
            is GameStatus.Resigned -> "Resignation"
            is GameStatus.Timeout -> "Time Expired"
            GameStatus.Stalemate -> "Stalemate"
            GameStatus.DrawInsufficientMaterial -> "Insufficient Material"
            GameStatus.DrawThreefoldRepetition -> "Threefold Repetition"
            GameStatus.DrawFiftyMoveRule -> "50-Move Rule"
            GameStatus.DrawAgreement -> "Agreement"
            GameStatus.DrawTimeoutInsufficientMaterial -> "Timeout × Material"
            else -> ""
        }
        val relevantRatings = st.moveRatings.entries
            .filter { (ply, _) ->
                if (localColor == null) true
                else {
                    val plyColor = if (ply % 2 == 0) PieceColor.WHITE else PieceColor.BLACK
                    plyColor == localColor
                }
            }
            .map { it.value }
        val accuracy = MoveRating.computeAccuracyPercent(relevantRatings)
        val ratingCounts = relevantRatings.groupingBy { it.name }.eachCount()
        val startFen = st.gameState.history.firstOrNull()?.previousSnapshot?.let {
            ChessEngine.snapshotToFen(it)
        } ?: ""

        val entry = MatchHistoryEntry(
            id = "${System.currentTimeMillis()}_${st.gameState.history.size}",
            timestampMillis = System.currentTimeMillis(),
            variant = st.gameState.variant,
            modeName = st.config.mode.title,
            whitePlayer = st.whitePlayerName,
            blackPlayer = st.blackPlayerName,
            result = status.pgnResult(),
            outcomeLabel = outcomeLabel,
            reason = reasonText,
            openingName = st.openingName,
            moveCount = ((st.gameState.history.size + 1) / 2).coerceAtLeast(1),
            sanMoves = st.gameState.history.map { it.san },
            startFen = startFen,
            uciMoves = st.gameState.history.map { it.move.toUci() },
            accuracyPercent = accuracy,
            ratingCounts = ratingCounts,
            moveRatings = st.gameState.history.indices.map { ply -> st.moveRatings[ply]?.name ?: "" }
        )
        appendMatchHistoryEntry(entry)

        if (st.config.mode == GameMode.COMPUTER_VS_COMPUTER) return
        val cur = st.stats
        val nextStats = when {
            winner == null -> cur.copy(
                gamesPlayed = cur.gamesPlayed + 1,
                draws = cur.draws + 1,
                currentStreak = 0
            )
            localColor == null || winner == localColor -> {
                val ns = cur.currentStreak + 1
                cur.copy(
                    gamesPlayed = cur.gamesPlayed + 1,
                    wins = cur.wins + 1,
                    currentStreak = ns,
                    bestStreak = maxOf(cur.bestStreak, ns)
                )
            }
            else -> cur.copy(
                gamesPlayed = cur.gamesPlayed + 1,
                losses = cur.losses + 1,
                currentStreak = 0
            )
        }
        prefs.edit()
            .putInt("stats_games", nextStats.gamesPlayed)
            .putInt("stats_wins", nextStats.wins)
            .putInt("stats_draws", nextStats.draws)
            .putInt("stats_losses", nextStats.losses)
            .putInt("stats_streak", nextStats.currentStreak)
            .putInt("stats_best_streak", nextStats.bestStreak)
            .apply()
        _uiState.update { it.copy(stats = nextStats) }
    }

    private fun loadMatchHistory() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val raw = prefs.getString("match_history_json", null) ?: return@withContext null
                runCatching {
                    val arr = org.json.JSONArray(raw)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            val movesArr = obj.optJSONArray("sanMoves")
                            val moves = buildList {
                                if (movesArr != null) {
                                    for (j in 0 until movesArr.length()) add(movesArr.getString(j))
                                }
                            }
                            val uciArr = obj.optJSONArray("uciMoves")
                            val uciMoves = buildList {
                                if (uciArr != null) {
                                    for (j in 0 until uciArr.length()) add(uciArr.getString(j))
                                }
                            }
                            val countsObj = obj.optJSONObject("ratingCounts")
                            val ratingCounts = buildMap {
                                if (countsObj != null) {
                                    val keys = countsObj.keys()
                                    while (keys.hasNext()) {
                                        val k = keys.next()
                                        put(k, countsObj.optInt(k, 0))
                                    }
                                }
                            }
                            val mrArr = obj.optJSONArray("moveRatings")
                            val moveRatingsList = buildList {
                                if (mrArr != null) {
                                    for (j in 0 until mrArr.length()) add(mrArr.optString(j, ""))
                                }
                            }
                            val acc = if (obj.has("accuracyPercent")) obj.optInt("accuracyPercent", -1).takeIf { it >= 0 } else null
                            val variant = runCatching {
                                ChessVariant.valueOf(obj.getString("variant"))
                            }.getOrDefault(ChessVariant.STANDARD)
                            add(
                                MatchHistoryEntry(
                                    id = obj.getString("id"),
                                    timestampMillis = obj.getLong("timestamp"),
                                    variant = variant,
                                    modeName = obj.optString("modeName", "vs Computer"),
                                    whitePlayer = obj.optString("whitePlayer", "White"),
                                    blackPlayer = obj.optString("blackPlayer", "Black"),
                                    result = obj.optString("result", "*"),
                                    outcomeLabel = obj.optString("outcomeLabel", "Draw"),
                                    reason = obj.optString("reason", ""),
                                    openingName = obj.optString("openingName", "").ifBlank { null },
                                    moveCount = obj.optInt("moveCount", 1),
                                    sanMoves = moves,
                                    startFen = obj.optString("startFen", ""),
                                    uciMoves = uciMoves,
                                    accuracyPercent = acc,
                                    ratingCounts = ratingCounts,
                                    moveRatings = moveRatingsList
                                )
                            )
                        }
                    }
                }.getOrNull()
            }
            if (loaded != null) {
                _uiState.update { it.copy(matchHistory = loaded) }
            }
        }
    }

    private fun persistMatchHistory(entries: List<MatchHistoryEntry>) {
        val trimmed = entries.take(50)
        _uiState.update { it.copy(matchHistory = trimmed) }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val arr = org.json.JSONArray()
                for (e in trimmed) {
                    val movesArr = org.json.JSONArray()
                    e.sanMoves.forEach { movesArr.put(it) }
                    val uciArr = org.json.JSONArray()
                    e.uciMoves.forEach { uciArr.put(it) }
                    val countsObj = org.json.JSONObject()
                    e.ratingCounts.forEach { (k, v) -> countsObj.put(k, v) }
                    val mrArr = org.json.JSONArray()
                    e.moveRatings.forEach { mrArr.put(it) }
                    arr.put(
                        org.json.JSONObject().apply {
                            put("id", e.id)
                            put("timestamp", e.timestampMillis)
                            put("variant", e.variant.name)
                            put("modeName", e.modeName)
                            put("whitePlayer", e.whitePlayer)
                            put("blackPlayer", e.blackPlayer)
                            put("result", e.result)
                            put("outcomeLabel", e.outcomeLabel)
                            put("reason", e.reason)
                            put("openingName", e.openingName ?: "")
                            put("moveCount", e.moveCount)
                            put("sanMoves", movesArr)
                            put("startFen", e.startFen)
                            put("uciMoves", uciArr)
                            if (e.accuracyPercent != null) put("accuracyPercent", e.accuracyPercent)
                            put("ratingCounts", countsObj)
                            put("moveRatings", mrArr)
                        }
                    )
                }
                prefs.edit().putString("match_history_json", arr.toString()).apply()
            }
        }
    }

    private fun appendMatchHistoryEntry(entry: MatchHistoryEntry) {
        val next = listOf(entry) + _uiState.value.matchHistory
        persistMatchHistory(next)
    }

    fun deleteMatchHistoryEntry(id: String) {
        val next = _uiState.value.matchHistory.filterNot { it.id == id }
        persistMatchHistory(next)
    }

    fun clearMatchHistory() {
        prefs.edit().remove("match_history_json").apply()
        _uiState.update { it.copy(matchHistory = emptyList()) }
    }

    fun openMatchHistory() {
        _uiState.update {
            it.copy(
                screen = AppScreen.MATCH_HISTORY,
                backStack = pushScreen(it.backStack, AppScreen.MATCH_HISTORY)
            )
        }
    }

    fun openMatchReplay(entry: MatchHistoryEntry) {
        _uiState.update {
            it.copy(
                screen = AppScreen.MATCH_REPLAY,
                backStack = pushScreen(it.backStack, AppScreen.MATCH_REPLAY),
                activeReplayEntry = entry
            )
        }
    }

    fun openChessClock() {
        _uiState.update {
            it.copy(
                screen = AppScreen.CHESS_CLOCK,
                backStack = pushScreen(it.backStack, AppScreen.CHESS_CLOCK)
            )
        }
    }

    fun playClockTapFeedback() {
        val st = _uiState.value
        if (st.soundEnabled) feedback.previewSoundPack(st.soundPack)
    }

    fun playClockLowTimeFeedback() {
        val st = _uiState.value
        feedback.playLowTimeAlert(st.soundEnabled, st.hapticsEnabled, st.soundPack)
    }

    private fun rateMoveAsync(beforeState: GameState, afterState: GameState, move: Move, plyIndex: Int) {
        lateinit var job: Job
        job = viewModelScope.launch {
            try {
                val rating = withContext(Dispatchers.Default) {
                    ChessAI.rateMove(beforeState, afterState, move)
                }
                if (!isActive) return@launch
                _uiState.update { current ->
                    val curRecord = current.gameState.history.getOrNull(plyIndex)
                    if (curRecord != null && curRecord.move == move) {
                        current.copy(moveRatings = current.moveRatings + (plyIndex to rating))
                    } else {
                        current
                    }
                }
            } finally {
                synchronized(ratingJobsLock) {
                    ratingJobs.remove(job)
                }
            }
        }
        synchronized(ratingJobsLock) {
            ratingJobs.add(job)
        }
    }

    fun startCustomBoardGame(board: List<Piece?>, turn: PieceColor, mode: GameMode) {
        cancelGameJobs()
        multiplayer.disconnectAll()
        statsRecordedForCurrentGame = false

        val initial = GameState(
            board = board,
            turn = turn,
            castleRights = ChessEngine.inferCastleRights(board),
            variant = ChessVariant.STANDARD
        )
        val withCounts = initial.copy(positionCounts = mapOf(ChessEngine.positionKey(initial) to 1))
        val evaluated = withCounts.copy(status = ChessEngine.evaluateStatus(withCounts))
        val resolvedColor = _uiState.value.config.sidePreference.resolve()
        val cfg = _uiState.value.config.copy(mode = mode, variant = ChessVariant.STANDARD, playerColor = resolvedColor)
        val whiteName = if (mode == GameMode.VS_AI) {
            if (cfg.playerColor == PieceColor.WHITE) "You" else "Computer (${cfg.aiDifficulty.displayName})"
        } else "White"
        val blackName = if (mode == GameMode.VS_AI) {
            if (cfg.playerColor == PieceColor.BLACK) "You" else "Computer (${cfg.aiDifficulty.displayName})"
        } else "Black"

        _uiState.update {
            it.clearBoardInteraction().copy(
                screen = AppScreen.GAME,
                backStack = pushScreen(it.backStack, AppScreen.GAME),
                config = cfg,
                gameState = evaluated,
                openingName = null,
                moveRatings = emptyMap(),
                isAiThinking = false,
                isBotMatchPaused = false,
                flipped = mode == GameMode.VS_AI && cfg.playerColor == PieceColor.BLACK,
                whitePlayerName = whiteName,
                blackPlayerName = blackName,
                localMultiplayerColor = null,
                activeMultiplayerTransport = null
            )
        }
        setClocks(cfg.timeControl.initialMillis, cfg.timeControl.initialMillis)
        startClockLoopIfNeeded()
        refreshLiveEval(evaluated)
        maybeTriggerAiMove()
    }

    fun markPuzzleSolved(puzzleId: String) {
        val next = _uiState.value.solvedPuzzleIds + puzzleId
        prefs.edit().putStringSet("solved_puzzles", next).apply()
        _uiState.update { it.copy(solvedPuzzleIds = next) }
    }

    fun markDailyPuzzleSolved(dateKey: String, puzzleId: String) {
        val cur = _uiState.value
        val next = if (puzzleId.startsWith("daily_")) cur.solvedPuzzleIds else cur.solvedPuzzleIds + puzzleId
        val prevDate = cur.dailyPuzzleSolvedDate
        val newStreak = when (prevDate) {
            dateKey -> cur.dailyPuzzleStreak.coerceAtLeast(1)
            ChessPuzzles.yesterdayDateKey() -> cur.dailyPuzzleStreak + 1
            else -> 1
        }
        val newBestStreak = maxOf(cur.bestDailyPuzzleStreak, newStreak)
        prefs.edit()
            .putStringSet("solved_puzzles", next)
            .putString("puzzle_daily_solved_date", dateKey)
            .putInt("puzzle_daily_streak", newStreak)
            .putInt("puzzle_best_daily_streak", newBestStreak)
            .apply()
        _uiState.update {
            it.copy(
                solvedPuzzleIds = next,
                dailyPuzzleSolvedDate = dateKey,
                dailyPuzzleStreak = newStreak,
                bestDailyPuzzleStreak = newBestStreak
            )
        }
    }

    fun recordRushScore(score: Int) {
        if (score <= _uiState.value.bestRushScore) return
        prefs.edit().putInt("puzzle_best_rush", score).apply()
        _uiState.update { it.copy(bestRushScore = score) }
    }

    fun recordStormScore(score: Int) {
        if (score <= _uiState.value.bestStormScore) return
        prefs.edit().putInt("puzzle_best_storm", score).apply()
        _uiState.update { it.copy(bestStormScore = score) }
    }

    fun recordPuzzleStreak(streak: Int) {
        if (streak <= _uiState.value.bestPuzzleStreak) return
        prefs.edit().putInt("puzzle_best_streak", streak).apply()
        _uiState.update { it.copy(bestPuzzleStreak = streak) }
    }

    fun playPuzzleFeedback(record: com.jeysi.chess.engine.MoveRecord, nextStatus: GameStatus) {
        val st = _uiState.value
        feedback.onMoveFeedback(
            record = record,
            nextStatus = nextStatus,
            soundEnabled = st.soundEnabled,
            hapticsEnabled = st.hapticsEnabled,
            spokenEnabled = st.spokenMovesEnabled,
            soundPack = st.soundPack
        )
    }

    fun playWrongMoveFeedback() {
        val st = _uiState.value
        feedback.playWrongMoveFeedback(
            soundEnabled = st.soundEnabled,
            hapticsEnabled = st.hapticsEnabled,
            soundPack = st.soundPack
        )
    }

    private fun refreshLiveEval(state: GameState) {
        evalJob?.cancel()
        evalJob = viewModelScope.launch {
            val cp = withContext(Dispatchers.Default) {
                when (val s = state.status) {
                    is GameStatus.Checkmate -> if (s.winner == PieceColor.WHITE) 10_000 else -10_000
                    is GameStatus.VariantWin -> if (s.winner == PieceColor.WHITE) 10_000 else -10_000
                    else -> ChessAI.evaluate(state)
                }
            }
            _uiState.update { it.copy(evalCentipawns = cp) }
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("sound_enabled", enabled).apply()
        _uiState.update { it.copy(soundEnabled = enabled) }
    }

    fun setSoundPack(pack: SoundPack) {
        prefs.edit().putString("sound_pack", pack.name).apply()
        _uiState.update { it.copy(soundPack = pack) }
        if (_uiState.value.soundEnabled) {
            feedback.previewSoundPack(pack)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("haptics_enabled", enabled).apply()
        _uiState.update { it.copy(hapticsEnabled = enabled) }
    }

    fun setSpokenMovesEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("spoken_moves_enabled", enabled).apply()
        if (enabled) feedback.ensureTtsInitialized()
        _uiState.update { it.copy(spokenMovesEnabled = enabled) }
    }

    fun setLocalPlayerName(name: String) {
        val trimmed = name.take(24)
        prefs.edit().putString("player_name", trimmed).apply()
        _uiState.update { it.copy(localPlayerName = trimmed) }
    }

    fun setLocalPlayerAvatar(avatar: ProfileAvatar) {
        prefs.edit().putString("player_avatar", avatar.name).apply()
        _uiState.update { it.copy(localPlayerAvatar = avatar) }
    }

    // --- Navigation & Lobby ---

    private fun pushScreen(stack: List<AppScreen>, target: AppScreen): List<AppScreen> =
        if (stack.lastOrNull() == target) stack else stack + target

    fun openOtherGames() {
        _uiState.update {
            it.copy(
                screen = AppScreen.OTHER_GAMES,
                backStack = pushScreen(it.backStack, AppScreen.OTHER_GAMES)
            )
        }
    }

    fun openMultiplayerLobby(transport: MultiplayerTransportType) {
        val mode = if (transport == MultiplayerTransportType.HOTSPOT_WIFI) {
            GameMode.HOTSPOT_MULTIPLAYER
        } else {
            GameMode.BLUETOOTH_MULTIPLAYER
        }
        _uiState.update {
            it.copy(
                screen = AppScreen.MULTIPLAYER_LOBBY,
                backStack = pushScreen(it.backStack, AppScreen.MULTIPLAYER_LOBBY),
                lobbyTransport = transport,
                config = it.config.copy(mode = mode)
            )
        }
        if (transport == MultiplayerTransportType.HOTSPOT_WIFI) {
            multiplayer.stopBluetoothDiscovery()
            multiplayer.startWifiDiscovery()
        } else {
            multiplayer.stopWifiDiscovery()
            multiplayer.refreshBluetoothPaired()
        }
    }

    fun navigateBack() {
        val current = _uiState.value
        val previousStack = if (current.backStack.size > 1) {
            current.backStack.dropLast(1)
        } else {
            listOf(AppScreen.HOME)
        }
        val target = previousStack.last()

        if (current.screen == AppScreen.GAME) {
            cancelGameJobs()
            if (current.isMultiplayer) {
                multiplayer.disconnectAll()
            }
        } else if (target == AppScreen.HOME) {
            multiplayer.disconnectAll()
        }

        _uiState.update {
            it.clearBoardInteraction().copy(
                screen = target,
                backStack = previousStack,
                config = if (target == AppScreen.HOME && it.isMultiplayer) {
                    it.config.copy(mode = lastLocalMode)
                } else {
                    it.config
                },
                isAiThinking = false,
                incomingDrawOffer = false,
                incomingUndoRequest = false,
                incomingRematchRequest = false,
                localMultiplayerColor = if (target == AppScreen.GAME) it.localMultiplayerColor else null,
                activeMultiplayerTransport = if (target == AppScreen.GAME) it.activeMultiplayerTransport else null
            )
        }

        if (target == AppScreen.MULTIPLAYER_LOBBY) {
            if (_uiState.value.lobbyTransport == MultiplayerTransportType.HOTSPOT_WIFI) {
                multiplayer.stopBluetoothDiscovery()
                multiplayer.startWifiDiscovery()
            } else {
                multiplayer.stopWifiDiscovery()
                multiplayer.refreshBluetoothPaired()
            }
        }
    }

    fun hostWifiMatch() {
        val st = _uiState.value
        val name = st.localPlayerName.ifBlank { multiplayer.defaultPlayerName }
        val hostColor = st.config.sidePreference.resolve()
        multiplayer.startWifiHost(name, hostColor, st.config.timeControl.id)
    }

    fun joinWifiMatch(hostIp: String) {
        val name = _uiState.value.localPlayerName.ifBlank { multiplayer.defaultPlayerName }
        multiplayer.connectWifi(hostIp, name)
    }

    fun hostBluetoothMatch() {
        val st = _uiState.value
        val name = st.localPlayerName.ifBlank { multiplayer.defaultPlayerName }
        val hostColor = st.config.sidePreference.resolve()
        multiplayer.startBluetoothHost(name, hostColor, st.config.timeControl.id)
    }

    fun joinBluetoothMatch(peer: DiscoveredPeer) {
        val name = _uiState.value.localPlayerName.ifBlank { multiplayer.defaultPlayerName }
        multiplayer.connectBluetooth(peer.address, peer.name, name)
    }

    fun cancelMultiplayerConnection() {
        multiplayer.disconnectAll()
        if (_uiState.value.screen == AppScreen.MULTIPLAYER_LOBBY &&
            _uiState.value.lobbyTransport == MultiplayerTransportType.HOTSPOT_WIFI
        ) {
            multiplayer.startWifiDiscovery()
        }
    }

    // --- Starting Games ---

    fun startLocalGame() {
        startGameWithVariant(variant = ChessVariant.STANDARD, mode = _uiState.value.config.mode)
    }

    fun startVariantGame(variant: ChessVariant, mode: GameMode) {
        if (mode == GameMode.VS_AI || mode == GameMode.PASS_AND_PLAY) {
            lastLocalMode = mode
        }
        startGameWithVariant(variant = variant, mode = mode)
    }

    private fun startGameWithVariant(variant: ChessVariant, mode: GameMode) {
        cancelGameJobs()
        multiplayer.disconnectAll()
        statsRecordedForCurrentGame = false

        val resolvedMode = when (mode) {
            GameMode.VS_AI, GameMode.PASS_AND_PLAY, GameMode.COMPUTER_VS_COMPUTER -> mode
            else -> lastLocalMode
        }
        val resolvedColor = _uiState.value.config.sidePreference.resolve()
        val cfg = _uiState.value.config.copy(mode = resolvedMode, variant = variant, playerColor = resolvedColor)
        val initial = ChessEngine.initialState(variant)
        val whiteName = when (cfg.mode) {
            GameMode.VS_AI -> if (cfg.playerColor == PieceColor.WHITE) "You" else "Computer (${cfg.aiDifficulty.displayName})"
            GameMode.COMPUTER_VS_COMPUTER -> "Computer White"
            else -> "White"
        }
        val blackName = when (cfg.mode) {
            GameMode.VS_AI -> if (cfg.playerColor == PieceColor.BLACK) "You" else "Computer (${cfg.aiDifficulty.displayName})"
            GameMode.COMPUTER_VS_COMPUTER -> "Computer Black"
            else -> "Black"
        }

        _uiState.update {
            it.clearBoardInteraction().copy(
                screen = AppScreen.GAME,
                backStack = pushScreen(it.backStack, AppScreen.GAME),
                config = cfg,
                gameState = initial,
                openingName = null,
                moveRatings = emptyMap(),
                isAiThinking = false,
                isBotMatchPaused = false,
                flipped = cfg.mode == GameMode.VS_AI && cfg.playerColor == PieceColor.BLACK,
                whitePlayerName = whiteName,
                blackPlayerName = blackName,
                localMultiplayerColor = null,
                activeMultiplayerTransport = null,
                incomingDrawOffer = false,
                incomingUndoRequest = false,
                incomingRematchRequest = false
            )
        }
        setClocks(cfg.timeControl.initialMillis, cfg.timeControl.initialMillis)
        startClockLoopIfNeeded()
        refreshLiveEval(initial)
        maybeTriggerAiMove()
    }

    private fun startConnectedMultiplayerGame(conn: ConnectionState.Connected) {
        cancelGameJobs()
        statsRecordedForCurrentGame = false

        val tc = TimeControl.byId(conn.timeControlId)
        val localName = _uiState.value.localPlayerName.ifBlank { "You" }
        val mode = if (conn.transport == MultiplayerTransportType.HOTSPOT_WIFI) {
            GameMode.HOTSPOT_MULTIPLAYER
        } else {
            GameMode.BLUETOOTH_MULTIPLAYER
        }
        val whiteName = if (conn.localColor == PieceColor.WHITE) localName else conn.peerName
        val blackName = if (conn.localColor == PieceColor.BLACK) localName else conn.peerName

        _uiState.update {
            it.clearBoardInteraction().copy(
                screen = AppScreen.GAME,
                backStack = pushScreen(it.backStack, AppScreen.GAME),
                config = it.config.copy(
                    mode = mode,
                    variant = ChessVariant.STANDARD,
                    playerColor = conn.localColor,
                    timeControl = tc
                ),
                gameState = ChessEngine.initialState(),
                openingName = null,
                moveRatings = emptyMap(),
                isAiThinking = false,
                flipped = conn.localColor == PieceColor.BLACK,
                whitePlayerName = whiteName,
                blackPlayerName = blackName,
                localMultiplayerColor = conn.localColor,
                activeMultiplayerTransport = conn.transport,
                incomingDrawOffer = false,
                incomingUndoRequest = false,
                incomingRematchRequest = false
            )
        }
        setClocks(tc.initialMillis, tc.initialMillis)
        startClockLoopIfNeeded()
        refreshLiveEval(_uiState.value.gameState)
        showBanner("Connected to ${conn.peerName} (${conn.transport.label})")
    }

    // --- Board Interaction ---

    fun onSelectPocketPiece(pieceType: PieceType) {
        val st = _uiState.value
        if (!st.canLocalUserMove || st.gameState.variant != ChessVariant.CRAZYHOUSE) return
        if (st.selectedDropPiece == pieceType) {
            _uiState.update { it.copy(selectedDropPiece = null, legalMovesForSelection = emptyList()) }
            return
        }
        val drops = ChessEngine.legalDropMoves(st.gameState, pieceType)
        if (drops.isEmpty()) return
        _uiState.update {
            it.copy(
                selectedSquare = null,
                selectedDropPiece = pieceType,
                legalMovesForSelection = drops
            )
        }
    }

    fun onSquareTap(square: Square) {
        val st = _uiState.value

        // Premove queueing while waiting for opponent/Computer
        if (!st.canLocalUserMove) {
            if (!st.canQueuePremove) return
            val localColor = st.localUserColor ?: return
            val preFrom = st.premoveSelectedSquare
            if (preFrom != null) {
                if (preFrom == square) {
                    _uiState.update { it.copy(premoveSelectedSquare = null, queuedPremove = null) }
                } else {
                    _uiState.update { it.copy(premoveSelectedSquare = null, queuedPremove = preFrom to square) }
                }
                return
            }
            val tappedPiece = st.gameState.pieceAt(square)
            if (tappedPiece != null && tappedPiece.color == localColor) {
                _uiState.update { it.copy(premoveSelectedSquare = square, queuedPremove = null) }
            } else {
                _uiState.update { it.copy(premoveSelectedSquare = null, queuedPremove = null) }
            }
            return
        }

        val dropType = st.selectedDropPiece
        if (dropType != null) {
            if (st.legalMovesForSelection.any { it.isDrop && it.to == square }) {
                commitDrop(dropType, square)
                return
            } else {
                _uiState.update { it.copy(selectedDropPiece = null, legalMovesForSelection = emptyList()) }
            }
        }

        val selected = st.selectedSquare
        if (selected != null) {
            if (selected == square) {
                _uiState.update {
                    it.copy(
                        selectedSquare = null,
                        selectedDropPiece = null,
                        premoveSelectedSquare = null,
                        queuedPremove = null,
                        legalMovesForSelection = emptyList()
                    )
                }
                return
            }
            // If tapping a legal destination square, make move
            if (st.legalMovesForSelection.any { !it.isDrop && it.to == square }) {
                attemptLocalMove(selected, square)
                return
            }
        }

        // Otherwise select own piece on tapped square
        val tappedPiece = st.gameState.pieceAt(square)
        if (tappedPiece != null && tappedPiece.color == st.gameState.turn) {
            val moves = ChessEngine.legalMovesFrom(st.gameState, square)
            _uiState.update {
                it.copy(
                    selectedSquare = square,
                    selectedDropPiece = null,
                    premoveSelectedSquare = null,
                    queuedPremove = null,
                    legalMovesForSelection = moves
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    selectedSquare = null,
                    selectedDropPiece = null,
                    premoveSelectedSquare = null,
                    queuedPremove = null,
                    legalMovesForSelection = emptyList()
                )
            }
        }
    }

    fun onDragMove(from: Square, to: Square) {
        val st = _uiState.value
        if (!st.canLocalUserMove) return
        val moves = ChessEngine.legalMovesFrom(st.gameState, from)
        if (moves.any { it.to == to }) {
            attemptLocalMove(from, to)
        }
    }

    private fun attemptLocalMove(from: Square, to: Square) {
        val st = _uiState.value
        if (st.confirmMoves && st.pendingConfirmMove != (from to to)) {
            _uiState.update {
                it.copy(
                    pendingConfirmMove = from to to,
                    selectedSquare = null,
                    legalMovesForSelection = emptyList()
                )
            }
            return
        }
        executeLocalMoveAfterConfirm(from, to)
    }

    fun confirmPendingMove() {
        val pending = _uiState.value.pendingConfirmMove ?: return
        _uiState.update { it.copy(pendingConfirmMove = null) }
        executeLocalMoveAfterConfirm(pending.first, pending.second)
    }

    fun cancelPendingMove() {
        _uiState.update { it.copy(pendingConfirmMove = null) }
    }

    private fun executeLocalMoveAfterConfirm(from: Square, to: Square) {
        val st = _uiState.value
        if (ChessEngine.isPromotionMove(st.gameState, from, to)) {
            if (st.autoQueenPromotion) {
                commitMove(from, to, promotion = PieceType.QUEEN, isRemote = false)
                return
            }
            _uiState.update {
                it.copy(
                    pendingPromotion = from to to,
                    pendingConfirmMove = null,
                    selectedSquare = null,
                    legalMovesForSelection = emptyList()
                )
            }
            return
        }
        commitMove(from, to, promotion = null, isRemote = false)
    }

    fun confirmPromotion(pieceType: PieceType) {
        val pending = _uiState.value.pendingPromotion ?: return
        _uiState.update { it.copy(pendingPromotion = null) }
        commitMove(pending.first, pending.second, promotion = pieceType, isRemote = false)
    }

    fun cancelPromotion() {
        _uiState.update { it.copy(pendingPromotion = null) }
    }

    private fun commitDrop(pieceType: PieceType, to: Square) {
        val st = _uiState.value
        val moverColor = st.gameState.turn
        val nextState = ChessEngine.tryMakeDrop(st.gameState, pieceType, to) ?: return

        val tc = st.config.timeControl
        val currentClocks = _clockState.value
        var newWhiteMs = currentClocks.whiteTimeMs
        var newBlackMs = currentClocks.blackTimeMs
        if (!tc.isUnlimited && st.gameState.history.isNotEmpty()) {
            if (moverColor == PieceColor.WHITE) newWhiteMs += tc.incrementMillis
            else newBlackMs += tc.incrementMillis
        }
        setClocks(newWhiteMs, newBlackMs)

        hintJob?.cancel()
        val shouldAutoFlip = st.config.mode == GameMode.PASS_AND_PLAY &&
            st.autoFlipPassAndPlay &&
            !nextState.status.isGameOver
        _uiState.update {
            it.clearBoardInteraction().copy(
                gameState = nextState,
                flipped = if (shouldAutoFlip) nextState.turn == PieceColor.BLACK else it.flipped
            )
        }
        nextState.history.lastOrNull()?.let { record ->
            feedback.onMoveFeedback(
                record = record,
                nextStatus = nextState.status,
                soundEnabled = st.soundEnabled,
                hapticsEnabled = st.hapticsEnabled,
                spokenEnabled = st.spokenMovesEnabled,
                soundPack = st.soundPack,
                variant = nextState.variant
            )
            rateMoveAsync(st.gameState, nextState, record.move, nextState.history.lastIndex)
        }
        refreshLiveEval(nextState)
        if (nextState.status.isGameOver) {
            clockJob?.cancel()
            recordGameOutcomeIfFinished(nextState.status)
        } else {
            saveCurrentGameIfNeeded(nextState)
            maybeTriggerAiMove()
        }
    }

    private fun commitMove(
        from: Square,
        to: Square,
        promotion: PieceType?,
        isRemote: Boolean,
        syncedWhiteMs: Long? = null,
        syncedBlackMs: Long? = null
    ) {
        val st = _uiState.value
        val moverColor = st.gameState.turn
        val nextState = ChessEngine.tryMakeMove(st.gameState, from, to, promotion) ?: return

        val tc = st.config.timeControl
        val currentClocks = _clockState.value
        var newWhiteMs = syncedWhiteMs ?: currentClocks.whiteTimeMs
        var newBlackMs = syncedBlackMs ?: currentClocks.blackTimeMs

        if (!isRemote && !tc.isUnlimited && st.gameState.history.isNotEmpty()) {
            if (moverColor == PieceColor.WHITE) {
                newWhiteMs += tc.incrementMillis
            } else {
                newBlackMs += tc.incrementMillis
            }
        }
        setClocks(newWhiteMs, newBlackMs)

        hintJob?.cancel()
        val shouldAutoFlip = st.config.mode == GameMode.PASS_AND_PLAY &&
            st.autoFlipPassAndPlay &&
            !nextState.status.isGameOver
        val detectedOpening = if (nextState.variant == ChessVariant.STANDARD) {
            OpeningBook.detect(nextState.history) ?: st.openingName
        } else null
        val keepQueuedPremove = !nextState.status.isGameOver &&
            st.queuedPremove != null &&
            st.localUserColor == nextState.turn
        _uiState.update {
            it.clearBoardInteraction(keepQueuedPremove = keepQueuedPremove).copy(
                gameState = nextState,
                openingName = detectedOpening,
                flipped = if (shouldAutoFlip) nextState.turn == PieceColor.BLACK else it.flipped
            )
        }

        nextState.history.lastOrNull()?.let { record ->
            feedback.onMoveFeedback(
                record = record,
                nextStatus = nextState.status,
                soundEnabled = st.soundEnabled,
                hapticsEnabled = st.hapticsEnabled,
                spokenEnabled = st.spokenMovesEnabled,
                soundPack = st.soundPack,
                variant = nextState.variant
            )
            rateMoveAsync(st.gameState, nextState, record.move, nextState.history.lastIndex)
        }

        refreshLiveEval(nextState)
        if (!isRemote && st.isMultiplayer) {
            multiplayer.send(
                WireMessage.MoveMsg(
                    fromRank = from.rank,
                    fromFile = from.file,
                    toRank = to.rank,
                    toFile = to.file,
                    promotion = promotion,
                    whiteTimeMs = newWhiteMs,
                    blackTimeMs = newBlackMs
                )
            )
        }

        if (nextState.status.isGameOver) {
            clockJob?.cancel()
            recordGameOutcomeIfFinished(nextState.status)
        } else {
            saveCurrentGameIfNeeded(nextState)
            val afterState = _uiState.value
            val premove = afterState.queuedPremove
            if (premove != null && afterState.canLocalUserMove) {
                _uiState.update { it.copy(queuedPremove = null, premoveSelectedSquare = null) }
                val legal = ChessEngine.legalMovesFrom(nextState, premove.first).any { it.to == premove.second }
                if (legal) {
                    val promo = if (ChessEngine.isPromotionMove(nextState, premove.first, premove.second)) {
                        PieceType.QUEEN
                    } else null
                    commitMove(premove.first, premove.second, promotion = promo, isRemote = false)
                    return
                }
            }
            maybeTriggerAiMove()
        }
    }

    private fun maybeTriggerAiMove() {
        val st = _uiState.value
        if (st.gameState.status.isGameOver) return
        val isBotVsBot = st.config.mode == GameMode.COMPUTER_VS_COMPUTER
        if (isBotVsBot && st.isBotMatchPaused) return
        if (!isBotVsBot) {
            if (st.config.mode != GameMode.VS_AI) return
            if (st.gameState.turn == st.config.playerColor) return
        }

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _uiState.update { it.copy(isAiThinking = true) }
            val start = SystemClock.elapsedRealtime()
            val minThinkMs = if (isBotVsBot) {
                when (st.computerPace) {
                    ComputerPace.INSTANT -> 350L
                    ComputerPace.NATURAL -> (700L..1200L).random()
                    ComputerPace.THOUGHTFUL -> (1300L..2000L).random()
                }
            } else {
                when (st.computerPace) {
                    ComputerPace.INSTANT -> 0L
                    ComputerPace.NATURAL -> if ((0..3).random() == 0) {
                        (2800L..4200L).random()
                    } else {
                        (1200L..2600L).random()
                    }
                    ComputerPace.THOUGHTFUL -> (2400L..5200L).random()
                }
            }
            val bestMove = withContext(Dispatchers.Default) {
                ChessAI.findBestMove(st.gameState, st.config.aiDifficulty)
            }
            val elapsed = SystemClock.elapsedRealtime() - start
            if (elapsed < minThinkMs) delay(minThinkMs - elapsed)

            _uiState.update { it.copy(isAiThinking = false) }
            if (bestMove != null && isActive) {
                if (bestMove.dropPiece != null) {
                    commitDrop(bestMove.dropPiece, bestMove.to)
                } else {
                    commitMove(bestMove.from, bestMove.to, bestMove.promotion, isRemote = false)
                }
            }
        }
    }

    // --- Hints, Undo, Draw, Resign, Flip ---

    fun requestHint() {
        val st = _uiState.value
        if (!st.canLocalUserMove || st.isComputingHint) return
        hintJob?.cancel()
        hintJob = viewModelScope.launch {
            _uiState.update { it.copy(isComputingHint = true, hintMove = null) }
            val move = withContext(Dispatchers.Default) {
                ChessAI.findBestMove(st.gameState, AiDifficulty.INTERMEDIATE)
            }
            _uiState.update { it.copy(isComputingHint = false, hintMove = move) }
        }
    }

    fun requestUndo() {
        val st = _uiState.value
        if (st.gameState.history.isEmpty()) return

        if (st.isMultiplayer) {
            multiplayer.send(WireMessage.UndoRequestMsg)
            showBanner("Undo request sent to opponent")
            return
        }

        aiJob?.cancel()
        hintJob?.cancel()
        cancelRatingJobs()
        val plies = when (st.config.mode) {
            GameMode.VS_AI -> if (st.gameState.turn == st.config.playerColor && st.gameState.history.size >= 2) 2 else 1
            else -> 1
        }
        val undone = ChessEngine.undoMoves(st.gameState, plies)
        val refreshedOpening = if (undone.variant == ChessVariant.STANDARD) {
            OpeningBook.detect(undone.history)
        } else null
        _uiState.update {
            it.clearBoardInteraction().copy(
                gameState = undone,
                openingName = refreshedOpening,
                moveRatings = it.moveRatings.filterKeys { ply -> ply < undone.history.size },
                isAiThinking = false,
                flipped = if (st.config.mode == GameMode.PASS_AND_PLAY && st.autoFlipPassAndPlay) {
                    undone.turn == PieceColor.BLACK
                } else {
                    it.flipped
                }
            )
        }
        if (undone.history.isEmpty()) {
            clearSavedGame()
        } else {
            saveCurrentGameIfNeeded(undone)
        }
        startClockLoopIfNeeded()
        refreshLiveEval(undone)
        maybeTriggerAiMove()
    }

    fun respondUndoRequest(accept: Boolean) {
        _uiState.update { it.copy(incomingUndoRequest = false) }
        if (accept) {
            multiplayer.send(WireMessage.UndoAcceptMsg)
            applyRemoteUndo()
        } else {
            multiplayer.send(WireMessage.UndoDeclineMsg)
        }
    }

    private fun applyRemoteUndo() {
        cancelRatingJobs()
        val undone = ChessEngine.undoMoves(_uiState.value.gameState, 1)
        val refreshedOpening = if (undone.variant == ChessVariant.STANDARD) {
            OpeningBook.detect(undone.history)
        } else null
        _uiState.update {
            it.clearBoardInteraction().copy(
                gameState = undone,
                openingName = refreshedOpening,
                moveRatings = it.moveRatings.filterKeys { ply -> ply < undone.history.size }
            )
        }
        startClockLoopIfNeeded()
        refreshLiveEval(undone)
        showBanner("Last move undone")
    }

    fun offerOrAgreeDraw() {
        val st = _uiState.value
        if (st.gameState.status.isGameOver) return
        if (st.isMultiplayer) {
            multiplayer.send(WireMessage.DrawOfferMsg)
            showBanner("Draw offer sent to opponent")
        } else {
            clockJob?.cancel()
            aiJob?.cancel()
            _uiState.update { it.clearBoardInteraction().copy(gameState = ChessEngine.agreeDraw(it.gameState), isAiThinking = false) }
            recordGameOutcomeIfFinished(_uiState.value.gameState.status)
        }
    }

    fun respondDrawOffer(accept: Boolean) {
        _uiState.update { it.copy(incomingDrawOffer = false) }
        if (accept) {
            multiplayer.send(WireMessage.DrawAcceptMsg)
            clockJob?.cancel()
            _uiState.update { it.clearBoardInteraction().copy(gameState = ChessEngine.agreeDraw(it.gameState)) }
            recordGameOutcomeIfFinished(_uiState.value.gameState.status)
        } else {
            multiplayer.send(WireMessage.DrawDeclineMsg)
        }
    }

    fun resignGame() {
        val st = _uiState.value
        if (st.gameState.status.isGameOver) return
        clockJob?.cancel()
        aiJob?.cancel()
        val resigningColor = when {
            st.isMultiplayer -> st.localMultiplayerColor ?: st.gameState.turn
            st.config.mode == GameMode.VS_AI -> st.config.playerColor
            else -> st.gameState.turn
        }
        if (st.isMultiplayer) {
            multiplayer.send(WireMessage.ResignMsg)
        }
        _uiState.update {
            it.clearBoardInteraction().copy(gameState = ChessEngine.resign(it.gameState, resigningColor), isAiThinking = false)
        }
        recordGameOutcomeIfFinished(_uiState.value.gameState.status)
    }

    fun requestRematch() {
        val st = _uiState.value
        if (!st.isMultiplayer) {
            startGameWithVariant(variant = st.config.variant, mode = st.config.mode)
            return
        }
        multiplayer.send(WireMessage.RematchRequestMsg)
        showBanner("Rematch request sent")
    }

    fun respondRematchRequest(accept: Boolean) {
        _uiState.update { it.copy(incomingRematchRequest = false) }
        if (accept) {
            multiplayer.send(WireMessage.RematchAcceptMsg)
            resetMultiplayerRematch()
        }
    }

    private fun resetMultiplayerRematch() {
        cancelGameJobs()
        val st = _uiState.value
        val swappedLocal = (st.localMultiplayerColor ?: PieceColor.WHITE).opposite()
        val tc = st.config.timeControl
        val oldWhite = st.whitePlayerName
        val oldBlack = st.blackPlayerName

        statsRecordedForCurrentGame = false
        _uiState.update {
            it.clearBoardInteraction().copy(
                gameState = ChessEngine.initialState(),
                openingName = null,
                moveRatings = emptyMap(),
                localMultiplayerColor = swappedLocal,
                config = it.config.copy(playerColor = swappedLocal),
                flipped = swappedLocal == PieceColor.BLACK,
                whitePlayerName = oldBlack,
                blackPlayerName = oldWhite,
                incomingDrawOffer = false,
                incomingUndoRequest = false,
                incomingRematchRequest = false
            )
        }
        setClocks(tc.initialMillis, tc.initialMillis)
        startClockLoopIfNeeded()
        refreshLiveEval(_uiState.value.gameState)
        showBanner("Rematch started — colors swapped!")
    }

    fun flipBoard() {
        _uiState.update { it.copy(flipped = !it.flipped) }
    }

    // --- Chess Clocks ---

    private fun startClockLoopIfNeeded() {
        clockJob?.cancel()
        val tc = _uiState.value.config.timeControl
        if (tc.isUnlimited) return

        clockJob = viewModelScope.launch {
            var lastTick = SystemClock.elapsedRealtime()
            var whiteLowAlerted = _clockState.value.whiteTimeMs <= 30_000L
            var blackLowAlerted = _clockState.value.blackTimeMs <= 30_000L
            while (isActive) {
                delay(100L)
                val now = SystemClock.elapsedRealtime()
                val delta = now - lastTick
                lastTick = now

                val st = _uiState.value
                if (st.screen != AppScreen.GAME || st.gameState.status.isGameOver) {
                    break
                }
                // Start clock ticking once the first move has been played
                if (st.gameState.history.isEmpty()) continue
                // Pause local match clocks while app is backgrounded, an overlay is open, or bot match is paused
                if (!st.isMultiplayer && isClockExternallyPaused) continue
                if (st.config.mode == GameMode.COMPUTER_VS_COMPUTER && st.isBotMatchPaused) continue

                val clocks = _clockState.value
                if (st.gameState.turn == PieceColor.WHITE) {
                    val remaining = (clocks.whiteTimeMs - delta).coerceAtLeast(0L)
                    if (!whiteLowAlerted && remaining in 1L..30_000L) {
                        whiteLowAlerted = true
                        if (st.lowTimeAlert) {
                            feedback.playLowTimeAlert(st.soundEnabled, st.hapticsEnabled, st.soundPack)
                        }
                    }
                    if (remaining == 0L) {
                        handleTimeout(PieceColor.WHITE)
                        break
                    } else {
                        _clockState.value = clocks.copy(whiteTimeMs = remaining)
                    }
                } else {
                    val remaining = (clocks.blackTimeMs - delta).coerceAtLeast(0L)
                    if (!blackLowAlerted && remaining in 1L..30_000L) {
                        blackLowAlerted = true
                        if (st.lowTimeAlert) {
                            feedback.playLowTimeAlert(st.soundEnabled, st.hapticsEnabled, st.soundPack)
                        }
                    }
                    if (remaining == 0L) {
                        handleTimeout(PieceColor.BLACK)
                        break
                    } else {
                        _clockState.value = clocks.copy(blackTimeMs = remaining)
                    }
                }
            }
        }
    }

    private fun handleTimeout(timedOutColor: PieceColor, fromRemote: Boolean = false) {
        val st = _uiState.value
        if (st.gameState.status.isGameOver) return
        aiJob?.cancel()
        clockJob?.cancel()
        if (!fromRemote && st.isMultiplayer) {
            multiplayer.send(WireMessage.TimeoutMsg(timedOutColor))
        }
        val cur = _clockState.value
        val nextW = if (timedOutColor == PieceColor.WHITE) 0L else cur.whiteTimeMs
        val nextB = if (timedOutColor == PieceColor.BLACK) 0L else cur.blackTimeMs
        setClocks(nextW, nextB)
        _uiState.update {
            it.clearBoardInteraction().copy(
                isAiThinking = false,
                gameState = ChessEngine.timeout(it.gameState, timedOutColor)
            )
        }
        recordGameOutcomeIfFinished(_uiState.value.gameState.status)
    }

    // --- Incoming Multiplayer Messages ---

    private fun handleIncomingMessage(msg: WireMessage) {
        val st = _uiState.value
        when (msg) {
            is WireMessage.MoveMsg -> {
                val curClocks = _clockState.value
                commitMove(
                    from = Square(msg.fromRank, msg.fromFile),
                    to = Square(msg.toRank, msg.toFile),
                    promotion = msg.promotion,
                    isRemote = true,
                    syncedWhiteMs = if (st.config.timeControl.isUnlimited) curClocks.whiteTimeMs else msg.whiteTimeMs,
                    syncedBlackMs = if (st.config.timeControl.isUnlimited) curClocks.blackTimeMs else msg.blackTimeMs
                )
            }
            WireMessage.ResignMsg -> {
                val remoteColor = st.localMultiplayerColor?.opposite() ?: return
                clockJob?.cancel()
                _uiState.update {
                    it.clearBoardInteraction().copy(gameState = ChessEngine.resign(it.gameState, remoteColor))
                }
                recordGameOutcomeIfFinished(_uiState.value.gameState.status)
                showBanner("Opponent resigned")
            }
            WireMessage.DrawOfferMsg -> _uiState.update { it.copy(incomingDrawOffer = true) }
            WireMessage.DrawAcceptMsg -> {
                clockJob?.cancel()
                _uiState.update { it.clearBoardInteraction().copy(gameState = ChessEngine.agreeDraw(it.gameState)) }
                recordGameOutcomeIfFinished(_uiState.value.gameState.status)
                showBanner("Opponent accepted draw")
            }
            WireMessage.DrawDeclineMsg -> showBanner("Opponent declined draw offer")
            WireMessage.UndoRequestMsg -> _uiState.update { it.copy(incomingUndoRequest = true) }
            WireMessage.UndoAcceptMsg -> applyRemoteUndo()
            WireMessage.UndoDeclineMsg -> showBanner("Opponent declined undo request")
            WireMessage.RematchRequestMsg -> _uiState.update { it.copy(incomingRematchRequest = true) }
            WireMessage.RematchAcceptMsg -> resetMultiplayerRematch()
            is WireMessage.TimeoutMsg -> handleTimeout(msg.timedOutColor, fromRemote = true)
            is WireMessage.Hello, is WireMessage.HelloAck -> Unit
        }
    }

    // --- GitHub Releases Updater ---

    fun checkForUpdates(silentIfUpToDate: Boolean = false) {
        if (updateCheckJob?.isActive == true) return
        updateCheckJob = viewModelScope.launch {
            if (!silentIfUpToDate) {
                _uiState.update { it.copy(updateState = UpdateState.Checking) }
            }
            val result = GitHubUpdater.checkForUpdates()
            if (result is UpdateState.UpdateAvailable) {
                UpdateNotifier.notifyUpdateAvailable(getApplication(), result.release)
            }
            if (silentIfUpToDate && result !is UpdateState.UpdateAvailable) {
                return@launch
            }
            _uiState.update { it.copy(updateState = result) }
        }
    }

    fun downloadUpdate(release: ReleaseInfo) {
        if (updateDownloadJob?.isActive == true) return
        updateDownloadJob = viewModelScope.launch {
            _uiState.update { it.copy(updateState = UpdateState.Downloading(release, 0)) }
            val result = GitHubUpdater.downloadApk(
                context = getApplication(),
                release = release,
                onProgress = { pct ->
                    _uiState.update { it.copy(updateState = UpdateState.Downloading(release, pct)) }
                }
            )
            result.onSuccess { file ->
                _uiState.update { it.copy(updateState = UpdateState.ReadyToInstall(release, file)) }
                runCatching { GitHubUpdater.launchApkInstaller(getApplication(), file) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(updateState = UpdateState.Error(err.message ?: "APK download failed"))
                }
            }
        }
    }

    fun dismissUpdateState() {
        _uiState.update { it.copy(updateState = UpdateState.Idle) }
    }

    private fun showBanner(message: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(infoBanner = message) }
        bannerJob = viewModelScope.launch {
            delay(3500L)
            _uiState.update { it.copy(infoBanner = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        cancelGameJobs()
        multiplayer.destroy()
        feedback.release()
    }
}

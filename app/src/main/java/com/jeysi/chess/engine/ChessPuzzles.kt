package com.jeysi.chess.engine

import android.content.Context
import androidx.compose.runtime.Immutable
import com.jeysi.chess.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale

enum class PuzzleCategory(val label: String, val shortLabel: String) {
    MATE_IN_1("Mate in 1", "Mate 1"),
    MATE_IN_2("Mate in 2", "Mate 2"),
    MATE_IN_3("Mate in 3+", "Mate 3+"),
    FORKS("Forks & Double", "Forks"),
    PINS_SKEWERS("Pins & Skewers", "Pins"),
    SACRIFICES_ENDGAMES("Sacrifices & Endgames", "Endgames")
}

enum class PuzzleDifficultyBand(val label: String, val minRating: Int, val maxRating: Int) {
    ALL("All", 0, 9999),
    EASY("Easy", 0, 999),
    MEDIUM("Medium", 1000, 1399),
    HARD("Hard", 1400, 1799),
    MASTER("Master", 1800, 9999);

    fun matches(rating: Int): Boolean = rating in minRating..maxRating
}

enum class PuzzleGameMode(
    val title: String,
    val subtitle: String
) {
    DAILY("Daily Puzzle", "Fresh challenge every day"),
    PRACTICE("Practice", "Filter by theme & rating"),
    RUSH("Puzzle Rush", "3 min × 3 strikes"),
    STORM("Puzzle Storm", "3 min speed × combo bonus"),
    STREAK("Puzzle Streak", "Sudden death × 1 skip")
}

@Immutable
data class ChessPuzzle(
    val id: String,
    val title: String,
    val category: PuzzleCategory,
    val fen: String,
    /**
     * Alternating player-move, opponent-reply, player-move... in UCI format (e.g. "e2e4", "e7e8q").
     * Odd-indexed moves (1, 3, ...) are played automatically by the opponent.
     */
    val solutionUci: List<String>,
    val hintText: String,
    val rating: Int = 1000,
    /**
     * Optional opponent setup move played from [fen] before the solver's turn (Lichess format).
     */
    val setupUci: String? = null,
    /**
     * Optional last move UCI highlight when [fen] is already post-setup (e.g. Lichess Daily API).
     */
    val lastMoveUci: String? = null,
    val isLiveDaily: Boolean = false
)

object ChessPuzzles {

    private val classicPuzzles: List<ChessPuzzle> = listOf(
        // --- Mate in 1 (8) ---
        ChessPuzzle(
            id = "m1_back_rank",
            title = "Back-Rank Strike",
            category = PuzzleCategory.MATE_IN_1,
            fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
            solutionUci = listOf("d1d8"),
            hintText = "Slide the Rook to the 8th rank.",
            rating = 550
        ),
        ChessPuzzle(
            id = "m1_scholars",
            title = "Queen's Kiss",
            category = PuzzleCategory.MATE_IN_1,
            fen = "r1bqkbnr/pppp1ppp/2n5/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4",
            solutionUci = listOf("h5f7"),
            hintText = "Attack the weak f7 square with the Queen.",
            rating = 520
        ),
        ChessPuzzle(
            id = "m1_smothered",
            title = "Smothered Finish",
            category = PuzzleCategory.MATE_IN_1,
            fen = "6rk/6pp/7N/8/8/8/8/6K1 w - - 0 1",
            solutionUci = listOf("h6f7"),
            hintText = "Leap the Knight into f7.",
            rating = 680
        ),
        ChessPuzzle(
            id = "m1_arabian",
            title = "Arabian Mate",
            category = PuzzleCategory.MATE_IN_1,
            fen = "7k/5R2/5N2/8/8/8/8/6K1 w - - 0 1",
            solutionUci = listOf("f7h7"),
            hintText = "Use the Knight to guard the Rook on h7.",
            rating = 640
        ),
        ChessPuzzle(
            id = "m1_corner_rook",
            title = "Corner Trap",
            category = PuzzleCategory.MATE_IN_1,
            fen = "k7/8/1K6/8/8/8/8/7R w - - 0 1",
            solutionUci = listOf("h1h8"),
            hintText = "Deliver check along the back rank.",
            rating = 540
        ),
        ChessPuzzle(
            id = "m1_epaulette",
            title = "Epaulette Mate",
            category = PuzzleCategory.MATE_IN_1,
            fen = "3rkr2/8/8/4Q3/8/8/8/6K1 w - - 0 1",
            solutionUci = listOf("e5e6"),
            hintText = "Step the Queen to e6 in front of the trapped King.",
            rating = 690
        ),
        ChessPuzzle(
            id = "m1_battery",
            title = "Diagonal Battery",
            category = PuzzleCategory.MATE_IN_1,
            fen = "5rk1/5p1p/6pQ/8/8/8/1B6/6K1 w - - 0 1",
            solutionUci = listOf("h6g7"),
            hintText = "Combine the Queen with the long-diagonal Bishop.",
            rating = 600
        ),
        ChessPuzzle(
            id = "m1_black_back_rank",
            title = "Black Back-Rank",
            category = PuzzleCategory.MATE_IN_1,
            fen = "3r2k1/5ppp/8/8/8/8/5PPP/6K1 b - - 0 1",
            solutionUci = listOf("d8d1"),
            hintText = "Drop Black's Rook straight to the 1st rank.",
            rating = 560
        ),

        // --- Mate in 2 (6) ---
        ChessPuzzle(
            id = "m2_back_rank_decoy",
            title = "Rook Decoy",
            category = PuzzleCategory.MATE_IN_2,
            fen = "3r2k1/5ppp/8/8/8/8/4RPPP/4Q1K1 w - - 0 1",
            solutionUci = listOf("e2e8", "d8e8", "e1e8"),
            hintText = "Sacrifice the Rook on e8 to clear the file.",
            rating = 880
        ),
        ChessPuzzle(
            id = "m2_philidor_smother",
            title = "Philidor's Legacy",
            category = PuzzleCategory.MATE_IN_2,
            fen = "5r1k/6pp/7N/8/8/1Q6/8/6K1 w - - 0 1",
            solutionUci = listOf("b3g8", "f8g8", "h6f7"),
            hintText = "Sacrifice the Queen on g8 to box in the King.",
            rating = 1120
        ),
        ChessPuzzle(
            id = "m2_anastasia",
            title = "Anastasia's Mate",
            category = PuzzleCategory.MATE_IN_2,
            fen = "5r1k/4N1pp/8/7Q/8/4R3/8/6K1 w - - 0 1",
            solutionUci = listOf("h5h7", "h8h7", "e3h3"),
            hintText = "Sacrifice the Queen on h7, then swing the Rook over.",
            rating = 1180
        ),
        ChessPuzzle(
            id = "m2_black_queen_finish",
            title = "First-Rank Invasion",
            category = PuzzleCategory.MATE_IN_2,
            fen = "6k1/5ppp/8/8/8/4q3/4PPPP/3r1RK1 b - - 0 1",
            solutionUci = listOf("d1f1", "g1f1", "e3c1"),
            hintText = "Eliminate the defender on f1 first.",
            rating = 940
        ),
        ChessPuzzle(
            id = "m2_double_rook",
            title = "Double Rook Hammer",
            category = PuzzleCategory.MATE_IN_2,
            fen = "2r3k1/5ppp/8/8/8/8/3R1PPP/3R2K1 w - - 0 1",
            solutionUci = listOf("d2d8", "c8d8", "d1d8"),
            hintText = "Trade into the back rank with check.",
            rating = 840
        ),
        ChessPuzzle(
            id = "m2_bodens",
            title = "Boden's Mate",
            category = PuzzleCategory.MATE_IN_2,
            fen = "2kr4/pp1npppp/2p5/8/5B2/2Q5/PPP2PPP/2KR1B2 w - - 0 1",
            solutionUci = listOf("c3c6", "b7c6", "f1a6"),
            hintText = "Crack open the King's shelter with a Queen sacrifice on c6.",
            rating = 1260
        ),

        // --- Classic Tactics (6) ---
        ChessPuzzle(
            id = "tac_royal_fork",
            title = "Royal Knight Fork",
            category = PuzzleCategory.FORKS,
            fen = "2q2rk1/6pp/8/3N4/8/8/8/4K3 w - - 0 1",
            solutionUci = listOf("d5e7", "g8h8", "e7c8"),
            hintText = "Fork the King and Queen with the Knight.",
            rating = 760
        ),
        ChessPuzzle(
            id = "tac_rook_skewer",
            title = "Back-Rank Skewer",
            category = PuzzleCategory.PINS_SKEWERS,
            fen = "8/2k4q/8/8/8/8/8/R5K1 w - - 0 1",
            solutionUci = listOf("a1a7"),
            hintText = "Check the King along the 7th rank to win the Queen behind it.",
            rating = 740
        ),
        ChessPuzzle(
            id = "tac_absolute_pin",
            title = "Absolute Pin",
            category = PuzzleCategory.PINS_SKEWERS,
            fen = "4k3/8/4q3/8/8/8/8/R5K1 w - - 0 1",
            solutionUci = listOf("a1e1"),
            hintText = "Pin the undefended Queen directly to the King.",
            rating = 720
        ),
        ChessPuzzle(
            id = "tac_queen_fork",
            title = "Queen Double Attack",
            category = PuzzleCategory.FORKS,
            fen = "6k1/5pp1/7p/r7/8/8/5PPP/3Q2K1 w - - 0 1",
            solutionUci = listOf("d1d8", "g8h7", "d8a5"),
            hintText = "Check on the 8th rank while eyeing the loose Rook on a5.",
            rating = 820
        ),
        ChessPuzzle(
            id = "tac_discovered_attack",
            title = "Discovered Attack",
            category = PuzzleCategory.FORKS,
            fen = "3qk3/8/8/3B4/8/8/8/3R2K1 w - - 0 1",
            solutionUci = listOf("d5f7", "e8f7", "d1d8"),
            hintText = "Move the Bishop with check to unleash the Rook on d1.",
            rating = 900
        ),
        ChessPuzzle(
            id = "tac_pawn_fork",
            title = "Pawn Fork",
            category = PuzzleCategory.FORKS,
            fen = "4k3/8/8/3n1b2/8/4P3/8/4K3 w - - 0 1",
            solutionUci = listOf("e3e4"),
            hintText = "Push the pawn forward to attack both minor pieces at once.",
            rating = 660
        )
    )

    private val loadLock = Any()
    @Volatile
    private var loadedFromAssets = false
    @Volatile
    private var cachedAll: List<ChessPuzzle> = classicPuzzles

    val all: List<ChessPuzzle>
        get() = cachedAll

    fun ensureLoaded(context: Context): List<ChessPuzzle> {
        if (loadedFromAssets) return cachedAll
        synchronized(loadLock) {
            if (loadedFromAssets) return cachedAll
            val extra = runCatching {
                context.assets.open("puzzles/lichess_puzzles.tsv").use { parseTsvStream(it) }
            }.getOrDefault(emptyList())
            if (extra.isNotEmpty()) {
                cachedAll = classicPuzzles + extra
                loadedFromAssets = true
            }
            return cachedAll
        }
    }

    internal fun parseTsvStream(stream: InputStream): List<ChessPuzzle> {
        val result = ArrayList<ChessPuzzle>(512)
        stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
            for (rawLine in lines) {
                if (rawLine.isBlank()) continue
                val parts = rawLine.split('\t')
                if (parts.size < 8) continue
                val pid = parts[0].trim()
                val rating = parts[1].trim().toIntOrNull() ?: 1200
                val cat = runCatching { PuzzleCategory.valueOf(parts[2].trim()) }
                    .getOrDefault(PuzzleCategory.FORKS)
                val title = parts[3].trim()
                val fen = parts[4].trim()
                val setup = parts[5].trim().takeIf { it.length >= 4 }
                val sol = parts[6].trim().split(' ').filter { it.length >= 4 }
                val hint = parts[7].trim()
                if (pid.isNotBlank() && fen.isNotBlank() && sol.isNotEmpty()) {
                    result.add(
                        ChessPuzzle(
                            id = "lic_$pid",
                            title = title,
                            category = cat,
                            fen = fen,
                            solutionUci = sol,
                            hintText = hint,
                            rating = rating,
                            setupUci = setup
                        )
                    )
                }
            }
        }
        return result
    }

    fun initialStateFor(puzzle: ChessPuzzle): GameState {
        val base = ChessEngine.fromFen(puzzle.fen)
        val setup = puzzle.setupUci ?: return base
        val move = parseUciMove(base, setup) ?: return base
        return ChessEngine.applyMove(base, move)
    }

    fun lastMoveHighlightFor(puzzle: ChessPuzzle, currentState: GameState): Move? {
        if (currentState.lastMove != null) return currentState.lastMove
        val raw = puzzle.lastMoveUci ?: return null
        if (raw.length < 4) return null
        val from = Square.fromAlgebraic(raw.substring(0, 2)) ?: return null
        val to = Square.fromAlgebraic(raw.substring(2, 4)) ?: return null
        return Move(from = from, to = to)
    }

    fun difficultyLabel(rating: Int): String = when {
        rating < 1000 -> "Easy"
        rating < 1400 -> "Medium"
        rating < 1800 -> "Hard"
        else -> "Master"
    }

    fun todayDateKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun yesterdayDateKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun todayDisplayDate(): String {
        val cal = Calendar.getInstance()
        val month = cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.US) ?: ""
        return "$month ${cal.get(Calendar.DAY_OF_MONTH)}"
    }

    fun offlineDailyPuzzle(dateKey: String = todayDateKey()): ChessPuzzle {
        val pool = all
        val hash = dateKey.fold(17) { acc, ch -> acc * 31 + ch.code }.let { kotlin.math.abs(it) }
        return pool[hash % pool.size]
    }

    /**
     * Fetches today's official Lichess Daily Puzzle (CC0), falling back smoothly to a
     * deterministic offline daily puzzle when there is no internet connection.
     */
    suspend fun fetchDailyPuzzle(dateKey: String = todayDateKey()): ChessPuzzle = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://lichess.org/api/puzzle/daily")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 6000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "AndroidChess/${BuildConfig.VERSION_NAME}")
            }
            if (conn.responseCode !in 200..299) {
                return@withContext offlineDailyPuzzle(dateKey)
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val puzzleObj = JSONObject(body).optJSONObject("puzzle")
                ?: return@withContext offlineDailyPuzzle(dateKey)
            val id = puzzleObj.optString("id", "").trim()
            val fen = puzzleObj.optString("fen", "").trim()
            val rating = puzzleObj.optInt("rating", 1500)
            val lastMove = puzzleObj.optString("lastMove", "").trim().takeIf { it.length >= 4 }
            val solArr = puzzleObj.optJSONArray("solution")
            val sol = buildList {
                if (solArr != null) {
                    for (i in 0 until solArr.length()) {
                        val uci = solArr.optString(i, "").trim()
                        if (uci.length >= 4) add(uci)
                    }
                }
            }
            val themesArr = puzzleObj.optJSONArray("themes")
            val themes = buildSet {
                if (themesArr != null) {
                    for (i in 0 until themesArr.length()) {
                        add(themesArr.optString(i, "").trim())
                    }
                }
            }
            if (id.isBlank() || fen.isBlank() || sol.isEmpty()) {
                return@withContext offlineDailyPuzzle(dateKey)
            }
            val cat = when {
                "mateIn1" in themes -> PuzzleCategory.MATE_IN_1
                "mateIn2" in themes -> PuzzleCategory.MATE_IN_2
                "mateIn3" in themes || "mateIn4" in themes || "mate" in themes -> PuzzleCategory.MATE_IN_3
                themes.any { it in setOf("fork", "doubleCheck", "discoveredAttack") } -> PuzzleCategory.FORKS
                themes.any { it in setOf("pin", "skewer", "xRayAttack", "trappedPiece", "hangingPiece") } -> PuzzleCategory.PINS_SKEWERS
                else -> PuzzleCategory.SACRIFICES_ENDGAMES
            }
            val live = ChessPuzzle(
                id = "daily_${dateKey}_$id",
                title = "Daily Challenge",
                category = cat,
                fen = fen,
                solutionUci = sol,
                hintText = "Find the strongest forcing move in today's Lichess puzzle.",
                rating = rating,
                setupUci = null,
                lastMoveUci = lastMove,
                isLiveDaily = true
            )
            // Validate first move legality before accepting live puzzle
            val state = initialStateFor(live)
            if (parseUciMove(state, sol.first()) != null) live else offlineDailyPuzzle(dateKey)
        } catch (_: Exception) {
            offlineDailyPuzzle(dateKey)
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Generates a smoothly ramping difficulty queue for Puzzle Rush, Storm, and Streak.
     */
    fun buildRampedQueue(startEasy: Boolean = true): List<ChessPuzzle> {
        val sorted = all.sortedBy { it.rating }
        if (!startEasy) return sorted.shuffled()
        // Shuffle within small rating buckets of 15 puzzles so every run feels fresh while ramping smoothly
        return sorted.chunked(15).flatMap { it.shuffled() }
    }

    fun parseUciMove(state: GameState, uci: String): Move? {
        if (uci.length < 4) return null
        val from = Square.fromAlgebraic(uci.substring(0, 2)) ?: return null
        val rawTo = Square.fromAlgebraic(uci.substring(2, 4)) ?: return null
        val promo = if (uci.length >= 5) PieceType.fromFenChar(uci[4]) else null
        val legalFrom = ChessEngine.legalMovesFrom(state, from)
        legalFrom.firstOrNull { it.to == rawTo && it.promotion == promo }?.let { return it }

        // Support Lichess King-to-Rook UCI castling format (e1h1 -> e1g1, e1a1 -> e1c1, etc.)
        val piece = state.pieceAt(from)
        if (piece?.type == PieceType.KING && from.rank == rawTo.rank) {
            if (rawTo.file == 7) {
                legalFrom.firstOrNull { it.isCastleKingside }?.let { return it }
            } else if (rawTo.file == 0) {
                legalFrom.firstOrNull { it.isCastleQueenside }?.let { return it }
            }
        }
        return null
    }
}

package com.jeysi.chess.engine

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class AiDifficulty(
    val displayName: String,
    val subtitle: String,
    val searchDepth: Int,
    val quiescenceDepth: Int,
    val randomnessCentipawns: Int
) {
    BEGINNER("Beginner", "Friendly warm-up", 1, 0, 140),
    CASUAL("Casual", "Balanced club play", 2, 2, 45),
    INTERMEDIATE("Intermediate", "Sharp tactical play", 3, 3, 12),
    MASTER("Master", "Deep calculation", 4, 4, 0)
}

object ChessAI {

    private const val MATE_SCORE = 100_000
    private const val TT_SIZE = 1 shl 16 // 65,536 entries for full search
    private const val RATING_TT_SIZE = 1 shl 11 // 2,048 entries for shallow per-move rating
    private const val TT_EXACT = 0
    private const val TT_LOWER = 1
    private const val TT_UPPER = 2
    private const val MAX_KILLER_PLY = 32

    // Deterministic Zobrist keys for fast O(64) position hashing
    private val zPiece: Array<LongArray>
    private val zSideToMove: Long
    private val zCastle: LongArray
    private val zEpFile: LongArray
    private val zVariant: LongArray
    private val zChecks: Array<LongArray>

    init {
        val rng = Random(0x5EED_C4E5_5A1L)
        zPiece = Array(12) { LongArray(64) { rng.nextLong() } }
        zSideToMove = rng.nextLong()
        zCastle = LongArray(4) { rng.nextLong() }
        zEpFile = LongArray(8) { rng.nextLong() }
        zVariant = LongArray(ChessVariant.entries.size) { rng.nextLong() }
        zChecks = Array(2) { LongArray(4) { rng.nextLong() } }
    }

    private class SearchContext(
        ttSize: Int = TT_SIZE,
        val deadlineNanos: Long = Long.MAX_VALUE
    ) {
        val ttMask = ttSize - 1
        val ttKey = LongArray(ttSize)
        val ttDepth = ByteArray(ttSize) { -1 }
        val ttFlag = ByteArray(ttSize)
        val ttScore = IntArray(ttSize)
        val ttMove = arrayOfNulls<Move>(ttSize)
        val killer1 = arrayOfNulls<Move>(MAX_KILLER_PLY)
        val killer2 = arrayOfNulls<Move>(MAX_KILLER_PLY)
        var nodes = 0
        var aborted = false

        fun checkTime(): Boolean {
            if (aborted) return true
            if (deadlineNanos == Long.MAX_VALUE) return false
            nodes++
            if ((nodes and 511) == 0 && System.nanoTime() >= deadlineNanos) {
                aborted = true
                return true
            }
            return false
        }

        fun recordKiller(ply: Int, move: Move) {
            if (ply !in 0 until MAX_KILLER_PLY) return
            if (killer1[ply] != move) {
                killer2[ply] = killer1[ply]
                killer1[ply] = move
            }
        }
    }

    // Curated standard opening variety book (UCI prefix -> strong book responses)
    private val OPENING_BOOK_UCI: Map<String, List<String>> = mapOf(
        "" to listOf("e2e4", "d2d4", "c2c4", "g1f3"),
        "e2e4" to listOf("e7e5", "c7c5", "e7e6", "c7c6"),
        "d2d4" to listOf("d7d5", "g8f6", "e7e6"),
        "c2c4" to listOf("e7e5", "g8f6", "c7c5"),
        "g1f3" to listOf("d7d5", "g8f6", "c7c5"),
        "e2e4 e7e5" to listOf("g1f3", "b1c3", "f1c4"),
        "e2e4 e7e5 g1f3" to listOf("b8c6", "g8f6"),
        "e2e4 e7e5 g1f3 b8c6" to listOf("f1b5", "f1c4", "d2d4"),
        "e2e4 e7e5 g1f3 b8c6 f1b5" to listOf("a7a6", "g8f6"),
        "e2e4 e7e5 g1f3 b8c6 f1c4" to listOf("f8c5", "g8f6"),
        "e2e4 c7c5" to listOf("g1f3", "b1c3", "c2c3"),
        "e2e4 c7c5 g1f3" to listOf("d7d6", "b8c6", "e7e6"),
        "e2e4 c7c5 g1f3 d7d6" to listOf("d2d4", "f1b5"),
        "e2e4 e7e6" to listOf("d2d4"),
        "e2e4 e7e6 d2d4" to listOf("d7d5"),
        "e2e4 e7e6 d2d4 d7d5" to listOf("b1c3", "e4e5", "b1d2"),
        "e2e4 c7c6" to listOf("d2d4"),
        "e2e4 c7c6 d2d4" to listOf("d7d5"),
        "e2e4 c7c6 d2d4 d7d5" to listOf("b1c3", "e4e5", "e4d5"),
        "d2d4 d7d5" to listOf("c2c4", "c1f4", "g1f3"),
        "d2d4 d7d5 c2c4" to listOf("e7e6", "c7c6", "d5c4"),
        "d2d4 g8f6" to listOf("c2c4", "c1f4", "g1f3"),
        "d2d4 g8f6 c2c4" to listOf("e7e6", "g7g6", "c7c5"),
        "d2d4 g8f6 c2c4 g7g6" to listOf("b1c3", "g1f3"),
        "d2d4 g8f6 c2c4 e7e6" to listOf("b1c3", "g1f3")
    )

    private fun pickOpeningBookMove(state: GameState, legal: List<Move>): Move? {
        if (state.variant != ChessVariant.STANDARD || state.history.size > 5) return null
        val startedStandard = if (state.history.isEmpty()) {
            ChessEngine.toFen(state) == ChessEngine.INITIAL_FEN
        } else {
            ChessEngine.snapshotToFen(state.history.first().previousSnapshot) == ChessEngine.INITIAL_FEN
        }
        if (!startedStandard) return null
        val key = state.history.joinToString(" ") { it.move.toUci() }
        val candidates = OPENING_BOOK_UCI[key] ?: return null
        val legalMatches = candidates.mapNotNull { uci -> legal.firstOrNull { it.toUci() == uci } }
        return if (legalMatches.isNotEmpty()) legalMatches.random() else null
    }

    private fun zobristHash(state: GameState): Long {
        var h = zVariant[state.variant.ordinal]
        val board = state.board
        for (i in 0 until 64) {
            val p = board[i] ?: continue
            val colorOffset = if (p.color == PieceColor.WHITE) 0 else 6
            h = h xor zPiece[colorOffset + p.type.ordinal][i]
        }
        if (state.turn == PieceColor.BLACK) h = h xor zSideToMove
        val cr = state.castleRights
        if (cr.whiteKingside) h = h xor zCastle[0]
        if (cr.whiteQueenside) h = h xor zCastle[1]
        if (cr.blackKingside) h = h xor zCastle[2]
        if (cr.blackQueenside) h = h xor zCastle[3]
        state.enPassantTarget?.let { h = h xor zEpFile[it.file] }
        if (state.variant == ChessVariant.THREE_CHECK) {
            h = h xor zChecks[0][state.whiteChecksGiven.coerceIn(0, 3)]
            h = h xor zChecks[1][state.blackChecksGiven.coerceIn(0, 3)]
        }
        if (state.variant == ChessVariant.CRAZYHOUSE) {
            // Mix pocket piece counts cleanly into hash
            for ((t, cnt) in state.whitePocket) {
                h = h xor ((t.ordinal.toLong() + 1L) * 0x9E3779B97F4A7C15UL.toLong() * (cnt + 1L))
            }
            for ((t, cnt) in state.blackPocket) {
                h = h xor ((t.ordinal.toLong() + 7L) * 0xBF58476D1CE4E5B9UL.toLong() * (cnt + 1L))
            }
        }
        return h
    }

    private val PIECE_VALUES = mapOf(
        PieceType.PAWN to 100,
        PieceType.KNIGHT to 320,
        PieceType.BISHOP to 330,
        PieceType.ROOK to 500,
        PieceType.QUEEN to 900,
        PieceType.KING to 20_000
    )

    // Piece-Square Tables oriented from White's perspective (index 0 = a8 ... index 63 = h1)
    private val PAWN_PST = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0,
        50, 50, 50, 50, 50, 50, 50, 50,
        10, 10, 20, 30, 30, 20, 10, 10,
        5, 5, 10, 27, 27, 10, 5, 5,
        0, 0, 0, 24, 24, 0, 0, 0,
        5, -5, -10, 0, 0, -10, -5, 5,
        5, 10, 10, -20, -20, 10, 10, 5,
        0, 0, 0, 0, 0, 0, 0, 0
    )

    private val KNIGHT_PST = intArrayOf(
        -50, -40, -30, -30, -30, -30, -40, -50,
        -40, -20, 0, 0, 0, 0, -20, -40,
        -30, 0, 10, 15, 15, 10, 0, -30,
        -30, 5, 15, 20, 20, 15, 5, -30,
        -30, 0, 15, 20, 20, 15, 0, -30,
        -30, 5, 10, 15, 15, 10, 5, -30,
        -40, -20, 0, 5, 5, 0, -20, -40,
        -50, -40, -30, -30, -30, -30, -40, -50
    )

    private val BISHOP_PST = intArrayOf(
        -20, -10, -10, -10, -10, -10, -10, -20,
        -10, 0, 0, 0, 0, 0, 0, -10,
        -10, 0, 5, 10, 10, 5, 0, -10,
        -10, 5, 5, 10, 10, 5, 5, -10,
        -10, 0, 10, 10, 10, 10, 0, -10,
        -10, 10, 10, 10, 10, 10, 10, -10,
        -10, 5, 0, 0, 0, 0, 5, -10,
        -20, -10, -10, -10, -10, -10, -10, -20
    )

    private val ROOK_PST = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0,
        5, 10, 10, 10, 10, 10, 10, 5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        0, 0, 0, 5, 5, 0, 0, 0
    )

    private val QUEEN_PST = intArrayOf(
        -20, -10, -10, -5, -5, -10, -10, -20,
        -10, 0, 0, 0, 0, 0, 0, -10,
        -10, 0, 5, 5, 5, 5, 0, -10,
        -5, 0, 5, 5, 5, 5, 0, -5,
        0, 0, 5, 5, 5, 5, 0, -5,
        -10, 5, 5, 5, 5, 5, 0, -10,
        -10, 0, 5, 0, 0, 0, 0, -10,
        -20, -10, -10, -5, -5, -10, -10, -20
    )

    private val KING_MID_PST = intArrayOf(
        -30, -40, -40, -50, -50, -40, -40, -30,
        -30, -40, -40, -50, -50, -40, -40, -30,
        -30, -40, -40, -50, -50, -40, -40, -30,
        -30, -40, -40, -50, -50, -40, -40, -30,
        -20, -30, -30, -40, -40, -30, -30, -20,
        -10, -20, -20, -20, -20, -20, -20, -10,
        20, 20, 0, 0, 0, 0, 20, 20,
        20, 30, 10, 0, 0, 10, 30, 20
    )

    private val KING_END_PST = intArrayOf(
        -50, -40, -30, -20, -20, -30, -40, -50,
        -30, -20, -10, 0, 0, -10, -20, -30,
        -30, -10, 20, 30, 30, 20, -10, -30,
        -30, -10, 30, 40, 40, 30, -10, -30,
        -30, -10, 30, 40, 40, 30, -10, -30,
        -30, -10, 20, 30, 30, 20, -10, -30,
        -30, -30, 0, 0, 0, 0, -30, -30,
        -50, -30, -30, -30, -30, -30, -30, -50
    )

    fun findBestMove(
        state: GameState,
        difficulty: AiDifficulty = AiDifficulty.INTERMEDIATE
    ): Move? {
        val legal = ChessEngine.legalMoves(state)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        // Varied opening book for Casual / Intermediate / Master in standard games
        if (difficulty != AiDifficulty.BEGINNER) {
            pickOpeningBookMove(state, legal)?.let { return it }
        }

        val effectiveDepth = when (state.variant) {
            ChessVariant.CRAZYHOUSE, ChessVariant.HORDE -> minOf(difficulty.searchDepth, 2)
            ChessVariant.SUICIDE, ChessVariant.LOSERS, ChessVariant.ATOMIC, ChessVariant.FOG_OF_WAR -> minOf(difficulty.searchDepth, 3)
            ChessVariant.CHESS960, ChessVariant.KING_OF_THE_HILL, ChessVariant.THREE_CHECK, ChessVariant.STANDARD -> difficulty.searchDepth
        }
        val effectiveQDepth = when (state.variant) {
            ChessVariant.CRAZYHOUSE, ChessVariant.HORDE, ChessVariant.SUICIDE, ChessVariant.LOSERS, ChessVariant.ATOMIC, ChessVariant.FOG_OF_WAR -> minOf(difficulty.quiescenceDepth, 2)
            ChessVariant.CHESS960, ChessVariant.KING_OF_THE_HILL, ChessVariant.THREE_CHECK, ChessVariant.STANDARD -> difficulty.quiescenceDepth
        }
        val budgetMs = when (difficulty) {
            AiDifficulty.BEGINNER -> 300L
            AiDifficulty.CASUAL -> 550L
            AiDifficulty.INTERMEDIATE -> 950L
            AiDifficulty.MASTER -> 1500L
        }
        val deadline = System.nanoTime() + budgetMs * 1_000_000L
        val ctx = SearchContext(TT_SIZE, deadline)
        val isWhite = state.turn == PieceColor.WHITE
        val startDepth = if (effectiveDepth >= 3) 2 else effectiveDepth

        var bestCompletedMove: Move? = null
        var pvMove: Move? = null

        for (currentDepth in startDepth..effectiveDepth) {
            val ordered = orderMoves(state, legal, ttMove = pvMove, killer1 = null, killer2 = null)
            val scoredMoves = mutableListOf<Pair<Move, Int>>()
            var bestRawScore = Int.MIN_VALUE + 1
            var iterBestMove: Move? = null
            val beta = Int.MAX_VALUE - 1

            for (move in ordered) {
                val next = ChessEngine.applyMove(state, move)
                val searchAlpha = if (bestRawScore == Int.MIN_VALUE + 1) {
                    Int.MIN_VALUE + 1
                } else {
                    (bestRawScore - difficulty.randomnessCentipawns - 1).coerceAtLeast(Int.MIN_VALUE + 1)
                }
                val score = if (isWhite) {
                    minimax(
                        state = next,
                        depth = currentDepth - 1,
                        qDepth = effectiveQDepth,
                        alpha = searchAlpha,
                        beta = beta,
                        maximizingWhite = false,
                        ply = 1,
                        ctx = ctx
                    )
                } else {
                    -minimax(
                        state = next,
                        depth = currentDepth - 1,
                        qDepth = effectiveQDepth,
                        alpha = -beta,
                        beta = -searchAlpha,
                        maximizingWhite = true,
                        ply = 1,
                        ctx = ctx
                    )
                }
                if (ctx.aborted && bestCompletedMove != null) break

                val isMateScore = kotlin.math.abs(score) >= MATE_SCORE - 1000
                val jitter = if (!isMateScore && difficulty.randomnessCentipawns > 0) {
                    Random.nextInt(-difficulty.randomnessCentipawns, difficulty.randomnessCentipawns + 1)
                } else {
                    0
                }
                if (score > bestRawScore) {
                    bestRawScore = score
                    iterBestMove = move
                }
                scoredMoves.add(move to (score + jitter))
            }

            if (ctx.aborted && bestCompletedMove != null) {
                break
            }
            val chosen = scoredMoves.maxByOrNull { it.second }?.first
            if (chosen != null) {
                bestCompletedMove = chosen
                pvMove = iterBestMove ?: chosen
            }
            if (kotlin.math.abs(bestRawScore) >= MATE_SCORE - 1000) {
                break
            }
        }

        return bestCompletedMove ?: legal.first()
    }

    private fun minimax(
        state: GameState,
        depth: Int,
        qDepth: Int,
        alpha: Int,
        beta: Int,
        maximizingWhite: Boolean,
        ply: Int,
        ctx: SearchContext
    ): Int {
        if (ctx.checkTime()) return evaluate(state)

        when (val st = state.status) {
            is GameStatus.Checkmate -> {
                return if (st.winner == PieceColor.WHITE) MATE_SCORE - ply else -(MATE_SCORE - ply)
            }
            is GameStatus.VariantWin -> {
                return if (st.winner == PieceColor.WHITE) MATE_SCORE - ply else -(MATE_SCORE - ply)
            }
            GameStatus.Stalemate,
            GameStatus.DrawInsufficientMaterial,
            GameStatus.DrawThreefoldRepetition,
            GameStatus.DrawFiftyMoveRule,
            GameStatus.DrawAgreement,
            GameStatus.DrawTimeoutInsufficientMaterial -> return 0
            else -> Unit
        }

        if (depth <= 0) {
            return if (qDepth > 0) {
                quiescence(state, qDepth, alpha, beta, maximizingWhite, ctx)
            } else {
                evaluate(state)
            }
        }

        val alphaOrig = alpha
        val betaOrig = beta
        var a = alpha
        var b = beta

        // Transposition Table probe
        val hash = zobristHash(state)
        val slot = (hash.toInt() and ctx.ttMask)
        var ttBestMove: Move? = null
        if (ctx.ttDepth[slot].toInt() >= 0 && ctx.ttKey[slot] == hash) {
            ttBestMove = ctx.ttMove[slot]
            if (ctx.ttDepth[slot].toInt() >= depth) {
                val ttVal = ctx.ttScore[slot]
                when (ctx.ttFlag[slot].toInt()) {
                    TT_EXACT -> return ttVal
                    TT_LOWER -> if (ttVal > a) a = ttVal
                    TT_UPPER -> if (ttVal < b) b = ttVal
                }
                if (a >= b) return ttVal
            }
        }

        val k1 = if (ply in 0 until MAX_KILLER_PLY) ctx.killer1[ply] else null
        val k2 = if (ply in 0 until MAX_KILLER_PLY) ctx.killer2[ply] else null
        val moves = orderMoves(state, ChessEngine.legalMoves(state), ttBestMove, k1, k2)
        if (moves.isEmpty()) return evaluate(state)

        var bestMove: Move? = null
        val result: Int

        if (maximizingWhite) {
            var maxEval = Int.MIN_VALUE + 1
            for (move in moves) {
                val eval = minimax(
                    ChessEngine.applyMove(state, move),
                    depth - 1,
                    qDepth,
                    a,
                    b,
                    false,
                    ply + 1,
                    ctx
                )
                if (ctx.aborted) return maxEval
                if (eval > maxEval) {
                    maxEval = eval
                    bestMove = move
                }
                if (eval > a) a = eval
                if (b <= a) {
                    if (state.pieceAt(move.to) == null && !move.isEnPassant) {
                        ctx.recordKiller(ply, move)
                    }
                    break
                }
            }
            result = maxEval
        } else {
            var minEval = Int.MAX_VALUE - 1
            for (move in moves) {
                val eval = minimax(
                    ChessEngine.applyMove(state, move),
                    depth - 1,
                    qDepth,
                    a,
                    b,
                    true,
                    ply + 1,
                    ctx
                )
                if (ctx.aborted) return minEval
                if (eval < minEval) {
                    minEval = eval
                    bestMove = move
                }
                if (eval < b) b = eval
                if (b <= a) {
                    if (state.pieceAt(move.to) == null && !move.isEnPassant) {
                        ctx.recordKiller(ply, move)
                    }
                    break
                }
            }
            result = minEval
        }

        // Store in Transposition Table (depth-preferred replacement)
        if (depth >= ctx.ttDepth[slot].toInt() || ctx.ttKey[slot] != hash) {
            ctx.ttKey[slot] = hash
            ctx.ttDepth[slot] = depth.coerceAtMost(127).toByte()
            ctx.ttScore[slot] = result
            ctx.ttMove[slot] = bestMove
            ctx.ttFlag[slot] = when {
                result <= alphaOrig -> TT_UPPER.toByte()
                result >= betaOrig -> TT_LOWER.toByte()
                else -> TT_EXACT.toByte()
            }
        }
        return result
    }

    private fun quiescence(
        state: GameState,
        qDepth: Int,
        alpha: Int,
        beta: Int,
        maximizingWhite: Boolean,
        ctx: SearchContext
    ): Int {
        val standPat = evaluate(state)
        if (qDepth <= 0 || state.status.isGameOver || ctx.checkTime()) return standPat

        var a = alpha
        var b = beta

        if (maximizingWhite) {
            if (standPat >= b) return standPat
            if (standPat > a) a = standPat
        } else {
            if (standPat <= a) return standPat
            if (standPat < b) b = standPat
        }

        val tacticalMoves = orderMoves(
            state,
            ChessEngine.legalMoves(state).filter { move ->
                state.pieceAt(move.to) != null || move.isEnPassant || move.promotion != null
            }
        )

        if (maximizingWhite) {
            var best = standPat
            for (move in tacticalMoves) {
                val score = quiescence(
                    ChessEngine.applyMove(state, move),
                    qDepth - 1,
                    a,
                    b,
                    false,
                    ctx
                )
                if (ctx.aborted) return best
                if (score > best) best = score
                if (score > a) a = score
                if (a >= b) break
            }
            return best
        } else {
            var best = standPat
            for (move in tacticalMoves) {
                val score = quiescence(
                    ChessEngine.applyMove(state, move),
                    qDepth - 1,
                    a,
                    b,
                    true,
                    ctx
                )
                if (ctx.aborted) return best
                if (score < best) best = score
                if (score < b) b = score
                if (a >= b) break
            }
            return best
        }
    }

    private fun orderMoves(
        state: GameState,
        moves: List<Move>,
        ttMove: Move? = null,
        killer1: Move? = null,
        killer2: Move? = null
    ): List<Move> {
        return moves.sortedByDescending { move ->
            if (ttMove != null && move == ttMove) return@sortedByDescending 100_000
            var score = 0
            if (move.dropPiece != null) {
                val centerBonus = if (move.to.rank in 2..5 && move.to.file in 2..5) 45 else 15
                score += (PIECE_VALUES[move.dropPiece] ?: 100) / 3 + centerBonus
            } else {
                val attacker = state.pieceAt(move.from)
                val victim = state.pieceAt(move.to)
                if (victim != null) {
                    score += 10 * (PIECE_VALUES[victim.type] ?: 0) - (PIECE_VALUES[attacker?.type] ?: 0) + 10_000
                } else if (move.isEnPassant) {
                    score += 10_900
                } else {
                    if (killer1 != null && move == killer1) score += 8_000
                    else if (killer2 != null && move == killer2) score += 7_000
                }
                if (move.promotion != null) {
                    score += (PIECE_VALUES[move.promotion] ?: 0) + 9_000
                }
                if (move.isCastleKingside || move.isCastleQueenside) {
                    score += 60
                }
            }
            score
        }
    }

    /**
     * Static board evaluation in centipawns from White's perspective.
     */
    fun evaluate(state: GameState): Int {
        if (state.variant == ChessVariant.SUICIDE || state.variant == ChessVariant.LOSERS) {
            // In Suicide & Losers Chess, having fewer pieces is strongly advantageous
            var score = 0
            for (p in state.board) {
                if (p == null) continue
                if (state.variant == ChessVariant.LOSERS && p.type == PieceType.KING) continue
                val weight = when (p.type) {
                    PieceType.PAWN -> 120
                    PieceType.KNIGHT -> 200
                    PieceType.BISHOP -> 220
                    PieceType.ROOK -> 260
                    PieceType.QUEEN -> 320
                    PieceType.KING -> 180
                }
                if (p.color == PieceColor.WHITE) score -= weight else score += weight
            }
            return score
        }

        var nonPawnMaterial = 0
        for (p in state.board) {
            if (p != null && p.type != PieceType.PAWN && p.type != PieceType.KING) {
                nonPawnMaterial += PIECE_VALUES[p.type] ?: 0
            }
        }
        val isEndgame = nonPawnMaterial <= 2600

        var score = 0
        for (idx in 0 until 64) {
            val p = state.board[idx] ?: continue
            val rank = idx / 8
            val file = idx % 8
            val pstIndex = if (p.color == PieceColor.WHITE) {
                (7 - rank) * 8 + file
            } else {
                rank * 8 + file
            }
            val base = PIECE_VALUES[p.type] ?: 0
            val positional = when (p.type) {
                PieceType.PAWN -> PAWN_PST[pstIndex]
                PieceType.KNIGHT -> KNIGHT_PST[pstIndex]
                PieceType.BISHOP -> BISHOP_PST[pstIndex]
                PieceType.ROOK -> ROOK_PST[pstIndex]
                PieceType.QUEEN -> QUEEN_PST[pstIndex]
                PieceType.KING -> if (isEndgame) KING_END_PST[pstIndex] else KING_MID_PST[pstIndex]
            }
            val total = base + positional
            if (p.color == PieceColor.WHITE) score += total else score -= total
        }

        if (state.variant == ChessVariant.CRAZYHOUSE) {
            for ((type, count) in state.whitePocket) {
                score += ((PIECE_VALUES[type] ?: 100) * 11 / 10) * count
            }
            for ((type, count) in state.blackPocket) {
                score -= ((PIECE_VALUES[type] ?: 100) * 11 / 10) * count
            }
        }
        if (state.variant == ChessVariant.KING_OF_THE_HILL) {
            val wk = ChessEngine.findKing(state.board, PieceColor.WHITE)
            if (wk != null) {
                val dist = kotlin.math.min(kotlin.math.abs(wk.rank - 3), kotlin.math.abs(wk.rank - 4)) +
                    kotlin.math.min(kotlin.math.abs(wk.file - 3), kotlin.math.abs(wk.file - 4))
                score += (6 - dist) * 55
            }
            val bk = ChessEngine.findKing(state.board, PieceColor.BLACK)
            if (bk != null) {
                val dist = kotlin.math.min(kotlin.math.abs(bk.rank - 3), kotlin.math.abs(bk.rank - 4)) +
                    kotlin.math.min(kotlin.math.abs(bk.file - 3), kotlin.math.abs(bk.file - 4))
                score -= (6 - dist) * 55
            }
        }
        if (state.variant == ChessVariant.THREE_CHECK) {
            score += (state.whiteChecksGiven - state.blackChecksGiven) * 180
        }
        return score
    }

    /**
     * Classifies a played move relative to the engine's best move from [beforeState].
     * Uses a fast shallow alpha-beta pass so every move can be rated live in the background.
     */
    fun rateMove(
        beforeState: GameState,
        afterState: GameState,
        playedMove: Move
    ): MoveRating {
        val mover = beforeState.turn
        val moverSign = if (mover == PieceColor.WHITE) 1 else -1

        // Immediate winning checkmate or variant victory
        val statusAfter = afterState.status
        if ((statusAfter is GameStatus.Checkmate && statusAfter.winner == mover) ||
            (statusAfter is GameStatus.VariantWin && statusAfter.winner == mover)
        ) {
            val isQuietFinish = beforeState.board[playedMove.to.index] == null && !playedMove.isEnPassant
            return if (isQuietFinish && beforeState.history.size >= 6) MoveRating.BRILLIANT else MoveRating.BEST
        }

        val legal = ChessEngine.legalMoves(beforeState)
        if (legal.size <= 1) return MoveRating.BEST

        val searchDepth = when (beforeState.variant) {
            ChessVariant.CRAZYHOUSE, ChessVariant.HORDE -> 0
            else -> 1
        }
        val qDepth = when (beforeState.variant) {
            ChessVariant.CRAZYHOUSE, ChessVariant.HORDE -> 0
            else -> 1
        }

        val ratingCtx = SearchContext(RATING_TT_SIZE)
        fun scoreAfterState(next: GameState): Int {
            val rawWhite = minimax(
                state = next,
                depth = searchDepth,
                qDepth = qDepth,
                alpha = -MATE_SCORE,
                beta = MATE_SCORE,
                maximizingWhite = next.turn == PieceColor.WHITE,
                ply = 1,
                ctx = ratingCtx
            )
            return rawWhite * moverSign
        }

        val playedScore = scoreAfterState(afterState)
        val candidates = orderMoves(beforeState, legal).take(24)

        var bestScore = playedScore
        var secondBestScore = Int.MIN_VALUE / 2
        for (cand in candidates) {
            val score = if (cand == playedMove) {
                playedScore
            } else {
                scoreAfterState(ChessEngine.applyMove(beforeState, cand))
            }
            if (score > bestScore) {
                secondBestScore = bestScore
                bestScore = score
            } else if (cand != playedMove && score > secondBestScore) {
                secondBestScore = score
            }
        }

        val cpLoss = (bestScore - playedScore).coerceAtLeast(0)
        if (cpLoss <= 15) {
            // Check for tactical sacrifice that still maintains a strong winning edge
            val moverMatBefore = materialCountFor(beforeState.board, mover)
            val moverMatAfter = materialCountFor(afterState.board, mover)
            val movedPieceVal = PIECE_VALUES[beforeState.board[playedMove.from.index]?.type] ?: 0
            val attackedAfter = ChessEngine.isSquareAttacked(afterState.board, playedMove.to, mover.opposite())
            val isSacrifice = (moverMatAfter < moverMatBefore || (attackedAfter && movedPieceVal >= 300)) &&
                playedScore >= 160 &&
                (bestScore - secondBestScore) >= 90
            return when {
                isSacrifice -> MoveRating.BRILLIANT
                secondBestScore > Int.MIN_VALUE / 4 && (bestScore - secondBestScore) >= 130 -> MoveRating.GREAT
                else -> MoveRating.BEST
            }
        }
        return when {
            cpLoss <= 45 -> MoveRating.GOOD
            cpLoss <= 110 -> MoveRating.INACCURACY
            cpLoss <= 240 -> MoveRating.MISTAKE
            else -> MoveRating.BLUNDER
        }
    }

    private fun materialCountFor(board: List<Piece?>, color: PieceColor): Int {
        var total = 0
        for (p in board) {
            if (p != null && p.color == color && p.type != PieceType.KING) {
                total += PIECE_VALUES[p.type] ?: 0
            }
        }
        return total
    }
}

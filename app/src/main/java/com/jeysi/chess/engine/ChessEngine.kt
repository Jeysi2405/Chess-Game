package com.jeysi.chess.engine

object ChessEngine {

    const val INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
    const val HORDE_FEN = "rnbqkbnr/pppppppp/8/1PP2PP1/PPPPPPPP/PPPPPPPP/PPPPPPPP/PPPPPPPP w kq - 0 1"

    private val KNIGHT_OFFSETS = arrayOf(
        intArrayOf(-2, -1), intArrayOf(-2, 1),
        intArrayOf(-1, -2), intArrayOf(-1, 2),
        intArrayOf(1, -2), intArrayOf(1, 2),
        intArrayOf(2, -1), intArrayOf(2, 1)
    )

    private val KING_OFFSETS = arrayOf(
        intArrayOf(-1, -1), intArrayOf(-1, 0), intArrayOf(-1, 1),
        intArrayOf(0, -1), intArrayOf(0, 1),
        intArrayOf(1, -1), intArrayOf(1, 0), intArrayOf(1, 1)
    )

    private val BISHOP_DIRS = arrayOf(
        intArrayOf(-1, -1), intArrayOf(-1, 1),
        intArrayOf(1, -1), intArrayOf(1, 1)
    )

    private val ROOK_DIRS = arrayOf(
        intArrayOf(-1, 0), intArrayOf(1, 0),
        intArrayOf(0, -1), intArrayOf(0, 1)
    )

    private val QUEEN_DIRS = BISHOP_DIRS + ROOK_DIRS

    fun initialState(variant: ChessVariant = ChessVariant.STANDARD): GameState = when (variant) {
        ChessVariant.CHESS960 -> generateChess960State()
        ChessVariant.HORDE -> fromFen(HORDE_FEN, ChessVariant.HORDE)
        else -> fromFen(INITIAL_FEN, variant)
    }

    fun generateChess960State(rng: kotlin.random.Random = kotlin.random.Random.Default): GameState {
        val backRank = arrayOfNulls<PieceType>(8)
        val lightFiles = listOf(1, 3, 5, 7)
        val darkFiles = listOf(0, 2, 4, 6)
        backRank[lightFiles.random(rng)] = PieceType.BISHOP
        backRank[darkFiles.random(rng)] = PieceType.BISHOP

        val empty1 = (0..7).filter { backRank[it] == null }
        backRank[empty1.random(rng)] = PieceType.QUEEN

        val empty2 = (0..7).filter { backRank[it] == null }.toMutableList()
        val n1 = empty2.random(rng)
        backRank[n1] = PieceType.KNIGHT
        empty2.remove(n1)
        val n2 = empty2.random(rng)
        backRank[n2] = PieceType.KNIGHT
        empty2.remove(n2)

        empty2.sort()
        val qRookFile = empty2[0]
        val kingFile = empty2[1]
        val kRookFile = empty2[2]
        backRank[qRookFile] = PieceType.ROOK
        backRank[kingFile] = PieceType.KING
        backRank[kRookFile] = PieceType.ROOK

        val board = MutableList<Piece?>(64) { null }
        for (file in 0..7) {
            val type = backRank[file] ?: PieceType.PAWN
            board[0 * 8 + file] = Piece(type, PieceColor.WHITE)
            board[1 * 8 + file] = Piece(PieceType.PAWN, PieceColor.WHITE)
            board[6 * 8 + file] = Piece(PieceType.PAWN, PieceColor.BLACK)
            board[7 * 8 + file] = Piece(type, PieceColor.BLACK)
        }

        val rights = CastleRights(
            whiteKingside = true,
            whiteQueenside = true,
            blackKingside = true,
            blackQueenside = true,
            whiteKingsideRookFile = kRookFile,
            whiteQueensideRookFile = qRookFile,
            blackKingsideRookFile = kRookFile,
            blackQueensideRookFile = qRookFile
        )
        val base = GameState(
            board = board,
            turn = PieceColor.WHITE,
            castleRights = rights,
            variant = ChessVariant.CHESS960
        )
        val key = positionKey(base)
        return base.copy(positionCounts = mapOf(key to 1), status = GameStatus.InProgress)
    }

    fun fromFen(fen: String, variant: ChessVariant = ChessVariant.STANDARD): GameState {
        val parts = fen.trim().split(Regex("\\s+"))
        require(parts.size >= 4) { "Invalid FEN: $fen" }

        val board = MutableList<Piece?>(64) { null }
        val ranks = parts[0].split("/")
        require(ranks.size == 8) { "Invalid FEN board: ${parts[0]}" }

        for (rIndex in 0 until 8) {
            val rank = 7 - rIndex
            var file = 0
            for (ch in ranks[rIndex]) {
                if (ch.isDigit()) {
                    file += ch - '0'
                } else {
                    val type = PieceType.fromFenChar(ch)
                        ?: throw IllegalArgumentException("Unknown FEN piece '$ch'")
                    val color = if (ch.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
                    require(file in 0..7) { "FEN rank overflow" }
                    board[rank * 8 + file] = Piece(type, color)
                    file++
                }
            }
        }

        val turn = if (parts[1] == "b") PieceColor.BLACK else PieceColor.WHITE
        val castleRights = if (variant == ChessVariant.SUICIDE) {
            CastleRights(false, false, false, false)
        } else {
            CastleRights.fromFen(parts[2])
        }
        val epTarget = if (parts[3] == "-") null else Square.fromAlgebraic(parts[3])
        val halfMove = parts.getOrNull(4)?.toIntOrNull() ?: 0
        val fullMove = parts.getOrNull(5)?.toIntOrNull() ?: 1

        val baseState = GameState(
            board = board,
            turn = turn,
            castleRights = castleRights,
            enPassantTarget = epTarget,
            halfMoveClock = halfMove,
            fullMoveNumber = fullMove,
            variant = variant
        )
        val key = positionKey(baseState)
        val withCounts = baseState.copy(positionCounts = mapOf(key to 1))
        return withCounts.copy(status = evaluateStatus(withCounts))
    }

    fun toFen(state: GameState): String {
        val sb = StringBuilder()
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = state.board[rank * 8 + file]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.toFenChar())
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        sb.append(' ')
        sb.append(if (state.turn == PieceColor.WHITE) 'w' else 'b')
        sb.append(' ')
        sb.append(state.castleRights.toFen())
        sb.append(' ')
        sb.append(state.enPassantTarget?.toAlgebraic() ?: "-")
        sb.append(' ')
        sb.append(state.halfMoveClock)
        sb.append(' ')
        sb.append(state.fullMoveNumber)
        return sb.toString()
    }

    fun positionKey(state: GameState): String {
        val sb = StringBuilder(80)
        for (i in 0 until 64) {
            val p = state.board[i]
            sb.append(p?.toFenChar() ?: '.')
        }
        sb.append(if (state.turn == PieceColor.WHITE) 'w' else 'b')
        sb.append(state.castleRights.toFen())
        // Only include en passant square if an enemy pawn can actually capture it
        val ep = state.enPassantTarget
        if (ep != null && canAnyPawnCaptureEnPassant(state.board, ep, state.turn)) {
            sb.append(ep.toAlgebraic())
        } else {
            sb.append('-')
        }
        if (state.variant == ChessVariant.CRAZYHOUSE) {
            sb.append('|')
            for (t in PieceType.pocketOrder) {
                sb.append(state.whitePocket[t] ?: 0)
            }
            sb.append('/')
            for (t in PieceType.pocketOrder) {
                sb.append(state.blackPocket[t] ?: 0)
            }
        }
        return sb.toString()
    }

    private fun canAnyPawnCaptureEnPassant(
        board: List<Piece?>,
        ep: Square,
        mover: PieceColor
    ): Boolean {
        val sourceRank = if (mover == PieceColor.WHITE) ep.rank - 1 else ep.rank + 1
        if (sourceRank !in 0..7) return false
        for (df in intArrayOf(-1, 1)) {
            val f = ep.file + df
            if (f in 0..7) {
                val p = board[sourceRank * 8 + f]
                if (p?.color == mover && p.type == PieceType.PAWN) return true
            }
        }
        return false
    }

    fun findKing(board: List<Piece?>, color: PieceColor): Square? {
        for (i in 0 until 64) {
            val p = board[i]
            if (p != null && p.color == color && p.type == PieceType.KING) {
                return Square.fromIndex(i)
            }
        }
        return null
    }

    fun isInCheck(board: List<Piece?>, color: PieceColor): Boolean {
        val kingSq = findKing(board, color) ?: return false
        return isSquareAttacked(board, kingSq, color.opposite())
    }

    fun isSquareAttacked(board: List<Piece?>, target: Square, byColor: PieceColor): Boolean {
        // Pawn attacks
        val pawnAttackFromRank = if (byColor == PieceColor.WHITE) target.rank - 1 else target.rank + 1
        if (pawnAttackFromRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val f = target.file + df
                if (f in 0..7) {
                    val p = board[pawnAttackFromRank * 8 + f]
                    if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // Knight attacks
        for (o in KNIGHT_OFFSETS) {
            val r = target.rank + o[0]
            val f = target.file + o[1]
            if (r in 0..7 && f in 0..7) {
                val p = board[r * 8 + f]
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // King attacks
        for (o in KING_OFFSETS) {
            val r = target.rank + o[0]
            val f = target.file + o[1]
            if (r in 0..7 && f in 0..7) {
                val p = board[r * 8 + f]
                if (p != null && p.color == byColor && p.type == PieceType.KING) return true
            }
        }

        // Diagonal sliders (Bishop / Queen)
        for (d in BISHOP_DIRS) {
            var r = target.rank + d[0]
            var f = target.file + d[1]
            while (r in 0..7 && f in 0..7) {
                val p = board[r * 8 + f]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += d[0]
                f += d[1]
            }
        }

        // Orthogonal sliders (Rook / Queen)
        for (d in ROOK_DIRS) {
            var r = target.rank + d[0]
            var f = target.file + d[1]
            while (r in 0..7 && f in 0..7) {
                val p = board[r * 8 + f]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += d[0]
                f += d[1]
            }
        }

        return false
    }

    fun legalMoves(state: GameState): List<Move> {
        if (state.status.isGameOver) return emptyList()
        return generateLegalMovesInternal(state)
    }

    private fun areKingsAdjacent(board: List<Piece?>): Boolean {
        val wk = findKing(board, PieceColor.WHITE) ?: return false
        val bk = findKing(board, PieceColor.BLACK) ?: return false
        return kotlin.math.abs(wk.rank - bk.rank) <= 1 && kotlin.math.abs(wk.file - bk.file) <= 1
    }

    private fun isMoveLegalForVariant(state: GameState, move: Move, nextBoard: List<Piece?>): Boolean {
        return when (state.variant) {
            ChessVariant.SUICIDE, ChessVariant.FOG_OF_WAR -> true
            ChessVariant.ATOMIC -> {
                val ownKing = findKing(nextBoard, state.turn) ?: return false
                val enemyKing = findKing(nextBoard, state.turn.opposite()) ?: return true
                if (kotlin.math.abs(ownKing.rank - enemyKing.rank) <= 1 &&
                    kotlin.math.abs(ownKing.file - enemyKing.file) <= 1
                ) {
                    true
                } else {
                    !isSquareAttacked(nextBoard, ownKing, state.turn.opposite())
                }
            }
            ChessVariant.HORDE -> {
                if (state.turn == PieceColor.WHITE) true else !isInCheck(nextBoard, PieceColor.BLACK)
            }
            else -> !isInCheck(nextBoard, state.turn)
        }
    }

    fun visibleSquaresFor(state: GameState, viewerColor: PieceColor): Set<Int> {
        val visible = mutableSetOf<Int>()
        val probeState = state.copy(turn = viewerColor, status = GameStatus.InProgress)
        for (i in 0 until 64) {
            val p = state.board[i] ?: continue
            if (p.color != viewerColor) continue
            visible.add(i)
            val sq = Square.fromIndex(i)
            val pseudo = mutableListOf<Move>()
            generatePseudoMovesForSquare(probeState, sq, p, pseudo)
            for (m in pseudo) {
                visible.add(m.to.index)
            }
            if (p.type == PieceType.PAWN) {
                val dir = if (viewerColor == PieceColor.WHITE) 1 else -1
                val nr = sq.rank + dir
                if (nr in 0..7) {
                    if (sq.file - 1 >= 0) visible.add(nr * 8 + sq.file - 1)
                    if (sq.file + 1 <= 7) visible.add(nr * 8 + sq.file + 1)
                }
            }
        }
        return visible
    }

    fun legalMovesFrom(state: GameState, square: Square): List<Move> {
        if (state.status.isGameOver) return emptyList()
        if (state.variant == ChessVariant.SUICIDE || state.variant == ChessVariant.LOSERS) {
            return generateLegalMovesInternal(state).filter { !it.isDrop && it.from == square }
        }
        val piece = state.pieceAt(square) ?: return emptyList()
        if (piece.color != state.turn) return emptyList()
        val pseudo = mutableListOf<Move>()
        generatePseudoMovesForSquare(state, square, piece, pseudo)
        return pseudo.filter { move ->
            val nextBoard = applyMoveToBoard(state.board, move, state.turn, state.castleRights, state.variant)
            isMoveLegalForVariant(state, move, nextBoard)
        }
    }

    fun legalDropMoves(state: GameState, pieceType: PieceType): List<Move> {
        if (state.status.isGameOver || state.variant != ChessVariant.CRAZYHOUSE) return emptyList()
        val count = state.pocketFor(state.turn)[pieceType] ?: 0
        if (count <= 0) return emptyList()
        val result = mutableListOf<Move>()
        for (i in 0 until 64) {
            if (state.board[i] != null) continue
            val sq = Square.fromIndex(i)
            if (pieceType == PieceType.PAWN && (sq.rank == 0 || sq.rank == 7)) continue
            val move = Move(from = sq, to = sq, dropPiece = pieceType)
            val nextBoard = applyMoveToBoard(state.board, move, state.turn, state.castleRights)
            if (!isInCheck(nextBoard, state.turn)) {
                result.add(move)
            }
        }
        return result
    }

    private fun generateLegalMovesInternal(state: GameState): List<Move> {
        val pseudo = mutableListOf<Move>()
        for (i in 0 until 64) {
            val piece = state.board[i] ?: continue
            if (piece.color != state.turn) continue
            generatePseudoMovesForSquare(state, Square.fromIndex(i), piece, pseudo)
        }

        if (state.variant == ChessVariant.SUICIDE) {
            val captures = pseudo.filter { move ->
                state.board[move.to.index] != null || move.isEnPassant
            }
            return if (captures.isNotEmpty()) captures else pseudo
        }

        val legal = pseudo.filter { move ->
            val nextBoard = applyMoveToBoard(state.board, move, state.turn, state.castleRights, state.variant)
            isMoveLegalForVariant(state, move, nextBoard)
        }.toMutableList()

        if (state.variant == ChessVariant.LOSERS) {
            val captures = legal.filter { move ->
                state.board[move.to.index] != null || move.isEnPassant
            }
            return if (captures.isNotEmpty()) captures else legal
        }

        if (state.variant == ChessVariant.CRAZYHOUSE) {
            val pocket = state.pocketFor(state.turn)
            for (pieceType in PieceType.pocketOrder) {
                if ((pocket[pieceType] ?: 0) <= 0) continue
                for (i in 0 until 64) {
                    if (state.board[i] != null) continue
                    val sq = Square.fromIndex(i)
                    if (pieceType == PieceType.PAWN && (sq.rank == 0 || sq.rank == 7)) continue
                    val move = Move(from = sq, to = sq, dropPiece = pieceType)
                    val nextBoard = applyMoveToBoard(state.board, move, state.turn, state.castleRights)
                    if (!isInCheck(nextBoard, state.turn)) {
                        legal.add(move)
                    }
                }
            }
        }
        return legal
    }

    private fun generatePseudoMovesForSquare(
        state: GameState,
        from: Square,
        piece: Piece,
        out: MutableList<Move>
    ) {
        val board = state.board
        val color = piece.color
        val enemy = color.opposite()

        when (piece.type) {
            PieceType.PAWN -> {
                val dir = if (color == PieceColor.WHITE) 1 else -1
                val startRank = if (color == PieceColor.WHITE) 1 else 6
                val promoRank = if (color == PieceColor.WHITE) 7 else 0

                val oneAheadRank = from.rank + dir
                if (oneAheadRank in 0..7 && board[oneAheadRank * 8 + from.file] == null) {
                    val to = Square(oneAheadRank, from.file)
                    addPawnMove(state.variant, from, to, promoRank, out)

                    val twoAheadRank = from.rank + 2 * dir
                    val canDoublePush = from.rank == startRank ||
                        (state.variant == ChessVariant.HORDE && color == PieceColor.WHITE && from.rank == 0)
                    if (canDoublePush && twoAheadRank in 0..7 && board[twoAheadRank * 8 + from.file] == null) {
                        out.add(Move(from, Square(twoAheadRank, from.file)))
                    }
                }

                for (df in intArrayOf(-1, 1)) {
                    val f = from.file + df
                    if (oneAheadRank in 0..7 && f in 0..7) {
                        val to = Square(oneAheadRank, f)
                        val target = board[to.index]
                        if (target != null && target.color == enemy) {
                            addPawnMove(state.variant, from, to, promoRank, out)
                        } else if (state.enPassantTarget == to) {
                            out.add(Move(from, to, isEnPassant = true))
                        }
                    }
                }
            }

            PieceType.KNIGHT -> {
                for (o in KNIGHT_OFFSETS) {
                    val r = from.rank + o[0]
                    val f = from.file + o[1]
                    if (r in 0..7 && f in 0..7) {
                        val target = board[r * 8 + f]
                        if (target == null || target.color == enemy) {
                            out.add(Move(from, Square(r, f)))
                        }
                    }
                }
            }

            PieceType.BISHOP -> addSlidingMoves(board, from, color, BISHOP_DIRS, out)
            PieceType.ROOK -> addSlidingMoves(board, from, color, ROOK_DIRS, out)
            PieceType.QUEEN -> addSlidingMoves(board, from, color, QUEEN_DIRS, out)

            PieceType.KING -> {
                for (o in KING_OFFSETS) {
                    val r = from.rank + o[0]
                    val f = from.file + o[1]
                    if (r in 0..7 && f in 0..7) {
                        val target = board[r * 8 + f]
                        if (target == null || target.color == enemy) {
                            out.add(Move(from, Square(r, f)))
                        }
                    }
                }
                if (state.variant != ChessVariant.SUICIDE) {
                    generateCastlingMoves(state, from, color, out)
                }
            }
        }
    }

    private fun addPawnMove(variant: ChessVariant, from: Square, to: Square, promoRank: Int, out: MutableList<Move>) {
        if (to.rank == promoRank) {
            val choices = if (variant == ChessVariant.SUICIDE) {
                PieceType.suicidePromotionChoices
            } else {
                PieceType.promotionChoices
            }
            for (promo in choices) {
                out.add(Move(from, to, promotion = promo))
            }
        } else {
            out.add(Move(from, to))
        }
    }

    private fun addSlidingMoves(
        board: List<Piece?>,
        from: Square,
        color: PieceColor,
        dirs: Array<IntArray>,
        out: MutableList<Move>
    ) {
        for (d in dirs) {
            var r = from.rank + d[0]
            var f = from.file + d[1]
            while (r in 0..7 && f in 0..7) {
                val target = board[r * 8 + f]
                if (target == null) {
                    out.add(Move(from, Square(r, f)))
                } else {
                    if (target.color != color) {
                        out.add(Move(from, Square(r, f)))
                    }
                    break
                }
                r += d[0]
                f += d[1]
            }
        }
    }

    private fun generateCastlingMoves(
        state: GameState,
        from: Square,
        color: PieceColor,
        out: MutableList<Move>
    ) {
        val board = state.board
        val enemy = color.opposite()
        val homeRank = if (color == PieceColor.WHITE) 0 else 7
        if (from.rank != homeRank) return
        if (state.variant != ChessVariant.CHESS960 && from.file != 4) return
        if (isSquareAttacked(board, from, enemy)) return

        val canKingside = if (color == PieceColor.WHITE) {
            state.castleRights.whiteKingside
        } else {
            state.castleRights.blackKingside
        }
        val kRookFile = if (color == PieceColor.WHITE) {
            state.castleRights.whiteKingsideRookFile
        } else {
            state.castleRights.blackKingsideRookFile
        }
        if (canKingside && canCastleSide(board, homeRank, from.file, kRookFile, kingDestFile = 6, rookDestFile = 5, color, enemy)) {
            out.add(Move(from, Square(homeRank, 6), isCastleKingside = true))
        }

        val canQueenside = if (color == PieceColor.WHITE) {
            state.castleRights.whiteQueenside
        } else {
            state.castleRights.blackQueenside
        }
        val qRookFile = if (color == PieceColor.WHITE) {
            state.castleRights.whiteQueensideRookFile
        } else {
            state.castleRights.blackQueensideRookFile
        }
        if (canQueenside && canCastleSide(board, homeRank, from.file, qRookFile, kingDestFile = 2, rookDestFile = 3, color, enemy)) {
            out.add(Move(from, Square(homeRank, 2), isCastleQueenside = true))
        }
    }

    private fun canCastleSide(
        board: List<Piece?>,
        rank: Int,
        kingFile: Int,
        rookFile: Int,
        kingDestFile: Int,
        rookDestFile: Int,
        color: PieceColor,
        enemy: PieceColor
    ): Boolean {
        val rook = board[rank * 8 + rookFile]
        if (rook?.type != PieceType.ROOK || rook.color != color) return false

        val minClear = minOf(kingFile, rookFile, kingDestFile, rookDestFile)
        val maxClear = maxOf(kingFile, rookFile, kingDestFile, rookDestFile)
        for (f in minClear..maxClear) {
            if (f == kingFile || f == rookFile) continue
            if (board[rank * 8 + f] != null) return false
        }

        val minKing = minOf(kingFile, kingDestFile)
        val maxKing = maxOf(kingFile, kingDestFile)
        for (f in minKing..maxKing) {
            if (isSquareAttacked(board, Square(rank, f), enemy)) return false
        }
        return true
    }

    internal fun applyMoveToBoard(
        board: List<Piece?>,
        move: Move,
        color: PieceColor,
        castleRights: CastleRights = CastleRights(),
        variant: ChessVariant = ChessVariant.STANDARD
    ): List<Piece?> {
        val next = board.toMutableList()
        if (move.dropPiece != null) {
            next[move.to.index] = Piece(move.dropPiece, color)
            return next
        }
        val movingPiece = next[move.from.index] ?: return next

        if (move.isCastleKingside || move.isCastleQueenside) {
            val rank = move.from.rank
            val rookFromFile = when {
                move.isCastleKingside && color == PieceColor.WHITE -> castleRights.whiteKingsideRookFile
                move.isCastleQueenside && color == PieceColor.WHITE -> castleRights.whiteQueensideRookFile
                move.isCastleKingside -> castleRights.blackKingsideRookFile
                else -> castleRights.blackQueensideRookFile
            }
            val rookToFile = if (move.isCastleKingside) 5 else 3
            val kingToFile = if (move.isCastleKingside) 6 else 2
            val rookPiece = next[rank * 8 + rookFromFile] ?: Piece(PieceType.ROOK, color)
            next[move.from.index] = null
            next[rank * 8 + rookFromFile] = null
            next[rank * 8 + kingToFile] = movingPiece
            next[rank * 8 + rookToFile] = rookPiece
            return next
        }

        val isCapture = move.isEnPassant || next[move.to.index] != null
        next[move.from.index] = null

        if (move.isEnPassant) {
            val capturedRank = if (color == PieceColor.WHITE) move.to.rank - 1 else move.to.rank + 1
            next[capturedRank * 8 + move.to.file] = null
        }

        val placedPiece = if (move.promotion != null) {
            Piece(move.promotion, color)
        } else {
            movingPiece
        }
        next[move.to.index] = placedPiece

        if (variant == ChessVariant.ATOMIC && isCapture) {
            next[move.to.index] = null
            for (dr in -1..1) {
                for (df in -1..1) {
                    if (dr == 0 && df == 0) continue
                    val nr = move.to.rank + dr
                    val nf = move.to.file + df
                    if (nr in 0..7 && nf in 0..7) {
                        val adj = next[nr * 8 + nf]
                        if (adj != null && adj.type != PieceType.PAWN) {
                            next[nr * 8 + nf] = null
                        }
                    }
                }
            }
        }
        return next
    }

    /**
     * Resolves a user/network move against the current legal move list and applies it.
     * Returns null if the move is illegal.
     */
    fun tryMakeMove(
        state: GameState,
        from: Square,
        to: Square,
        promotion: PieceType? = null
    ): GameState? {
        val candidates = legalMovesFrom(state, from).filter { it.to == to }
        if (candidates.isEmpty()) return null
        val chosen = if (promotion != null) {
            candidates.firstOrNull { it.promotion == promotion }
        } else {
            candidates.firstOrNull { it.promotion == null }
                ?: candidates.firstOrNull { it.promotion == PieceType.QUEEN }
        } ?: return null
        return applyMove(state, chosen)
    }

    fun tryMakeDrop(
        state: GameState,
        pieceType: PieceType,
        to: Square
    ): GameState? {
        val dropMove = legalDropMoves(state, pieceType).firstOrNull { it.to == to } ?: return null
        return applyMove(state, dropMove)
    }

    fun applyMove(state: GameState, move: Move): GameState {
        val movingPiece = if (move.dropPiece != null) {
            Piece(move.dropPiece, state.turn)
        } else {
            state.pieceAt(move.from)
                ?: throw IllegalArgumentException("No piece at ${move.from.toAlgebraic()}")
        }
        val allLegalBefore = generateLegalMovesInternal(state)
        require(move in allLegalBefore) { "Illegal move: ${move.toUci()}" }

        val capturedIndex = when {
            move.isDrop -> -1
            move.isEnPassant -> {
                val capRank = if (state.turn == PieceColor.WHITE) move.to.rank - 1 else move.to.rank + 1
                capRank * 8 + move.to.file
            }
            else -> move.to.index
        }
        val capturedPiece = if (capturedIndex in 0..63) state.board[capturedIndex] else null

        val nextBoard = applyMoveToBoard(state.board, move, state.turn, state.castleRights, state.variant)
        val nextTurn = state.turn.opposite()
        val nextCastleRights = if (state.variant == ChessVariant.SUICIDE || move.isDrop) {
            state.castleRights
        } else {
            updateCastleRights(state.castleRights, move, movingPiece)
        }
        val nextEnPassant = if (
            !move.isDrop &&
            movingPiece.type == PieceType.PAWN &&
            kotlin.math.abs(move.to.rank - move.from.rank) == 2
        ) {
            Square((move.from.rank + move.to.rank) / 2, move.from.file)
        } else {
            null
        }

        // Update Crazyhouse pockets & promoted piece tracking
        var nextWhitePocket = state.whitePocket
        var nextBlackPocket = state.blackPocket
        var nextPromoted = state.promotedSquares

        if (state.variant == ChessVariant.CRAZYHOUSE) {
            val wPocket = state.whitePocket.toMutableMap()
            val bPocket = state.blackPocket.toMutableMap()
            val promoted = state.promotedSquares.toMutableSet()

            if (move.dropPiece != null) {
                val map = if (state.turn == PieceColor.WHITE) wPocket else bPocket
                val remaining = (map[move.dropPiece] ?: 0) - 1
                if (remaining > 0) map[move.dropPiece] = remaining else map.remove(move.dropPiece)
            } else {
                val wasPromoted = promoted.remove(move.from.index)
                if (capturedPiece != null) {
                    val capturedWasPromoted = promoted.remove(capturedIndex)
                    val pocketType = if (capturedWasPromoted) PieceType.PAWN else capturedPiece.type
                    if (pocketType != PieceType.KING) {
                        val map = if (state.turn == PieceColor.WHITE) wPocket else bPocket
                        map[pocketType] = (map[pocketType] ?: 0) + 1
                    }
                }
                if (move.promotion != null || wasPromoted) {
                    promoted.add(move.to.index)
                }
            }
            nextWhitePocket = wPocket
            nextBlackPocket = bPocket
            nextPromoted = promoted
        }

        val nextHalfMove = if (movingPiece.type == PieceType.PAWN || capturedPiece != null || move.isDrop) {
            0
        } else {
            state.halfMoveClock + 1
        }
        val nextFullMove = if (state.turn == PieceColor.BLACK) {
            state.fullMoveNumber + 1
        } else {
            state.fullMoveNumber
        }

        // Track Three-Check counter when the mover delivers check
        val gaveCheck = state.variant == ChessVariant.THREE_CHECK && isInCheck(nextBoard, nextTurn)
        val nextWhiteChecks = state.whiteChecksGiven + if (gaveCheck && state.turn == PieceColor.WHITE) 1 else 0
        val nextBlackChecks = state.blackChecksGiven + if (gaveCheck && state.turn == PieceColor.BLACK) 1 else 0

        val provisionalState = GameState(
            board = nextBoard,
            turn = nextTurn,
            castleRights = nextCastleRights,
            enPassantTarget = nextEnPassant,
            halfMoveClock = nextHalfMove,
            fullMoveNumber = nextFullMove,
            history = state.history,
            positionCounts = state.positionCounts,
            variant = state.variant,
            whitePocket = nextWhitePocket,
            blackPocket = nextBlackPocket,
            promotedSquares = nextPromoted,
            whiteChecksGiven = nextWhiteChecks,
            blackChecksGiven = nextBlackChecks
        )

        val key = positionKey(provisionalState)
        val nextCounts = state.positionCounts.toMutableMap()
        nextCounts[key] = (nextCounts[key] ?: 0) + 1

        val stateWithCounts = provisionalState.copy(positionCounts = nextCounts)
        val nextStatus = evaluateStatus(stateWithCounts)

        val san = buildSan(
            movingPiece = movingPiece,
            move = move,
            isCapture = capturedPiece != null,
            allLegalMoves = allLegalBefore,
            boardBefore = state.board,
            nextStatus = nextStatus
        )

        val record = MoveRecord(
            move = move,
            piece = movingPiece,
            captured = capturedPiece,
            san = san,
            previousSnapshot = state.toSnapshot()
        )

        return stateWithCounts.copy(
            history = state.history + record,
            status = nextStatus
        )
    }

    private fun updateCastleRights(
        rights: CastleRights,
        move: Move,
        movingPiece: Piece
    ): CastleRights {
        var wk = rights.whiteKingside
        var wq = rights.whiteQueenside
        var bk = rights.blackKingside
        var bq = rights.blackQueenside

        if (movingPiece.type == PieceType.KING) {
            if (movingPiece.color == PieceColor.WHITE) {
                wk = false; wq = false
            } else {
                bk = false; bq = false
            }
        }
        if (move.from == Square(0, rights.whiteQueensideRookFile) || move.to == Square(0, rights.whiteQueensideRookFile)) wq = false
        if (move.from == Square(0, rights.whiteKingsideRookFile) || move.to == Square(0, rights.whiteKingsideRookFile)) wk = false
        if (move.from == Square(7, rights.blackQueensideRookFile) || move.to == Square(7, rights.blackQueensideRookFile)) bq = false
        if (move.from == Square(7, rights.blackKingsideRookFile) || move.to == Square(7, rights.blackKingsideRookFile)) bk = false

        return rights.copy(
            whiteKingside = wk,
            whiteQueenside = wq,
            blackKingside = bk,
            blackQueenside = bq
        )
    }

    internal fun evaluateStatus(state: GameState): GameStatus {
        if (state.variant == ChessVariant.SUICIDE) {
            val whiteCount = state.board.count { it?.color == PieceColor.WHITE }
            val blackCount = state.board.count { it?.color == PieceColor.BLACK }
            if (whiteCount == 0) {
                return GameStatus.VariantWin(PieceColor.WHITE, "White wins — All pieces lost!")
            }
            if (blackCount == 0) {
                return GameStatus.VariantWin(PieceColor.BLACK, "Black wins — All pieces lost!")
            }
            val nextLegal = generateLegalMovesInternal(state)
            if (nextLegal.isEmpty()) {
                val winner = state.turn
                val name = if (winner == PieceColor.WHITE) "White" else "Black"
                return GameStatus.VariantWin(winner, "$name wins — No legal moves left!")
            }
            val currentKey = positionKey(state)
            if ((state.positionCounts[currentKey] ?: 0) >= 3) {
                return GameStatus.DrawThreefoldRepetition
            }
            if (state.halfMoveClock >= 100) {
                return GameStatus.DrawFiftyMoveRule
            }
            return GameStatus.InProgress
        }

        if (state.variant == ChessVariant.ATOMIC) {
            val wk = findKing(state.board, PieceColor.WHITE)
            val bk = findKing(state.board, PieceColor.BLACK)
            if (bk == null) {
                return GameStatus.VariantWin(PieceColor.WHITE, "White wins — King exploded!")
            }
            if (wk == null) {
                return GameStatus.VariantWin(PieceColor.BLACK, "Black wins — King exploded!")
            }
            val nextLegal = generateLegalMovesInternal(state)
            val inCheck = !areKingsAdjacent(state.board) && isInCheck(state.board, state.turn)
            if (nextLegal.isEmpty()) {
                return if (inCheck) GameStatus.Checkmate(state.turn.opposite()) else GameStatus.Stalemate
            }
            return if (inCheck) GameStatus.Check(state.turn) else GameStatus.InProgress
        }

        if (state.variant == ChessVariant.HORDE) {
            val whitePieces = state.board.count { it?.color == PieceColor.WHITE }
            if (whitePieces == 0) {
                return GameStatus.VariantWin(PieceColor.BLACK, "Black wins — Horde destroyed!")
            }
            val nextLegal = generateLegalMovesInternal(state)
            val blackInCheck = state.turn == PieceColor.BLACK && isInCheck(state.board, PieceColor.BLACK)
            if (nextLegal.isEmpty()) {
                return if (blackInCheck) GameStatus.Checkmate(PieceColor.WHITE) else GameStatus.Stalemate
            }
            return if (blackInCheck) GameStatus.Check(PieceColor.BLACK) else GameStatus.InProgress
        }

        if (state.variant == ChessVariant.FOG_OF_WAR) {
            if (findKing(state.board, PieceColor.BLACK) == null) {
                return GameStatus.VariantWin(PieceColor.WHITE, "White wins — King captured!")
            }
            if (findKing(state.board, PieceColor.WHITE) == null) {
                return GameStatus.VariantWin(PieceColor.BLACK, "Black wins — King captured!")
            }
            val nextLegal = generateLegalMovesInternal(state)
            if (nextLegal.isEmpty()) return GameStatus.Stalemate
            return GameStatus.InProgress
        }

        if (state.variant == ChessVariant.LOSERS) {
            val whiteNonKing = state.board.count { it?.color == PieceColor.WHITE && it.type != PieceType.KING }
            val blackNonKing = state.board.count { it?.color == PieceColor.BLACK && it.type != PieceType.KING }
            if (whiteNonKing == 0) {
                return GameStatus.VariantWin(PieceColor.WHITE, "White wins — Lost all pieces!")
            }
            if (blackNonKing == 0) {
                return GameStatus.VariantWin(PieceColor.BLACK, "Black wins — Lost all pieces!")
            }
            val nextLegal = generateLegalMovesInternal(state)
            val inCheck = isInCheck(state.board, state.turn)
            if (nextLegal.isEmpty()) {
                val winner = state.turn
                val name = if (winner == PieceColor.WHITE) "White" else "Black"
                val reason = if (inCheck) "$name wins — Checkmate victory!" else "$name wins — Stalemate victory!"
                return GameStatus.VariantWin(winner, reason)
            }
            val currentKey = positionKey(state)
            if ((state.positionCounts[currentKey] ?: 0) >= 3) {
                return GameStatus.DrawThreefoldRepetition
            }
            if (state.halfMoveClock >= 100) {
                return GameStatus.DrawFiftyMoveRule
            }
            return if (inCheck) GameStatus.Check(state.turn) else GameStatus.InProgress
        }

        if (state.variant == ChessVariant.KING_OF_THE_HILL) {
            val whiteKing = findKing(state.board, PieceColor.WHITE)
            if (whiteKing != null && whiteKing.rank in 3..4 && whiteKing.file in 3..4) {
                return GameStatus.VariantWin(PieceColor.WHITE, "White wins — King of the Hill!")
            }
            val blackKing = findKing(state.board, PieceColor.BLACK)
            if (blackKing != null && blackKing.rank in 3..4 && blackKing.file in 3..4) {
                return GameStatus.VariantWin(PieceColor.BLACK, "Black wins — King of the Hill!")
            }
        }

        if (state.variant == ChessVariant.THREE_CHECK) {
            if (state.whiteChecksGiven >= 3) {
                return GameStatus.VariantWin(PieceColor.WHITE, "White wins — Three Checks!")
            }
            if (state.blackChecksGiven >= 3) {
                return GameStatus.VariantWin(PieceColor.BLACK, "Black wins — Three Checks!")
            }
        }

        val nextLegal = generateLegalMovesInternal(state)
        val inCheck = isInCheck(state.board, state.turn)

        if (nextLegal.isEmpty()) {
            return if (inCheck) {
                GameStatus.Checkmate(winner = state.turn.opposite())
            } else {
                GameStatus.Stalemate
            }
        }

        val skipInsuff = state.variant == ChessVariant.KING_OF_THE_HILL ||
            state.variant == ChessVariant.THREE_CHECK ||
            (state.variant == ChessVariant.CRAZYHOUSE &&
                (state.whitePocket.values.sum() > 0 || state.blackPocket.values.sum() > 0))
        if (!skipInsuff && isInsufficientMaterial(state.board)) {
            return GameStatus.DrawInsufficientMaterial
        }

        val currentKey = positionKey(state)
        if ((state.positionCounts[currentKey] ?: 0) >= 3) {
            return GameStatus.DrawThreefoldRepetition
        }

        if (state.halfMoveClock >= 100) {
            return GameStatus.DrawFiftyMoveRule
        }

        return if (inCheck) GameStatus.Check(state.turn) else GameStatus.InProgress
    }

    fun isInsufficientMaterial(board: List<Piece?>): Boolean {
        val whitePieces = mutableListOf<Pair<PieceType, Square>>()
        val blackPieces = mutableListOf<Pair<PieceType, Square>>()

        for (i in 0 until 64) {
            val p = board[i] ?: continue
            if (p.type == PieceType.KING) continue
            val entry = p.type to Square.fromIndex(i)
            if (p.color == PieceColor.WHITE) whitePieces.add(entry) else blackPieces.add(entry)
        }

        val total = whitePieces.size + blackPieces.size
        if (total == 0) return true // K vs K
        if (total == 1) {
            val only = (whitePieces + blackPieces).first().first
            return only == PieceType.BISHOP || only == PieceType.KNIGHT
        }
        if (whitePieces.size == 1 && blackPieces.size == 1) {
            val w = whitePieces.first()
            val b = blackPieces.first()
            if (w.first == PieceType.BISHOP && b.first == PieceType.BISHOP) {
                val wLight = (w.second.rank + w.second.file) % 2 == 0
                val bLight = (b.second.rank + b.second.file) % 2 == 0
                if (wLight == bLight) return true
            }
        }
        return false
    }

    fun hasSufficientMatingMaterial(board: List<Piece?>, color: PieceColor): Boolean {
        var minorCount = 0
        for (i in 0 until 64) {
            val p = board[i] ?: continue
            if (p.color != color || p.type == PieceType.KING) continue
            when (p.type) {
                PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN -> return true
                PieceType.BISHOP, PieceType.KNIGHT -> minorCount++
                PieceType.KING -> Unit
            }
        }
        return minorCount >= 2
    }

    private fun buildSan(
        movingPiece: Piece,
        move: Move,
        isCapture: Boolean,
        allLegalMoves: List<Move>,
        boardBefore: List<Piece?>,
        nextStatus: GameStatus
    ): String {
        val sb = StringBuilder()

        if (move.dropPiece != null) {
            sb.append(move.dropPiece.sanLetter)
            sb.append('@')
            sb.append(move.to.toAlgebraic())
        } else if (move.isCastleKingside) {
            sb.append("O-O")
        } else if (move.isCastleQueenside) {
            sb.append("O-O-O")
        } else {
            if (movingPiece.type == PieceType.PAWN) {
                if (isCapture) {
                    sb.append('a' + move.from.file)
                    sb.append('x')
                }
                sb.append(move.to.toAlgebraic())
                if (move.promotion != null) {
                    sb.append('=').append(move.promotion.sanLetter)
                }
            } else {
                sb.append(movingPiece.type.sanLetter)
                // Disambiguation if another identical piece can move to the same target square
                val ambiguous = allLegalMoves.filter { other ->
                    !other.isDrop &&
                        other.from != move.from &&
                        other.to == move.to &&
                        boardBefore[other.from.index] == movingPiece
                }
                if (ambiguous.isNotEmpty()) {
                    val sameFile = ambiguous.any { it.from.file == move.from.file }
                    val sameRank = ambiguous.any { it.from.rank == move.from.rank }
                    if (!sameFile) {
                        sb.append('a' + move.from.file)
                    } else if (!sameRank) {
                        sb.append(move.from.rank + 1)
                    } else {
                        sb.append(move.from.toAlgebraic())
                    }
                }
                if (isCapture) sb.append('x')
                sb.append(move.to.toAlgebraic())
            }
        }

        when (nextStatus) {
            is GameStatus.Checkmate -> sb.append('#')
            is GameStatus.Check -> sb.append('+')
            else -> Unit
        }
        return sb.toString()
    }

    fun undoMoves(state: GameState, plies: Int = 1): GameState {
        if (plies <= 0 || state.history.isEmpty()) return state
        val actualPlies = minOf(plies, state.history.size)
        val remainingHistory = state.history.dropLast(actualPlies)
        val restored = state.history[state.history.size - actualPlies].previousSnapshot
        return GameState(
            board = restored.board,
            turn = restored.turn,
            castleRights = restored.castleRights,
            enPassantTarget = restored.enPassantTarget,
            halfMoveClock = restored.halfMoveClock,
            fullMoveNumber = restored.fullMoveNumber,
            history = remainingHistory,
            positionCounts = restored.positionCounts,
            status = restored.status,
            variant = restored.variant,
            whitePocket = restored.whitePocket,
            blackPocket = restored.blackPocket,
            promotedSquares = restored.promotedSquares,
            whiteChecksGiven = restored.whiteChecksGiven,
            blackChecksGiven = restored.blackChecksGiven
        )
    }

    fun resign(state: GameState, resigningColor: PieceColor): GameState {
        if (state.status.isGameOver) return state
        return state.copy(status = GameStatus.Resigned(winner = resigningColor.opposite()))
    }

    fun agreeDraw(state: GameState): GameState {
        if (state.status.isGameOver) return state
        return state.copy(status = GameStatus.DrawAgreement)
    }

    fun timeout(state: GameState, timedOutColor: PieceColor): GameState {
        if (state.status.isGameOver) return state
        val winner = timedOutColor.opposite()
        val status = if (hasSufficientMatingMaterial(state.board, winner)) {
            GameStatus.Timeout(winner = winner)
        } else {
            GameStatus.DrawTimeoutInsufficientMaterial
        }
        return state.copy(status = status)
    }

    fun isPromotionMove(state: GameState, from: Square, to: Square): Boolean {
        val piece = state.pieceAt(from) ?: return false
        if (piece.type != PieceType.PAWN || piece.color != state.turn) return false
        val promoRank = if (piece.color == PieceColor.WHITE) 7 else 0
        if (to.rank != promoRank) return false
        return legalMovesFrom(state, from).any { it.to == to && it.promotion != null }
    }

    /**
     * Returns (capturedByWhite, capturedByBlack) sorted by piece value descending,
     * plus material difference (positive = White ahead, negative = Black ahead).
     */
    fun capturedAndAdvantage(state: GameState): Triple<List<PieceType>, List<PieceType>, Int> {
        val capturedByWhite = mutableListOf<PieceType>()
        val capturedByBlack = mutableListOf<PieceType>()
        for (record in state.history) {
            val cap = record.captured ?: continue
            if (record.piece.color == PieceColor.WHITE) {
                capturedByWhite.add(cap.type)
            } else {
                capturedByBlack.add(cap.type)
            }
        }
        capturedByWhite.sortByDescending { it.materialValue }
        capturedByBlack.sortByDescending { it.materialValue }

        var whiteMat = 0
        var blackMat = 0
        for (p in state.board) {
            if (p == null) continue
            if (p.color == PieceColor.WHITE) whiteMat += p.type.materialValue
            else blackMat += p.type.materialValue
        }
        return Triple(capturedByWhite, capturedByBlack, whiteMat - blackMat)
    }

    fun snapshotToFen(snapshot: StateSnapshot): String {
        val state = GameState(
            board = snapshot.board,
            turn = snapshot.turn,
            castleRights = snapshot.castleRights,
            enPassantTarget = snapshot.enPassantTarget,
            halfMoveClock = snapshot.halfMoveClock,
            fullMoveNumber = snapshot.fullMoveNumber,
            variant = snapshot.variant
        )
        return toFen(state)
    }

    fun replayUci(state: GameState, uci: String): GameState? {
        val matched = legalMoves(state).firstOrNull { it.toUci() == uci } ?: return null
        return applyMove(state, matched)
    }

    fun inferCastleRights(board: List<Piece?>): CastleRights {
        val wkHome = board[Square(0, 4).index] == Piece(PieceType.KING, PieceColor.WHITE)
        val bkHome = board[Square(7, 4).index] == Piece(PieceType.KING, PieceColor.BLACK)
        return CastleRights(
            whiteKingside = wkHome && board[Square(0, 7).index] == Piece(PieceType.ROOK, PieceColor.WHITE),
            whiteQueenside = wkHome && board[Square(0, 0).index] == Piece(PieceType.ROOK, PieceColor.WHITE),
            blackKingside = bkHome && board[Square(7, 7).index] == Piece(PieceType.ROOK, PieceColor.BLACK),
            blackQueenside = bkHome && board[Square(7, 0).index] == Piece(PieceType.ROOK, PieceColor.BLACK)
        )
    }

    /**
     * Strictly parses a FEN string pasted by the user into (64-square board, sideToMove),
     * returning null if malformed.
     */
    fun tryParseCustomFen(rawFen: String): Pair<List<Piece?>, PieceColor>? {
        val parts = rawFen.trim().split(Regex("\\s+"))
        if (parts.isEmpty()) return null
        val rows = parts[0].split("/")
        if (rows.size != 8) return null
        val board = MutableList<Piece?>(64) { null }
        for (fenRowIdx in 0 until 8) {
            val rank = 7 - fenRowIdx
            var file = 0
            for (ch in rows[fenRowIdx]) {
                if (ch in '1'..'8') {
                    file += ch - '0'
                } else {
                    val color = if (ch.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
                    val type = PieceType.fromFenChar(ch) ?: return null
                    if (file >= 8) return null
                    board[rank * 8 + file] = Piece(type, color)
                    file++
                }
            }
            if (file != 8) return null
        }
        val turn = when (parts.getOrNull(1)?.lowercase()) {
            null, "w" -> PieceColor.WHITE
            "b" -> PieceColor.BLACK
            else -> return null
        }
        return board to turn
    }

    fun validateCustomBoard(board: List<Piece?>, turn: PieceColor): String? {
        val whiteKings = board.count { it == Piece(PieceType.KING, PieceColor.WHITE) }
        val blackKings = board.count { it == Piece(PieceType.KING, PieceColor.BLACK) }
        if (whiteKings != 1 || blackKings != 1) {
            return "Place exactly 1 White King and 1 Black King to start."
        }
        for (file in 0..7) {
            if (board[file]?.type == PieceType.PAWN || board[7 * 8 + file]?.type == PieceType.PAWN) {
                return "Pawns cannot be placed on the 1st or 8th rank."
            }
        }
        val wk = findKing(board, PieceColor.WHITE) ?: return "Place exactly 1 White King and 1 Black King to start."
        val bk = findKing(board, PieceColor.BLACK) ?: return "Place exactly 1 White King and 1 Black King to start."
        if (kotlin.math.abs(wk.rank - bk.rank) <= 1 && kotlin.math.abs(wk.file - bk.file) <= 1) {
            return "Kings cannot sit next to each other."
        }
        val waitingSide = turn.opposite()
        if (isInCheck(board, waitingSide)) {
            val waitingLabel = if (waitingSide == PieceColor.WHITE) "White" else "Black"
            val movingLabel = if (turn == PieceColor.WHITE) "White" else "Black"
            return "$waitingLabel's King cannot already be in check on $movingLabel's turn."
        }
        val probe = GameState(
            board = board,
            turn = turn,
            castleRights = CastleRights(false, false, false, false),
            variant = ChessVariant.STANDARD
        )
        if (legalMoves(probe).isEmpty()) {
            return "This position has no legal moves left."
        }
        return null
    }

    fun replaySan(state: GameState, san: String): GameState? {
        val target = san.trimEnd('+', '#')
        for (move in legalMoves(state)) {
            val next = applyMove(state, move)
            val playedSan = next.history.lastOrNull()?.san?.trimEnd('+', '#')
            if (playedSan == target) return next
        }
        return null
    }
}

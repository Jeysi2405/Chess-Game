package com.jeysi.chess.engine

import androidx.compose.runtime.Immutable

enum class ChessVariant(val displayName: String, val subtitle: String) {
    STANDARD("Standard", "Classic chess rules"),
    CHESS960("Chess960", "Shuffled back-rank starting pieces"),
    CRAZYHOUSE("Crazyhouse", "Drop captured pieces back onto the board"),
    SUICIDE("Suicide", "Forced captures × lose all pieces to win"),
    LOSERS("Losers Chess", "Forced captures × lose all pieces or get mated"),
    KING_OF_THE_HILL("King of the Hill", "Reach the 4 center squares with your King"),
    THREE_CHECK("Three-Check", "Deliver check 3 times to win"),
    ATOMIC("Atomic Chess", "Captures explode surrounding non-pawns"),
    HORDE("Horde Chess", "36 White pawns vs Black's full army"),
    FOG_OF_WAR("Fog of War", "Dark chess × only your pieces' vision is revealed");

    companion object {
        val otherVariants = listOf(
            CHESS960,
            CRAZYHOUSE,
            SUICIDE,
            LOSERS,
            KING_OF_THE_HILL,
            THREE_CHECK,
            ATOMIC,
            HORDE,
            FOG_OF_WAR
        )
    }
}

@Immutable
data class PlayerStats(
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0
)

enum class MoveRating(
    val label: String,
    val symbol: String,
    val colorHex: Long,
    val accuracyWeight: Int,
    val description: String
) {
    BRILLIANT("Brilliant", "!!", 0xFF14B8A6, 100, "A clever sacrifice or winning tactical move"),
    GREAT("Great", "!", 0xFF3B82F6, 100, "The only strong move in a sharp position"),
    BEST("Best", "★", 0xFF22C55E, 100, "Matches the strongest move available"),
    GOOD("Good", "✓", 0xFF84CC16, 88, "A solid move that keeps your position healthy"),
    INACCURACY("Inaccuracy", "?!", 0xFFF59E0B, 62, "Slightly weakens your position or misses better"),
    MISTAKE("Mistake", "?", 0xFFF97316, 32, "Gives your opponent a clear advantage"),
    BLUNDER("Blunder", "??", 0xFFEF4444, 0, "A serious error that loses material or the game");

    companion object {
        fun computeAccuracyPercent(ratings: Collection<MoveRating>): Int? {
            if (ratings.isEmpty()) return null
            val sum = ratings.sumOf { it.accuracyWeight }
            return (sum.toDouble() / ratings.size).toInt().coerceIn(0, 100)
        }
    }
}

@Immutable
data class MatchHistoryEntry(
    val id: String,
    val timestampMillis: Long,
    val variant: ChessVariant,
    val modeName: String,
    val whitePlayer: String,
    val blackPlayer: String,
    val result: String,
    val outcomeLabel: String,
    val reason: String,
    val openingName: String?,
    val moveCount: Int,
    val sanMoves: List<String>,
    val startFen: String = "",
    val uciMoves: List<String> = emptyList(),
    val accuracyPercent: Int? = null,
    val ratingCounts: Map<String, Int> = emptyMap()
)

enum class PieceColor {
    WHITE,
    BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val materialValue: Int, val sanLetter: String, val fenChar: Char) {
    PAWN(1, "", 'p'),
    KNIGHT(3, "N", 'n'),
    BISHOP(3, "B", 'b'),
    ROOK(5, "R", 'r'),
    QUEEN(9, "Q", 'q'),
    KING(0, "K", 'k');

    companion object {
        val promotionChoices = listOf(QUEEN, ROOK, BISHOP, KNIGHT)
        val suicidePromotionChoices = listOf(QUEEN, ROOK, BISHOP, KNIGHT, KING)
        val pocketOrder = listOf(QUEEN, ROOK, BISHOP, KNIGHT, PAWN)

        fun fromFenChar(c: Char): PieceType? = when (c.lowercaseChar()) {
            'p' -> PAWN
            'n' -> KNIGHT
            'b' -> BISHOP
            'r' -> ROOK
            'q' -> QUEEN
            'k' -> KING
            else -> null
        }
    }
}

@Immutable
data class Piece(
    val type: PieceType,
    val color: PieceColor
) {
    fun toFenChar(): Char =
        if (color == PieceColor.WHITE) type.fenChar.uppercaseChar() else type.fenChar
}

/**
 * Chessboard coordinate.
 * [rank]: 0 = rank 1 (White back rank), 7 = rank 8 (Black back rank).
 * [file]: 0 = file 'a', 7 = file 'h'.
 */
@Immutable
data class Square(val rank: Int, val file: Int) {
    val index: Int get() = rank * 8 + file

    fun isValid(): Boolean = rank in 0..7 && file in 0..7

    fun toAlgebraic(): String = "${'a' + file}${rank + 1}"

    companion object {
        fun fromIndex(index: Int): Square = Square(index / 8, index % 8)

        fun fromAlgebraic(notation: String): Square? {
            if (notation.length != 2) return null
            val f = notation[0].lowercaseChar() - 'a'
            val r = notation[1] - '1'
            val sq = Square(r, f)
            return if (sq.isValid()) sq else null
        }
    }
}

@Immutable
data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastleKingside: Boolean = false,
    val isCastleQueenside: Boolean = false,
    val dropPiece: PieceType? = null
) {
    val isDrop: Boolean get() = dropPiece != null

    fun toUci(): String {
        if (dropPiece != null) {
            val letter = if (dropPiece == PieceType.PAWN) "P" else dropPiece.sanLetter
            return "$letter@${to.toAlgebraic()}"
        }
        val promo = when (promotion) {
            PieceType.QUEEN -> "q"
            PieceType.ROOK -> "r"
            PieceType.BISHOP -> "b"
            PieceType.KNIGHT -> "n"
            PieceType.KING -> "k"
            else -> ""
        }
        return "${from.toAlgebraic()}${to.toAlgebraic()}$promo"
    }
}

@Immutable
data class CastleRights(
    val whiteKingside: Boolean = true,
    val whiteQueenside: Boolean = true,
    val blackKingside: Boolean = true,
    val blackQueenside: Boolean = true,
    val whiteKingsideRookFile: Int = 7,
    val whiteQueensideRookFile: Int = 0,
    val blackKingsideRookFile: Int = 7,
    val blackQueensideRookFile: Int = 0
) {
    fun toFen(): String {
        val sb = StringBuilder()
        if (whiteKingside) sb.append('K')
        if (whiteQueenside) sb.append('Q')
        if (blackKingside) sb.append('k')
        if (blackQueenside) sb.append('q')
        return if (sb.isEmpty()) "-" else sb.toString()
    }

    companion object {
        fun fromFen(fen: String): CastleRights = CastleRights(
            whiteKingside = 'K' in fen,
            whiteQueenside = 'Q' in fen,
            blackKingside = 'k' in fen,
            blackQueenside = 'q' in fen
        )
    }
}

@Immutable
sealed class GameStatus {
    data object InProgress : GameStatus()
    data class Check(val checkedColor: PieceColor) : GameStatus()
    data class Checkmate(val winner: PieceColor) : GameStatus()
    data class VariantWin(val winner: PieceColor, val reason: String) : GameStatus()
    data object Stalemate : GameStatus()
    data object DrawInsufficientMaterial : GameStatus()
    data object DrawThreefoldRepetition : GameStatus()
    data object DrawFiftyMoveRule : GameStatus()
    data object DrawAgreement : GameStatus()
    data class Resigned(val winner: PieceColor) : GameStatus()
    data class Timeout(val winner: PieceColor) : GameStatus()
    data object DrawTimeoutInsufficientMaterial : GameStatus()

    val isGameOver: Boolean
        get() = this !is InProgress && this !is Check

    fun pgnResult(): String = when (this) {
        is Checkmate -> if (winner == PieceColor.WHITE) "1-0" else "0-1"
        is VariantWin -> if (winner == PieceColor.WHITE) "1-0" else "0-1"
        is Resigned -> if (winner == PieceColor.WHITE) "1-0" else "0-1"
        is Timeout -> if (winner == PieceColor.WHITE) "1-0" else "0-1"
        Stalemate,
        DrawInsufficientMaterial,
        DrawThreefoldRepetition,
        DrawFiftyMoveRule,
        DrawAgreement,
        DrawTimeoutInsufficientMaterial -> "1/2-1/2"
        InProgress, is Check -> "*"
    }

    fun headline(): String = when (this) {
        InProgress -> "In Progress"
        is Check -> "${if (checkedColor == PieceColor.WHITE) "White" else "Black"} is in Check"
        is Checkmate -> "Checkmate! ${if (winner == PieceColor.WHITE) "White" else "Black"} wins"
        is VariantWin -> reason
        Stalemate -> "Draw by Stalemate"
        DrawInsufficientMaterial -> "Draw — Insufficient Material"
        DrawThreefoldRepetition -> "Draw — Threefold Repetition"
        DrawFiftyMoveRule -> "Draw — 50-Move Rule"
        DrawAgreement -> "Draw by Agreement"
        is Resigned -> "${if (winner == PieceColor.WHITE) "White" else "Black"} wins by Resignation"
        is Timeout -> "${if (winner == PieceColor.WHITE) "White" else "Black"} wins on Time"
        DrawTimeoutInsufficientMaterial -> "Draw — Timeout vs Insufficient Material"
    }
}

@Immutable
data class StateSnapshot(
    val board: List<Piece?>,
    val turn: PieceColor,
    val castleRights: CastleRights,
    val enPassantTarget: Square?,
    val halfMoveClock: Int,
    val fullMoveNumber: Int,
    val positionCounts: Map<String, Int>,
    val status: GameStatus,
    val variant: ChessVariant = ChessVariant.STANDARD,
    val whitePocket: Map<PieceType, Int> = emptyMap(),
    val blackPocket: Map<PieceType, Int> = emptyMap(),
    val promotedSquares: Set<Int> = emptySet(),
    val whiteChecksGiven: Int = 0,
    val blackChecksGiven: Int = 0
)

@Immutable
data class MoveRecord(
    val move: Move,
    val piece: Piece,
    val captured: Piece?,
    val san: String,
    val previousSnapshot: StateSnapshot
)

@Immutable
data class GameState(
    val board: List<Piece?>,
    val turn: PieceColor = PieceColor.WHITE,
    val castleRights: CastleRights = CastleRights(),
    val enPassantTarget: Square? = null,
    val halfMoveClock: Int = 0,
    val fullMoveNumber: Int = 1,
    val history: List<MoveRecord> = emptyList(),
    val positionCounts: Map<String, Int> = emptyMap(),
    val status: GameStatus = GameStatus.InProgress,
    val variant: ChessVariant = ChessVariant.STANDARD,
    val whitePocket: Map<PieceType, Int> = emptyMap(),
    val blackPocket: Map<PieceType, Int> = emptyMap(),
    val promotedSquares: Set<Int> = emptySet(),
    val whiteChecksGiven: Int = 0,
    val blackChecksGiven: Int = 0
) {
    fun pieceAt(square: Square): Piece? =
        if (square.isValid()) board[square.index] else null

    fun pieceAt(rank: Int, file: Int): Piece? =
        if (rank in 0..7 && file in 0..7) board[rank * 8 + file] else null

    fun pocketFor(color: PieceColor): Map<PieceType, Int> =
        if (color == PieceColor.WHITE) whitePocket else blackPocket

    fun checksGivenBy(color: PieceColor): Int =
        if (color == PieceColor.WHITE) whiteChecksGiven else blackChecksGiven

    val lastMove: Move? get() = history.lastOrNull()?.move

    fun toSnapshot(): StateSnapshot = StateSnapshot(
        board = board,
        turn = turn,
        castleRights = castleRights,
        enPassantTarget = enPassantTarget,
        halfMoveClock = halfMoveClock,
        fullMoveNumber = fullMoveNumber,
        positionCounts = positionCounts,
        status = status,
        variant = variant,
        whitePocket = whitePocket,
        blackPocket = blackPocket,
        promotedSquares = promotedSquares,
        whiteChecksGiven = whiteChecksGiven,
        blackChecksGiven = blackChecksGiven
    )
}

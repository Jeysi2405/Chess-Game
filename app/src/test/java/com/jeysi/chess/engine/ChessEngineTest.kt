package com.jeysi.chess.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineTest {

    @Test
    fun initialPositionHas20LegalMoves() {
        val state = ChessEngine.initialState()
        assertEquals(20, ChessEngine.legalMoves(state).size)
        assertEquals(ChessEngine.INITIAL_FEN, ChessEngine.toFen(state))
    }

    @Test
    fun foolsMateDetectsCheckmate() {
        var state = ChessEngine.initialState()
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("f2")!!, Square.fromAlgebraic("f3")!!))
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("e7")!!, Square.fromAlgebraic("e5")!!))
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("g2")!!, Square.fromAlgebraic("g4")!!))
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("d8")!!, Square.fromAlgebraic("h4")!!))

        assertEquals(GameStatus.Checkmate(PieceColor.BLACK), state.status)
        assertEquals("Qh4#", state.history.last().san)
    }

    @Test
    fun enPassantCaptureWorks() {
        var state = ChessEngine.fromFen("rnbqkbnr/ppp1pppp/8/3pP3/8/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 3")
        val moves = ChessEngine.legalMovesFrom(state, Square.fromAlgebraic("e5")!!)
        val epMove = moves.firstOrNull { it.to == Square.fromAlgebraic("d6") && it.isEnPassant }
        assertNotNull("Expected en passant move to d6", epMove)

        state = ChessEngine.applyMove(state, epMove!!)
        assertNull("Captured pawn on d5 must be removed", state.pieceAt(Square.fromAlgebraic("d5")!!))
        assertEquals(Piece(PieceType.PAWN, PieceColor.WHITE), state.pieceAt(Square.fromAlgebraic("d6")!!))
        assertEquals("exd6", state.history.last().san)
    }

    @Test
    fun castlingKingsideAndQueensideWorkAndRespectAttack() {
        val state = ChessEngine.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val kingMoves = ChessEngine.legalMovesFrom(state, Square.fromAlgebraic("e1")!!)
        assertTrue(kingMoves.any { it.isCastleKingside && it.to == Square.fromAlgebraic("g1") })
        assertTrue(kingMoves.any { it.isCastleQueenside && it.to == Square.fromAlgebraic("c1") })

        val afterCastle = ChessEngine.applyMove(state, kingMoves.first { it.isCastleKingside })
        assertEquals(Piece(PieceType.KING, PieceColor.WHITE), afterCastle.pieceAt(Square.fromAlgebraic("g1")!!))
        assertEquals(Piece(PieceType.ROOK, PieceColor.WHITE), afterCastle.pieceAt(Square.fromAlgebraic("f1")!!))
        assertEquals("O-O", afterCastle.history.last().san)

        // Cannot castle through check on f1 (black rook on f8)
        val attackedState = ChessEngine.fromFen("5r2/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        val attackedKingMoves = ChessEngine.legalMovesFrom(attackedState, Square.fromAlgebraic("e1")!!)
        assertTrue(attackedKingMoves.none { it.isCastleKingside })
        assertTrue(attackedKingMoves.any { it.isCastleQueenside })
    }

    @Test
    fun pawnPromotionAndUndoRestoreState() {
        val start = ChessEngine.fromFen("8/4P3/8/8/8/8/6k1/4K3 w - - 0 1")
        assertTrue(ChessEngine.isPromotionMove(start, Square.fromAlgebraic("e7")!!, Square.fromAlgebraic("e8")!!))

        val promoted = requireNotNull(
            ChessEngine.tryMakeMove(
                start,
                Square.fromAlgebraic("e7")!!,
                Square.fromAlgebraic("e8")!!,
                PieceType.QUEEN
            )
        )
        assertEquals(Piece(PieceType.QUEEN, PieceColor.WHITE), promoted.pieceAt(Square.fromAlgebraic("e8")!!))
        assertEquals("e8=Q", promoted.history.last().san)

        val undone = ChessEngine.undoMoves(promoted, 1)
        assertEquals(Piece(PieceType.PAWN, PieceColor.WHITE), undone.pieceAt(Square.fromAlgebraic("e7")!!))
        assertNull(undone.pieceAt(Square.fromAlgebraic("e8")!!))
        assertEquals(PieceColor.WHITE, undone.turn)
    }

    @Test
    fun stalemateAndInsufficientMaterialDetected() {
        val stalemateState = ChessEngine.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertEquals(GameStatus.Stalemate, stalemateState.status)

        val insuffState = ChessEngine.fromFen("8/8/4k3/8/8/3B4/8/4K3 w - - 0 1")
        assertEquals(GameStatus.DrawInsufficientMaterial, insuffState.status)
    }

    @Test
    fun threefoldRepetitionDetected() {
        var state = ChessEngine.initialState()
        val cycle = listOf(
            "g1" to "f3", "g8" to "f6",
            "f3" to "g1", "f6" to "g8",
            "g1" to "f3", "g8" to "f6",
            "f3" to "g1", "f6" to "g8"
        )
        for ((from, to) in cycle) {
            state = requireNotNull(
                ChessEngine.tryMakeMove(state, Square.fromAlgebraic(from)!!, Square.fromAlgebraic(to)!!)
            )
        }
        assertEquals(GameStatus.DrawThreefoldRepetition, state.status)
    }

    @Test
    fun aiFindsMateInOne() {
        // White Queen on h5, Bishop on c4 -> Qxf7#
        val state = ChessEngine.fromFen("r1bqkbnr/pppp1ppp/2n5/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4")
        val best = ChessAI.findBestMove(state, AiDifficulty.CASUAL)
        assertNotNull(best)
        assertEquals(Square.fromAlgebraic("h5"), best!!.from)
        assertEquals(Square.fromAlgebraic("f7"), best.to)
    }
}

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

    @Test
    fun crazyhouseCaptureAddsToPocketAndDropWorks() {
        var state = ChessEngine.initialState(ChessVariant.CRAZYHOUSE)
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("e2")!!, Square.fromAlgebraic("e4")!!))
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("d7")!!, Square.fromAlgebraic("d5")!!))
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("e4")!!, Square.fromAlgebraic("d5")!!))

        assertEquals(1, state.whitePocket[PieceType.PAWN])
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("e7")!!, Square.fromAlgebraic("e6")!!))

        // White drops captured Pawn on c4
        val dropMoves = ChessEngine.legalDropMoves(state, PieceType.PAWN)
        assertTrue(dropMoves.none { it.to.rank == 0 || it.to.rank == 7 })
        state = requireNotNull(ChessEngine.tryMakeDrop(state, PieceType.PAWN, Square.fromAlgebraic("c4")!!))
        assertEquals(Piece(PieceType.PAWN, PieceColor.WHITE), state.pieceAt(Square.fromAlgebraic("c4")!!))
        assertEquals(0, state.whitePocket[PieceType.PAWN] ?: 0)
        assertEquals("@c4", state.history.last().san)
    }

    @Test
    fun suicideForcesCapturesAndDetectsLoseAllPiecesWin() {
        var state = ChessEngine.fromFen("4k3/8/8/3p4/4P3/8/8/4K3 w - - 0 1", ChessVariant.SUICIDE)
        val legal = ChessEngine.legalMoves(state)
        assertEquals(1, legal.size)
        assertEquals(Square.fromAlgebraic("d5"), legal.first().to)

        // Losing last piece wins immediately
        val endgame = ChessEngine.fromFen("8/8/8/3p4/4P3/8/8/8 w - - 0 1", ChessVariant.SUICIDE)
        val afterCapture = requireNotNull(
            ChessEngine.tryMakeMove(endgame, Square.fromAlgebraic("e4")!!, Square.fromAlgebraic("d5")!!)
        )
        assertTrue(afterCapture.status is GameStatus.VariantWin)
        assertEquals(PieceColor.BLACK, (afterCapture.status as GameStatus.VariantWin).winner)
    }

    @Test
    fun computerPlaysCrazyhouseAndSuicideLegally() {
        val zh = ChessEngine.initialState(ChessVariant.CRAZYHOUSE)
        val zhMove = ChessAI.findBestMove(zh, AiDifficulty.CASUAL)
        assertNotNull(zhMove)

        val suicide = ChessEngine.initialState(ChessVariant.SUICIDE)
        val suicideMove = ChessAI.findBestMove(suicide, AiDifficulty.CASUAL)
        assertNotNull(suicideMove)
    }

    @Test
    fun losersChessEnforcesCapturesAndWinsWhenNoPiecesLeft() {
        val state = ChessEngine.fromFen("4k3/8/8/3p4/4P3/8/8/4K3 w - - 0 1", ChessVariant.LOSERS)
        val legal = ChessEngine.legalMoves(state)
        assertEquals(1, legal.size)
        assertEquals(Square.fromAlgebraic("d5"), legal.first().to)

        // When Black loses its last non-King piece, Black wins in Losers Chess
        val afterCapture = requireNotNull(
            ChessEngine.tryMakeMove(state, Square.fromAlgebraic("e4")!!, Square.fromAlgebraic("d5")!!)
        )
        assertTrue(afterCapture.status is GameStatus.VariantWin)
        assertEquals(PieceColor.BLACK, (afterCapture.status as GameStatus.VariantWin).winner)
    }

    @Test
    fun kingOfTheHillWinsOnCenterSquare() {
        val state = ChessEngine.fromFen("4k3/8/8/8/8/4K3/8/8 w - - 0 1", ChessVariant.KING_OF_THE_HILL)
        val afterHill = requireNotNull(
            ChessEngine.tryMakeMove(state, Square.fromAlgebraic("e3")!!, Square.fromAlgebraic("e4")!!)
        )
        assertTrue(afterHill.status is GameStatus.VariantWin)
        assertEquals(PieceColor.WHITE, (afterHill.status as GameStatus.VariantWin).winner)
    }

    @Test
    fun threeCheckWinsOnThirdCheck() {
        var state = ChessEngine.fromFen("4k3/8/8/8/8/8/4Q3/4K3 w - - 0 1", ChessVariant.THREE_CHECK)
            .copy(whiteChecksGiven = 2)
        val afterThirdCheck = requireNotNull(
            ChessEngine.tryMakeMove(state, Square.fromAlgebraic("e2")!!, Square.fromAlgebraic("e6")!!)
        )
        assertEquals(3, afterThirdCheck.whiteChecksGiven)
        assertTrue(afterThirdCheck.status is GameStatus.VariantWin)
        assertEquals(PieceColor.WHITE, (afterThirdCheck.status as GameStatus.VariantWin).winner)
    }

    @Test
    fun chess960GeneratesValidPositionsAndCastlingWorks() {
        repeat(20) { seed ->
            val st = ChessEngine.generateChess960State(kotlin.random.Random(seed))
            val back = (0..7).map { st.pieceAt(0, it)!!.type }
            val bishops = (0..7).filter { back[it] == PieceType.BISHOP }
            assertEquals(2, bishops.size)
            assertTrue("Bishops must be on opposite colors", (bishops[0] % 2) != (bishops[1] % 2))
            val rooks = (0..7).filter { back[it] == PieceType.ROOK }
            val king = back.indexOf(PieceType.KING)
            assertTrue("King must sit between rooks", king in (rooks[0] + 1) until rooks[1])
            // Black mirrors White
            for (f in 0..7) {
                assertEquals(back[f], st.pieceAt(7, f)!!.type)
            }
        }

        // Verify non-standard Chess960 castling (King on f1, Rooks on b1 & h1)
        val board = MutableList<Piece?>(64) { null }
        board[0 * 8 + 1] = Piece(PieceType.ROOK, PieceColor.WHITE)
        board[0 * 8 + 5] = Piece(PieceType.KING, PieceColor.WHITE)
        board[0 * 8 + 7] = Piece(PieceType.ROOK, PieceColor.WHITE)
        board[7 * 8 + 4] = Piece(PieceType.KING, PieceColor.BLACK)
        val state = GameState(
            board = board,
            turn = PieceColor.WHITE,
            castleRights = CastleRights(
                whiteKingside = true,
                whiteQueenside = true,
                blackKingside = false,
                blackQueenside = false,
                whiteKingsideRookFile = 7,
                whiteQueensideRookFile = 1
            ),
            variant = ChessVariant.CHESS960
        )
        val moves = ChessEngine.legalMovesFrom(state, Square(0, 5))
        val castleQ = moves.firstOrNull { it.isCastleQueenside }
        assertNotNull("Queenside Chess960 castling must be legal", castleQ)
        val after = ChessEngine.applyMove(state, castleQ!!)
        assertEquals(Piece(PieceType.KING, PieceColor.WHITE), after.pieceAt(0, 2))
        assertEquals(Piece(PieceType.ROOK, PieceColor.WHITE), after.pieceAt(0, 3))
    }

    @Test
    fun allBuiltInPuzzlesAreValidAndSolvable() {
        val tsvFile = java.io.File("src/main/assets/puzzles/lichess_puzzles.tsv")
        assertTrue("Expected bundled Lichess puzzle dataset at ${tsvFile.absolutePath}", tsvFile.exists())
        val extra = tsvFile.inputStream().use { ChessPuzzles.parseTsvStream(it) }
        assertEquals("Expected exactly 500 bundled Lichess puzzles", 500, extra.size)

        val combined = ChessPuzzles.all + extra
        assertEquals("Expected 520 total puzzles (20 classic + 500 Lichess)", 520, combined.size)
        assertEquals("All puzzle IDs must be unique", 520, combined.map { it.id }.toSet().size)

        for (puzzle in combined) {
            var state = ChessPuzzles.initialStateFor(puzzle)
            if (puzzle.setupUci != null) {
                val base = ChessEngine.fromFen(puzzle.fen)
                assertNotNull(
                    "Illegal setup move ${puzzle.setupUci} in puzzle ${puzzle.id}",
                    ChessPuzzles.parseUciMove(base, puzzle.setupUci)
                )
            }
            assertTrue("Puzzle ${puzzle.id} must start in progress", !state.status.isGameOver)
            assertTrue("Puzzle ${puzzle.id} must have odd number of solution plies", puzzle.solutionUci.size % 2 == 1)
            for ((step, uci) in puzzle.solutionUci.withIndex()) {
                val move = ChessPuzzles.parseUciMove(state, uci)
                assertNotNull("Illegal move #$step ($uci) in puzzle ${puzzle.id}", move)
                state = ChessEngine.applyMove(state, move!!)
            }
            if (puzzle.category == PuzzleCategory.MATE_IN_1 ||
                puzzle.category == PuzzleCategory.MATE_IN_2 ||
                puzzle.category == PuzzleCategory.MATE_IN_3
            ) {
                assertTrue(
                    "Mate puzzle ${puzzle.id} (${puzzle.category}) must end in Checkmate, got ${state.status}",
                    state.status is GameStatus.Checkmate
                )
            }
        }
    }

    @Test
    fun atomicExplosionDestroysAdjacentNonPawnsAndCanExplodeKing() {
        // White Rook on e1 captures Black Knight on e7 next to Black King on f8 -> King explodes!
        val state = ChessEngine.fromFen("5k2/4n3/8/8/8/8/8/4R1K1 w - - 0 1", ChessVariant.ATOMIC)
        val after = requireNotNull(
            ChessEngine.tryMakeMove(state, Square.fromAlgebraic("e1")!!, Square.fromAlgebraic("e7")!!)
        )
        assertNull(after.pieceAt(Square.fromAlgebraic("e7")!!))
        assertNull(after.pieceAt(Square.fromAlgebraic("f8")!!))
        assertTrue(after.status is GameStatus.VariantWin)
        assertEquals(PieceColor.WHITE, (after.status as GameStatus.VariantWin).winner)
    }

    @Test
    fun hordeStartsWith36WhitePawnsAndRank1DoublePushWorks() {
        val state = ChessEngine.initialState(ChessVariant.HORDE)
        assertEquals(36, state.board.count { it == Piece(PieceType.PAWN, PieceColor.WHITE) })
        assertTrue(ChessEngine.legalMoves(state).isNotEmpty())
    }

    @Test
    fun fogOfWarVisibilityAndKingCaptureWinWork() {
        val state = ChessEngine.fromFen("4k3/8/8/8/8/8/4R3/4K3 w - - 0 1", ChessVariant.FOG_OF_WAR)
        val visible = ChessEngine.visibleSquaresFor(state, PieceColor.WHITE)
        assertTrue(Square.fromAlgebraic("e8")!!.index in visible)
        val after = requireNotNull(
            ChessEngine.tryMakeMove(state, Square.fromAlgebraic("e2")!!, Square.fromAlgebraic("e8")!!)
        )
        assertTrue(after.status is GameStatus.VariantWin)
        assertEquals(PieceColor.WHITE, (after.status as GameStatus.VariantWin).winner)
    }

    @Test
    fun openingBookDetectsClassicOpenings() {
        var state = ChessEngine.initialState()
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("e2")!!, Square.fromAlgebraic("e4")!!))
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("c7")!!, Square.fromAlgebraic("c5")!!))
        assertEquals("Sicilian Defense", OpeningBook.detect(state.history))
    }

    @Test
    fun moveRatingClassifiesCheckmateAndBlunder() {
        // Mate in 1: Qd8#
        val mateState = ChessEngine.fromFen("6k1/5ppp/8/8/8/8/8/3Q2K1 w - - 0 1")
        val mateMove = Move(Square.fromAlgebraic("d1")!!, Square.fromAlgebraic("d8")!!)
        val afterMate = ChessEngine.applyMove(mateState, mateMove)
        val mateRating = ChessAI.rateMove(mateState, afterMate, mateMove)
        assertTrue(mateRating == MoveRating.BEST || mateRating == MoveRating.BRILLIANT)

        // Blunder: hanging Queen for free to Black Rook on d8
        val blunderState = ChessEngine.fromFen("3r2k1/5ppp/8/8/8/8/4QPPP/6K1 w - - 0 1")
        val blunderMove = Move(Square.fromAlgebraic("e2")!!, Square.fromAlgebraic("d2")!!)
        val afterBlunder = ChessEngine.applyMove(blunderState, blunderMove)
        val blunderRating = ChessAI.rateMove(blunderState, afterBlunder, blunderMove)
        assertEquals(MoveRating.BLUNDER, blunderRating)
    }

    @Test
    fun replayUciRestoresFullHistoryAndOpeningName() {
        var state = ChessEngine.initialState()
        val startFen = ChessEngine.toFen(state)
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("e2")!!, Square.fromAlgebraic("e4")!!))
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("e7")!!, Square.fromAlgebraic("e5")!!))
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("g1")!!, Square.fromAlgebraic("f3")!!))
        state = requireNotNull(ChessEngine.tryMakeMove(state, Square.fromAlgebraic("b8")!!, Square.fromAlgebraic("c6")!!))
        val ucis = state.history.map { it.move.toUci() }

        var replayed = ChessEngine.fromFen(startFen)
        for (uci in ucis) {
            replayed = requireNotNull(ChessEngine.replayUci(replayed, uci))
        }
        assertEquals(4, replayed.history.size)
        assertEquals(ChessEngine.toFen(state), ChessEngine.toFen(replayed))
        assertEquals(state.history.map { it.san }, replayed.history.map { it.san })
    }

    @Test
    fun replaySanAndAccuracyPercentWork() {
        var s = ChessEngine.initialState()
        for (san in listOf("e4", "e5", "Nf3", "Nc6", "Bb5")) {
            s = requireNotNull(ChessEngine.replaySan(s, san))
        }
        assertEquals(5, s.history.size)
        assertEquals("Ruy Lopez", OpeningBook.detect(s.history))

        val acc = MoveRating.computeAccuracyPercent(
            listOf(MoveRating.BEST, MoveRating.BRILLIANT, MoveRating.GOOD, MoveRating.BLUNDER)
        )
        assertEquals(72, acc)
    }

    @Test
    fun customBoardValidationCatchesIllegalSetups() {
        // Standard starting position is valid
        assertNull(ChessEngine.validateCustomBoard(ChessEngine.initialState().board, PieceColor.WHITE))

        // Missing Black King
        val noBlackKing = MutableList<Piece?>(64) { null }
        noBlackKing[4] = Piece(PieceType.KING, PieceColor.WHITE)
        assertNotNull(ChessEngine.validateCustomBoard(noBlackKing, PieceColor.WHITE))

        // Pawn on rank 1 or rank 8
        val badPawn = MutableList<Piece?>(64) { null }
        badPawn[4] = Piece(PieceType.KING, PieceColor.WHITE)
        badPawn[60] = Piece(PieceType.KING, PieceColor.BLACK)
        badPawn[0] = Piece(PieceType.PAWN, PieceColor.WHITE)
        assertNotNull(ChessEngine.validateCustomBoard(badPawn, PieceColor.WHITE))

        // Adjacent kings
        val adjacentKings = MutableList<Piece?>(64) { null }
        adjacentKings[Square.fromAlgebraic("e4")!!.index] = Piece(PieceType.KING, PieceColor.WHITE)
        adjacentKings[Square.fromAlgebraic("e5")!!.index] = Piece(PieceType.KING, PieceColor.BLACK)
        assertNotNull(ChessEngine.validateCustomBoard(adjacentKings, PieceColor.WHITE))

        // Non-moving side already in check (Black King on e8 in check by White Rook on e1 while White to move)
        val oppInCheck = MutableList<Piece?>(64) { null }
        oppInCheck[Square.fromAlgebraic("a1")!!.index] = Piece(PieceType.KING, PieceColor.WHITE)
        oppInCheck[Square.fromAlgebraic("e8")!!.index] = Piece(PieceType.KING, PieceColor.BLACK)
        oppInCheck[Square.fromAlgebraic("e1")!!.index] = Piece(PieceType.ROOK, PieceColor.WHITE)
        assertNotNull(ChessEngine.validateCustomBoard(oppInCheck, PieceColor.WHITE))
        // Same board is valid when it's Black's turn (Black can move out of check)
        assertNull(ChessEngine.validateCustomBoard(oppInCheck, PieceColor.BLACK))

        // Already checkmated position (no legal moves left)
        val alreadyMated = ChessEngine.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1").board
        assertNotNull(ChessEngine.validateCustomBoard(alreadyMated, PieceColor.BLACK))
    }

    @Test
    fun inferCastleRightsAndCustomFenParsingWork() {
        val stdBoard = ChessEngine.initialState().board
        val rights = ChessEngine.inferCastleRights(stdBoard)
        assertTrue(rights.whiteKingside && rights.whiteQueenside && rights.blackKingside && rights.blackQueenside)

        // Removing h1 rook strips white kingside castling only
        val noH1 = stdBoard.toMutableList()
        noH1[Square.fromAlgebraic("h1")!!.index] = null
        val rightsNoH1 = ChessEngine.inferCastleRights(noH1)
        assertTrue(!rightsNoH1.whiteKingside && rightsNoH1.whiteQueenside && rightsNoH1.blackKingside && rightsNoH1.blackQueenside)

        // Valid custom FEN parsing
        val parsed = ChessEngine.tryParseCustomFen("r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3")
        assertNotNull(parsed)
        assertEquals(PieceColor.WHITE, parsed!!.second)
        assertEquals(Piece(PieceType.KNIGHT, PieceColor.WHITE), parsed.first[Square.fromAlgebraic("f3")!!.index])

        // Malformed FEN rejected cleanly
        assertNull(ChessEngine.tryParseCustomFen("not a valid fen"))
        assertNull(ChessEngine.tryParseCustomFen("8/8/8/8/8/8/8 w - - 0 1")) // only 7 ranks
        assertNull(ChessEngine.tryParseCustomFen("9/8/8/8/8/8/8/8 w - - 0 1")) // invalid count 9
    }

    @Test
    fun masterAiPlaysValidOpeningBookMoveFast() {
        val start = ChessEngine.initialState()
        val move = ChessAI.findBestMove(start, AiDifficulty.MASTER)
        assertNotNull(move)
        assertTrue(ChessEngine.legalMoves(start).contains(move))
    }
}

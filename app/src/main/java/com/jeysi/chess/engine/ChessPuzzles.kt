package com.jeysi.chess.engine

enum class PuzzleCategory(val label: String) {
    MATE_IN_1("Mate in 1"),
    MATE_IN_2("Mate in 2"),
    TACTICS("Tactics")
}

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
    val hintText: String
)

object ChessPuzzles {

    val all: List<ChessPuzzle> = listOf(
        // --- Mate in 1 (8) ---
        ChessPuzzle(
            id = "m1_back_rank",
            title = "Back-Rank Strike",
            category = PuzzleCategory.MATE_IN_1,
            fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
            solutionUci = listOf("d1d8"),
            hintText = "Slide the Rook to the 8th rank."
        ),
        ChessPuzzle(
            id = "m1_scholars",
            title = "Queen's Kiss",
            category = PuzzleCategory.MATE_IN_1,
            fen = "r1bqkbnr/pppp1ppp/2n5/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4",
            solutionUci = listOf("h5f7"),
            hintText = "Attack the weak f7 square with the Queen."
        ),
        ChessPuzzle(
            id = "m1_smothered",
            title = "Smothered Finish",
            category = PuzzleCategory.MATE_IN_1,
            fen = "6rk/6pp/7N/8/8/8/8/6K1 w - - 0 1",
            solutionUci = listOf("h6f7"),
            hintText = "Leap the Knight into f7."
        ),
        ChessPuzzle(
            id = "m1_arabian",
            title = "Arabian Mate",
            category = PuzzleCategory.MATE_IN_1,
            fen = "7k/5R2/5N2/8/8/8/8/6K1 w - - 0 1",
            solutionUci = listOf("f7h7"),
            hintText = "Use the Knight to guard the Rook on h7."
        ),
        ChessPuzzle(
            id = "m1_corner_rook",
            title = "Corner Trap",
            category = PuzzleCategory.MATE_IN_1,
            fen = "k7/8/1K6/8/8/8/8/7R w - - 0 1",
            solutionUci = listOf("h1h8"),
            hintText = "Deliver check along the back rank."
        ),
        ChessPuzzle(
            id = "m1_epaulette",
            title = "Epaulette Mate",
            category = PuzzleCategory.MATE_IN_1,
            fen = "3rkr2/8/8/4Q3/8/8/8/6K1 w - - 0 1",
            solutionUci = listOf("e5e6"),
            hintText = "Step the Queen to e6 in front of the trapped King."
        ),
        ChessPuzzle(
            id = "m1_battery",
            title = "Diagonal Battery",
            category = PuzzleCategory.MATE_IN_1,
            fen = "5rk1/5p1p/6pQ/8/8/8/1B6/6K1 w - - 0 1",
            solutionUci = listOf("h6g7"),
            hintText = "Combine the Queen with the long-diagonal Bishop."
        ),
        ChessPuzzle(
            id = "m1_black_back_rank",
            title = "Black Back-Rank",
            category = PuzzleCategory.MATE_IN_1,
            fen = "3r2k1/5ppp/8/8/8/8/5PPP/6K1 b - - 0 1",
            solutionUci = listOf("d8d1"),
            hintText = "Drop Black's Rook straight to the 1st rank."
        ),

        // --- Mate in 2 (6) ---
        ChessPuzzle(
            id = "m2_back_rank_decoy",
            title = "Rook Decoy",
            category = PuzzleCategory.MATE_IN_2,
            fen = "3r2k1/5ppp/8/8/8/8/4RPPP/4Q1K1 w - - 0 1",
            solutionUci = listOf("e2e8", "d8e8", "e1e8"),
            hintText = "Sacrifice the Rook on e8 to clear the file."
        ),
        ChessPuzzle(
            id = "m2_philidor_smother",
            title = "Philidor's Legacy",
            category = PuzzleCategory.MATE_IN_2,
            fen = "5r1k/6pp/7N/8/8/1Q6/8/6K1 w - - 0 1",
            solutionUci = listOf("b3g8", "f8g8", "h6f7"),
            hintText = "Sacrifice the Queen on g8 to box in the King."
        ),
        ChessPuzzle(
            id = "m2_anastasia",
            title = "Anastasia's Mate",
            category = PuzzleCategory.MATE_IN_2,
            fen = "5r1k/4N1pp/8/7Q/8/4R3/8/6K1 w - - 0 1",
            solutionUci = listOf("h5h7", "h8h7", "e3h3"),
            hintText = "Sacrifice the Queen on h7, then swing the Rook over."
        ),
        ChessPuzzle(
            id = "m2_black_queen_finish",
            title = "First-Rank Invasion",
            category = PuzzleCategory.MATE_IN_2,
            fen = "6k1/5ppp/8/8/8/4q3/4PPPP/3r1RK1 b - - 0 1",
            solutionUci = listOf("d1f1", "g1f1", "e3c1"),
            hintText = "Eliminate the defender on f1 first."
        ),
        ChessPuzzle(
            id = "m2_double_rook",
            title = "Double Rook Hammer",
            category = PuzzleCategory.MATE_IN_2,
            fen = "2r3k1/5ppp/8/8/8/8/3R1PPP/3R2K1 w - - 0 1",
            solutionUci = listOf("d2d8", "c8d8", "d1d8"),
            hintText = "Trade into the back rank with check."
        ),
        ChessPuzzle(
            id = "m2_bodens",
            title = "Boden's Mate",
            category = PuzzleCategory.MATE_IN_2,
            fen = "2kr4/pp1npppp/2p5/8/5B2/2Q5/PPP2PPP/2KR1B2 w - - 0 1",
            solutionUci = listOf("c3c6", "b7c6", "f1a6"),
            hintText = "Crack open the King's shelter with a Queen sacrifice on c6."
        ),

        // --- Tactics (6) ---
        ChessPuzzle(
            id = "tac_royal_fork",
            title = "Royal Knight Fork",
            category = PuzzleCategory.TACTICS,
            fen = "2q2rk1/6pp/8/3N4/8/8/8/4K3 w - - 0 1",
            solutionUci = listOf("d5e7", "g8h8", "e7c8"),
            hintText = "Fork the King and Queen with the Knight."
        ),
        ChessPuzzle(
            id = "tac_rook_skewer",
            title = "Back-Rank Skewer",
            category = PuzzleCategory.TACTICS,
            fen = "8/2k4q/8/8/8/8/8/R5K1 w - - 0 1",
            solutionUci = listOf("a1a7"),
            hintText = "Check the King along the 7th rank to win the Queen behind it."
        ),
        ChessPuzzle(
            id = "tac_absolute_pin",
            title = "Absolute Pin",
            category = PuzzleCategory.TACTICS,
            fen = "4k3/8/4q3/8/8/8/8/R5K1 w - - 0 1",
            solutionUci = listOf("a1e1"),
            hintText = "Pin the undefended Queen directly to the King."
        ),
        ChessPuzzle(
            id = "tac_queen_fork",
            title = "Queen Double Attack",
            category = PuzzleCategory.TACTICS,
            fen = "6k1/5pp1/7p/r7/8/8/5PPP/3Q2K1 w - - 0 1",
            solutionUci = listOf("d1d8", "g8h7", "d8a5"),
            hintText = "Check on the 8th rank while eyeing the loose Rook on a5."
        ),
        ChessPuzzle(
            id = "tac_discovered_attack",
            title = "Discovered Attack",
            category = PuzzleCategory.TACTICS,
            fen = "3qk3/8/8/3B4/8/8/8/3R2K1 w - - 0 1",
            solutionUci = listOf("d5f7", "e8f7", "d1d8"),
            hintText = "Move the Bishop with check to unleash the Rook on d1."
        ),
        ChessPuzzle(
            id = "tac_pawn_fork",
            title = "Pawn Fork",
            category = PuzzleCategory.TACTICS,
            fen = "4k3/8/8/3n1b2/8/4P3/8/4K3 w - - 0 1",
            solutionUci = listOf("e3e4"),
            hintText = "Push the pawn forward to attack both minor pieces at once."
        )
    )

    fun parseUciMove(state: GameState, uci: String): Move? {
        if (uci.length < 4) return null
        val from = Square.fromAlgebraic(uci.substring(0, 2)) ?: return null
        val to = Square.fromAlgebraic(uci.substring(2, 4)) ?: return null
        val promo = if (uci.length >= 5) PieceType.fromFenChar(uci[4]) else null
        return ChessEngine.legalMovesFrom(state, from).firstOrNull {
            it.to == to && it.promotion == promo
        }
    }
}

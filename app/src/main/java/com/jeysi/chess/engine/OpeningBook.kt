package com.jeysi.chess.engine

/**
 * Lightweight offline Opening Name Detector matching SAN move sequences.
 */
object OpeningBook {

    private val openings: List<Pair<List<String>, String>> = listOf(
        // King's Pawn (1. e4)
        listOf("e4", "e5", "Nf3", "Nc6", "Bb5", "a6") to "Ruy Lopez × Morphy Defense",
        listOf("e4", "e5", "Nf3", "Nc6", "Bb5", "Nf6") to "Ruy Lopez × Berlin Defense",
        listOf("e4", "e5", "Nf3", "Nc6", "Bb5") to "Ruy Lopez",
        listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5") to "Italian Game × Giuoco Piano",
        listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "Nf6") to "Italian Game × Two Knights",
        listOf("e4", "e5", "Nf3", "Nc6", "Bc4") to "Italian Game",
        listOf("e4", "e5", "Nf3", "Nc6", "d4") to "Scotch Game",
        listOf("e4", "e5", "Nf3", "Nc6", "Nc3", "Nf6") to "Four Knights Game",
        listOf("e4", "e5", "Nf3", "Nf6") to "Petroff Defense",
        listOf("e4", "e5", "Nf3", "d6") to "Philidor Defense",
        listOf("e4", "e5", "f4") to "King's Gambit",
        listOf("e4", "e5", "Nc3") to "Vienna Game",
        listOf("e4", "e5", "Bc4") to "Bishop's Opening",
        listOf("e4", "e5", "Qh5") to "Wayward Queen Attack",
        listOf("e4", "e5") to "King's Pawn Game",

        // Sicilian (1. e4 c5)
        listOf("e4", "c5", "Nf3", "d6", "d4", "cxd4", "Nxd4", "Nf6", "Nc3", "a6") to "Sicilian × Najdorf",
        listOf("e4", "c5", "Nf3", "d6", "d4", "cxd4", "Nxd4", "Nf6", "Nc3", "g6") to "Sicilian × Dragon",
        listOf("e4", "c5", "Nf3", "Nc6", "d4") to "Open Sicilian",
        listOf("e4", "c5", "c3") to "Sicilian × Alapin",
        listOf("e4", "c5", "Nc3") to "Closed Sicilian",
        listOf("e4", "c5") to "Sicilian Defense",

        // French, Caro-Kann, Scandinavian, Pirc, Alekhine
        listOf("e4", "e6", "d4", "d5", "Nc3") to "French Defense × Classical",
        listOf("e4", "e6", "d4", "d5", "e5") to "French Defense × Advance",
        listOf("e4", "e6", "d4", "d5", "exd5") to "French Defense × Exchange",
        listOf("e4", "e6") to "French Defense",
        listOf("e4", "c6", "d4", "d5", "e5") to "Caro-Kann × Advance",
        listOf("e4", "c6", "d4", "d5", "Nc3") to "Caro-Kann × Classical",
        listOf("e4", "c6") to "Caro-Kann Defense",
        listOf("e4", "d5") to "Scandinavian Defense",
        listOf("e4", "d6", "d4", "Nf6") to "Pirc Defense",
        listOf("e4", "g6") to "Modern Defense",
        listOf("e4", "Nf6") to "Alekhine Defense",

        // Queen's Pawn (1. d4)
        listOf("d4", "d5", "c4", "e6") to "Queen's Gambit Declined",
        listOf("d4", "d5", "c4", "dxc4") to "Queen's Gambit Accepted",
        listOf("d4", "d5", "c4", "c6") to "Slav Defense",
        listOf("d4", "d5", "c4") to "Queen's Gambit",
        listOf("d4", "d5", "Bf4") to "London System",
        listOf("d4", "Nf6", "Bf4") to "London System",
        listOf("d4", "Nf6", "c4", "g6", "Nc3", "Bg7") to "King's Indian Defense",
        listOf("d4", "Nf6", "c4", "g6", "Nc3", "d5") to "Grünfeld Defense",
        listOf("d4", "Nf6", "c4", "e6", "Nc3", "Bb4") to "Nimzo-Indian Defense",
        listOf("d4", "Nf6", "c4", "e6", "g3") to "Catalan Opening",
        listOf("d4", "Nf6", "c4", "c5") to "Benoni Defense",
        listOf("d4", "f5") to "Dutch Defense",
        listOf("d4", "d5") to "Queen's Pawn Game",

        // Flank Openings
        listOf("c4", "e5") to "English × Reversed Sicilian",
        listOf("c4", "c5") to "English × Symmetrical",
        listOf("c4") to "English Opening",
        listOf("Nf3", "d5") to "Réti Opening",
        listOf("Nf3") to "Zukertort Opening",
        listOf("f4") to "Bird's Opening",
        listOf("b3") to "Nimzo-Larsen Attack",
        listOf("g3") to "King's Fianchetto"
    ).sortedByDescending { it.first.size }

    fun detect(history: List<MoveRecord>): String? {
        if (history.isEmpty()) return null
        val cleanSans = history.take(12).map { it.san.trimEnd('+', '#') }
        for ((pattern, name) in openings) {
            if (cleanSans.size >= pattern.size) {
                var match = true
                for (i in pattern.indices) {
                    if (cleanSans[i] != pattern[i]) {
                        match = false
                        break
                    }
                }
                if (match) return name
            }
        }
        return null
    }
}

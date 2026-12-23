package com.jeysi.chess.model

import androidx.compose.ui.graphics.Color
import com.jeysi.chess.engine.AiDifficulty
import com.jeysi.chess.engine.PieceColor

enum class GameMode(val title: String) {
    VS_AI("Play vs AI"),
    PASS_AND_PLAY("Pass & Play"),
    HOTSPOT_MULTIPLAYER("Hotspot / Wi-Fi"),
    BLUETOOTH_MULTIPLAYER("Bluetooth")
}

enum class TimeControlCategory(val label: String) {
    BULLET("Bullet"),
    BLITZ("Blitz"),
    RAPID("Rapid"),
    UNLIMITED("Unlimited")
}

data class TimeControl(
    val id: String,
    val label: String,
    val category: TimeControlCategory,
    val initialMinutes: Int,
    val incrementSeconds: Int
) {
    val isUnlimited: Boolean get() = initialMinutes <= 0
    val initialMillis: Long get() = initialMinutes * 60_000L
    val incrementMillis: Long get() = incrementSeconds * 1_000L

    fun shortSummary(): String =
        if (isUnlimited) "Unlimited" else "$label · ${category.label}"

    fun pgnLabel(): String = if (isUnlimited) "-" else "${initialMinutes * 60}+$incrementSeconds"

    companion object {
        val presets = listOf(
            TimeControl("bullet_1_0", "1+0", TimeControlCategory.BULLET, 1, 0),
            TimeControl("bullet_2_1", "2+1", TimeControlCategory.BULLET, 2, 1),
            TimeControl("blitz_3_0", "3+0", TimeControlCategory.BLITZ, 3, 0),
            TimeControl("blitz_3_2", "3+2", TimeControlCategory.BLITZ, 3, 2),
            TimeControl("blitz_5_0", "5+0", TimeControlCategory.BLITZ, 5, 0),
            TimeControl("rapid_10_0", "10+0", TimeControlCategory.RAPID, 10, 0),
            TimeControl("rapid_10_5", "10+5", TimeControlCategory.RAPID, 10, 5),
            TimeControl("rapid_15_10", "15+10", TimeControlCategory.RAPID, 15, 10),
            TimeControl("unlimited", "Unlimited", TimeControlCategory.UNLIMITED, 0, 0)
        )

        val default = presets.first { it.id == "rapid_10_0" }

        fun byId(id: String): TimeControl = presets.firstOrNull { it.id == id } ?: default
    }
}

enum class BoardTheme(
    val displayName: String,
    val lightSquare: Color,
    val darkSquare: Color,
    val lastMoveLight: Color,
    val lastMoveDark: Color,
    val selectedSquare: Color,
    val hintHighlight: Color
) {
    CLASSIC_WOOD(
        displayName = "Classic Wood",
        lightSquare = Color(0xFFF0D9B5),
        darkSquare = Color(0xFFB58863),
        lastMoveLight = Color(0xFFEAD78A),
        lastMoveDark = Color(0xFFC5A452),
        selectedSquare = Color(0xFF839669),
        hintHighlight = Color(0xFFC47F2A)
    ),
    EMERALD(
        displayName = "Emerald",
        lightSquare = Color(0xFFEEEED2),
        darkSquare = Color(0xFF769656),
        lastMoveLight = Color(0xFFE7EA8E),
        lastMoveDark = Color(0xFFB2C448),
        selectedSquare = Color(0xFF5C7C42),
        hintHighlight = Color(0xFFC47F2A)
    ),
    SLATE(
        displayName = "Slate",
        lightSquare = Color(0xFFE1E5E8),
        darkSquare = Color(0xFF7D8E9B),
        lastMoveLight = Color(0xFFC2D6E6),
        lastMoveDark = Color(0xFF7096B5),
        selectedSquare = Color(0xFF557693),
        hintHighlight = Color(0xFFC47F2A)
    ),
    OBSIDIAN_MONO(
        displayName = "Obsidian",
        lightSquare = Color(0xFF52525B),
        darkSquare = Color(0xFF1C1C20),
        lastMoveLight = Color(0xFF71717A),
        lastMoveDark = Color(0xFF3F3F46),
        selectedSquare = Color(0xFF8A8A94),
        hintHighlight = Color(0xFFE4E4E7)
    ),
    MIDNIGHT_INDIGO(
        displayName = "Midnight",
        lightSquare = Color(0xFFCBD5E1),
        darkSquare = Color(0xFF334155),
        lastMoveLight = Color(0xFF93C5FD),
        lastMoveDark = Color(0xFF3B6790),
        selectedSquare = Color(0xFF475569),
        hintHighlight = Color(0xFF60A5FA)
    ),
    SMOKED_WALNUT(
        displayName = "Walnut",
        lightSquare = Color(0xFFC8B8A2),
        darkSquare = Color(0xFF4A3A2E),
        lastMoveLight = Color(0xFFD6B87A),
        lastMoveDark = Color(0xFF7A5C35),
        selectedSquare = Color(0xFF6B5340),
        hintHighlight = Color(0xFFD99B38)
    )
}

enum class PieceStyle(val displayName: String) {
    CERAMIC_3D("3D Ceramic"),
    METALLIC_3D("3D Metallic"),
    CLASSIC_3D("3D Classic"),
    BAUHAUS("Bauhaus")
}

data class NewGameConfig(
    val mode: GameMode = GameMode.VS_AI,
    val playerColor: PieceColor = PieceColor.WHITE,
    val aiDifficulty: AiDifficulty = AiDifficulty.CASUAL,
    val timeControl: TimeControl = TimeControl.default
)

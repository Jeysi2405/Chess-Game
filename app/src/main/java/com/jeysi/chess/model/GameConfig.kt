package com.jeysi.chess.model

import androidx.compose.ui.graphics.Color
import com.jeysi.chess.engine.AiDifficulty
import com.jeysi.chess.engine.PieceColor

enum class GameMode(val title: String, val subtitle: String) {
    VS_AI("Play vs AI", "Challenge the built-in engine"),
    PASS_AND_PLAY("Pass & Play", "Two players on one phone"),
    HOTSPOT_MULTIPLAYER("Hotspot / Wi-Fi", "Play over local Wi-Fi or phone hotspot"),
    BLUETOOTH_MULTIPLAYER("Bluetooth", "Direct phone-to-phone Bluetooth match")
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
    val hintHighlight: Color,
    val boardBorder: Color
) {
    CLASSIC_WOOD(
        displayName = "Classic Wood",
        lightSquare = Color(0xFFF0D9B5),
        darkSquare = Color(0xFFB58863),
        lastMoveLight = Color(0xFFF6EA8C),
        lastMoveDark = Color(0xFFD5B552),
        selectedSquare = Color(0xFF829769),
        hintHighlight = Color(0xFF38BDF8),
        boardBorder = Color(0xFF5D4037)
    ),
    EMERALD(
        displayName = "Emerald",
        lightSquare = Color(0xFFEEEED2),
        darkSquare = Color(0xFF769656),
        lastMoveLight = Color(0xFFF6F669),
        lastMoveDark = Color(0xFFBACA2B),
        selectedSquare = Color(0xFF4F7942),
        hintHighlight = Color(0xFF38BDF8),
        boardBorder = Color(0xFF2E4A36)
    ),
    SLATE(
        displayName = "Slate",
        lightSquare = Color(0xFFDEE3E6),
        darkSquare = Color(0xFF788B9A),
        lastMoveLight = Color(0xFFB6D7F2),
        lastMoveDark = Color(0xFF6B9AC4),
        selectedSquare = Color(0xFF4E6E8E),
        hintHighlight = Color(0xFFF59E0B),
        boardBorder = Color(0xFF2B3640)
    )
}

data class NewGameConfig(
    val mode: GameMode = GameMode.VS_AI,
    val playerColor: PieceColor = PieceColor.WHITE,
    val aiDifficulty: AiDifficulty = AiDifficulty.CASUAL,
    val timeControl: TimeControl = TimeControl.default
)

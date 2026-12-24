package com.jeysi.chess.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.jeysi.chess.engine.AiDifficulty
import com.jeysi.chess.engine.ChessVariant
import com.jeysi.chess.engine.PieceColor

enum class AppThemeMode(val label: String) {
    AUTO("Auto"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class MoveInputMode(val label: String) {
    BOTH("Both"),
    TAP("Tap"),
    DRAG("Drag")
}

enum class AnimationSpeed(val label: String, val durationMs: Int) {
    FAST("Fast", 140),
    NORMAL("Normal", 270),
    SLOW("Slow", 440)
}

enum class ComputerPace(val label: String) {
    INSTANT("Instant"),
    NATURAL("Natural"),
    THOUGHTFUL("Deep")
}

enum class SoundPack(
    val displayName: String,
    val subtitle: String,
    val assetFolder: String
) {
    WOOD("Classic Wood", "Lichess studio wood", "standard"),
    WOODLAND("Woodland", "Warm acoustic board", "woodland"),
    THUD("Tournament", "Heavy weighted wood", "thud"),
    LISP("Studio Soft", "Crisp gentle clicks", "lisp"),
    PIANO("Piano", "Acoustic piano notes", "piano"),
    FUTURISTIC("Futuristic", "Sleek synth tones", "futuristic"),
    RETRO("Retro NES", "Classic 8-bit sounds", "nes"),
    SFX("Arcade SFX", "Expressive game audio", "sfx")
}

enum class ProfileAvatar(
    val label: String,
    val bgHex: Long,
    val fgHex: Long
) {
    CLASSIC("Classic", 0xFF27272A, 0xFFFAFAFA),
    EMERALD("Emerald", 0xFF15803D, 0xFFFAFAFA),
    ROYAL("Royal", 0xFF1D4ED8, 0xFFFAFAFA),
    GOLD("Gold", 0xFFD97706, 0xFFFAFAFA),
    CRIMSON("Crimson", 0xFFB91C1C, 0xFFFAFAFA),
    VIOLET("Violet", 0xFF6D28D9, 0xFFFAFAFA),
    TEAL("Teal", 0xFF0F766E, 0xFFFAFAFA),
    ROSE("Rose", 0xFFBE185D, 0xFFFAFAFA)
}

enum class SidePreference(val label: String) {
    WHITE("White"),
    RANDOM("Random"),
    BLACK("Black");

    fun resolve(): PieceColor = when (this) {
        WHITE -> PieceColor.WHITE
        BLACK -> PieceColor.BLACK
        RANDOM -> if (kotlin.random.Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
    }
}

enum class GameMode(val title: String) {
    VS_AI("vs Computer"),
    PASS_AND_PLAY("Pass & Play"),
    COMPUTER_VS_COMPUTER("Comp × Comp"),
    HOTSPOT_MULTIPLAYER("Hotspot / Wi-Fi"),
    BLUETOOTH_MULTIPLAYER("Bluetooth")
}

enum class TimeControlCategory(val label: String) {
    BULLET("Bullet"),
    BLITZ("Blitz"),
    RAPID("Rapid"),
    UNLIMITED("Unlimited")
}

@Immutable
data class TimeControl(
    val id: String,
    val label: String,
    val category: TimeControlCategory,
    val initialMinutes: Int,
    val incrementSeconds: Int,
    val isCustom: Boolean = false
) {
    val isUnlimited: Boolean get() = initialMinutes <= 0
    val initialMillis: Long get() = initialMinutes * 60_000L
    val incrementMillis: Long get() = incrementSeconds * 1_000L

    fun shortSummary(): String = when {
        isUnlimited -> "Unlimited"
        isCustom -> "$label × Custom"
        else -> "$label × ${category.label}"
    }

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

        fun custom(minutes: Int, incrementSeconds: Int): TimeControl {
            val clampedMin = minutes.coerceIn(0, 180)
            val clampedInc = incrementSeconds.coerceIn(0, 60)
            if (clampedMin <= 0) {
                return presets.first { it.id == "unlimited" }
            }
            val matchingPreset = presets.firstOrNull {
                it.initialMinutes == clampedMin && it.incrementSeconds == clampedInc
            }
            if (matchingPreset != null) return matchingPreset
            val cat = when {
                clampedMin <= 2 -> TimeControlCategory.BULLET
                clampedMin <= 5 -> TimeControlCategory.BLITZ
                else -> TimeControlCategory.RAPID
            }
            return TimeControl(
                id = "custom_${clampedMin}_${clampedInc}",
                label = "${clampedMin}+${clampedInc}",
                category = cat,
                initialMinutes = clampedMin,
                incrementSeconds = clampedInc,
                isCustom = true
            )
        }

        fun byId(id: String): TimeControl {
            presets.firstOrNull { it.id == id }?.let { return it }
            if (id.startsWith("custom_")) {
                val parts = id.removePrefix("custom_").split("_")
                if (parts.size == 2) {
                    val m = parts[0].toIntOrNull()
                    val inc = parts[1].toIntOrNull()
                    if (m != null && inc != null) {
                        return custom(m, inc)
                    }
                }
            }
            return default
        }
    }
}

enum class BoardTheme(
    val displayName: String,
    val lightSquare: Color,
    val darkSquare: Color,
    val lastMoveLight: Color,
    val lastMoveDark: Color,
    val lastMoveAccent: Color,
    val selectedSquare: Color,
    val hintHighlight: Color
) {
    CLASSIC_WOOD(
        displayName = "Wood",
        lightSquare = Color(0xFFF0D9B5),
        darkSquare = Color(0xFFB58863),
        lastMoveLight = Color(0xFFF5E68A),
        lastMoveDark = Color(0xFFD5B54D),
        lastMoveAccent = Color(0xFFEAB308),
        selectedSquare = Color(0xFF839669),
        hintHighlight = Color(0xFFC47F2A)
    ),
    EMERALD(
        displayName = "Emerald",
        lightSquare = Color(0xFFEEEED2),
        darkSquare = Color(0xFF769656),
        lastMoveLight = Color(0xFFF6F680),
        lastMoveDark = Color(0xFFBACA34),
        lastMoveAccent = Color(0xFFEAB308),
        selectedSquare = Color(0xFF5C7C42),
        hintHighlight = Color(0xFFC47F2A)
    ),
    SLATE(
        displayName = "Slate",
        lightSquare = Color(0xFFE1E5E8),
        darkSquare = Color(0xFF7D8E9B),
        lastMoveLight = Color(0xFFAAD4F5),
        lastMoveDark = Color(0xFF5D92C4),
        lastMoveAccent = Color(0xFF38BDF8),
        selectedSquare = Color(0xFF4B6D8E),
        hintHighlight = Color(0xFFF59E0B)
    ),
    OBSIDIAN_MONO(
        displayName = "Obsidian",
        lightSquare = Color(0xFF52525B),
        darkSquare = Color(0xFF1C1C20),
        lastMoveLight = Color(0xFF8E8255),
        lastMoveDark = Color(0xFF5C522E),
        lastMoveAccent = Color(0xFFFACC15),
        selectedSquare = Color(0xFF71717A),
        hintHighlight = Color(0xFFE4E4E7)
    ),
    MIDNIGHT_INDIGO(
        displayName = "Midnight",
        lightSquare = Color(0xFFCBD5E1),
        darkSquare = Color(0xFF334155),
        lastMoveLight = Color(0xFF93C5FD),
        lastMoveDark = Color(0xFF2E639B),
        lastMoveAccent = Color(0xFF60A5FA),
        selectedSquare = Color(0xFF475569),
        hintHighlight = Color(0xFF60A5FA)
    ),
    SMOKED_WALNUT(
        displayName = "Walnut",
        lightSquare = Color(0xFFC8B8A2),
        darkSquare = Color(0xFF4A3A2E),
        lastMoveLight = Color(0xFFE2C374),
        lastMoveDark = Color(0xFF8A6732),
        lastMoveAccent = Color(0xFFF59E0B),
        selectedSquare = Color(0xFF6B5340),
        hintHighlight = Color(0xFFD99B38)
    ),
    MARBLE(
        displayName = "Marble",
        lightSquare = Color(0xFFF4F4F5),
        darkSquare = Color(0xFFA1A1AA),
        lastMoveLight = Color(0xFFFEF08A),
        lastMoveDark = Color(0xFFD4B752),
        lastMoveAccent = Color(0xFFEAB308),
        selectedSquare = Color(0xFF71717A),
        hintHighlight = Color(0xFFF59E0B)
    ),
    CRIMSON(
        displayName = "Crimson",
        lightSquare = Color(0xFFF5ECE6),
        darkSquare = Color(0xFF8C3B3B),
        lastMoveLight = Color(0xFFF8D68D),
        lastMoveDark = Color(0xFFB5663C),
        lastMoveAccent = Color(0xFFF59E0B),
        selectedSquare = Color(0xFF6B2A2A),
        hintHighlight = Color(0xFFFACC15)
    ),
    SANDSTONE(
        displayName = "Sandstone",
        lightSquare = Color(0xFFF5E6D3),
        darkSquare = Color(0xFFC07A53),
        lastMoveLight = Color(0xFFFDE08D),
        lastMoveDark = Color(0xFFD99A4E),
        lastMoveAccent = Color(0xFFF59E0B),
        selectedSquare = Color(0xFF9C5E3C),
        hintHighlight = Color(0xFFEAB308)
    ),
    FOREST(
        displayName = "Forest",
        lightSquare = Color(0xFFDCE5D5),
        darkSquare = Color(0xFF3E5C45),
        lastMoveLight = Color(0xFFE3EE8C),
        lastMoveDark = Color(0xFF6C8F44),
        lastMoveAccent = Color(0xFFA3E635),
        selectedSquare = Color(0xFF2D4734),
        hintHighlight = Color(0xFFFACC15)
    ),
    OCEAN(
        displayName = "Ocean",
        lightSquare = Color(0xFFDCEEEF),
        darkSquare = Color(0xFF2E6F79),
        lastMoveLight = Color(0xFFA5E3EC),
        lastMoveDark = Color(0xFF2B8FA0),
        lastMoveAccent = Color(0xFF38BDF8),
        selectedSquare = Color(0xFF21525A),
        hintHighlight = Color(0xFFF59E0B)
    ),
    CARBON(
        displayName = "Carbon",
        lightSquare = Color(0xFF3B3B42),
        darkSquare = Color(0xFF141417),
        lastMoveLight = Color(0xFF6B6342),
        lastMoveDark = Color(0xFF443E24),
        lastMoveAccent = Color(0xFFFACC15),
        selectedSquare = Color(0xFF52525B),
        hintHighlight = Color(0xFFFAFAFA)
    ),
    MAPLE(
        displayName = "Maple",
        lightSquare = Color(0xFFF7E7CE),
        darkSquare = Color(0xFFCA8E4E),
        lastMoveLight = Color(0xFFFBE284),
        lastMoveDark = Color(0xFFDDA53D),
        lastMoveAccent = Color(0xFFEAB308),
        selectedSquare = Color(0xFFA87034),
        hintHighlight = Color(0xFFD97706)
    ),
    ROSEWOOD(
        displayName = "Rosewood",
        lightSquare = Color(0xFFF4E8DF),
        darkSquare = Color(0xFF7B3B3B),
        lastMoveLight = Color(0xFFF7D488),
        lastMoveDark = Color(0xFFA95C3A),
        lastMoveAccent = Color(0xFFF59E0B),
        selectedSquare = Color(0xFF5E2A2A),
        hintHighlight = Color(0xFFFACC15)
    ),
    ESPRESSO(
        displayName = "Espresso",
        lightSquare = Color(0xFFE6D5C3),
        darkSquare = Color(0xFF4E342E),
        lastMoveLight = Color(0xFFEDD082),
        lastMoveDark = Color(0xFF8C6239),
        lastMoveAccent = Color(0xFFF59E0B),
        selectedSquare = Color(0xFF6D4C41),
        hintHighlight = Color(0xFFFACC15)
    ),
    TOURNAMENT(
        displayName = "Tournament",
        lightSquare = Color(0xFFF2F2EB),
        darkSquare = Color(0xFF2D6A4F),
        lastMoveLight = Color(0xFFEFF589),
        lastMoveDark = Color(0xFF529457),
        lastMoveAccent = Color(0xFFA3E635),
        selectedSquare = Color(0xFF1E4E38),
        hintHighlight = Color(0xFFF59E0B)
    ),
    SAGE(
        displayName = "Sage",
        lightSquare = Color(0xFFEBEFE8),
        darkSquare = Color(0xFF7D9478),
        lastMoveLight = Color(0xFFECF28F),
        lastMoveDark = Color(0xFFA1B75A),
        lastMoveAccent = Color(0xFF84CC16),
        selectedSquare = Color(0xFF5E745A),
        hintHighlight = Color(0xFFD97706)
    ),
    ICE(
        displayName = "Ice",
        lightSquare = Color(0xFFF0F6FA),
        darkSquare = Color(0xFF6FA3C7),
        lastMoveLight = Color(0xFFBAE6FD),
        lastMoveDark = Color(0xFF3B82B6),
        lastMoveAccent = Color(0xFF0EA5E9),
        selectedSquare = Color(0xFF477B9E),
        hintHighlight = Color(0xFFF59E0B)
    ),
    NORDIC(
        displayName = "Nordic",
        lightSquare = Color(0xFFE2E8F0),
        darkSquare = Color(0xFF3B536E),
        lastMoveLight = Color(0xFF93C5FD),
        lastMoveDark = Color(0xFF2F6999),
        lastMoveAccent = Color(0xFF38BDF8),
        selectedSquare = Color(0xFF2A3E54),
        hintHighlight = Color(0xFFF59E0B)
    ),
    LAVENDER(
        displayName = "Lavender",
        lightSquare = Color(0xFFF2EEF7),
        darkSquare = Color(0xFF7D6B9E),
        lastMoveLight = Color(0xFFDDD6FE),
        lastMoveDark = Color(0xFF9370DB),
        lastMoveAccent = Color(0xFFA855F7),
        selectedSquare = Color(0xFF5E4E7C),
        hintHighlight = Color(0xFFF59E0B)
    ),
    SAKURA(
        displayName = "Sakura",
        lightSquare = Color(0xFFFDF2F4),
        darkSquare = Color(0xFFC47A8A),
        lastMoveLight = Color(0xFFFDE68A),
        lastMoveDark = Color(0xFFD98B6C),
        lastMoveAccent = Color(0xFFF59E0B),
        selectedSquare = Color(0xFFA05B6B),
        hintHighlight = Color(0xFFEAB308)
    ),
    AMBER(
        displayName = "Amber",
        lightSquare = Color(0xFFFAF0DC),
        darkSquare = Color(0xFFB4652A),
        lastMoveLight = Color(0xFFFDE047),
        lastMoveDark = Color(0xFFD98A2B),
        lastMoveAccent = Color(0xFFEAB308),
        selectedSquare = Color(0xFF8C4C1D),
        hintHighlight = Color(0xFFFACC15)
    ),
    GRAPHITE(
        displayName = "Graphite",
        lightSquare = Color(0xFFD4D4D8),
        darkSquare = Color(0xFF52525B),
        lastMoveLight = Color(0xFFFEF08A),
        lastMoveDark = Color(0xFFA38F3B),
        lastMoveAccent = Color(0xFFEAB308),
        selectedSquare = Color(0xFF3F3F46),
        hintHighlight = Color(0xFFF59E0B)
    ),
    NEWSPAPER(
        displayName = "Newspaper",
        lightSquare = Color(0xFFF8F8F6),
        darkSquare = Color(0xFF343438),
        lastMoveLight = Color(0xFFFEF08A),
        lastMoveDark = Color(0xFF8F7F30),
        lastMoveAccent = Color(0xFFEAB308),
        selectedSquare = Color(0xFF52525B),
        hintHighlight = Color(0xFFF59E0B)
    )
}

enum class PieceStyle(
    val displayName: String,
    val assetFolder: String,
    val is3D: Boolean,
    val isWebp: Boolean = false
) {
    // Front-facing 3D sculpted, wood, metal & shaded sets (28)
    STAUNTY("Staunty", "staunty", true),
    STAUNTY_WOOD("Staunty Wood", "staunty_wood", true),
    MAESTRO("Maestro", "maestro", true),
    MAESTRO_WOOD("Maestro Wood", "maestro_brown", true),
    GOVERNOR("Governor", "governor", true),
    GOVERNOR_PATINA("Patina", "governor_patina", true),
    DUBROVNY("Dubrovny", "dubrovny", true),
    DUBROVNY_WOOD("Dubrovny Wood", "dubrovny_brown", true),
    FRESCA("Fresca", "fresca", true),
    CAMELOT("Camelot", "fresca_camelot", true),
    CALIENTE("Caliente", "caliente", true),
    GIOCO("Gioco", "gioco", true),
    GIOCO_WOOD("Gioco Wood", "gioco_wood", true),
    GIOCO_METAL("Gioco Metal", "gioco_metal", true),
    SPATIAL("Spatial", "spatial", true),
    TATIANA("Tatiana", "tatiana", true),
    TATIANA_WOOD("Tatiana Wood", "tatiana_wood", true),
    COMPANION("Companion", "companion", true),
    MONARCHY("Monarchy", "monarchy", true, isWebp = true),
    FANTASY("Fantasy", "fantasy", true),
    ANARCANDY("Anarcandy", "anarcandy", true),
    SHAHI_IVORY("Shahi Ivory", "shahi-ivory-brown", true),
    RHOSGFX("RhosGFX", "rhosgfx", true),
    RIOHACHA("Riohacha", "riohacha", true),
    PAPERCUT("Papercut", "papercut", true),
    FREESTAUNTON("FreeStaunton", "freestaunton", true),
    MAYA("Maya", "maya", true),
    KILFIGER("Kilfiger", "kilfiger", true),

    // Crisp 2D classic & minimal sets (16)
    CBURNETT("Classic 2D", "cburnett", false),
    MERIDA("Merida", "merida", false),
    CARDINAL("Cardinal", "cardinal", false),
    KOSAL("Kosal", "kosal", false),
    CELTIC("Celtic", "celtic", false),
    PIXEL("Pixel", "pixel", false),
    ALPHA("Alpha", "alpha", false),
    CALIFORNIA("California", "california", false),
    CHESSNUT("Chessnut", "chessnut", false),
    COOKE("Cooke", "cooke", false),
    LEIPZIG("Leipzig", "leipzig", false),
    PIROUETTI("Pirouetti", "pirouetti", false),
    MINIMAL_WARMTH("Warmth", "minimal-warmth", false),
    KIWEN_SUWI("Kiwen Suwi", "kiwen-suwi", false),
    REILLYCRAIG("Reilly", "reillycraig", false),
    HORSEY("Horsey", "horsey", false)
}

@Immutable
data class NewGameConfig(
    val mode: GameMode = GameMode.VS_AI,
    val variant: ChessVariant = ChessVariant.STANDARD,
    val sidePreference: SidePreference = SidePreference.WHITE,
    val playerColor: PieceColor = PieceColor.WHITE,
    val aiDifficulty: AiDifficulty = AiDifficulty.CASUAL,
    val timeControl: TimeControl = TimeControl.default
)

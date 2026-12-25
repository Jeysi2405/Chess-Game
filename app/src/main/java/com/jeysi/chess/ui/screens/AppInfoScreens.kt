package com.jeysi.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.BuildConfig
import com.jeysi.chess.ui.components.OutlineCloseButton
import com.jeysi.chess.ui.theme.ChessTheme

val APP_CHANGELOG = listOf(
    "v1.49.0" to listOf(
        "+ Added an evaluation bar, captured pieces, move ratings, and playback speed controls (0.5× / 1× / 2×) to Match Replay.",
        "+ Added an \"Unsolved\" filter in Puzzle Browse and a Daily Puzzle streak counter.",
        "+ Added automatic castling detection and FEN copy/paste import in Board Editor.",
        "~ Added opening variety and a search time cap to the Computer so Master games feel fresher and never stall.",
        "~ Moved the 500-puzzle library loading to the background for faster app startup."
    ),
    "v1.48.0" to listOf(
        "~ Paused local game clocks and Puzzle Rush/Storm timers automatically while Settings is open or when the app is minimized.",
        "~ Saved your chosen Computer difficulty across app restarts.",
        "~ Fixed Undo freezing when playing Black against the Computer, and kept the opening name and saved game in sync after undoing.",
        "~ Added full legality checks in Board Editor (no pawns on rank 1 or 8, no touching kings, and no opponent king already in check).",
        "~ Guided the in-app updater to Android's \"Install unknown apps\" permission screen when needed before installing."
    ),
    "v1.47.0" to listOf(
        "+ Added 500 real puzzles (520 total offline) across 6 themes and 4 difficulty levels.",
        "+ Added 5 puzzle modes: Daily Puzzle, Practice, Puzzle Rush, Puzzle Storm, and Puzzle Streak with saved best scores.",
        "~ Redesigned the puzzle gameplay screen with side-to-move emblems, difficulty strength bars, step progress bars, live run history pills, countdown timers, and solve feedback."
    ),
    "v1.46.0" to listOf(
        "+ Added quick Auto-Flip toggles for Pass & Play on both the Main Screen and gameplay top bar.",
        "~ Redesigned the bottom Nav Bar across Gameplay, Puzzles, and Match Replay into a cleaner floating pill with tactile press highlights.",
        "~ Upgraded animations across screens, overlays, sheets, switches, accordions, and player turns with smoother deceleration and spring motion."
    ),
    "v1.45.0" to listOf(
        "~ Redesigned Multiplayer (Hotspot/Wi-Fi & Bluetooth) with a smooth sliding switcher, cleaner Host/Join cards, and refined nearby host rows.",
        "~ Redesigned Other Chess Game with unified variant icon tiles, check circles, and matching Tool rows.",
        "~ Redesigned Board Editor with a pinned bottom action bar and cleaner piece docks.",
        "~ Redesigned Chess Clock with cleaner status pills, larger tabular timers, and move/increment footers.",
        "~ Redesigned Match History with All/Wins/Draws/Losses filters, crisp outcome tiles, and wrapped rating badges."
    ),
    "v1.44.0" to listOf(
        "~ Redesigned the Time Control sheet with Presets and Custom tabs, balanced Bento time cards, a full-width Unlimited card, and a live custom clock preview.",
        "~ Redesigned the Computer Level sheet with minimalist 4-bar strength indicators and clean check circles inside one unified card."
    ),
    "v1.43.0" to listOf(
        "~ Redesigned the main screen with balanced Bento cards, uniform icon tiles, clear mode check indicators, a Puzzles progress bar, and a dynamic Start button.",
        "~ Added smooth animated match setup options and a subtle top header divider on scroll."
    ),
    "v1.42.0" to listOf(
        "~ Redesigned Settings with cleaner unified cards, aligned icons, clearer subtitles, and a safer confirmation before resetting stats.",
        "- Removed unused code, dead theme tokens, and unsafe checks across the app for cleaner performance."
    ),
    "v1.41.0" to listOf(
        "~ Fixed green tile marks getting stuck on empty squares after tapping during the opponent's turn.",
        "~ Cleaned up background tasks, network connections, sockets, and sound memory so the app stays fast and leak-free.",
        "~ Saved multiplayer draw matches to Match History and Stats, and prevented opening splash replays on config changes.",
        "~ Improved Match Replay and Board Editor layouts so bottom controls fit cleanly on smaller screens."
    ),
    "v1.40.0" to listOf(
        "~ Fixed the gameplay bottom toolbar getting squished on smaller screens by pinning it cleanly to the bottom bar.",
        "~ Made the Opening Name appear briefly for 3.5 seconds when detected, then fade away cleanly.",
        "~ Fixed Tap-to-Move not triggering moves inside Puzzles and safely cancelled pending opponent replies on Retry or Skip."
    ),
    "v1.39.0" to listOf(
        "+ Added Interactive Board Replay from Match History with Start, Prev, Auto-Play, Next, End, and Flip controls.",
        "+ Added Post-Game Accuracy % and Move Rating Breakdown on the Game Over card and inside Match History.",
        "+ Added Drag-to-Paint in Board Editor so you can slide across squares to place or erase pieces quickly.",
        "+ Added a quick Move-Rating Legend sheet right on the move history bar.",
        "+ Added a standalone two-player Chess Clock (OTB Timer) under Other Chess Game → Tools."
    ),
    "v1.38.0" to listOf(
        "+ Added Random side option alongside White and Black on Home and Multiplayer host settings.",
        "+ Added your chosen Profile Avatar to your player strip during gameplay (and a Computer icon for bots).",
        "+ Added wrong-move shake, red flash, error sound, and haptic feedback in Puzzles.",
        "~ Saved and restored full move history and opening names when resuming auto-saved games.",
        "~ Made the Board Editor chessboard crisp and square to match Gameplay and Settings Preview."
    ),
    "v1.37.0" to listOf(
        "~ Reserved a fixed space for the Computer thinking badge so the opponent strip and chessboard never shift when it appears."
    ),
    "v1.36.0" to listOf(
        "~ Moved the Computer thinking badge and 3-dot animation cleanly outside of the opponent's name strip."
    ),
    "v1.35.0" to listOf(
        "~ Updated all Settings switches to a Minimal Pill Switch with a morphing Check/Dash indicator.",
        "~ Slowed down and polished the Bento Grid King Reveal app opening animation for a calmer entrance."
    ),
    "v1.34.0" to listOf(
        "+ Added the Bento Grid King Reveal app opening animation.",
        "~ Redesigned all Settings switches to a crisp Outlined Track + Dot style."
    ),
    "v1.33.0" to listOf(
        "+ Upgraded Sound Effects with 8 authentic open-source Lichess sound packs (Classic Wood, Woodland, Tournament, Studio Soft, Piano, Futuristic, Retro NES, Arcade SFX) plus real Atomic explosions.",
        "+ Added Profile Settings inside Multiplayer to edit your display name and pick a profile avatar.",
        "+ Added an in-app Legal screen inside Settings.",
        "~ Moved the Computer thinking badge and 3-dot animation above the opponent's name.",
        "~ Made the move history bar show 3 swipeable moves at a time with full, uncut text.",
        "~ Made the chessboard crisp and square (no rounded corners) in both gameplay and settings preview.",
        "~ Upgraded chess piece movement with smooth lift and tactile landing settle.",
        "- Removed the outline around the player person icon and all X close buttons."
    ),
    "v1.32.0" to listOf(
        "+ Added 8 selectable Sound Effect packs in Settings (Classic Wood, Marble, Crystal Glass, Tournament, Bamboo, Mechanical, Retro 8-Bit, Minimal Soft) with live audio preview.",
        "+ Added King check micro-shake, smooth 3D board flip dip, animated hint arrow draw-in, and rolling stat & eval numbers.",
        "~ Moved the Computer thinking indicator beside the opponent's name with an animated 3-dot wave.",
        "- Removed the loading spinner from the top bar when the Computer is thinking."
    ),
    "v1.31.0" to listOf(
        "+ Added tactile press-bounce springs across Bento cards, buttons, and Match History cards.",
        "+ Added smooth staggered entrance animations on Home, Other Chess Game, and Match History screens.",
        "+ Added spring pop-in animation for the move-rating badge on the chessboard.",
        "+ Added capture impact burst and fiery Atomic Chess explosion shockwave animations on the board."
    ),
    "v1.30.0" to listOf(
        "+ Added Match History icon right beside the Settings icon on the home screen.",
        "- Removed the left and right step arrows from the gameplay move history bar."
    ),
    "v1.29.0" to listOf(
        "~ Added distinct accent colors for Hint (amber), Draw (blue), and Resign (red) buttons in the gameplay toolbar.",
        "- Removed the move rating pill from the top bar (ratings remain on the board and move history)."
    ),
    "v1.28.0" to listOf(
        "+ Added floating move-rating badge on the chessboard's last-move square.",
        "~ Added a subtle rounded frame, elevation, and inner bevel highlight to the chessboard.",
        "~ Applied tabular digits across clocks, move numbers, scores, and stats so numbers stay aligned.",
        "~ Added subtle surface shading to selected Bento cards and the floating gameplay toolbar.",
        "~ Dimmed the inactive player's clock and added a pulsing outline ring when time is under 30 seconds."
    ),
    "v1.27.0" to listOf(
        "~ Enabled R8 optimization and resource shrinking for a smaller, faster app.",
        "~ Cached the chessboard background layer and added a memory-bounded piece bitmap cache for smoother animations and lower RAM usage.",
        "~ Added a Zobrist transposition table and killer-move ordering to make the Computer think faster.",
        "~ Isolated chess clock ticks so ticking timers no longer redraw the board or move list.",
        "~ Marked core game and UI state models as immutable to reduce unnecessary UI redraws."
    ),
    "v1.26.0" to listOf(
        "+ Added live rating for every move (Brilliant, Great, Best, Good, Inaccuracy, Mistake, Blunder) in gameplay and move history.",
        "+ Added Match History to save finished games with results, openings, and expandable move lists.",
        "~ Separated Reset Puzzle Progress and Reset Default Settings into their own dedicated Reset section in Settings."
    ),
    "v1.25.0" to listOf(
        "~ Made Other Chess Game a full-screen page with Chess Variants, Opponent selector, Board Editor, and a pinned Start button."
    ),
    "v1.24.0" to listOf(
        "+ Added Atomic Chess, Horde Chess, and Fog of War (Dark Chess) under Other Chess Game.",
        "+ Added Computer vs Computer spectator mode with Pause / Resume.",
        "+ Added Opening Name Detector, Auto-Save & Resume Game, Player Stats & Streaks, Board Editor, and Premoves.",
        "+ Added Exit Chess confirmation prompt when pressing Back on the home screen.",
        "+ Added PREVIEW label above the Settings mini-board preview.",
        "~ Updated Other Chess Game to use a Chess Pawn icon and Controls & Gameplay to use a Controller icon."
    ),
    "v1.23.0" to listOf(
        "+ Added Controls & Gameplay settings: Confirm Moves, Move Input Mode (Both / Tap / Drag), Animation Speed (Fast / Normal / Slow), and Computer Pace (Instant / Natural / Deep).",
        "+ Added Check Highlight toggle, Low-Time Alert (< 30s audio & haptic alert), and Reset Puzzle Progress / Reset Default Settings options.",
        "~ Pinned the home screen header (app logo, Chess title, Update icon, Settings icon) right below the status bar at the very top."
    ),
    "v1.22.0" to listOf(
        "+ Added Live Eval Bar above the chessboard with a Display Options toggle.",
        "+ Added 20 Built-in Offline Puzzles (Mate in 1, Mate in 2, and Tactics) with hints, auto-replies, and saved progress.",
        "+ Added Chess960 (Fischer Random) under Other Chess Game with official randomized openings and Chess960 castling."
    ),
    "v1.21.0" to listOf(
        "+ Added custom animated victory celebration & redesigned Game Over prompt screen with Review, New Game, and Quit actions.",
        "~ Filtered Bluetooth scan to display only eligible Chess hosts (plus optional paired phones) instead of unrelated Bluetooth devices.",
        "~ Updated Other Chess Game card to use a Chess Knight icon.",
        "~ Made Computer thinking time longer and more varied randomly for a natural pace.",
        "- Removed decorative status dots and trailing ellipsis dots across the UI."
    ),
    "v1.20.0" to listOf(
        "+ Added 3 new chess variants under Other Chess Game: Losers Chess, King of the Hill, and Three-Check.",
        "+ Added synthesized wooden Sound Effects and crisp Haptic Feedback for moves, captures, castling, check, and game over.",
        "+ Added Mac Chess style Spoken Moves voice announcer using Android Text-to-Speech.",
        "+ Added Sound Effects, Haptic Feedback, and Spoken Moves toggles inside Settings."
    ),
    "v1.19.0" to listOf(
        "+ Added Mac Chess variants: Crazyhouse (with reserve drop tray) and Suicide / Antichess.",
        "+ Added Other Chess Game menu card under vs Computer on the home screen.",
        "~ Simplified Leave Game prompt to ask Quit or Keep Playing.",
        "~ Updated app logo beside Chess to match the exact launcher icon.",
        "~ Replaced middle dot separators with × between paired labels.",
        "~ Updated Changelog and update notes to use +, ~, and - prefixes."
    ),
    "v1.18.0" to listOf(
        "+ Added a Leave Game confirmation prompt when backing out of a match.",
        "+ Made gameplay move history expandable into a full 2-column move list.",
        "+ Added app logo beside Chess and icons for Auto, Light, and Dark appearance.",
        "~ Improved chess piece contrast against backgrounds across Settings, promotions, and captured trays.",
        "~ Made the Computer pause naturally before moving and renamed AI to Computer / vs Computer.",
        "~ Auto-focused expanded Settings menus into view.",
        "- Removed the outline box around the Display settings icon."
    ),
    "v1.17.0" to listOf(
        "+ Added 12 new board themes: Maple, Rosewood, Espresso, Tournament, Sage, Ice, Nordic, Lavender, Sakura, Amber, Graphite, and Newspaper (24 themes total)."
    ),
    "v1.16.0" to listOf(
        "+ Added 14 more open-source 3D chess piece sets: Staunty Wood, Maestro Wood, Patina, Dubrovny Wood, Camelot, Gioco Wood, Gioco Metal, Tatiana Wood, RhosGFX, Riohacha, Papercut, FreeStaunton, Maya, and Kilfiger (28 3D sets, 44 total)."
    ),
    "v1.15.0" to listOf(
        "+ Added 18 more open-source chess piece sets (8 sculpted 3D and 10 crisp 2D sets).",
        "~ Upgraded piece rendering to high-DPI bitmaps with aspect-ratio fitting, clean board margins, crisp pixel scaling, and softer 3D shadows.",
        "~ Made Display settings a clean collapsible menu."
    ),
    "v1.14.0" to listOf(
        "+ Added 7 new Display settings: Last Move Highlight, Piece Animations, Auto-Flip Board, Move History Bar, Captured Pieces & Score, Keep Screen Awake, and Auto-Queen Promotion."
    ),
    "v1.13.0" to listOf(
        "+ Added customizable match time controls directly inside the Multiplayer lobby.",
        "+ Added dedicated Auto, Light, and Dark app theme modes with matching system bars.",
        "~ Unified Wi-Fi/Hotspot and Bluetooth into one Multiplayer card opening the lobby directly.",
        "~ Turned Board Theme, 3D Chess Pieces, and 2D Chess Pieces into collapsible menus."
    ),
    "v1.12.0" to listOf(
        "+ Added 6 front-facing 3D sculpted sets and 6 crisp 2D piece sets.",
        "+ Expanded board themes to 12 curated designs.",
        "+ Added a live pulsing TURN indicator and turn status in gameplay.",
        "~ Fixed the last-move indicator with tinted squares and accent borders."
    ),
    "v1.11.0" to listOf(
        "+ Added studio-rendered 3D chess piece sets.",
        "~ Upgraded move history into an interactive pill timeline with step arrows and board review."
    ),
    "v1.10.0" to listOf(
        "+ Added realistic parabolic piece glide, ground shadows, captured-piece fade, and pop-in legal dots.",
        "+ Added a live mini chessboard preview inside Settings.",
        "- Removed harsh default click ripples in favor of smooth spring animations."
    ),
    "v1.9.0" to listOf(
        "~ Upgraded 3D chess piece shading and subtle board square lighting.",
        "~ Fixed text contrast and refined Settings and Changelog layouts."
    ),
    "v1.8.0" to listOf(
        "+ Added smooth sliding piece animations and full-screen Settings.",
        "~ Fixed Back navigation to return to the exact previous screen.",
        "- Removed PGN export and history sheet."
    ),
    "v1.7.0" to listOf(
        "~ Moved rank numbers and file letters inside board squares.",
        "~ Made legal move dots adapt to each board theme."
    ),
    "v1.6.0" to listOf(
        "+ Added Obsidian, Midnight, and Walnut board themes.",
        "~ Switched all text and numbers to Google Sans.",
        "- Removed unused fonts and code."
    ),
    "v1.5.0" to listOf(
        "+ Added download indicator when updates are available.",
        "~ Made Changelog full-screen with outlined close buttons."
    ),
    "v1.4.0" to listOf(
        "~ Updated app logo to the Bento Grid King monochrome icon."
    ),
    "v1.3.0" to listOf(
        "+ Added Android notifications for available updates and in-app Changelog viewer.",
        "~ Made gameplay bottom bar a floating rounded pill."
    ),
    "v1.2.0" to listOf(
        "~ Switched to deep dark monochrome theme with outlined Bento cards and rounded buttons."
    ),
    "v1.0.0" to listOf(
        "+ Initial release with full chess rules, Computer, Pass & Play, Hotspot/Wi-Fi, Bluetooth, clocks, hints, and in-app updates."
    )
)

@Composable
fun LegalFullScreen(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val c = ChessTheme.colors
    val scrollState = rememberScrollState()
    val showDivider by remember { derivedStateOf { scrollState.value > 8 } }
    val dividerAlpha by animateFloatAsState(
        targetValue = if (showDivider) 1f else 0f,
        animationSpec = tween(160),
        label = "legalDivider"
    )

    val legalSections = remember {
        listOf(
            "Privacy" to listOf(
                "All games, match history, puzzle progress, player stats, and settings are stored only on your device.",
                "This app does not collect personal data, does not track your activity, and includes no ads.",
                "Internet access is used only to check for app updates from GitHub Releases and to play local Wi-Fi or Hotspot matches with nearby players."
            ),
            "Open-Source Artwork, Puzzles & Sounds" to listOf(
                "Chess piece designs and sound effect packs include open-source community sets created by Lichess contributors and independent chess artists under their respective open-source and Creative Commons licenses.",
                "Built-in chess puzzles include positions from the Lichess Open Puzzle Database released under the CC0 1.0 Public Domain license.",
                "Interface icons are sourced from Phosphor Icons under the MIT License."
            ),
            "Terms & Disclaimer" to listOf(
                "Chess is provided as-is for personal entertainment and practice.",
                "Version ${BuildConfig.VERSION_NAME} — Built for distraction-free chess on Android."
            )
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = c.screenBg,
        contentColor = c.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LEGAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textMuted,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Privacy & Licenses",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.textPrimary
                    )
                }
                OutlineCloseButton(onClick = onClose)
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = c.divider,
                modifier = Modifier.alpha(dividerAlpha)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                legalSections.forEach { (heading, paragraphs) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.cardBg)
                            .border(1.dp, c.border, RoundedCornerShape(20.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        paragraphs.forEach { body ->
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun ChangelogFullScreen(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val c = ChessTheme.colors
    val scrollState = rememberScrollState()
    val showDivider by remember { derivedStateOf { scrollState.value > 8 } }
    val dividerAlpha by animateFloatAsState(
        targetValue = if (showDivider) 1f else 0f,
        animationSpec = tween(160),
        label = "changelogDivider"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = c.screenBg,
        contentColor = c.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CHANGELOG",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textMuted,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Version History",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.textPrimary
                    )
                }
                OutlineCloseButton(onClick = onClose)
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = c.divider,
                modifier = Modifier.alpha(dividerAlpha)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                APP_CHANGELOG.forEachIndexed { index, (version, items) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.cardBg)
                            .border(1.dp, c.border, RoundedCornerShape(20.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = version,
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary
                            )
                            if (index == 0) {
                                Text(
                                    text = "Latest",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.accentFg,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(c.accentBg)
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        items.forEach { entry ->
                            ChangelogBulletRow(entry)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun ChangelogBulletRow(entry: String) {
    val c = ChessTheme.colors
    val trimmed = entry.trim()
    val symbol = when {
        trimmed.startsWith("+") -> "+"
        trimmed.startsWith("~") -> "~"
        trimmed.startsWith("-") -> "-"
        else -> "+"
    }
    val body = if (trimmed.startsWith("+") || trimmed.startsWith("~") || trimmed.startsWith("-")) {
        trimmed.drop(1).trim()
    } else {
        trimmed
    }
    val symbolColor = when (symbol) {
        "+" -> c.turnDot
        "-" -> c.danger
        else -> c.textPrimary
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = symbolColor,
            modifier = Modifier.width(18.dp)
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary,
            modifier = Modifier.weight(1f)
        )
    }
}

fun formatUpdateNotes(raw: String): List<String> {
    val lines = raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .map { it.trimStart('#').trim() }
        .filterNot { it.startsWith("what's new", ignoreCase = true) }
        .map { line ->
            val cleaned = line.replace("**", "").trim()
            when {
                cleaned.startsWith("+ ") || cleaned.startsWith("~ ") || cleaned.startsWith("- ") -> cleaned
                cleaned.startsWith("* ") -> "+ " + cleaned.removePrefix("* ").trim()
                cleaned.startsWith("• ") -> "+ " + cleaned.removePrefix("• ").trim()
                else -> cleaned
            }
        }
        .filter { it.isNotBlank() }
        .toList()
    return lines.ifEmpty { listOf("~ New improvements and fixes.") }
}

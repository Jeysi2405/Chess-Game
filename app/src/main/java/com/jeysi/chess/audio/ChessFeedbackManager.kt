package com.jeysi.chess.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import com.jeysi.chess.engine.ChessVariant
import com.jeysi.chess.engine.GameStatus
import com.jeysi.chess.engine.MoveRecord
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.model.SoundPack
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Low-latency SoundPool playback using open-source Lichess chess sound packs,
 * crisp haptic feedback, and Mac Chess style spoken move announcements via TextToSpeech.
 */
class ChessFeedbackManager(context: Context) {

    enum class SoundKind(val fileName: String) {
        MOVE("Move.ogg"),
        CAPTURE("Capture.ogg"),
        CASTLE("Move.ogg"),
        CHECK("Check.ogg"),
        EXPLOSION("Explosion.mp3"),
        GAME_OVER("Victory.ogg"),
        DRAW("Draw.ogg"),
        LOW_TIME("LowTime.ogg"),
        WRONG("Error.ogg")
    }

    private val appContext = context.applicationContext
    private val loadedIds = ConcurrentHashMap<Pair<SoundPack, SoundKind>, Int>()
    private val readyIds = ConcurrentHashMap.newKeySet<Int>()
    private val pendingPlayIds = ConcurrentHashMap.newKeySet<Int>()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
        .apply {
            setOnLoadCompleteListener { pool, sampleId, status ->
                if (status == 0) {
                    readyIds.add(sampleId)
                    if (pendingPlayIds.remove(sampleId)) {
                        pool.play(sampleId, 1f, 1f, 1, 0, 1f)
                    }
                } else {
                    pendingPlayIds.remove(sampleId)
                }
            }
        }

    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady = false

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun ensureTtsInitialized() {
        if (tts != null) return
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    tts?.setSpeechRate(1.04f)
                    ttsReady = true
                }
            }
        }
    }

    fun onMoveFeedback(
        record: MoveRecord,
        nextStatus: GameStatus,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        spokenEnabled: Boolean,
        soundPack: SoundPack = SoundPack.WOOD,
        variant: ChessVariant = ChessVariant.STANDARD
    ) {
        val isDrawOver = nextStatus is GameStatus.Stalemate ||
            nextStatus is GameStatus.DrawInsufficientMaterial ||
            nextStatus is GameStatus.DrawThreefoldRepetition ||
            nextStatus is GameStatus.DrawFiftyMoveRule ||
            nextStatus is GameStatus.DrawAgreement ||
            nextStatus is GameStatus.DrawTimeoutInsufficientMaterial

        val kind = when {
            variant == ChessVariant.ATOMIC && record.captured != null -> SoundKind.EXPLOSION
            isDrawOver -> SoundKind.DRAW
            nextStatus.isGameOver -> SoundKind.GAME_OVER
            nextStatus is GameStatus.Check -> SoundKind.CHECK
            record.move.isCastleKingside || record.move.isCastleQueenside -> SoundKind.CASTLE
            record.captured != null -> SoundKind.CAPTURE
            else -> SoundKind.MOVE
        }

        if (soundEnabled) {
            playSound(soundPack, kind)
        }
        if (hapticsEnabled) {
            triggerHaptic(kind)
        }
        if (spokenEnabled) {
            ensureTtsInitialized()
            speakMove(record, nextStatus)
        }
    }

    fun previewSoundPack(pack: SoundPack) {
        playSound(pack, SoundKind.MOVE)
    }

    fun playLowTimeAlert(
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        soundPack: SoundPack = SoundPack.WOOD
    ) {
        if (soundEnabled) playSound(soundPack, SoundKind.LOW_TIME)
        if (hapticsEnabled) triggerHaptic(SoundKind.LOW_TIME)
    }

    fun playWrongMoveFeedback(
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        soundPack: SoundPack = SoundPack.WOOD
    ) {
        if (soundEnabled) playSound(soundPack, SoundKind.WRONG)
        if (hapticsEnabled) triggerHaptic(SoundKind.WRONG)
    }

    private fun pruneOtherSoundPacksIfNeeded(activePack: SoundPack) {
        if (loadedIds.size <= 16) return
        val toEvict = loadedIds.entries.filter { it.key.first != activePack }
        for ((evictKey, sampleId) in toEvict) {
            if (loadedIds.remove(evictKey, sampleId)) {
                readyIds.remove(sampleId)
                pendingPlayIds.remove(sampleId)
                runCatching { soundPool.unload(sampleId) }
            }
        }
    }

    private fun playSound(pack: SoundPack, kind: SoundKind) {
        val key = pack to kind
        val existing = loadedIds[key]
        if (existing != null) {
            if (readyIds.contains(existing)) {
                soundPool.play(existing, 1f, 1f, 1, 0, 1f)
            } else {
                pendingPlayIds.add(existing)
            }
            return
        }

        pruneOtherSoundPacksIfNeeded(pack)
        runCatching {
            val assetPath = "sounds/${pack.assetFolder}/${kind.fileName}"
            val afd = runCatching { appContext.assets.openFd(assetPath) }
                .getOrElse { appContext.assets.openFd("sounds/standard/${kind.fileName}") }
            afd.use { fd ->
                val sampleId = soundPool.load(fd, 1)
                if (sampleId != 0) {
                    loadedIds[key] = sampleId
                    pendingPlayIds.add(sampleId)
                }
            }
        }
    }

    private fun triggerHaptic(kind: SoundKind) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            val effect = when (kind) {
                SoundKind.MOVE -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                    } else {
                        VibrationEffect.createOneShot(14L, 90)
                    }
                }
                SoundKind.CAPTURE, SoundKind.CASTLE -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                    } else {
                        VibrationEffect.createOneShot(24L, 150)
                    }
                }
                SoundKind.CHECK, SoundKind.LOW_TIME, SoundKind.WRONG -> {
                    VibrationEffect.createWaveform(longArrayOf(0L, 24L, 45L, 28L), intArrayOf(0, 175, 0, 210), -1)
                }
                SoundKind.EXPLOSION, SoundKind.GAME_OVER, SoundKind.DRAW -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                    } else {
                        VibrationEffect.createOneShot(45L, 220)
                    }
                }
            }
            v.vibrate(effect)
        }
    }

    private fun speakMove(record: MoveRecord, nextStatus: GameStatus) {
        val text = buildSpokenPhrase(record, nextStatus)
        if (ttsReady) {
            runCatching {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "chess_move_${System.nanoTime()}")
            }
        }
    }

    private fun buildSpokenPhrase(record: MoveRecord, nextStatus: GameStatus): String {
        val move = record.move
        val sb = StringBuilder()

        when {
            move.isCastleKingside -> sb.append("Castle kingside")
            move.isCastleQueenside -> sb.append("Castle queenside")
            move.dropPiece != null -> {
                sb.append("Drop ")
                sb.append(pieceSpokenName(move.dropPiece))
                sb.append(" on ")
                sb.append(squareSpoken(move.to.toAlgebraic()))
            }
            else -> {
                sb.append(pieceSpokenName(record.piece.type))
                if (record.captured != null) {
                    sb.append(" takes ")
                } else {
                    sb.append(" to ")
                }
                sb.append(squareSpoken(move.to.toAlgebraic()))
                if (move.promotion != null) {
                    sb.append(", promotes to ")
                    sb.append(pieceSpokenName(move.promotion))
                }
            }
        }

        when (nextStatus) {
            is GameStatus.Check -> sb.append(", check")
            is GameStatus.Checkmate -> {
                val winner = if (nextStatus.winner == PieceColor.WHITE) "White" else "Black"
                sb.append(", checkmate! $winner wins")
            }
            is GameStatus.VariantWin -> sb.append(", ${nextStatus.reason}")
            GameStatus.Stalemate -> sb.append(", stalemate")
            else -> Unit
        }
        return sb.toString()
    }

    private fun pieceSpokenName(type: PieceType): String = when (type) {
        PieceType.PAWN -> "Pawn"
        PieceType.KNIGHT -> "Knight"
        PieceType.BISHOP -> "Bishop"
        PieceType.ROOK -> "Rook"
        PieceType.QUEEN -> "Queen"
        PieceType.KING -> "King"
    }

    private fun squareSpoken(alg: String): String {
        if (alg.length != 2) return alg
        val file = when (alg[0]) {
            'a' -> "A"
            'b' -> "B"
            'c' -> "C"
            'd' -> "D"
            'e' -> "E"
            'f' -> "F"
            'g' -> "G"
            'h' -> "H"
            else -> alg[0].toString()
        }
        return "$file ${alg[1]}"
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
            soundPool.release()
        }
        tts = null
        ttsReady = false
    }
}

package com.jeysi.chess.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import com.jeysi.chess.engine.GameStatus
import com.jeysi.chess.engine.MoveRecord
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Self-contained sound synthesizer (wooden move/capture/castle/check/game-over audio),
 * crisp haptic feedback, and Mac Chess style spoken move announcements via TextToSpeech.
 */
class ChessFeedbackManager(context: Context) {

    enum class SoundKind { MOVE, CAPTURE, CASTLE, CHECK, GAME_OVER, LOW_TIME }

    private val appContext = context.applicationContext
    private val audioExecutor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050

    private val movePcm: ShortArray by lazy { synthesizeWoodTap(durationMs = 75, baseFreq = 195.0, punch = 0.78) }
    private val capturePcm: ShortArray by lazy { synthesizeWoodCapture() }
    private val castlePcm: ShortArray by lazy { synthesizeCastleDoubleTap() }
    private val checkPcm: ShortArray by lazy { synthesizeCheckChime() }
    private val gameOverPcm: ShortArray by lazy { synthesizeGameOverChord() }
    private val lowTimePcm: ShortArray by lazy { synthesizeLowTimePip() }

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
        spokenEnabled: Boolean
    ) {
        val kind = when {
            nextStatus.isGameOver -> SoundKind.GAME_OVER
            nextStatus is GameStatus.Check -> SoundKind.CHECK
            record.move.isCastleKingside || record.move.isCastleQueenside -> SoundKind.CASTLE
            record.captured != null -> SoundKind.CAPTURE
            else -> SoundKind.MOVE
        }

        if (soundEnabled) {
            playSound(kind)
        }
        if (hapticsEnabled) {
            triggerHaptic(kind)
        }
        if (spokenEnabled) {
            ensureTtsInitialized()
            speakMove(record, nextStatus)
        }
    }

    fun playLowTimeAlert(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) playSound(SoundKind.LOW_TIME)
        if (hapticsEnabled) triggerHaptic(SoundKind.LOW_TIME)
    }

    private fun playSound(kind: SoundKind) {
        val pcm = when (kind) {
            SoundKind.MOVE -> movePcm
            SoundKind.CAPTURE -> capturePcm
            SoundKind.CASTLE -> castlePcm
            SoundKind.CHECK -> checkPcm
            SoundKind.GAME_OVER -> gameOverPcm
            SoundKind.LOW_TIME -> lowTimePcm
        }
        audioExecutor.execute {
            runCatching {
                val byteCount = pcm.size * 2
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val track = AudioTrack(
                    attrs,
                    format,
                    byteCount,
                    AudioTrack.MODE_STATIC,
                    android.media.AudioManager.AUDIO_SESSION_ID_GENERATE
                )
                track.write(pcm, 0, pcm.size)
                track.play()
                val waitMs = ((pcm.size * 1000L) / sampleRate) + 35L
                Thread.sleep(waitMs)
                track.stop()
                track.release()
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
                SoundKind.CHECK, SoundKind.LOW_TIME -> {
                    VibrationEffect.createWaveform(longArrayOf(0L, 24L, 45L, 28L), intArrayOf(0, 175, 0, 210), -1)
                }
                SoundKind.GAME_OVER -> {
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
        }
        tts = null
        ttsReady = false
        audioExecutor.shutdown()
    }

    // --- Procedural Crisp Wooden Chess Audio ---

    private fun synthesizeWoodTap(durationMs: Int, baseFreq: Double, punch: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val envBody = exp(-t * 52.0)
            val envClick = exp(-t * 190.0)
            val body = sin(2.0 * PI * baseFreq * t) * 0.65 + sin(2.0 * PI * (baseFreq * 2.35) * t) * 0.35
            val clickNoise = (rng.nextDouble() * 2.0 - 1.0) * envClick * 0.45
            val sample = (body * envBody * punch + clickNoise) * 0.65
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeWoodCapture(): ShortArray {
        val count = (sampleRate * 95) / 1000
        val out = ShortArray(count)
        val rng = Random(99)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env1 = exp(-t * 48.0)
            val envSnap = exp(-t * 145.0)
            val thud = sin(2.0 * PI * 155.0 * t) * 0.6 + sin(2.0 * PI * 370.0 * t) * 0.4
            val snap = (rng.nextDouble() * 2.0 - 1.0) * envSnap * 0.72
            val sample = (thud * env1 * 0.85 + snap) * 0.78
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeCastleDoubleTap(): ShortArray {
        val first = synthesizeWoodTap(durationMs = 68, baseFreq = 190.0, punch = 0.75)
        val gapSamples = (sampleRate * 42) / 1000
        val second = synthesizeWoodTap(durationMs = 72, baseFreq = 225.0, punch = 0.82)
        val out = ShortArray(first.size + gapSamples + second.size)
        first.copyInto(out, 0)
        second.copyInto(out, first.size + gapSamples)
        return out
    }

    private fun synthesizeCheckChime(): ShortArray {
        val count = (sampleRate * 185) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 18.0)
            val tone = sin(2.0 * PI * 660.0 * t) * 0.55 + sin(2.0 * PI * 990.0 * t) * 0.30
            val tap = sin(2.0 * PI * 200.0 * t) * exp(-t * 70.0) * 0.45
            val sample = (tone * env + tap) * 0.62
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeGameOverChord(): ShortArray {
        val count = (sampleRate * 320) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 8.5)
            val c5 = sin(2.0 * PI * 523.25 * t) * 0.40
            val e5 = sin(2.0 * PI * 659.25 * t) * 0.32
            val g5 = sin(2.0 * PI * 783.99 * t) * 0.28
            val sample = (c5 + e5 + g5) * env * 0.58
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeLowTimePip(): ShortArray {
        val singleMs = 65
        val gapMs = 55
        val singleCount = (sampleRate * singleMs) / 1000
        val gapCount = (sampleRate * gapMs) / 1000
        val out = ShortArray(singleCount * 2 + gapCount)
        for (i in 0 until singleCount) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 34.0)
            val sample = sin(2.0 * PI * 880.0 * t) * env * 0.55
            val s = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            out[i] = s
            out[singleCount + gapCount + i] = s
        }
        return out
    }
}

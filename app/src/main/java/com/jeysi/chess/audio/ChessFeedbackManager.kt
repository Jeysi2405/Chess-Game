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
import com.jeysi.chess.model.SoundPack
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

/**
 * Self-contained multi-pack sound synthesizer (8 acoustic/electronic sound themes),
 * crisp haptic feedback, and Mac Chess style spoken move announcements via TextToSpeech.
 */
class ChessFeedbackManager(context: Context) {

    enum class SoundKind { MOVE, CAPTURE, CASTLE, CHECK, GAME_OVER, LOW_TIME }

    private val appContext = context.applicationContext
    private val audioExecutor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050
    private val pcmCache = ConcurrentHashMap<Pair<SoundPack, SoundKind>, ShortArray>()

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
        soundPack: SoundPack = SoundPack.WOOD
    ) {
        val kind = when {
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

    private fun playSound(pack: SoundPack, kind: SoundKind) {
        val pcm = pcmCache.getOrPut(pack to kind) {
            synthesize(pack, kind)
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

    // --- Multi-Pack Procedural Audio Synthesizer ---

    private fun synthesize(pack: SoundPack, kind: SoundKind): ShortArray = when (kind) {
        SoundKind.MOVE -> synthesizeMove(pack)
        SoundKind.CAPTURE -> synthesizeCapture(pack)
        SoundKind.CASTLE -> combineWithGap(synthesizeMove(pack), synthesizeMove(pack, pitchMul = 1.15), gapMs = 42)
        SoundKind.CHECK -> synthesizeCheck(pack)
        SoundKind.GAME_OVER -> synthesizeGameOver(pack)
        SoundKind.LOW_TIME -> synthesizeLowTime(pack)
    }

    private fun synthesizeMove(pack: SoundPack, pitchMul: Double = 1.0): ShortArray = when (pack) {
        SoundPack.WOOD -> renderTone(75, 195.0 * pitchMul, 2.35, 52.0, 190.0, 0.45, 0.78, 0.65)
        SoundPack.MARBLE -> renderTone(90, 520.0 * pitchMul, 2.76, 36.0, 240.0, 0.35, 0.85, 0.62)
        SoundPack.GLASS -> renderTone(125, 1180.0 * pitchMul, 2.02, 22.0, 320.0, 0.12, 0.72, 0.50)
        SoundPack.TOURNAMENT -> renderTone(70, 130.0 * pitchMul, 1.85, 62.0, 140.0, 0.55, 0.88, 0.70)
        SoundPack.BAMBOO -> renderTone(85, 420.0 * pitchMul, 1.52, 42.0, 220.0, 0.25, 0.85, 0.64)
        SoundPack.MECHANICAL -> renderMechanicalClick(55, 1450.0 * pitchMul, heavy = false)
        SoundPack.RETRO -> renderRetroBlip(75, 440.0 * pitchMul, 660.0 * pitchMul)
        SoundPack.MINIMAL -> renderTone(55, 290.0 * pitchMul, 1.5, 78.0, 260.0, 0.14, 0.52, 0.46)
    }

    private fun synthesizeCapture(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.WOOD -> renderTone(95, 155.0, 2.38, 48.0, 145.0, 0.72, 0.85, 0.78)
        SoundPack.MARBLE -> renderTone(115, 640.0, 2.91, 32.0, 175.0, 0.58, 0.92, 0.74)
        SoundPack.GLASS -> renderTone(150, 1420.0, 1.50, 18.0, 260.0, 0.24, 0.84, 0.60)
        SoundPack.TOURNAMENT -> renderTone(90, 108.0, 2.10, 54.0, 115.0, 0.82, 0.94, 0.82)
        SoundPack.BAMBOO -> renderTone(100, 340.0, 1.72, 38.0, 165.0, 0.48, 0.92, 0.76)
        SoundPack.MECHANICAL -> renderMechanicalClick(75, 1850.0, heavy = true)
        SoundPack.RETRO -> renderRetroBlip(105, 580.0, 220.0)
        SoundPack.MINIMAL -> renderTone(70, 230.0, 1.65, 64.0, 190.0, 0.28, 0.65, 0.56)
    }

    private fun synthesizeCheck(pack: SoundPack): ShortArray {
        if (pack == SoundPack.RETRO) {
            return combineWithGap(renderRetroBlip(65, 784.0, 1046.0), renderRetroBlip(85, 1046.0, 1318.0), gapMs = 24)
        }
        val baseTone = when (pack) {
            SoundPack.GLASS -> 1046.5
            SoundPack.MARBLE -> 784.0
            SoundPack.BAMBOO -> 587.3
            SoundPack.MINIMAL -> 523.25
            else -> 660.0
        }
        val count = (sampleRate * 185) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 18.0)
            val tone = sin(2.0 * PI * baseTone * t) * 0.55 + sin(2.0 * PI * (baseTone * 1.5) * t) * 0.30
            val tap = sin(2.0 * PI * 200.0 * t) * exp(-t * 70.0) * 0.40
            val sample = (tone * env + tap) * 0.60
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeGameOver(pack: SoundPack): ShortArray {
        if (pack == SoundPack.RETRO) {
            val n1 = renderRetroBlip(90, 523.25, 523.25)
            val n2 = renderRetroBlip(90, 659.25, 659.25)
            val n3 = renderRetroBlip(140, 783.99, 1046.5)
            return combineWithGap(combineWithGap(n1, n2, gapMs = 15), n3, gapMs = 15)
        }
        val count = (sampleRate * 320) / 1000
        val out = ShortArray(count)
        val mul = if (pack == SoundPack.GLASS) 1.25 else if (pack == SoundPack.TOURNAMENT) 0.85 else 1.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 8.5)
            val c5 = sin(2.0 * PI * 523.25 * mul * t) * 0.40
            val e5 = sin(2.0 * PI * 659.25 * mul * t) * 0.32
            val g5 = sin(2.0 * PI * 783.99 * mul * t) * 0.28
            val sample = (c5 + e5 + g5) * env * 0.58
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeLowTime(pack: SoundPack): ShortArray {
        if (pack == SoundPack.RETRO) {
            return combineWithGap(renderRetroBlip(55, 988.0, 988.0), renderRetroBlip(55, 988.0, 988.0), gapMs = 45)
        }
        val singleMs = 65
        val gapMs = 55
        val singleCount = (sampleRate * singleMs) / 1000
        val gapCount = (sampleRate * gapMs) / 1000
        val out = ShortArray(singleCount * 2 + gapCount)
        val freq = if (pack == SoundPack.MINIMAL) 660.0 else 880.0
        for (i in 0 until singleCount) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 34.0)
            val sample = sin(2.0 * PI * freq * t) * env * 0.55
            val s = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            out[i] = s
            out[singleCount + gapCount + i] = s
        }
        return out
    }

    private fun renderTone(
        durationMs: Int,
        baseFreq: Double,
        harmonicRatio: Double,
        bodyDecay: Double,
        clickDecay: Double,
        noiseWeight: Double,
        punch: Double,
        gain: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val envBody = exp(-t * bodyDecay)
            val envClick = exp(-t * clickDecay)
            val body = sin(2.0 * PI * baseFreq * t) * 0.65 + sin(2.0 * PI * (baseFreq * harmonicRatio) * t) * 0.35
            val clickNoise = (rng.nextDouble() * 2.0 - 1.0) * envClick * noiseWeight
            val sample = (body * envBody * punch + clickNoise) * gain
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun renderMechanicalClick(durationMs: Int, clickFreq: Double, heavy: Boolean): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(1337)
        val secondOffset = (sampleRate * 18) / 1000
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val primary = (sin(2.0 * PI * clickFreq * t) * 0.55 + (rng.nextDouble() * 2.0 - 1.0) * 0.45) * exp(-t * 260.0)
            val bottomOut = if (i >= secondOffset) {
                val t2 = (i - secondOffset).toDouble() / sampleRate
                sin(2.0 * PI * (if (heavy) 210.0 else 280.0) * t2) * exp(-t2 * 95.0) * (if (heavy) 0.75 else 0.45)
            } else 0.0
            val sample = (primary * 0.85 + bottomOut) * 0.72
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun renderRetroBlip(durationMs: Int, startFreq: Double, endFreq: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val frac = i.toDouble() / count.coerceAtLeast(1)
            val freq = startFreq + (endFreq - startFreq) * frac
            phase += 2.0 * PI * freq / sampleRate
            val square = sign(sin(phase))
            val env = (1.0 - frac).coerceIn(0.0, 1.0) * 0.36
            out[i] = ((square * env).coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun combineWithGap(first: ShortArray, second: ShortArray, gapMs: Int): ShortArray {
        val gapSamples = (sampleRate * gapMs) / 1000
        val out = ShortArray(first.size + gapSamples + second.size)
        first.copyInto(out, 0)
        second.copyInto(out, first.size + gapSamples)
        return out
    }
}

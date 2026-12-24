package com.jeysi.chess.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.caverock.androidsvg.PreserveAspectRatio
import com.caverock.androidsvg.SVG
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.model.PieceStyle

private object SvgPieceBitmapCache {
    // Memory-bounded cache (in KB): 1/12 of VM heap, clamped between 12 MB and 28 MB
    private val maxCacheKb: Int = ((Runtime.getRuntime().maxMemory() / 1024L) / 12L)
        .toInt()
        .coerceIn(12 * 1024, 28 * 1024)

    private val cache = object : LruCache<String, ImageBitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return ((value.width.toLong() * value.height.toLong() * 4L) / 1024L)
                .toInt()
                .coerceAtLeast(1)
        }
    }

    fun get(context: Context, style: PieceStyle, piece: Piece, sizePx: Int = 320): ImageBitmap? {
        val code = pieceFileCode(piece)
        val key = "${style.assetFolder}/$code/$sizePx"
        cache.get(key)?.let { return it }

        return try {
            val bitmap = if (style.isWebp) {
                val assetPath = "pieces/${style.assetFolder}/$code.webp"
                context.assets.open(assetPath).use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            } else {
                val assetPath = "pieces/${style.assetFolder}/$code.svg"
                val svg = context.assets.open(assetPath).use { SVG.getFromInputStream(it) }
                val vb = svg.documentViewBox
                if (vb == null || vb.width() <= 0f || vb.height() <= 0f) {
                    val docW = svg.documentWidth.takeIf { it > 0f } ?: 45f
                    val docH = svg.documentHeight.takeIf { it > 0f } ?: 45f
                    svg.setDocumentViewBox(0f, 0f, docW, docH)
                }
                svg.setDocumentPreserveAspectRatio(PreserveAspectRatio.LETTERBOX)
                svg.setDocumentWidth(sizePx.toFloat())
                svg.setDocumentHeight(sizePx.toFloat())

                val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = AndroidCanvas(bmp)
                svg.renderToCanvas(canvas)
                bmp.asImageBitmap()
            }
            bitmap?.also { cache.put(key, it) }
        } catch (_: Exception) {
            null
        }
    }

    private fun pieceFileCode(piece: Piece): String {
        val c = if (piece.color == PieceColor.WHITE) "w" else "b"
        val t = when (piece.type) {
            PieceType.KING -> "K"
            PieceType.QUEEN -> "Q"
            PieceType.ROOK -> "R"
            PieceType.BISHOP -> "B"
            PieceType.KNIGHT -> "N"
            PieceType.PAWN -> "P"
        }
        return "$c$t"
    }
}

@Composable
fun rememberPieceBitmaps(style: PieceStyle, sizePx: Int = 320): Map<Piece, ImageBitmap> {
    val context = LocalContext.current.applicationContext
    return remember(style, sizePx) {
        buildMap {
            for (color in PieceColor.entries) {
                for (type in PieceType.entries) {
                    val piece = Piece(type, color)
                    SvgPieceBitmapCache.get(context, style, piece, sizePx)?.let {
                        put(piece, it)
                    }
                }
            }
        }
    }
}

@Composable
fun ChessPieceGraphic(
    piece: Piece,
    style: PieceStyle = PieceStyle.STAUNTY,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val bitmap = remember(piece, style) {
        SvgPieceBitmapCache.get(context, style, piece, sizePx = 128)
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "${piece.color.name} ${piece.type.name}",
            contentScale = ContentScale.Fit,
            filterQuality = if (style == PieceStyle.PIXEL) FilterQuality.None else FilterQuality.High,
            modifier = modifier
        )
    }
}

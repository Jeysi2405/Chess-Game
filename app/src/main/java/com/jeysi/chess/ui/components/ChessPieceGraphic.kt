package com.jeysi.chess.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.caverock.androidsvg.SVG
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.model.PieceStyle

private object SvgPieceBitmapCache {
    private val cache = mutableMapOf<String, ImageBitmap>()

    fun get(context: Context, style: PieceStyle, piece: Piece, sizePx: Int = 256): ImageBitmap? {
        val code = pieceFileCode(piece)
        val key = "${style.assetFolder}/$code/$sizePx"
        cache[key]?.let { return it }

        return try {
            val assetPath = "pieces/${style.assetFolder}/$code.svg"
            val svg = context.assets.open(assetPath).use { SVG.getFromInputStream(it) }
            val vb = svg.documentViewBox
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = AndroidCanvas(bmp)
            if (vb != null && vb.width() > 0f && vb.height() > 0f) {
                svg.setDocumentWidth(sizePx.toFloat())
                svg.setDocumentHeight(sizePx.toFloat())
            } else {
                svg.setDocumentViewBox(0f, 0f, 45f, 45f)
                svg.setDocumentWidth(sizePx.toFloat())
                svg.setDocumentHeight(sizePx.toFloat())
            }
            svg.renderToCanvas(canvas)
            bmp.asImageBitmap().also { cache[key] = it }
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
fun rememberPieceBitmaps(style: PieceStyle, sizePx: Int = 256): Map<Piece, ImageBitmap> {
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
        SvgPieceBitmapCache.get(context, style, piece, sizePx = 192)
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "${piece.color.name} ${piece.type.name}",
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    }
}

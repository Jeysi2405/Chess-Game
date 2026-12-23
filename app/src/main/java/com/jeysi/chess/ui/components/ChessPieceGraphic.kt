package com.jeysi.chess.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import com.jeysi.chess.R
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.model.PieceStyle

@DrawableRes
fun piece3dDrawableRes(piece: Piece, style: PieceStyle): Int? {
    return when (style) {
        PieceStyle.CERAMIC_3D -> when (piece.color) {
            PieceColor.WHITE -> when (piece.type) {
                PieceType.KING -> R.drawable.piece_3d_ceramic_white_king
                PieceType.QUEEN -> R.drawable.piece_3d_ceramic_white_queen
                PieceType.ROOK -> R.drawable.piece_3d_ceramic_white_rook
                PieceType.BISHOP -> R.drawable.piece_3d_ceramic_white_bishop
                PieceType.KNIGHT -> R.drawable.piece_3d_ceramic_white_knight
                PieceType.PAWN -> R.drawable.piece_3d_ceramic_white_pawn
            }
            PieceColor.BLACK -> when (piece.type) {
                PieceType.KING -> R.drawable.piece_3d_ceramic_black_king
                PieceType.QUEEN -> R.drawable.piece_3d_ceramic_black_queen
                PieceType.ROOK -> R.drawable.piece_3d_ceramic_black_rook
                PieceType.BISHOP -> R.drawable.piece_3d_ceramic_black_bishop
                PieceType.KNIGHT -> R.drawable.piece_3d_ceramic_black_knight
                PieceType.PAWN -> R.drawable.piece_3d_ceramic_black_pawn
            }
        }
        PieceStyle.METALLIC_3D -> when (piece.color) {
            PieceColor.WHITE -> when (piece.type) {
                PieceType.KING -> R.drawable.piece_3d_metallic_white_king
                PieceType.QUEEN -> R.drawable.piece_3d_metallic_white_queen
                PieceType.ROOK -> R.drawable.piece_3d_metallic_white_rook
                PieceType.BISHOP -> R.drawable.piece_3d_metallic_white_bishop
                PieceType.KNIGHT -> R.drawable.piece_3d_metallic_white_knight
                PieceType.PAWN -> R.drawable.piece_3d_metallic_white_pawn
            }
            PieceColor.BLACK -> when (piece.type) {
                PieceType.KING -> R.drawable.piece_3d_metallic_black_king
                PieceType.QUEEN -> R.drawable.piece_3d_metallic_black_queen
                PieceType.ROOK -> R.drawable.piece_3d_metallic_black_rook
                PieceType.BISHOP -> R.drawable.piece_3d_metallic_black_bishop
                PieceType.KNIGHT -> R.drawable.piece_3d_metallic_black_knight
                PieceType.PAWN -> R.drawable.piece_3d_metallic_black_pawn
            }
        }
        PieceStyle.CLASSIC_3D -> when (piece.color) {
            PieceColor.WHITE -> when (piece.type) {
                PieceType.KING -> R.drawable.piece_3d_wood_white_king
                PieceType.QUEEN -> R.drawable.piece_3d_wood_white_queen
                PieceType.ROOK -> R.drawable.piece_3d_wood_white_rook
                PieceType.BISHOP -> R.drawable.piece_3d_wood_white_bishop
                PieceType.KNIGHT -> R.drawable.piece_3d_wood_white_knight
                PieceType.PAWN -> R.drawable.piece_3d_wood_white_pawn
            }
            PieceColor.BLACK -> when (piece.type) {
                PieceType.KING -> R.drawable.piece_3d_wood_black_king
                PieceType.QUEEN -> R.drawable.piece_3d_wood_black_queen
                PieceType.ROOK -> R.drawable.piece_3d_wood_black_rook
                PieceType.BISHOP -> R.drawable.piece_3d_wood_black_bishop
                PieceType.KNIGHT -> R.drawable.piece_3d_wood_black_knight
                PieceType.PAWN -> R.drawable.piece_3d_wood_black_pawn
            }
        }
        PieceStyle.BAUHAUS -> null
    }
}

@Composable
fun remember3DPieceBitmaps(style: PieceStyle): Map<Piece, ImageBitmap> {
    val resources = LocalContext.current.resources
    return remember(style) {
        if (style == PieceStyle.BAUHAUS) {
            emptyMap()
        } else {
            buildMap {
                for (color in PieceColor.entries) {
                    for (type in PieceType.entries) {
                        val piece = Piece(type, color)
                        val resId = piece3dDrawableRes(piece, style) ?: continue
                        put(piece, ImageBitmap.imageResource(resources, resId))
                    }
                }
            }
        }
    }
}

@Composable
fun ChessPieceGraphic(
    piece: Piece,
    style: PieceStyle = PieceStyle.CERAMIC_3D,
    modifier: Modifier = Modifier
) {
    val resId = piece3dDrawableRes(piece, style)
    if (resId != null) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = "${piece.color.name} ${piece.type.name}",
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        Canvas(modifier = modifier) {
            drawBauhausPiece(piece)
        }
    }
}

fun DrawScope.drawBauhausPiece(piece: Piece) {
    val isWhite = piece.color == PieceColor.WHITE
    val fill = if (isWhite) Color(0xFFFAFAFA) else Color(0xFF141416)
    val stroke = if (isWhite) Color(0xFF141416) else Color(0xFFD4D4D8)
    val cutout = if (isWhite) Color(0xFF141416) else Color(0xFFD4D4D8)

    val w = size.width
    val h = size.height
    val lineW = (w * 0.040f).coerceAtLeast(1.3f)
    val lineStyle = Stroke(width = lineW, cap = StrokeCap.Butt, join = StrokeJoin.Miter)

    when (piece.type) {
        PieceType.KING -> drawBauhausKing(w, h, fill, stroke, lineStyle)
        PieceType.QUEEN -> drawBauhausQueen(w, h, fill, stroke, lineStyle)
        PieceType.ROOK -> drawBauhausRook(w, h, fill, stroke, cutout, lineStyle)
        PieceType.BISHOP -> drawBauhausBishop(w, h, fill, stroke, lineStyle)
        PieceType.KNIGHT -> drawBauhausKnight(w, h, fill, stroke, lineStyle)
        PieceType.PAWN -> drawBauhausPawn(w, h, fill, stroke, lineStyle)
    }
}

private fun DrawScope.drawPlinthBase(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    drawRect(color = fill, topLeft = Offset(w * 0.25f, h * 0.72f), size = Size(w * 0.50f, h * 0.06f))
    drawRect(color = stroke, topLeft = Offset(w * 0.25f, h * 0.72f), size = Size(w * 0.50f, h * 0.06f), style = lineStyle)
    drawRect(color = fill, topLeft = Offset(w * 0.18f, h * 0.78f), size = Size(w * 0.64f, h * 0.09f))
    drawRect(color = stroke, topLeft = Offset(w * 0.18f, h * 0.78f), size = Size(w * 0.64f, h * 0.09f), style = lineStyle)
}

private fun DrawScope.drawBauhausKing(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    val cross = Path().apply {
        moveTo(w * 0.45f, h * 0.11f); lineTo(w * 0.55f, h * 0.11f); lineTo(w * 0.55f, h * 0.17f)
        lineTo(w * 0.63f, h * 0.17f); lineTo(w * 0.63f, h * 0.25f); lineTo(w * 0.55f, h * 0.25f)
        lineTo(w * 0.55f, h * 0.31f); lineTo(w * 0.45f, h * 0.31f); lineTo(w * 0.45f, h * 0.25f)
        lineTo(w * 0.37f, h * 0.25f); lineTo(w * 0.37f, h * 0.17f); lineTo(w * 0.45f, h * 0.17f); close()
    }
    drawPath(cross, color = fill, style = Fill)
    drawPath(cross, color = stroke, style = lineStyle)
    val crown = Path().apply {
        moveTo(w * 0.28f, h * 0.31f); lineTo(w * 0.72f, h * 0.31f); lineTo(w * 0.64f, h * 0.44f); lineTo(w * 0.36f, h * 0.44f); close()
    }
    drawPath(crown, color = fill, style = Fill)
    drawPath(crown, color = stroke, style = lineStyle)
    drawRect(color = fill, topLeft = Offset(w * 0.33f, h * 0.44f), size = Size(w * 0.34f, h * 0.05f))
    drawRect(color = stroke, topLeft = Offset(w * 0.33f, h * 0.44f), size = Size(w * 0.34f, h * 0.05f), style = lineStyle)
    val shaft = Path().apply {
        moveTo(w * 0.36f, h * 0.49f); lineTo(w * 0.64f, h * 0.49f); lineTo(w * 0.71f, h * 0.72f); lineTo(w * 0.29f, h * 0.72f); close()
    }
    drawPath(shaft, color = fill, style = Fill)
    drawPath(shaft, color = stroke, style = lineStyle)
    drawPlinthBase(w, h, fill, stroke, lineStyle)
}

private fun DrawScope.drawBauhausQueen(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    drawCircle(color = fill, radius = w * 0.075f, center = Offset(w * 0.50f, h * 0.20f))
    drawCircle(color = stroke, radius = w * 0.075f, center = Offset(w * 0.50f, h * 0.20f), style = lineStyle)
    val chalice = Path().apply {
        moveTo(w * 0.26f, h * 0.28f); lineTo(w * 0.50f, h * 0.36f); lineTo(w * 0.74f, h * 0.28f)
        lineTo(w * 0.64f, h * 0.46f); lineTo(w * 0.36f, h * 0.46f); close()
    }
    drawPath(chalice, color = fill, style = Fill)
    drawPath(chalice, color = stroke, style = lineStyle)
    drawRect(color = fill, topLeft = Offset(w * 0.33f, h * 0.46f), size = Size(w * 0.34f, h * 0.05f))
    drawRect(color = stroke, topLeft = Offset(w * 0.33f, h * 0.46f), size = Size(w * 0.34f, h * 0.05f), style = lineStyle)
    val shaft = Path().apply {
        moveTo(w * 0.36f, h * 0.51f); lineTo(w * 0.64f, h * 0.51f); lineTo(w * 0.71f, h * 0.72f); lineTo(w * 0.29f, h * 0.72f); close()
    }
    drawPath(shaft, color = fill, style = Fill)
    drawPath(shaft, color = stroke, style = lineStyle)
    drawPlinthBase(w, h, fill, stroke, lineStyle)
}

private fun DrawScope.drawBauhausRook(
    w: Float, h: Float, fill: Color, stroke: Color, cutout: Color, lineStyle: Stroke
) {
    val turret = Path().apply {
        moveTo(w * 0.24f, h * 0.20f); lineTo(w * 0.36f, h * 0.20f); lineTo(w * 0.36f, h * 0.28f)
        lineTo(w * 0.44f, h * 0.28f); lineTo(w * 0.44f, h * 0.20f); lineTo(w * 0.56f, h * 0.20f)
        lineTo(w * 0.56f, h * 0.28f); lineTo(w * 0.64f, h * 0.28f); lineTo(w * 0.64f, h * 0.20f)
        lineTo(w * 0.76f, h * 0.20f); lineTo(w * 0.76f, h * 0.36f); lineTo(w * 0.68f, h * 0.41f)
        lineTo(w * 0.32f, h * 0.41f); lineTo(w * 0.24f, h * 0.36f); close()
    }
    drawPath(turret, color = fill, style = Fill)
    drawPath(turret, color = stroke, style = lineStyle)
    val shaft = Path().apply {
        moveTo(w * 0.33f, h * 0.41f); lineTo(w * 0.67f, h * 0.41f); lineTo(w * 0.71f, h * 0.72f); lineTo(w * 0.29f, h * 0.72f); close()
    }
    drawPath(shaft, color = fill, style = Fill)
    drawPath(shaft, color = stroke, style = lineStyle)
    drawRect(color = cutout, topLeft = Offset(w * 0.45f, h * 0.51f), size = Size(w * 0.10f, h * 0.12f))
    drawPlinthBase(w, h, fill, stroke, lineStyle)
}

private fun DrawScope.drawBauhausBishop(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    drawCircle(color = fill, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.16f))
    drawCircle(color = stroke, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.16f), style = lineStyle)
    val mitre = Path().apply {
        moveTo(w * 0.50f, h * 0.22f); lineTo(w * 0.64f, h * 0.35f); lineTo(w * 0.50f, h * 0.43f)
        lineTo(w * 0.66f, h * 0.41f); lineTo(w * 0.68f, h * 0.50f); lineTo(w * 0.32f, h * 0.50f)
        lineTo(w * 0.34f, h * 0.37f); close()
    }
    drawPath(mitre, color = fill, style = Fill)
    drawPath(mitre, color = stroke, style = lineStyle)
    drawRect(color = fill, topLeft = Offset(w * 0.34f, h * 0.50f), size = Size(w * 0.32f, h * 0.05f))
    drawRect(color = stroke, topLeft = Offset(w * 0.34f, h * 0.50f), size = Size(w * 0.32f, h * 0.05f), style = lineStyle)
    val shaft = Path().apply {
        moveTo(w * 0.37f, h * 0.55f); lineTo(w * 0.63f, h * 0.55f); lineTo(w * 0.70f, h * 0.72f); lineTo(w * 0.30f, h * 0.72f); close()
    }
    drawPath(shaft, color = fill, style = Fill)
    drawPath(shaft, color = stroke, style = lineStyle)
    drawPlinthBase(w, h, fill, stroke, lineStyle)
}

private fun DrawScope.drawBauhausKnight(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    val horse = Path().apply {
        moveTo(w * 0.28f, h * 0.72f); lineTo(w * 0.45f, h * 0.47f); lineTo(w * 0.25f, h * 0.52f)
        lineTo(w * 0.20f, h * 0.42f); lineTo(w * 0.39f, h * 0.22f); lineTo(w * 0.44f, h * 0.14f)
        lineTo(w * 0.52f, h * 0.22f); lineTo(w * 0.71f, h * 0.30f); lineTo(w * 0.74f, h * 0.72f); close()
    }
    drawPath(horse, color = fill, style = Fill)
    drawPath(horse, color = stroke, style = lineStyle)
    drawRect(color = stroke, topLeft = Offset(w * 0.36f, h * 0.32f), size = Size(w * 0.055f, h * 0.055f))
    drawPlinthBase(w, h, fill, stroke, lineStyle)
}

private fun DrawScope.drawBauhausPawn(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    drawCircle(color = fill, radius = w * 0.135f, center = Offset(w * 0.50f, h * 0.31f))
    drawCircle(color = stroke, radius = w * 0.135f, center = Offset(w * 0.50f, h * 0.31f), style = lineStyle)
    drawRect(color = fill, topLeft = Offset(w * 0.35f, h * 0.45f), size = Size(w * 0.30f, h * 0.05f))
    drawRect(color = stroke, topLeft = Offset(w * 0.35f, h * 0.45f), size = Size(w * 0.30f, h * 0.05f), style = lineStyle)
    val body = Path().apply {
        moveTo(w * 0.39f, h * 0.50f); lineTo(w * 0.61f, h * 0.50f); lineTo(w * 0.71f, h * 0.72f); lineTo(w * 0.29f, h * 0.72f); close()
    }
    drawPath(body, color = fill, style = Fill)
    drawPath(body, color = stroke, style = lineStyle)
    drawPlinthBase(w, h, fill, stroke, lineStyle)
}

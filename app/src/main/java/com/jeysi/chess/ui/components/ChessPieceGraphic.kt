package com.jeysi.chess.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType

/**
 * Concept 3 — Phosphor Line monoline chess pieces.
 * Uniform rounded-stroke line art with crisp monochrome contrast on all board themes.
 */
@Composable
fun ChessPieceGraphic(
    piece: Piece,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawChessPiece(piece)
    }
}

fun DrawScope.drawChessPiece(piece: Piece) {
    val isWhite = piece.color == PieceColor.WHITE
    // High-contrast Phosphor Line palette: crisp white fill + dark monoline for White,
    // deep obsidian fill + crisp silver-white Phosphor monoline for Black.
    val fill = if (isWhite) Color(0xFFFAFAFA) else Color(0xFF141416)
    val stroke = if (isWhite) Color(0xFF141416) else Color(0xFFD4D4D8)

    val w = size.width
    val h = size.height
    val lineW = (w * 0.052f).coerceAtLeast(1.5f)
    val lineStyle = Stroke(width = lineW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (piece.type) {
        PieceType.KING -> drawPhosphorKing(w, h, fill, stroke, lineStyle)
        PieceType.QUEEN -> drawPhosphorQueen(w, h, fill, stroke, lineStyle)
        PieceType.ROOK -> drawPhosphorRook(w, h, fill, stroke, lineStyle)
        PieceType.BISHOP -> drawPhosphorBishop(w, h, fill, stroke, lineStyle)
        PieceType.KNIGHT -> drawPhosphorKnight(w, h, fill, stroke, lineStyle)
        PieceType.PAWN -> drawPhosphorPawn(w, h, fill, stroke, lineStyle)
    }
}

private fun DrawScope.drawPhosphorKing(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    // Delicate top cross
    drawLine(stroke, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.34f), lineStyle.width, StrokeCap.Round)
    drawLine(stroke, Offset(w * 0.42f, h * 0.22f), Offset(w * 0.58f, h * 0.22f), lineStyle.width, StrokeCap.Round)

    // Wide rounded double-lobe crown
    val crown = Path().apply {
        moveTo(w * 0.27f, h * 0.72f)
        cubicTo(w * 0.13f, h * 0.54f, w * 0.15f, h * 0.34f, w * 0.34f, h * 0.34f)
        cubicTo(w * 0.43f, h * 0.34f, w * 0.48f, h * 0.40f, w * 0.50f, h * 0.46f)
        cubicTo(w * 0.52f, h * 0.40f, w * 0.57f, h * 0.34f, w * 0.66f, h * 0.34f)
        cubicTo(w * 0.85f, h * 0.34f, w * 0.87f, h * 0.54f, w * 0.73f, h * 0.72f)
        close()
    }
    drawPath(crown, color = fill, style = Fill)
    drawPath(crown, color = stroke, style = lineStyle)

    // Inner vertical arch rib
    drawLine(stroke, Offset(w * 0.50f, h * 0.46f), Offset(w * 0.50f, h * 0.72f), lineStyle.width * 0.9f, StrokeCap.Round)

    // Curved oval base pill
    val base = Path().apply {
        moveTo(w * 0.25f, h * 0.78f)
        cubicTo(w * 0.25f, h * 0.72f, w * 0.75f, h * 0.72f, w * 0.75f, h * 0.78f)
        cubicTo(w * 0.75f, h * 0.86f, w * 0.25f, h * 0.86f, w * 0.25f, h * 0.78f)
        close()
    }
    drawPath(base, color = fill, style = Fill)
    drawPath(base, color = stroke, style = lineStyle)
}

private fun DrawScope.drawPhosphorQueen(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    // 5-point open flared Phosphor crown
    val crown = Path().apply {
        moveTo(w * 0.27f, h * 0.73f)
        lineTo(w * 0.16f, h * 0.35f)
        lineTo(w * 0.31f, h * 0.53f)
        lineTo(w * 0.35f, h * 0.27f)
        lineTo(w * 0.44f, h * 0.50f)
        lineTo(w * 0.50f, h * 0.23f)
        lineTo(w * 0.56f, h * 0.50f)
        lineTo(w * 0.65f, h * 0.27f)
        lineTo(w * 0.69f, h * 0.53f)
        lineTo(w * 0.84f, h * 0.35f)
        lineTo(w * 0.73f, h * 0.73f)
        close()
    }
    drawPath(crown, color = fill, style = Fill)
    drawPath(crown, color = stroke, style = lineStyle)

    // Crown tip pearls
    val pearls = listOf(
        Offset(w * 0.16f, h * 0.32f),
        Offset(w * 0.35f, h * 0.24f),
        Offset(w * 0.50f, h * 0.20f),
        Offset(w * 0.65f, h * 0.24f),
        Offset(w * 0.84f, h * 0.32f)
    )
    for (pt in pearls) {
        drawCircle(color = fill, radius = w * 0.044f, center = pt)
        drawCircle(color = stroke, radius = w * 0.044f, center = pt, style = lineStyle)
    }

    // Curved oval base pill
    val base = Path().apply {
        moveTo(w * 0.25f, h * 0.78f)
        cubicTo(w * 0.25f, h * 0.72f, w * 0.75f, h * 0.72f, w * 0.75f, h * 0.78f)
        cubicTo(w * 0.75f, h * 0.86f, w * 0.25f, h * 0.86f, w * 0.25f, h * 0.78f)
        close()
    }
    drawPath(base, color = fill, style = Fill)
    drawPath(base, color = stroke, style = lineStyle)
}

private fun DrawScope.drawPhosphorRook(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    // 3-merlon Phosphor battlement & straight tower
    val tower = Path().apply {
        moveTo(w * 0.31f, h * 0.74f)
        lineTo(w * 0.33f, h * 0.37f)
        lineTo(w * 0.26f, h * 0.33f)
        lineTo(w * 0.26f, h * 0.19f)
        lineTo(w * 0.37f, h * 0.19f)
        lineTo(w * 0.37f, h * 0.27f)
        lineTo(w * 0.44f, h * 0.27f)
        lineTo(w * 0.44f, h * 0.19f)
        lineTo(w * 0.56f, h * 0.19f)
        lineTo(w * 0.56f, h * 0.27f)
        lineTo(w * 0.63f, h * 0.27f)
        lineTo(w * 0.63f, h * 0.19f)
        lineTo(w * 0.74f, h * 0.19f)
        lineTo(w * 0.74f, h * 0.33f)
        lineTo(w * 0.67f, h * 0.37f)
        lineTo(w * 0.69f, h * 0.74f)
        close()
    }
    drawPath(tower, color = fill, style = Fill)
    drawPath(tower, color = stroke, style = lineStyle)

    drawLine(stroke, Offset(w * 0.33f, h * 0.37f), Offset(w * 0.67f, h * 0.37f), lineStyle.width * 0.9f, StrokeCap.Round)

    // Rounded pill base
    drawRoundRect(
        color = fill,
        topLeft = Offset(w * 0.23f, h * 0.74f),
        size = Size(w * 0.54f, h * 0.11f),
        cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
    )
    drawRoundRect(
        color = stroke,
        topLeft = Offset(w * 0.23f, h * 0.74f),
        size = Size(w * 0.54f, h * 0.11f),
        cornerRadius = CornerRadius(w * 0.055f, w * 0.055f),
        style = lineStyle
    )
}

private fun DrawScope.drawPhosphorBishop(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    // Flowing double-wave ribbon base (Concept 3 signature)
    val ribbon = Path().apply {
        moveTo(w * 0.20f, h * 0.85f)
        cubicTo(w * 0.32f, h * 0.85f, w * 0.42f, h * 0.79f, w * 0.50f, h * 0.79f)
        cubicTo(w * 0.58f, h * 0.79f, w * 0.68f, h * 0.85f, w * 0.80f, h * 0.85f)
        lineTo(w * 0.82f, h * 0.77f)
        cubicTo(w * 0.72f, h * 0.77f, w * 0.65f, h * 0.72f, w * 0.62f, h * 0.66f)
        lineTo(w * 0.38f, h * 0.66f)
        cubicTo(w * 0.35f, h * 0.72f, w * 0.28f, h * 0.77f, w * 0.18f, h * 0.77f)
        close()
    }
    drawPath(ribbon, color = fill, style = Fill)
    drawPath(ribbon, color = stroke, style = lineStyle)

    // Teardrop mitre body
    val mitre = Path().apply {
        moveTo(w * 0.36f, h * 0.66f)
        cubicTo(w * 0.28f, h * 0.52f, w * 0.32f, h * 0.32f, w * 0.50f, h * 0.22f)
        cubicTo(w * 0.68f, h * 0.32f, w * 0.72f, h * 0.52f, w * 0.64f, h * 0.66f)
        close()
    }
    drawPath(mitre, color = fill, style = Fill)
    drawPath(mitre, color = stroke, style = lineStyle)

    // Top finial pearl
    drawCircle(color = fill, radius = w * 0.052f, center = Offset(w * 0.50f, h * 0.17f))
    drawCircle(color = stroke, radius = w * 0.052f, center = Offset(w * 0.50f, h * 0.17f), style = lineStyle)

    // Diagonal mitre notch slash
    drawLine(stroke, Offset(w * 0.59f, h * 0.34f), Offset(w * 0.47f, h * 0.47f), lineStyle.width, StrokeCap.Round)
}

private fun DrawScope.drawPhosphorKnight(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    // Sleek Phosphor monoline left-facing horse head
    val horse = Path().apply {
        moveTo(w * 0.29f, h * 0.74f)
        cubicTo(w * 0.32f, h * 0.62f, w * 0.42f, h * 0.55f, w * 0.45f, h * 0.46f)
        lineTo(w * 0.30f, h * 0.53f)
        cubicTo(w * 0.23f, h * 0.55f, w * 0.19f, h * 0.49f, w * 0.22f, h * 0.42f)
        cubicTo(w * 0.26f, h * 0.33f, w * 0.34f, h * 0.25f, w * 0.42f, h * 0.22f)
        lineTo(w * 0.44f, h * 0.15f)
        lineTo(w * 0.52f, h * 0.22f)
        cubicTo(w * 0.71f, h * 0.27f, w * 0.76f, h * 0.50f, w * 0.72f, h * 0.74f)
        close()
    }
    drawPath(horse, color = fill, style = Fill)
    drawPath(horse, color = stroke, style = lineStyle)

    // Eye dot
    drawCircle(color = stroke, radius = w * 0.032f, center = Offset(w * 0.37f, h * 0.35f))

    // Rounded base pill
    drawRoundRect(
        color = fill,
        topLeft = Offset(w * 0.24f, h * 0.74f),
        size = Size(w * 0.52f, h * 0.11f),
        cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
    )
    drawRoundRect(
        color = stroke,
        topLeft = Offset(w * 0.24f, h * 0.74f),
        size = Size(w * 0.52f, h * 0.11f),
        cornerRadius = CornerRadius(w * 0.055f, w * 0.055f),
        style = lineStyle
    )
}

private fun DrawScope.drawPhosphorPawn(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    // Concave flared bell body
    val body = Path().apply {
        moveTo(w * 0.28f, h * 0.74f)
        cubicTo(w * 0.36f, h * 0.65f, w * 0.41f, h * 0.56f, w * 0.42f, h * 0.46f)
        lineTo(w * 0.58f, h * 0.46f)
        cubicTo(w * 0.59f, h * 0.56f, w * 0.64f, h * 0.65f, w * 0.72f, h * 0.74f)
        close()
    }
    drawPath(body, color = fill, style = Fill)
    drawPath(body, color = stroke, style = lineStyle)

    // Collar line
    drawLine(stroke, Offset(w * 0.37f, h * 0.46f), Offset(w * 0.63f, h * 0.46f), lineStyle.width, StrokeCap.Round)

    // Round head
    drawCircle(color = fill, radius = w * 0.135f, center = Offset(w * 0.50f, h * 0.31f))
    drawCircle(color = stroke, radius = w * 0.135f, center = Offset(w * 0.50f, h * 0.31f), style = lineStyle)

    // Rounded base pill
    drawRoundRect(
        color = fill,
        topLeft = Offset(w * 0.23f, h * 0.74f),
        size = Size(w * 0.54f, h * 0.11f),
        cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
    )
    drawRoundRect(
        color = stroke,
        topLeft = Offset(w * 0.23f, h * 0.74f),
        size = Size(w * 0.54f, h * 0.11f),
        cornerRadius = CornerRadius(w * 0.055f, w * 0.055f),
        style = lineStyle
    )
}

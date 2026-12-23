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
 * Crisp custom-drawn Staunton-inspired vector chess pieces.
 * Avoids platform font/emoji inconsistencies and guarantees high contrast on every board theme.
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
    val fill = if (isWhite) Color(0xFFFFFCF5) else Color(0xFF1E2228)
    val stroke = if (isWhite) Color(0xFF1A1D21) else Color(0xFFF3F4F6)
    val detail = if (isWhite) Color(0xFF2B3036) else Color(0xFFD1D5DB)
    val shadow = Color(0x33000000)

    val w = size.width
    val h = size.height
    val strokeW = (w * 0.045f).coerceAtLeast(1.4f)
    val detailStroke = (w * 0.032f).coerceAtLeast(1.1f)
    val outlineStyle = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val detailStyle = Stroke(width = detailStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Subtle ground shadow under base
    drawOval(
        color = shadow,
        topLeft = Offset(w * 0.16f, h * 0.84f),
        size = Size(w * 0.68f, h * 0.10f)
    )

    when (piece.type) {
        PieceType.PAWN -> drawPawn(w, h, fill, stroke, detail, outlineStyle, detailStyle)
        PieceType.ROOK -> drawRook(w, h, fill, stroke, detail, outlineStyle, detailStyle)
        PieceType.KNIGHT -> drawKnight(w, h, fill, stroke, detail, outlineStyle, detailStyle)
        PieceType.BISHOP -> drawBishop(w, h, fill, stroke, detail, outlineStyle, detailStyle)
        PieceType.QUEEN -> drawQueen(w, h, fill, stroke, detail, outlineStyle, detailStyle)
        PieceType.KING -> drawKing(w, h, fill, stroke, detail, outlineStyle, detailStyle)
    }
}

private fun DrawScope.drawPawn(
    w: Float, h: Float, fill: Color, stroke: Color, detail: Color,
    outlineStyle: Stroke, detailStyle: Stroke
) {
    val body = Path().apply {
        moveTo(w * 0.24f, h * 0.86f)
        lineTo(w * 0.76f, h * 0.86f)
        lineTo(w * 0.74f, h * 0.77f)
        cubicTo(w * 0.64f, h * 0.73f, w * 0.60f, h * 0.60f, w * 0.57f, h * 0.46f)
        lineTo(w * 0.63f, h * 0.44f)
        lineTo(w * 0.63f, h * 0.40f)
        lineTo(w * 0.37f, h * 0.40f)
        lineTo(w * 0.37f, h * 0.44f)
        lineTo(w * 0.43f, h * 0.46f)
        cubicTo(w * 0.40f, h * 0.60f, w * 0.36f, h * 0.73f, w * 0.26f, h * 0.77f)
        close()
    }
    drawPath(body, color = fill, style = Fill)
    drawPath(body, color = stroke, style = outlineStyle)

    drawCircle(color = fill, radius = w * 0.145f, center = Offset(w * 0.50f, h * 0.28f))
    drawCircle(color = stroke, radius = w * 0.145f, center = Offset(w * 0.50f, h * 0.28f), style = outlineStyle)

    drawLine(detail, Offset(w * 0.30f, h * 0.77f), Offset(w * 0.70f, h * 0.77f), strokeWidth = detailStyle.width)
}

private fun DrawScope.drawRook(
    w: Float, h: Float, fill: Color, stroke: Color, detail: Color,
    outlineStyle: Stroke, detailStyle: Stroke
) {
    val path = Path().apply {
        moveTo(w * 0.20f, h * 0.86f)
        lineTo(w * 0.80f, h * 0.86f)
        lineTo(w * 0.78f, h * 0.77f)
        lineTo(w * 0.70f, h * 0.72f)
        lineTo(w * 0.67f, h * 0.38f)
        lineTo(w * 0.75f, h * 0.33f)
        lineTo(w * 0.75f, h * 0.18f)
        lineTo(w * 0.63f, h * 0.18f)
        lineTo(w * 0.63f, h * 0.26f)
        lineTo(w * 0.56f, h * 0.26f)
        lineTo(w * 0.56f, h * 0.18f)
        lineTo(w * 0.44f, h * 0.18f)
        lineTo(w * 0.44f, h * 0.26f)
        lineTo(w * 0.37f, h * 0.26f)
        lineTo(w * 0.37f, h * 0.18f)
        lineTo(w * 0.25f, h * 0.18f)
        lineTo(w * 0.25f, h * 0.33f)
        lineTo(w * 0.33f, h * 0.38f)
        lineTo(w * 0.30f, h * 0.72f)
        lineTo(w * 0.22f, h * 0.77f)
        close()
    }
    drawPath(path, color = fill, style = Fill)
    drawPath(path, color = stroke, style = outlineStyle)

    drawLine(detail, Offset(w * 0.33f, h * 0.38f), Offset(w * 0.67f, h * 0.38f), strokeWidth = detailStyle.width)
    drawLine(detail, Offset(w * 0.30f, h * 0.72f), Offset(w * 0.70f, h * 0.72f), strokeWidth = detailStyle.width)
}

private fun DrawScope.drawKnight(
    w: Float, h: Float, fill: Color, stroke: Color, detail: Color,
    outlineStyle: Stroke, detailStyle: Stroke
) {
    val horse = Path().apply {
        moveTo(w * 0.21f, h * 0.86f)
        lineTo(w * 0.79f, h * 0.86f)
        lineTo(w * 0.77f, h * 0.77f)
        lineTo(w * 0.71f, h * 0.72f)
        cubicTo(w * 0.74f, h * 0.50f, w * 0.71f, h * 0.26f, w * 0.52f, h * 0.19f)
        lineTo(w * 0.48f, h * 0.12f)
        lineTo(w * 0.41f, h * 0.21f)
        cubicTo(w * 0.31f, h * 0.26f, w * 0.23f, h * 0.37f, w * 0.19f, h * 0.47f)
        cubicTo(w * 0.17f, h * 0.53f, w * 0.21f, h * 0.57f, w * 0.27f, h * 0.56f)
        lineTo(w * 0.39f, h * 0.52f)
        cubicTo(w * 0.44f, h * 0.50f, w * 0.47f, h * 0.47f, w * 0.49f, h * 0.44f)
        cubicTo(w * 0.46f, h * 0.54f, w * 0.34f, h * 0.61f, w * 0.27f, h * 0.72f)
        lineTo(w * 0.23f, h * 0.77f)
        close()
    }
    drawPath(horse, color = fill, style = Fill)
    drawPath(horse, color = stroke, style = outlineStyle)

    // Eye & mane accent
    drawCircle(color = detail, radius = w * 0.032f, center = Offset(w * 0.37f, h * 0.33f))
    val mane = Path().apply {
        moveTo(w * 0.55f, h * 0.26f)
        cubicTo(w * 0.65f, h * 0.36f, w * 0.66f, h * 0.54f, w * 0.63f, h * 0.71f)
    }
    drawPath(mane, color = detail, style = detailStyle)
    drawLine(detail, Offset(w * 0.27f, h * 0.77f), Offset(w * 0.73f, h * 0.77f), strokeWidth = detailStyle.width)
}

private fun DrawScope.drawBishop(
    w: Float, h: Float, fill: Color, stroke: Color, detail: Color,
    outlineStyle: Stroke, detailStyle: Stroke
) {
    val body = Path().apply {
        moveTo(w * 0.20f, h * 0.86f)
        lineTo(w * 0.80f, h * 0.86f)
        lineTo(w * 0.76f, h * 0.77f)
        cubicTo(w * 0.66f, h * 0.72f, w * 0.63f, h * 0.65f, w * 0.61f, h * 0.58f)
        cubicTo(w * 0.70f, h * 0.49f, w * 0.68f, h * 0.31f, w * 0.50f, h * 0.20f)
        cubicTo(w * 0.32f, h * 0.31f, w * 0.30f, h * 0.49f, w * 0.39f, h * 0.58f)
        cubicTo(w * 0.37f, h * 0.65f, w * 0.34f, h * 0.72f, w * 0.24f, h * 0.77f)
        close()
    }
    drawPath(body, color = fill, style = Fill)
    drawPath(body, color = stroke, style = outlineStyle)

    // Top finial dot
    drawCircle(color = fill, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.15f))
    drawCircle(color = stroke, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.15f), style = outlineStyle)

    // Mitre cross & collar
    drawLine(detail, Offset(w * 0.50f, h * 0.33f), Offset(w * 0.50f, h * 0.47f), strokeWidth = detailStyle.width)
    drawLine(detail, Offset(w * 0.43f, h * 0.40f), Offset(w * 0.57f, h * 0.40f), strokeWidth = detailStyle.width)
    drawLine(detail, Offset(w * 0.38f, h * 0.60f), Offset(w * 0.62f, h * 0.60f), strokeWidth = detailStyle.width)
    drawLine(detail, Offset(w * 0.28f, h * 0.77f), Offset(w * 0.72f, h * 0.77f), strokeWidth = detailStyle.width)
}

private fun DrawScope.drawQueen(
    w: Float, h: Float, fill: Color, stroke: Color, detail: Color,
    outlineStyle: Stroke, detailStyle: Stroke
) {
    val crown = Path().apply {
        moveTo(w * 0.20f, h * 0.86f)
        lineTo(w * 0.80f, h * 0.86f)
        lineTo(w * 0.76f, h * 0.76f)
        lineTo(w * 0.72f, h * 0.68f)
        lineTo(w * 0.84f, h * 0.30f)
        lineTo(w * 0.66f, h * 0.50f)
        lineTo(w * 0.64f, h * 0.22f)
        lineTo(w * 0.50f, h * 0.46f)
        lineTo(w * 0.36f, h * 0.22f)
        lineTo(w * 0.34f, h * 0.50f)
        lineTo(w * 0.16f, h * 0.30f)
        lineTo(w * 0.28f, h * 0.68f)
        lineTo(w * 0.24f, h * 0.76f)
        close()
    }
    drawPath(crown, color = fill, style = Fill)
    drawPath(crown, color = stroke, style = outlineStyle)

    // Crown pearls
    val pearls = listOf(
        Offset(w * 0.15f, h * 0.27f),
        Offset(w * 0.36f, h * 0.19f),
        Offset(w * 0.50f, h * 0.16f),
        Offset(w * 0.64f, h * 0.19f),
        Offset(w * 0.85f, h * 0.27f)
    )
    // Center spike behind center pearl
    val centerSpike = Path().apply {
        moveTo(w * 0.44f, h * 0.46f)
        lineTo(w * 0.50f, h * 0.19f)
        lineTo(w * 0.56f, h * 0.46f)
    }
    drawPath(centerSpike, color = fill, style = Fill)
    drawPath(centerSpike, color = stroke, style = outlineStyle)

    for (pt in pearls) {
        drawCircle(color = fill, radius = w * 0.042f, center = pt)
        drawCircle(color = stroke, radius = w * 0.042f, center = pt, style = outlineStyle)
    }

    drawLine(detail, Offset(w * 0.28f, h * 0.68f), Offset(w * 0.72f, h * 0.68f), strokeWidth = detailStyle.width)
    drawLine(detail, Offset(w * 0.26f, h * 0.77f), Offset(w * 0.74f, h * 0.77f), strokeWidth = detailStyle.width)
}

private fun DrawScope.drawKing(
    w: Float, h: Float, fill: Color, stroke: Color, detail: Color,
    outlineStyle: Stroke, detailStyle: Stroke
) {
    // Top cross
    drawLine(stroke, Offset(w * 0.50f, h * 0.10f), Offset(w * 0.50f, h * 0.29f), strokeWidth = outlineStyle.width * 1.4f, cap = StrokeCap.Round)
    drawLine(stroke, Offset(w * 0.41f, h * 0.17f), Offset(w * 0.59f, h * 0.17f), strokeWidth = outlineStyle.width * 1.4f, cap = StrokeCap.Round)

    val body = Path().apply {
        moveTo(w * 0.21f, h * 0.86f)
        lineTo(w * 0.79f, h * 0.86f)
        lineTo(w * 0.75f, h * 0.76f)
        lineTo(w * 0.72f, h * 0.66f)
        cubicTo(w * 0.86f, h * 0.50f, w * 0.82f, h * 0.30f, w * 0.64f, h * 0.32f)
        cubicTo(w * 0.57f, h * 0.33f, w * 0.53f, h * 0.38f, w * 0.50f, h * 0.43f)
        cubicTo(w * 0.47f, h * 0.38f, w * 0.43f, h * 0.33f, w * 0.36f, h * 0.32f)
        cubicTo(w * 0.18f, h * 0.30f, w * 0.14f, h * 0.50f, w * 0.28f, h * 0.66f)
        lineTo(w * 0.25f, h * 0.76f)
        close()
    }
    drawPath(body, color = fill, style = Fill)
    drawPath(body, color = stroke, style = outlineStyle)

    // Center crown dome & base bands
    drawRoundRect(
        color = fill,
        topLeft = Offset(w * 0.44f, h * 0.26f),
        size = Size(w * 0.12f, h * 0.14f),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
    )
    drawRoundRect(
        color = stroke,
        topLeft = Offset(w * 0.44f, h * 0.26f),
        size = Size(w * 0.12f, h * 0.14f),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        style = outlineStyle
    )

    drawLine(detail, Offset(w * 0.50f, h * 0.43f), Offset(w * 0.50f, h * 0.65f), strokeWidth = detailStyle.width)
    drawLine(detail, Offset(w * 0.28f, h * 0.67f), Offset(w * 0.72f, h * 0.67f), strokeWidth = detailStyle.width)
    drawLine(detail, Offset(w * 0.26f, h * 0.77f), Offset(w * 0.74f, h * 0.77f), strokeWidth = detailStyle.width)
}

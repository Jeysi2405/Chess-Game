package com.jeysi.chess.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
 * Concept 2 — Bauhaus Geometric chess pieces.
 * Architectural geometric forms built from clean circles, trapezoids, and sharp rectilinear plinths.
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
    // Upper collar step + wide rectangular architectural plinth
    drawRect(color = fill, topLeft = Offset(w * 0.25f, h * 0.72f), size = Size(w * 0.50f, h * 0.06f))
    drawRect(color = stroke, topLeft = Offset(w * 0.25f, h * 0.72f), size = Size(w * 0.50f, h * 0.06f), style = lineStyle)

    drawRect(color = fill, topLeft = Offset(w * 0.18f, h * 0.78f), size = Size(w * 0.64f, h * 0.09f))
    drawRect(color = stroke, topLeft = Offset(w * 0.18f, h * 0.78f), size = Size(w * 0.64f, h * 0.09f), style = lineStyle)
}

private fun DrawScope.drawBauhausKing(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    // Bold rectilinear cross
    val cross = Path().apply {
        moveTo(w * 0.45f, h * 0.11f)
        lineTo(w * 0.55f, h * 0.11f)
        lineTo(w * 0.55f, h * 0.17f)
        lineTo(w * 0.63f, h * 0.17f)
        lineTo(w * 0.63f, h * 0.25f)
        lineTo(w * 0.55f, h * 0.25f)
        lineTo(w * 0.55f, h * 0.31f)
        lineTo(w * 0.45f, h * 0.31f)
        lineTo(w * 0.45f, h * 0.25f)
        lineTo(w * 0.37f, h * 0.25f)
        lineTo(w * 0.37f, h * 0.17f)
        lineTo(w * 0.45f, h * 0.17f)
        close()
    }
    drawPath(cross, color = fill, style = Fill)
    drawPath(cross, color = stroke, style = lineStyle)

    // Inverted trapezoid crown block
    val crown = Path().apply {
        moveTo(w * 0.28f, h * 0.31f)
        lineTo(w * 0.72f, h * 0.31f)
        lineTo(w * 0.64f, h * 0.44f)
        lineTo(w * 0.36f, h * 0.44f)
        close()
    }
    drawPath(crown, color = fill, style = Fill)
    drawPath(crown, color = stroke, style = lineStyle)

    // Collar bar
    drawRect(color = fill, topLeft = Offset(w * 0.33f, h * 0.44f), size = Size(w * 0.34f, h * 0.05f))
    drawRect(color = stroke, topLeft = Offset(w * 0.33f, h * 0.44f), size = Size(w * 0.34f, h * 0.05f), style = lineStyle)

    // Tapered trapezoid shaft
    val shaft = Path().apply {
        moveTo(w * 0.36f, h * 0.49f)
        lineTo(w * 0.64f, h * 0.49f)
        lineTo(w * 0.71f, h * 0.72f)
        lineTo(w * 0.29f, h * 0.72f)
        close()
    }
    drawPath(shaft, color = fill, style = Fill)
    drawPath(shaft, color = stroke, style = lineStyle)

    drawPlinthBase(w, h, fill, stroke, lineStyle)
}

private fun DrawScope.drawBauhausQueen(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    // Pure circular top orb
    drawCircle(color = fill, radius = w * 0.075f, center = Offset(w * 0.50f, h * 0.20f))
    drawCircle(color = stroke, radius = w * 0.075f, center = Offset(w * 0.50f, h * 0.20f), style = lineStyle)

    // Flared geometric V-cut chalice crown
    val chalice = Path().apply {
        moveTo(w * 0.26f, h * 0.28f)
        lineTo(w * 0.50f, h * 0.36f)
        lineTo(w * 0.74f, h * 0.28f)
        lineTo(w * 0.64f, h * 0.46f)
        lineTo(w * 0.36f, h * 0.46f)
        close()
    }
    drawPath(chalice, color = fill, style = Fill)
    drawPath(chalice, color = stroke, style = lineStyle)

    // Collar bar
    drawRect(color = fill, topLeft = Offset(w * 0.33f, h * 0.46f), size = Size(w * 0.34f, h * 0.05f))
    drawRect(color = stroke, topLeft = Offset(w * 0.33f, h * 0.46f), size = Size(w * 0.34f, h * 0.05f), style = lineStyle)

    // Tapered trapezoid shaft
    val shaft = Path().apply {
        moveTo(w * 0.36f, h * 0.51f)
        lineTo(w * 0.64f, h * 0.51f)
        lineTo(w * 0.71f, h * 0.72f)
        lineTo(w * 0.29f, h * 0.72f)
        close()
    }
    drawPath(shaft, color = fill, style = Fill)
    drawPath(shaft, color = stroke, style = lineStyle)

    drawPlinthBase(w, h, fill, stroke, lineStyle)
}

private fun DrawScope.drawBauhausRook(
    w: Float, h: Float, fill: Color, stroke: Color, cutout: Color, lineStyle: Stroke
) {
    // 3-merlon architectural battlement
    val turret = Path().apply {
        moveTo(w * 0.24f, h * 0.20f)
        lineTo(w * 0.36f, h * 0.20f)
        lineTo(w * 0.36f, h * 0.28f)
        lineTo(w * 0.44f, h * 0.28f)
        lineTo(w * 0.44f, h * 0.20f)
        lineTo(w * 0.56f, h * 0.20f)
        lineTo(w * 0.56f, h * 0.28f)
        lineTo(w * 0.64f, h * 0.28f)
        lineTo(w * 0.64f, h * 0.20f)
        lineTo(w * 0.76f, h * 0.20f)
        lineTo(w * 0.76f, h * 0.36f)
        lineTo(w * 0.68f, h * 0.41f)
        lineTo(w * 0.32f, h * 0.41f)
        lineTo(w * 0.24f, h * 0.36f)
        close()
    }
    drawPath(turret, color = fill, style = Fill)
    drawPath(turret, color = stroke, style = lineStyle)

    // Geometric tapered tower body
    val shaft = Path().apply {
        moveTo(w * 0.33f, h * 0.41f)
        lineTo(w * 0.67f, h * 0.41f)
        lineTo(w * 0.71f, h * 0.72f)
        lineTo(w * 0.29f, h * 0.72f)
        close()
    }
    drawPath(shaft, color = fill, style = Fill)
    drawPath(shaft, color = stroke, style = lineStyle)

    // Signature Bauhaus vertical slit window cutout
    drawRect(
        color = cutout,
        topLeft = Offset(w * 0.45f, h * 0.51f),
        size = Size(w * 0.10f, h * 0.12f)
    )

    drawPlinthBase(w, h, fill, stroke, lineStyle)
}

private fun DrawScope.drawBauhausBishop(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    // Small circular finial
    drawCircle(color = fill, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.16f))
    drawCircle(color = stroke, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.16f), style = lineStyle)

    // Architectural angular mitre with crisp diagonal cut
    val mitre = Path().apply {
        moveTo(w * 0.50f, h * 0.22f)
        lineTo(w * 0.64f, h * 0.35f)
        lineTo(w * 0.50f, h * 0.43f)
        lineTo(w * 0.66f, h * 0.41f)
        lineTo(w * 0.68f, h * 0.50f)
        lineTo(w * 0.32f, h * 0.50f)
        lineTo(w * 0.34f, h * 0.37f)
        close()
    }
    drawPath(mitre, color = fill, style = Fill)
    drawPath(mitre, color = stroke, style = lineStyle)

    // Collar band
    drawRect(color = fill, topLeft = Offset(w * 0.34f, h * 0.50f), size = Size(w * 0.32f, h * 0.05f))
    drawRect(color = stroke, topLeft = Offset(w * 0.34f, h * 0.50f), size = Size(w * 0.32f, h * 0.05f), style = lineStyle)

    // Tapered trapezoid shaft
    val shaft = Path().apply {
        moveTo(w * 0.37f, h * 0.55f)
        lineTo(w * 0.63f, h * 0.55f)
        lineTo(w * 0.70f, h * 0.72f)
        lineTo(w * 0.30f, h * 0.72f)
        close()
    }
    drawPath(shaft, color = fill, style = Fill)
    drawPath(shaft, color = stroke, style = lineStyle)

    drawPlinthBase(w, h, fill, stroke, lineStyle)
}

private fun DrawScope.drawBauhausKnight(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    // Sharp angular Bauhaus polygonal horse head
    val horse = Path().apply {
        moveTo(w * 0.28f, h * 0.72f)
        lineTo(w * 0.45f, h * 0.47f)
        lineTo(w * 0.25f, h * 0.52f)
        lineTo(w * 0.20f, h * 0.42f)
        lineTo(w * 0.39f, h * 0.22f)
        lineTo(w * 0.44f, h * 0.14f)
        lineTo(w * 0.52f, h * 0.22f)
        lineTo(w * 0.71f, h * 0.30f)
        lineTo(w * 0.74f, h * 0.72f)
        close()
    }
    drawPath(horse, color = fill, style = Fill)
    drawPath(horse, color = stroke, style = lineStyle)

    // Geometric square eye accent
    drawRect(
        color = stroke,
        topLeft = Offset(w * 0.36f, h * 0.32f),
        size = Size(w * 0.055f, h * 0.055f)
    )

    drawPlinthBase(w, h, fill, stroke, lineStyle)
}

private fun DrawScope.drawBauhausPawn(
    w: Float, h: Float, fill: Color, stroke: Color, lineStyle: Stroke
) {
    // Pure geometric circle head
    drawCircle(color = fill, radius = w * 0.135f, center = Offset(w * 0.50f, h * 0.31f))
    drawCircle(color = stroke, radius = w * 0.135f, center = Offset(w * 0.50f, h * 0.31f), style = lineStyle)

    // Horizontal collar bar
    drawRect(color = fill, topLeft = Offset(w * 0.35f, h * 0.45f), size = Size(w * 0.30f, h * 0.05f))
    drawRect(color = stroke, topLeft = Offset(w * 0.35f, h * 0.45f), size = Size(w * 0.30f, h * 0.05f), style = lineStyle)

    // Crisp flared trapezoid body
    val body = Path().apply {
        moveTo(w * 0.39f, h * 0.50f)
        lineTo(w * 0.61f, h * 0.50f)
        lineTo(w * 0.71f, h * 0.72f)
        lineTo(w * 0.29f, h * 0.72f)
        close()
    }
    drawPath(body, color = fill, style = Fill)
    drawPath(body, color = stroke, style = lineStyle)

    drawPlinthBase(w, h, fill, stroke, lineStyle)
}

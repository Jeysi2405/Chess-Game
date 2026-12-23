package com.jeysi.chess.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.jeysi.chess.model.PieceStyle

@Composable
fun ChessPieceGraphic(
    piece: Piece,
    style: PieceStyle = PieceStyle.CERAMIC_3D,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawChessPiece(piece, style)
    }
}

fun DrawScope.drawChessPiece(
    piece: Piece,
    style: PieceStyle = PieceStyle.CERAMIC_3D
) {
    when (style) {
        PieceStyle.BAUHAUS -> drawBauhausPiece(piece)
        PieceStyle.CERAMIC_3D -> drawSculpted3DPiece(piece, Material3D.CERAMIC)
        PieceStyle.METALLIC_3D -> drawSculpted3DPiece(piece, Material3D.METALLIC)
        PieceStyle.CLASSIC_3D -> drawSculpted3DPiece(piece, Material3D.CLASSIC)
    }
}

private enum class Material3D {
    CERAMIC,
    METALLIC,
    CLASSIC
}

private data class Palette3D(
    val bodyBrush: Brush,
    val headBrush: Brush,
    val rimColor: Color,
    val specularColor: Color,
    val detailColor: Color,
    val shadowColor: Color
)

private fun build3DPalette(
    isWhite: Boolean,
    material: Material3D,
    w: Float,
    h: Float
): Palette3D {
    return when (material) {
        Material3D.CERAMIC -> if (isWhite) {
            Palette3D(
                bodyBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFFDCDCE2),
                    0.30f to Color(0xFFFFFFFF),
                    0.68f to Color(0xFFEAEAF0),
                    1.0f to Color(0xFFB8B8C2),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headBrush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFE6E6EC), Color(0xFFB4B4BE)),
                    center = Offset(w * 0.42f, h * 0.24f),
                    radius = w * 0.30f
                ),
                rimColor = Color(0xFF1E1E24),
                specularColor = Color(0xDDFFFFFF),
                detailColor = Color(0xFF8E8E98),
                shadowColor = Color(0x45000000)
            )
        } else {
            Palette3D(
                bodyBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFF101014),
                    0.30f to Color(0xFF3E3E48),
                    0.62f to Color(0xFF1D1D23),
                    1.0f to Color(0xFF09090B),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headBrush = Brush.radialGradient(
                    colors = listOf(Color(0xFF52525E), Color(0xFF202026), Color(0xFF0A0A0D)),
                    center = Offset(w * 0.42f, h * 0.24f),
                    radius = w * 0.30f
                ),
                rimColor = Color(0xFFE4E4E7),
                specularColor = Color(0x66FFFFFF),
                detailColor = Color(0xFF71717A),
                shadowColor = Color(0x55000000)
            )
        }

        Material3D.METALLIC -> if (isWhite) {
            Palette3D(
                bodyBrush = Brush.linearGradient(
                    0.0f to Color(0xFF9CA3AF),
                    0.26f to Color(0xFFF8FAFC),
                    0.50f to Color(0xFFCBD5E1),
                    0.78f to Color(0xFF94A3B8),
                    1.0f to Color(0xFFE2E8F0),
                    start = Offset(w * 0.15f, h * 0.15f),
                    end = Offset(w * 0.85f, h * 0.85f)
                ),
                headBrush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFCBD5E1), Color(0xFF64748B)),
                    center = Offset(w * 0.40f, h * 0.22f),
                    radius = w * 0.28f
                ),
                rimColor = Color(0xFF0F172A),
                specularColor = Color(0xEEFFFFFF),
                detailColor = Color(0xFF475569),
                shadowColor = Color(0x4D000000)
            )
        } else {
            Palette3D(
                bodyBrush = Brush.linearGradient(
                    0.0f to Color(0xFF1E293B),
                    0.28f to Color(0xFF64748B),
                    0.52f to Color(0xFF263140),
                    0.80f to Color(0xFF0F172A),
                    1.0f to Color(0xFF475569),
                    start = Offset(w * 0.15f, h * 0.15f),
                    end = Offset(w * 0.85f, h * 0.85f)
                ),
                headBrush = Brush.radialGradient(
                    colors = listOf(Color(0xFF94A3B8), Color(0xFF334155), Color(0xFF0F172A)),
                    center = Offset(w * 0.40f, h * 0.22f),
                    radius = w * 0.28f
                ),
                rimColor = Color(0xFFCBD5E1),
                specularColor = Color(0x88E2E8F0),
                detailColor = Color(0xFF94A3B8),
                shadowColor = Color(0x55000000)
            )
        }

        Material3D.CLASSIC -> if (isWhite) {
            Palette3D(
                bodyBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFFD8C9AE),
                    0.32f to Color(0xFFFFFBF0),
                    0.70f to Color(0xFFE8DAC0),
                    1.0f to Color(0xFFB39F7F),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headBrush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFDF7), Color(0xFFECDFC7), Color(0xFFB39E7E)),
                    center = Offset(w * 0.42f, h * 0.24f),
                    radius = w * 0.30f
                ),
                rimColor = Color(0xFF2D2116),
                specularColor = Color(0xCCFFFDF7),
                detailColor = Color(0xFF8C7355),
                shadowColor = Color(0x48000000)
            )
        } else {
            Palette3D(
                bodyBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFF1A1410),
                    0.32f to Color(0xFF564334),
                    0.66f to Color(0xFF2B2018),
                    1.0f to Color(0xFF110D0A),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headBrush = Brush.radialGradient(
                    colors = listOf(Color(0xFF6B5442), Color(0xFF2E2219), Color(0xFF120D0A)),
                    center = Offset(w * 0.42f, h * 0.24f),
                    radius = w * 0.30f
                ),
                rimColor = Color(0xFFE7D8C0),
                specularColor = Color(0x55FDE6C4),
                detailColor = Color(0xFFA68B6B),
                shadowColor = Color(0x58000000)
            )
        }
    }
}

private fun DrawScope.drawSculpted3DPiece(piece: Piece, material: Material3D) {
    val w = size.width
    val h = size.height
    val pal = build3DPalette(piece.color == PieceColor.WHITE, material, w, h)
    val rimW = (w * 0.036f).coerceAtLeast(1.2f)
    val rimStyle = Stroke(width = rimW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val detailW = (w * 0.025f).coerceAtLeast(0.9f)

    // Soft 3D contact shadow under plinth
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(pal.shadowColor, Color.Transparent),
            center = Offset(w * 0.50f, h * 0.87f),
            radius = w * 0.38f
        ),
        topLeft = Offset(w * 0.14f, h * 0.80f),
        size = Size(w * 0.72f, h * 0.14f)
    )

    when (piece.type) {
        PieceType.PAWN -> {
            val body = Path().apply {
                moveTo(w * 0.21f, h * 0.85f)
                lineTo(w * 0.79f, h * 0.85f)
                cubicTo(w * 0.78f, h * 0.77f, w * 0.72f, h * 0.74f, w * 0.65f, h * 0.70f)
                cubicTo(w * 0.60f, h * 0.62f, w * 0.58f, h * 0.53f, w * 0.57f, h * 0.45f)
                lineTo(w * 0.64f, h * 0.43f)
                lineTo(w * 0.64f, h * 0.39f)
                lineTo(w * 0.36f, h * 0.39f)
                lineTo(w * 0.36f, h * 0.43f)
                lineTo(w * 0.43f, h * 0.45f)
                cubicTo(w * 0.42f, h * 0.53f, w * 0.40f, h * 0.62f, w * 0.35f, h * 0.70f)
                cubicTo(w * 0.28f, h * 0.74f, w * 0.22f, h * 0.77f, w * 0.21f, h * 0.85f)
                close()
            }
            drawPath(body, brush = pal.bodyBrush, style = Fill)
            drawPath(body, color = pal.rimColor, style = rimStyle)

            // Sculpted spherical head with specular gleam
            drawCircle(brush = pal.headBrush, radius = w * 0.15f, center = Offset(w * 0.50f, h * 0.27f))
            drawCircle(color = pal.rimColor, radius = w * 0.15f, center = Offset(w * 0.50f, h * 0.27f), style = rimStyle)
            drawCircle(color = pal.specularColor, radius = w * 0.042f, center = Offset(w * 0.44f, h * 0.22f))

            drawLine(pal.detailColor, Offset(w * 0.29f, h * 0.76f), Offset(w * 0.71f, h * 0.76f), strokeWidth = detailW)
        }

        PieceType.ROOK -> {
            val path = Path().apply {
                moveTo(w * 0.19f, h * 0.85f)
                lineTo(w * 0.81f, h * 0.85f)
                lineTo(w * 0.78f, h * 0.76f)
                lineTo(w * 0.70f, h * 0.70f)
                lineTo(w * 0.67f, h * 0.37f)
                lineTo(w * 0.76f, h * 0.32f)
                lineTo(w * 0.76f, h * 0.17f)
                lineTo(w * 0.63f, h * 0.17f)
                lineTo(w * 0.63f, h * 0.25f)
                lineTo(w * 0.56f, h * 0.25f)
                lineTo(w * 0.56f, h * 0.17f)
                lineTo(w * 0.44f, h * 0.17f)
                lineTo(w * 0.44f, h * 0.25f)
                lineTo(w * 0.37f, h * 0.25f)
                lineTo(w * 0.37f, h * 0.17f)
                lineTo(w * 0.24f, h * 0.17f)
                lineTo(w * 0.24f, h * 0.32f)
                lineTo(w * 0.33f, h * 0.37f)
                lineTo(w * 0.30f, h * 0.70f)
                lineTo(w * 0.22f, h * 0.76f)
                close()
            }
            drawPath(path, brush = pal.bodyBrush, style = Fill)
            drawPath(path, color = pal.rimColor, style = rimStyle)

            // Vertical 3D cylindrical specular strip
            drawLine(
                color = pal.specularColor,
                start = Offset(w * 0.40f, h * 0.41f),
                end = Offset(w * 0.38f, h * 0.68f),
                strokeWidth = w * 0.045f,
                cap = StrokeCap.Round
            )
            drawLine(pal.detailColor, Offset(w * 0.33f, h * 0.37f), Offset(w * 0.67f, h * 0.37f), strokeWidth = detailW)
            drawLine(pal.detailColor, Offset(w * 0.28f, h * 0.75f), Offset(w * 0.72f, h * 0.75f), strokeWidth = detailW)
        }

        PieceType.KNIGHT -> {
            val horse = Path().apply {
                moveTo(w * 0.20f, h * 0.85f)
                lineTo(w * 0.80f, h * 0.85f)
                lineTo(w * 0.77f, h * 0.76f)
                lineTo(w * 0.71f, h * 0.70f)
                cubicTo(w * 0.76f, h * 0.48f, w * 0.72f, h * 0.25f, w * 0.52f, h * 0.18f)
                lineTo(w * 0.47f, h * 0.11f)
                lineTo(w * 0.40f, h * 0.20f)
                cubicTo(w * 0.30f, h * 0.25f, w * 0.22f, h * 0.36f, w * 0.18f, h * 0.46f)
                cubicTo(w * 0.16f, h * 0.52f, w * 0.21f, h * 0.56f, w * 0.27f, h * 0.55f)
                lineTo(w * 0.40f, h * 0.50f)
                cubicTo(w * 0.44f, h * 0.48f, w * 0.47f, h * 0.45f, w * 0.49f, h * 0.43f)
                cubicTo(w * 0.45f, h * 0.54f, w * 0.33f, h * 0.61f, w * 0.26f, h * 0.72f)
                lineTo(w * 0.22f, h * 0.77f)
                close()
            }
            drawPath(horse, brush = pal.bodyBrush, style = Fill)
            drawPath(horse, color = pal.rimColor, style = rimStyle)

            // Sculpted mane specular highlight & eye
            val highlight = Path().apply {
                moveTo(w * 0.53f, h * 0.25f)
                cubicTo(w * 0.62f, h * 0.35f, w * 0.64f, h * 0.52f, w * 0.61f, h * 0.68f)
            }
            drawPath(highlight, color = pal.specularColor, style = Stroke(width = w * 0.036f, cap = StrokeCap.Round))
            drawCircle(color = pal.rimColor, radius = w * 0.030f, center = Offset(w * 0.36f, h * 0.33f))
            drawLine(pal.detailColor, Offset(w * 0.26f, h * 0.76f), Offset(w * 0.74f, h * 0.76f), strokeWidth = detailW)
        }

        PieceType.BISHOP -> {
            val body = Path().apply {
                moveTo(w * 0.19f, h * 0.85f)
                lineTo(w * 0.81f, h * 0.85f)
                lineTo(w * 0.76f, h * 0.76f)
                cubicTo(w * 0.66f, h * 0.71f, w * 0.63f, h * 0.64f, w * 0.61f, h * 0.57f)
                cubicTo(w * 0.71f, h * 0.48f, w * 0.68f, h * 0.30f, w * 0.50f, h * 0.19f)
                cubicTo(w * 0.32f, h * 0.30f, w * 0.29f, h * 0.48f, w * 0.39f, h * 0.57f)
                cubicTo(w * 0.37f, h * 0.64f, w * 0.34f, h * 0.71f, w * 0.24f, h * 0.76f)
                close()
            }
            drawPath(body, brush = pal.bodyBrush, style = Fill)
            drawPath(body, color = pal.rimColor, style = rimStyle)

            drawCircle(brush = pal.headBrush, radius = w * 0.056f, center = Offset(w * 0.50f, h * 0.14f))
            drawCircle(color = pal.rimColor, radius = w * 0.056f, center = Offset(w * 0.50f, h * 0.14f), style = rimStyle)

            // Carved diagonal mitre cleft + specular gleam
            drawLine(pal.rimColor, Offset(w * 0.59f, h * 0.31f), Offset(w * 0.47f, h * 0.44f), strokeWidth = rimW)
            drawLine(pal.specularColor, Offset(w * 0.39f, h * 0.34f), Offset(w * 0.39f, h * 0.49f), strokeWidth = w * 0.038f, cap = StrokeCap.Round)
            drawLine(pal.detailColor, Offset(w * 0.38f, h * 0.59f), Offset(w * 0.62f, h * 0.59f), strokeWidth = detailW)
            drawLine(pal.detailColor, Offset(w * 0.27f, h * 0.76f), Offset(w * 0.73f, h * 0.76f), strokeWidth = detailW)
        }

        PieceType.QUEEN -> {
            val crown = Path().apply {
                moveTo(w * 0.19f, h * 0.85f)
                lineTo(w * 0.81f, h * 0.85f)
                lineTo(w * 0.76f, h * 0.75f)
                lineTo(w * 0.72f, h * 0.66f)
                lineTo(w * 0.84f, h * 0.29f)
                lineTo(w * 0.66f, h * 0.49f)
                lineTo(w * 0.64f, h * 0.22f)
                lineTo(w * 0.54f, h * 0.46f)
                lineTo(w * 0.50f, h * 0.19f)
                lineTo(w * 0.46f, h * 0.46f)
                lineTo(w * 0.36f, h * 0.22f)
                lineTo(w * 0.34f, h * 0.49f)
                lineTo(w * 0.16f, h * 0.29f)
                lineTo(w * 0.28f, h * 0.66f)
                lineTo(w * 0.24f, h * 0.75f)
                close()
            }
            drawPath(crown, brush = pal.bodyBrush, style = Fill)
            drawPath(crown, color = pal.rimColor, style = rimStyle)

            val pearls = listOf(
                Offset(w * 0.15f, h * 0.26f),
                Offset(w * 0.36f, h * 0.19f),
                Offset(w * 0.50f, h * 0.16f),
                Offset(w * 0.64f, h * 0.19f),
                Offset(w * 0.85f, h * 0.26f)
            )
            for (pt in pearls) {
                drawCircle(brush = pal.headBrush, radius = w * 0.044f, center = pt)
                drawCircle(color = pal.rimColor, radius = w * 0.044f, center = pt, style = rimStyle)
            }
            drawLine(pal.specularColor, Offset(w * 0.36f, h * 0.54f), Offset(w * 0.36f, h * 0.65f), strokeWidth = w * 0.036f, cap = StrokeCap.Round)
            drawLine(pal.detailColor, Offset(w * 0.28f, h * 0.67f), Offset(w * 0.72f, h * 0.67f), strokeWidth = detailW)
            drawLine(pal.detailColor, Offset(w * 0.25f, h * 0.76f), Offset(w * 0.75f, h * 0.76f), strokeWidth = detailW)
        }

        PieceType.KING -> {
            drawLine(pal.rimColor, Offset(w * 0.50f, h * 0.09f), Offset(w * 0.50f, h * 0.28f), strokeWidth = rimW * 1.45f, cap = StrokeCap.Round)
            drawLine(pal.rimColor, Offset(w * 0.41f, h * 0.16f), Offset(w * 0.59f, h * 0.16f), strokeWidth = rimW * 1.45f, cap = StrokeCap.Round)

            val body = Path().apply {
                moveTo(w * 0.20f, h * 0.85f)
                lineTo(w * 0.80f, h * 0.85f)
                lineTo(w * 0.75f, h * 0.75f)
                lineTo(w * 0.72f, h * 0.65f)
                cubicTo(w * 0.86f, h * 0.49f, w * 0.82f, h * 0.30f, w * 0.64f, h * 0.31f)
                cubicTo(w * 0.57f, h * 0.32f, w * 0.53f, h * 0.37f, w * 0.50f, h * 0.42f)
                cubicTo(w * 0.47f, h * 0.37f, w * 0.43f, h * 0.32f, w * 0.36f, h * 0.31f)
                cubicTo(w * 0.18f, h * 0.30f, w * 0.14f, h * 0.49f, w * 0.28f, h * 0.65f)
                lineTo(w * 0.25f, h * 0.75f)
                close()
            }
            drawPath(body, brush = pal.bodyBrush, style = Fill)
            drawPath(body, color = pal.rimColor, style = rimStyle)

            drawRoundRect(
                brush = pal.headBrush,
                topLeft = Offset(w * 0.44f, h * 0.25f),
                size = Size(w * 0.12f, h * 0.14f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            drawRoundRect(
                color = pal.rimColor,
                topLeft = Offset(w * 0.44f, h * 0.25f),
                size = Size(w * 0.12f, h * 0.14f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                style = rimStyle
            )
            drawLine(pal.specularColor, Offset(w * 0.32f, h * 0.39f), Offset(w * 0.35f, h * 0.59f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
            drawLine(pal.detailColor, Offset(w * 0.50f, h * 0.42f), Offset(w * 0.50f, h * 0.64f), strokeWidth = detailW)
            drawLine(pal.detailColor, Offset(w * 0.28f, h * 0.66f), Offset(w * 0.72f, h * 0.66f), strokeWidth = detailW)
            drawLine(pal.detailColor, Offset(w * 0.26f, h * 0.76f), Offset(w * 0.74f, h * 0.76f), strokeWidth = detailW)
        }
    }
}

private fun DrawScope.drawBauhausPiece(piece: Piece) {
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

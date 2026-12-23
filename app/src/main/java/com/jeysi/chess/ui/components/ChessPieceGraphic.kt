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
import androidx.compose.ui.graphics.drawscope.clipPath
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
        PieceStyle.CERAMIC_3D -> drawRealistic3DPiece(piece, Material3D.CERAMIC)
        PieceStyle.METALLIC_3D -> drawRealistic3DPiece(piece, Material3D.METALLIC)
        PieceStyle.CLASSIC_3D -> drawRealistic3DPiece(piece, Material3D.CLASSIC)
    }
}

private enum class Material3D {
    CERAMIC,
    METALLIC,
    CLASSIC
}

private data class Studio3DMaterial(
    val bodyHorizontal: Brush,
    val bodyVerticalAO: Brush,
    val baseRimBrush: Brush,
    val headSphere: Brush,
    val edgeStroke: Color,
    val collarLight: Color,
    val collarShadow: Color,
    val specularGleam: Color,
    val castShadow: Color
)

private fun createStudioMaterial(
    isWhite: Boolean,
    material: Material3D,
    w: Float,
    h: Float
): Studio3DMaterial {
    val aoBrush = Brush.verticalGradient(
        0.0f to Color(0x18FFFFFF),
        0.55f to Color.Transparent,
        0.86f to Color(0x28000000),
        1.0f to Color(0x4A000000),
        startY = h * 0.12f,
        endY = h * 0.88f
    )

    return when (material) {
        Material3D.CERAMIC -> if (isWhite) {
            Studio3DMaterial(
                bodyHorizontal = Brush.horizontalGradient(
                    0.00f to Color(0xFFC5C7CE),
                    0.24f to Color(0xFFFFFFFF),
                    0.50f to Color(0xFFF2F3F7),
                    0.78f to Color(0xFFC8CBD4),
                    0.94f to Color(0xFFAEB2BC),
                    1.00f to Color(0xFFDDE0E6),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                bodyVerticalAO = aoBrush,
                baseRimBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFFB5B8C0),
                    0.28f to Color(0xFFFFFFFF),
                    0.72f to Color(0xFFD5D8E0),
                    1.0f to Color(0xFF9EA2AD),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headSphere = Brush.radialGradient(
                    0.0f to Color(0xFFFFFFFF),
                    0.45f to Color(0xFFF0F1F5),
                    0.82f to Color(0xFFC3C6CF),
                    1.0f to Color(0xFFA2A6B0),
                    center = Offset(w * 0.42f, h * 0.22f),
                    radius = w * 0.24f
                ),
                edgeStroke = Color(0x991C1E24),
                collarLight = Color(0xCCFFFFFF),
                collarShadow = Color(0x45000000),
                specularGleam = Color(0xD9FFFFFF),
                castShadow = Color(0x52000000)
            )
        } else {
            Studio3DMaterial(
                bodyHorizontal = Brush.horizontalGradient(
                    0.00f to Color(0xFF141519),
                    0.24f to Color(0xFF4F5360),
                    0.46f to Color(0xFF23252C),
                    0.76f to Color(0xFF111216),
                    0.93f to Color(0xFF0A0B0E),
                    1.00f to Color(0xFF2D303A),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                bodyVerticalAO = aoBrush,
                baseRimBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFF101115),
                    0.28f to Color(0xFF4C505D),
                    0.70f to Color(0xFF1A1B21),
                    1.0f to Color(0xFF0A0B0E),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headSphere = Brush.radialGradient(
                    0.0f to Color(0xFF6B7080),
                    0.38f to Color(0xFF2B2E36),
                    0.78f to Color(0xFF121318),
                    1.0f to Color(0xFF090A0D),
                    center = Offset(w * 0.42f, h * 0.22f),
                    radius = w * 0.24f
                ),
                edgeStroke = Color(0x99E4E4E7),
                collarLight = Color(0x55FFFFFF),
                collarShadow = Color(0x88000000),
                specularGleam = Color(0x70FFFFFF),
                castShadow = Color(0x66000000)
            )
        }

        Material3D.METALLIC -> if (isWhite) {
            Studio3DMaterial(
                bodyHorizontal = Brush.linearGradient(
                    0.00f to Color(0xFF8B95A5),
                    0.22f to Color(0xFFFFFFFF),
                    0.42f to Color(0xFFCBD5E1),
                    0.62f to Color(0xFF94A3B8),
                    0.82f to Color(0xFFF1F5F9),
                    1.00f to Color(0xFF64748B),
                    start = Offset(w * 0.14f, h * 0.12f),
                    end = Offset(w * 0.86f, h * 0.88f)
                ),
                bodyVerticalAO = aoBrush,
                baseRimBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFF7B8798),
                    0.25f to Color(0xFFFFFFFF),
                    0.55f to Color(0xFFB5C0CE),
                    0.85f to Color(0xFF64748B),
                    1.0f to Color(0xFFD8E0EA),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headSphere = Brush.radialGradient(
                    0.0f to Color(0xFFFFFFFF),
                    0.35f to Color(0xFFDCE4EE),
                    0.72f to Color(0xFF8C99AC),
                    1.0f to Color(0xFF566376),
                    center = Offset(w * 0.40f, h * 0.21f),
                    radius = w * 0.24f
                ),
                edgeStroke = Color(0xAA0F172A),
                collarLight = Color(0xEEFFFFFF),
                collarShadow = Color(0x550F172A),
                specularGleam = Color(0xEEFFFFFF),
                castShadow = Color(0x55000000)
            )
        } else {
            Studio3DMaterial(
                bodyHorizontal = Brush.linearGradient(
                    0.00f to Color(0xFF151C28),
                    0.24f to Color(0xFF75859B),
                    0.45f to Color(0xFF283446),
                    0.70f to Color(0xFF0E1520),
                    0.88f to Color(0xFF475569),
                    1.00f to Color(0xFF0B111A),
                    start = Offset(w * 0.14f, h * 0.12f),
                    end = Offset(w * 0.86f, h * 0.88f)
                ),
                bodyVerticalAO = aoBrush,
                baseRimBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFF131A26),
                    0.28f to Color(0xFF6B7B91),
                    0.65f to Color(0xFF1E293B),
                    1.0f to Color(0xFF0C121D),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headSphere = Brush.radialGradient(
                    0.0f to Color(0xFF9FB0C4),
                    0.36f to Color(0xFF39475A),
                    0.76f to Color(0xFF141D2B),
                    1.0f to Color(0xFF0A0F18),
                    center = Offset(w * 0.40f, h * 0.21f),
                    radius = w * 0.24f
                ),
                edgeStroke = Color(0xAACBD5E1),
                collarLight = Color(0x88E2E8F0),
                collarShadow = Color(0x88000000),
                specularGleam = Color(0x99E2E8F0),
                castShadow = Color(0x66000000)
            )
        }

        Material3D.CLASSIC -> if (isWhite) {
            Studio3DMaterial(
                bodyHorizontal = Brush.horizontalGradient(
                    0.00f to Color(0xFFCBB898),
                    0.26f to Color(0xFFFFFCF3),
                    0.52f to Color(0xFFF1E4CA),
                    0.80f to Color(0xFFC2AC88),
                    0.95f to Color(0xFFA7906D),
                    1.00f to Color(0xFFD9C7A7),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                bodyVerticalAO = aoBrush,
                baseRimBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFFBBA584),
                    0.28f to Color(0xFFFFFDF6),
                    0.72f to Color(0xFFD4C1A1),
                    1.0f to Color(0xFF9A8360),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headSphere = Brush.radialGradient(
                    0.0f to Color(0xFFFFFEF9),
                    0.45f to Color(0xFFF2E5CC),
                    0.80f to Color(0xFFC2AB87),
                    1.0f to Color(0xFF9C8461),
                    center = Offset(w * 0.42f, h * 0.22f),
                    radius = w * 0.24f
                ),
                edgeStroke = Color(0x99332415),
                collarLight = Color(0xCCFFFDF5),
                collarShadow = Color(0x4D3A2714),
                specularGleam = Color(0xCCFFFDF6),
                castShadow = Color(0x52000000)
            )
        } else {
            Studio3DMaterial(
                bodyHorizontal = Brush.horizontalGradient(
                    0.00f to Color(0xFF1A130E),
                    0.26f to Color(0xFF634B38),
                    0.50f to Color(0xFF2F2219),
                    0.78f to Color(0xFF16100C),
                    0.94f to Color(0xFF0E0A07),
                    1.00f to Color(0xFF3E2E22),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                bodyVerticalAO = aoBrush,
                baseRimBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFF16100C),
                    0.28f to Color(0xFF5D4634),
                    0.70f to Color(0xFF241A13),
                    1.0f to Color(0xFF0E0A07),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headSphere = Brush.radialGradient(
                    0.0f to Color(0xFF7B5E47),
                    0.40f to Color(0xFF34261C),
                    0.78f to Color(0xFF17110C),
                    1.0f to Color(0xFF0D0906),
                    center = Offset(w * 0.42f, h * 0.22f),
                    radius = w * 0.24f
                ),
                edgeStroke = Color(0x99E6D6BC),
                collarLight = Color(0x55FDE6C4),
                collarShadow = Color(0x88000000),
                specularGleam = Color(0x66FDE6C4),
                castShadow = Color(0x66000000)
            )
        }
    }
}

private fun DrawScope.drawRealistic3DPiece(piece: Piece, material: Material3D) {
    val w = size.width
    val h = size.height
    val mat = createStudioMaterial(piece.color == PieceColor.WHITE, material, w, h)
    val rimW = (w * 0.022f).coerceAtLeast(0.85f)
    val rimStyle = Stroke(width = rimW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Directional studio cast shadow (slightly offset bottom-right for 3D depth on the board)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(mat.castShadow, Color(0x22000000), Color.Transparent),
            center = Offset(w * 0.54f, h * 0.875f),
            radius = w * 0.41f
        ),
        topLeft = Offset(w * 0.14f, h * 0.79f),
        size = Size(w * 0.78f, h * 0.17f)
    )

    fun DrawScope.fillSculpted(path: Path) {
        drawPath(path, brush = mat.bodyHorizontal, style = Fill)
        clipPath(path) {
            drawRect(brush = mat.bodyVerticalAO, topLeft = Offset.Zero, size = Size(w, h))
        }
        drawPath(path, color = mat.edgeStroke, style = rimStyle)
    }

    fun DrawScope.drawTurnedCollar(y: Float, leftFrac: Float, rightFrac: Float, thickFrac: Float = 0.036f) {
        val left = w * leftFrac
        val width = w * (rightFrac - leftFrac)
        val height = h * thickFrac
        val cr = CornerRadius(height * 0.5f, height * 0.5f)
        drawRoundRect(brush = mat.baseRimBrush, topLeft = Offset(left, y), size = Size(width, height), cornerRadius = cr)
        drawLine(mat.collarLight, Offset(left + width * 0.12f, y + height * 0.25f), Offset(left + width * 0.55f, y + height * 0.25f), strokeWidth = (height * 0.24f).coerceAtLeast(0.7f), cap = StrokeCap.Round)
        drawLine(mat.collarShadow, Offset(left + width * 0.08f, y + height * 0.92f), Offset(left + width * 0.92f, y + height * 0.92f), strokeWidth = (height * 0.22f).coerceAtLeast(0.7f), cap = StrokeCap.Round)
        drawRoundRect(color = mat.edgeStroke, topLeft = Offset(left, y), size = Size(width, height), cornerRadius = cr, style = rimStyle)
    }

    fun DrawScope.drawSculptedBase(leftFrac: Float = 0.20f, rightFrac: Float = 0.80f) {
        // Upper base torus + main plinth foot
        drawTurnedCollar(h * 0.715f, leftFrac + 0.05f, rightFrac - 0.05f, 0.044f)
        drawTurnedCollar(h * 0.765f, leftFrac, rightFrac, 0.095f)
    }

    when (piece.type) {
        PieceType.PAWN -> {
            val body = Path().apply {
                moveTo(w * 0.29f, h * 0.73f)
                cubicTo(w * 0.36f, h * 0.65f, w * 0.41f, h * 0.54f, w * 0.43f, h * 0.42f)
                lineTo(w * 0.57f, h * 0.42f)
                cubicTo(w * 0.59f, h * 0.54f, w * 0.64f, h * 0.65f, w * 0.71f, h * 0.73f)
                close()
            }
            fillSculpted(body)
            // Soft lit shoulder reflection
            drawLine(mat.specularGleam, Offset(w * 0.43f, h * 0.47f), Offset(w * 0.37f, h * 0.67f), strokeWidth = w * 0.032f, cap = StrokeCap.Round)

            drawTurnedCollar(h * 0.39f, 0.35f, 0.65f, 0.042f)
            drawSculptedBase(0.22f, 0.78f)

            // Spherical 3D head
            val headCenter = Offset(w * 0.50f, h * 0.265f)
            drawCircle(brush = mat.headSphere, radius = w * 0.148f, center = headCenter)
            drawCircle(color = mat.edgeStroke, radius = w * 0.148f, center = headCenter, style = rimStyle)
            drawOval(
                color = mat.specularGleam,
                topLeft = Offset(w * 0.41f, h * 0.175f),
                size = Size(w * 0.085f, h * 0.055f)
            )
        }

        PieceType.ROOK -> {
            val shaft = Path().apply {
                moveTo(w * 0.29f, h * 0.73f)
                lineTo(w * 0.33f, h * 0.36f)
                lineTo(w * 0.67f, h * 0.36f)
                lineTo(w * 0.71f, h * 0.73f)
                close()
            }
            fillSculpted(shaft)
            drawLine(mat.specularGleam, Offset(w * 0.39f, h * 0.40f), Offset(w * 0.37f, h * 0.68f), strokeWidth = w * 0.042f, cap = StrokeCap.Round)

            val turret = Path().apply {
                moveTo(w * 0.24f, h * 0.33f)
                lineTo(w * 0.24f, h * 0.16f)
                lineTo(w * 0.37f, h * 0.16f)
                lineTo(w * 0.37f, h * 0.24f)
                lineTo(w * 0.44f, h * 0.24f)
                lineTo(w * 0.44f, h * 0.16f)
                lineTo(w * 0.56f, h * 0.16f)
                lineTo(w * 0.56f, h * 0.24f)
                lineTo(w * 0.63f, h * 0.24f)
                lineTo(w * 0.63f, h * 0.16f)
                lineTo(w * 0.76f, h * 0.16f)
                lineTo(w * 0.76f, h * 0.33f)
                lineTo(w * 0.68f, h * 0.37f)
                lineTo(w * 0.32f, h * 0.37f)
                close()
            }
            fillSculpted(turret)
            drawTurnedCollar(h * 0.35f, 0.30f, 0.70f, 0.036f)
            drawSculptedBase(0.19f, 0.81f)
        }

        PieceType.KNIGHT -> {
            val horse = Path().apply {
                moveTo(w * 0.27f, h * 0.74f)
                cubicTo(w * 0.33f, h * 0.62f, w * 0.44f, h * 0.54f, w * 0.48f, h * 0.44f)
                cubicTo(w * 0.44f, h * 0.48f, w * 0.38f, h * 0.51f, w * 0.27f, h * 0.55f)
                cubicTo(w * 0.20f, h * 0.56f, w * 0.16f, h * 0.51f, w * 0.19f, h * 0.44f)
                cubicTo(w * 0.23f, h * 0.35f, w * 0.31f, h * 0.24f, w * 0.41f, h * 0.19f)
                lineTo(w * 0.46f, h * 0.11f)
                lineTo(w * 0.53f, h * 0.18f)
                cubicTo(w * 0.73f, h * 0.24f, w * 0.78f, h * 0.49f, w * 0.72f, h * 0.74f)
                close()
            }
            fillSculpted(horse)

            // Carved sculpted mane highlight + jawline shadow + eye
            val maneHighlight = Path().apply {
                moveTo(w * 0.49f, h * 0.23f)
                cubicTo(w * 0.61f, h * 0.31f, w * 0.65f, h * 0.50f, w * 0.60f, h * 0.68f)
            }
            drawPath(maneHighlight, color = mat.specularGleam, style = Stroke(width = w * 0.034f, cap = StrokeCap.Round))

            val cheekCrest = Path().apply {
                moveTo(w * 0.30f, h * 0.42f)
                cubicTo(w * 0.35f, h * 0.35f, w * 0.42f, h * 0.30f, w * 0.48f, h * 0.28f)
            }
            drawPath(cheekCrest, color = mat.collarLight, style = Stroke(width = w * 0.022f, cap = StrokeCap.Round))

            drawCircle(color = mat.edgeStroke, radius = w * 0.026f, center = Offset(w * 0.36f, h * 0.32f))
            drawSculptedBase(0.20f, 0.80f)
        }

        PieceType.BISHOP -> {
            val shaft = Path().apply {
                moveTo(w * 0.28f, h * 0.73f)
                cubicTo(w * 0.35f, h * 0.65f, w * 0.38f, h * 0.59f, w * 0.40f, h * 0.53f)
                lineTo(w * 0.60f, h * 0.53f)
                cubicTo(w * 0.62f, h * 0.59f, w * 0.65f, h * 0.65f, w * 0.72f, h * 0.73f)
                close()
            }
            fillSculpted(shaft)

            val mitre = Path().apply {
                moveTo(w * 0.38f, h * 0.54f)
                cubicTo(w * 0.29f, h * 0.45f, w * 0.32f, h * 0.28f, w * 0.50f, h * 0.18f)
                cubicTo(w * 0.68f, h * 0.28f, w * 0.71f, h * 0.45f, w * 0.62f, h * 0.54f)
                close()
            }
            fillSculpted(mitre)

            // Specular highlight curve on lit side + carved diagonal mitre notch
            val mitreGleam = Path().apply {
                moveTo(w * 0.43f, h * 0.27f)
                cubicTo(w * 0.37f, h * 0.34f, w * 0.37f, h * 0.44f, w * 0.41f, h * 0.50f)
            }
            drawPath(mitreGleam, color = mat.specularGleam, style = Stroke(width = w * 0.032f, cap = StrokeCap.Round))
            drawLine(mat.edgeStroke, Offset(w * 0.59f, h * 0.29f), Offset(w * 0.48f, h * 0.42f), strokeWidth = rimW * 1.4f, cap = StrokeCap.Round)

            drawCircle(brush = mat.headSphere, radius = w * 0.056f, center = Offset(w * 0.50f, h * 0.135f))
            drawCircle(color = mat.edgeStroke, radius = w * 0.056f, center = Offset(w * 0.50f, h * 0.135f), style = rimStyle)

            drawTurnedCollar(h * 0.525f, 0.35f, 0.65f, 0.042f)
            drawSculptedBase(0.20f, 0.80f)
        }

        PieceType.QUEEN -> {
            val crown = Path().apply {
                moveTo(w * 0.27f, h * 0.73f)
                lineTo(w * 0.29f, h * 0.62f)
                lineTo(w * 0.16f, h * 0.27f)
                lineTo(w * 0.34f, h * 0.47f)
                lineTo(w * 0.36f, h * 0.21f)
                lineTo(w * 0.46f, h * 0.45f)
                lineTo(w * 0.50f, h * 0.18f)
                lineTo(w * 0.54f, h * 0.45f)
                lineTo(w * 0.64f, h * 0.21f)
                lineTo(w * 0.66f, h * 0.47f)
                lineTo(w * 0.84f, h * 0.27f)
                lineTo(w * 0.71f, h * 0.62f)
                lineTo(w * 0.73f, h * 0.73f)
                close()
            }
            fillSculpted(crown)

            drawLine(mat.specularGleam, Offset(w * 0.36f, h * 0.50f), Offset(w * 0.35f, h * 0.64f), strokeWidth = w * 0.036f, cap = StrokeCap.Round)

            val pearls = listOf(
                Offset(w * 0.15f, h * 0.25f),
                Offset(w * 0.36f, h * 0.18f),
                Offset(w * 0.50f, h * 0.15f),
                Offset(w * 0.64f, h * 0.18f),
                Offset(w * 0.85f, h * 0.25f)
            )
            for (pt in pearls) {
                drawCircle(brush = mat.headSphere, radius = w * 0.042f, center = pt)
                drawCircle(color = mat.edgeStroke, radius = w * 0.042f, center = pt, style = rimStyle)
            }

            drawTurnedCollar(h * 0.625f, 0.28f, 0.72f, 0.042f)
            drawSculptedBase(0.19f, 0.81f)
        }

        PieceType.KING -> {
            // Sculpted top cross
            val cross = Path().apply {
                moveTo(w * 0.465f, h * 0.085f); lineTo(w * 0.535f, h * 0.085f); lineTo(w * 0.535f, h * 0.14f)
                lineTo(w * 0.60f, h * 0.14f); lineTo(w * 0.60f, h * 0.195f); lineTo(w * 0.535f, h * 0.195f)
                lineTo(w * 0.535f, h * 0.26f); lineTo(w * 0.465f, h * 0.26f); lineTo(w * 0.465f, h * 0.195f)
                lineTo(w * 0.40f, h * 0.195f); lineTo(w * 0.40f, h * 0.14f); lineTo(w * 0.465f, h * 0.14f); close()
            }
            fillSculpted(cross)

            val body = Path().apply {
                moveTo(w * 0.27f, h * 0.73f)
                lineTo(w * 0.29f, h * 0.63f)
                cubicTo(w * 0.15f, h * 0.48f, w * 0.18f, h * 0.28f, w * 0.36f, h * 0.30f)
                cubicTo(w * 0.43f, h * 0.31f, w * 0.47f, h * 0.36f, w * 0.50f, h * 0.40f)
                cubicTo(w * 0.53f, h * 0.36f, w * 0.57f, h * 0.31f, w * 0.64f, h * 0.30f)
                cubicTo(w * 0.82f, h * 0.28f, w * 0.85f, h * 0.48f, w * 0.71f, h * 0.63f)
                lineTo(w * 0.73f, h * 0.73f)
                close()
            }
            fillSculpted(body)

            // Center finial cap
            drawRoundRect(
                brush = mat.headSphere,
                topLeft = Offset(w * 0.44f, h * 0.24f),
                size = Size(w * 0.12f, h * 0.14f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            drawRoundRect(
                color = mat.edgeStroke,
                topLeft = Offset(w * 0.44f, h * 0.24f),
                size = Size(w * 0.12f, h * 0.14f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                style = rimStyle
            )

            // Curved specular highlight along left crown lobe + center flute
            val lobeGleam = Path().apply {
                moveTo(w * 0.31f, h * 0.36f)
                cubicTo(w * 0.27f, h * 0.45f, w * 0.30f, h * 0.54f, w * 0.35f, h * 0.60f)
            }
            drawPath(lobeGleam, color = mat.specularGleam, style = Stroke(width = w * 0.036f, cap = StrokeCap.Round))
            drawLine(mat.collarShadow, Offset(w * 0.50f, h * 0.40f), Offset(w * 0.50f, h * 0.62f), strokeWidth = rimW)

            drawTurnedCollar(h * 0.625f, 0.28f, 0.72f, 0.042f)
            drawSculptedBase(0.19f, 0.81f)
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

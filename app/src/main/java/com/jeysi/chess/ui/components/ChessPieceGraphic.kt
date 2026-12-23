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
    style: PieceStyle = PieceStyle.CERAMIC_3D,
    drawGroundShadow: Boolean = true
) {
    when (style) {
        PieceStyle.BAUHAUS -> drawBauhausPiece(piece)
        PieceStyle.CERAMIC_3D -> drawRealistic3DPiece(piece, Material3D.CERAMIC, drawGroundShadow)
        PieceStyle.METALLIC_3D -> drawRealistic3DPiece(piece, Material3D.METALLIC, drawGroundShadow)
        PieceStyle.CLASSIC_3D -> drawRealistic3DPiece(piece, Material3D.CLASSIC, drawGroundShadow)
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
    val rimBounce: Color,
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
        0.00f to Color(0x20FFFFFF),
        0.48f to Color.Transparent,
        0.82f to Color(0x24000000),
        1.00f to Color(0x52000000),
        startY = h * 0.10f,
        endY = h * 0.88f
    )

    return when (material) {
        Material3D.CERAMIC -> if (isWhite) {
            Studio3DMaterial(
                bodyHorizontal = Brush.horizontalGradient(
                    0.00f to Color(0xFFC0C3CC),
                    0.22f to Color(0xFFFFFFFF),
                    0.48f to Color(0xFFF4F5F8),
                    0.76f to Color(0xFFC2C6D0),
                    0.91f to Color(0xFFA2A7B3),
                    1.00f to Color(0xFFE0E3EB),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                bodyVerticalAO = aoBrush,
                baseRimBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFFAFB3BE),
                    0.26f to Color(0xFFFFFFFF),
                    0.70f to Color(0xFFD2D5DF),
                    0.92f to Color(0xFF9398A6),
                    1.0f to Color(0xFFD0D4DE),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headSphere = Brush.radialGradient(
                    0.0f to Color(0xFFFFFFFF),
                    0.42f to Color(0xFFF2F3F7),
                    0.78f to Color(0xFFBEC2CC),
                    1.0f to Color(0xFF9AA0AE),
                    center = Offset(w * 0.41f, h * 0.21f),
                    radius = w * 0.25f
                ),
                rimBounce = Color(0x70FFFFFF),
                edgeStroke = Color(0x6616181F),
                collarLight = Color(0xD8FFFFFF),
                collarShadow = Color(0x3D000000),
                specularGleam = Color(0xE8FFFFFF),
                castShadow = Color(0x58000000)
            )
        } else {
            Studio3DMaterial(
                bodyHorizontal = Brush.horizontalGradient(
                    0.00f to Color(0xFF13151B),
                    0.22f to Color(0xFF5A6070),
                    0.42f to Color(0xFF252831),
                    0.74f to Color(0xFF101116),
                    0.91f to Color(0xFF08090C),
                    1.00f to Color(0xFF393E4A),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                bodyVerticalAO = aoBrush,
                baseRimBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFF101116),
                    0.26f to Color(0xFF545A69),
                    0.68f to Color(0xFF1A1C23),
                    0.92f to Color(0xFF090A0D),
                    1.0f to Color(0xFF333844),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headSphere = Brush.radialGradient(
                    0.0f to Color(0xFF7B8294),
                    0.35f to Color(0xFF2E323D),
                    0.74f to Color(0xFF111318),
                    1.0f to Color(0xFF08090C),
                    center = Offset(w * 0.41f, h * 0.21f),
                    radius = w * 0.25f
                ),
                rimBounce = Color(0x55E4E4E7),
                edgeStroke = Color(0x66E4E4E7),
                collarLight = Color(0x66FFFFFF),
                collarShadow = Color(0x99000000),
                specularGleam = Color(0x88FFFFFF),
                castShadow = Color(0x6A000000)
            )
        }

        Material3D.METALLIC -> if (isWhite) {
            Studio3DMaterial(
                bodyHorizontal = Brush.linearGradient(
                    0.00f to Color(0xFF838E9F),
                    0.20f to Color(0xFFFFFFFF),
                    0.38f to Color(0xFFCBD5E1),
                    0.58f to Color(0xFF8B99AE),
                    0.80f to Color(0xFFF8FAFC),
                    1.00f to Color(0xFF5E6C80),
                    start = Offset(w * 0.12f, h * 0.10f),
                    end = Offset(w * 0.88f, h * 0.90f)
                ),
                bodyVerticalAO = aoBrush,
                baseRimBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFF758294),
                    0.24f to Color(0xFFFFFFFF),
                    0.54f to Color(0xFFB3BFCE),
                    0.84f to Color(0xFF5F6E82),
                    1.0f to Color(0xFFDFE6F0),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headSphere = Brush.radialGradient(
                    0.0f to Color(0xFFFFFFFF),
                    0.32f to Color(0xFFDCE4EE),
                    0.68f to Color(0xFF8694A8),
                    1.0f to Color(0xFF505D70),
                    center = Offset(w * 0.39f, h * 0.20f),
                    radius = w * 0.25f
                ),
                rimBounce = Color(0x88FFFFFF),
                edgeStroke = Color(0x700F172A),
                collarLight = Color(0xF0FFFFFF),
                collarShadow = Color(0x550F172A),
                specularGleam = Color(0xF5FFFFFF),
                castShadow = Color(0x58000000)
            )
        } else {
            Studio3DMaterial(
                bodyHorizontal = Brush.linearGradient(
                    0.00f to Color(0xFF141B27),
                    0.22f to Color(0xFF8596AD),
                    0.42f to Color(0xFF2A3648),
                    0.68f to Color(0xFF0E1520),
                    0.86f to Color(0xFF54647B),
                    1.00f to Color(0xFF0A1019),
                    start = Offset(w * 0.12f, h * 0.10f),
                    end = Offset(w * 0.88f, h * 0.90f)
                ),
                bodyVerticalAO = aoBrush,
                baseRimBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFF121925),
                    0.26f to Color(0xFF7B8CA3),
                    0.64f to Color(0xFF1E293B),
                    1.0f to Color(0xFF0C121D),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headSphere = Brush.radialGradient(
                    0.0f to Color(0xFFB4C4D8),
                    0.34f to Color(0xFF3E4D62),
                    0.74f to Color(0xFF141D2B),
                    1.0f to Color(0xFF090E17),
                    center = Offset(w * 0.39f, h * 0.20f),
                    radius = w * 0.25f
                ),
                rimBounce = Color(0x77CBD5E1),
                edgeStroke = Color(0x77CBD5E1),
                collarLight = Color(0x99E2E8F0),
                collarShadow = Color(0x99000000),
                specularGleam = Color(0xB3E2E8F0),
                castShadow = Color(0x6A000000)
            )
        }

        Material3D.CLASSIC -> if (isWhite) {
            Studio3DMaterial(
                bodyHorizontal = Brush.horizontalGradient(
                    0.00f to Color(0xFFC5B18E),
                    0.24f to Color(0xFFFFFDF5),
                    0.50f to Color(0xFFF3E7CE),
                    0.78f to Color(0xFFBEA680),
                    0.93f to Color(0xFF9E8661),
                    1.00f to Color(0xFFDFCEB0),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                bodyVerticalAO = aoBrush,
                baseRimBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFFB59E7B),
                    0.26f to Color(0xFFFFFDF7),
                    0.70f to Color(0xFFD2BE9D),
                    0.92f to Color(0xFF927B57),
                    1.0f to Color(0xFFD5C3A5),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headSphere = Brush.radialGradient(
                    0.0f to Color(0xFFFFFEF9),
                    0.42f to Color(0xFFF4E7CE),
                    0.78f to Color(0xFFBEA680),
                    1.0f to Color(0xFF947C57),
                    center = Offset(w * 0.41f, h * 0.21f),
                    radius = w * 0.25f
                ),
                rimBounce = Color(0x66FFFDF5),
                edgeStroke = Color(0x66332415),
                collarLight = Color(0xD8FFFDF5),
                collarShadow = Color(0x453A2714),
                specularGleam = Color(0xD8FFFDF6),
                castShadow = Color(0x56000000)
            )
        } else {
            Studio3DMaterial(
                bodyHorizontal = Brush.horizontalGradient(
                    0.00f to Color(0xFF19120D),
                    0.24f to Color(0xFF6E543F),
                    0.46f to Color(0xFF31241A),
                    0.76f to Color(0xFF16100B),
                    0.92f to Color(0xFF0D0906),
                    1.00f to Color(0xFF473527),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                bodyVerticalAO = aoBrush,
                baseRimBrush = Brush.horizontalGradient(
                    0.0f to Color(0xFF150F0B),
                    0.26f to Color(0xFF664D3A),
                    0.68f to Color(0xFF241A13),
                    0.92f to Color(0xFF0D0906),
                    1.0f to Color(0xFF3E2E22),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                headSphere = Brush.radialGradient(
                    0.0f to Color(0xFF87684F),
                    0.38f to Color(0xFF36281D),
                    0.76f to Color(0xFF17110C),
                    1.0f to Color(0xFF0C0805),
                    center = Offset(w * 0.41f, h * 0.21f),
                    radius = w * 0.25f
                ),
                rimBounce = Color(0x55FDE6C4),
                edgeStroke = Color(0x66E6D6BC),
                collarLight = Color(0x66FDE6C4),
                collarShadow = Color(0x99000000),
                specularGleam = Color(0x78FDE6C4),
                castShadow = Color(0x6A000000)
            )
        }
    }
}

private fun DrawScope.drawRealistic3DPiece(
    piece: Piece,
    material: Material3D,
    drawGroundShadow: Boolean
) {
    val w = size.width
    val h = size.height
    val mat = createStudioMaterial(piece.color == PieceColor.WHITE, material, w, h)
    // Ultra-refined thin natural edge instead of thick cartoon outline
    val rimW = (w * 0.016f).coerceAtLeast(0.7f)
    val rimStyle = Stroke(width = rimW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    if (drawGroundShadow) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(mat.castShadow, Color(0x28000000), Color.Transparent),
                center = Offset(w * 0.55f, h * 0.88f),
                radius = w * 0.42f
            ),
            topLeft = Offset(w * 0.14f, h * 0.79f),
            size = Size(w * 0.78f, h * 0.18f)
        )
    }

    fun DrawScope.fillSculpted(path: Path) {
        drawPath(path, brush = mat.bodyHorizontal, style = Fill)
        clipPath(path) {
            drawRect(brush = mat.bodyVerticalAO, topLeft = Offset.Zero, size = Size(w, h))
        }
        drawPath(path, color = mat.edgeStroke, style = rimStyle)
    }

    fun DrawScope.drawTurnedRing(y: Float, leftFrac: Float, rightFrac: Float, thickFrac: Float) {
        val left = w * leftFrac
        val width = w * (rightFrac - leftFrac)
        val height = h * thickFrac
        val cr = CornerRadius(height * 0.5f, height * 0.5f)
        drawRoundRect(brush = mat.baseRimBrush, topLeft = Offset(left, y), size = Size(width, height), cornerRadius = cr)
        // Top bevel specular streak
        drawLine(
            mat.collarLight,
            Offset(left + width * 0.14f, y + height * 0.24f),
            Offset(left + width * 0.52f, y + height * 0.24f),
            strokeWidth = (height * 0.22f).coerceAtLeast(0.65f),
            cap = StrokeCap.Round
        )
        // Underside crevice occlusion shadow
        drawLine(
            mat.collarShadow,
            Offset(left + width * 0.06f, y + height * 0.94f),
            Offset(left + width * 0.94f, y + height * 0.94f),
            strokeWidth = (height * 0.24f).coerceAtLeast(0.65f),
            cap = StrokeCap.Round
        )
        drawRoundRect(color = mat.edgeStroke, topLeft = Offset(left, y), size = Size(width, height), cornerRadius = cr, style = rimStyle)
    }

    fun DrawScope.drawSculptedBase(leftFrac: Float = 0.20f, rightFrac: Float = 0.80f) {
        drawTurnedRing(h * 0.71f, leftFrac + 0.055f, rightFrac - 0.055f, 0.044f)
        drawTurnedRing(h * 0.76f, leftFrac, rightFrac, 0.098f)
    }

    when (piece.type) {
        PieceType.PAWN -> {
            val body = Path().apply {
                moveTo(w * 0.28f, h * 0.73f)
                cubicTo(w * 0.36f, h * 0.65f, w * 0.41f, h * 0.54f, w * 0.43f, h * 0.42f)
                lineTo(w * 0.57f, h * 0.42f)
                cubicTo(w * 0.59f, h * 0.54f, w * 0.64f, h * 0.65f, w * 0.72f, h * 0.73f)
                close()
            }
            fillSculpted(body)
            val leftGloss = Path().apply {
                moveTo(w * 0.44f, h * 0.46f)
                cubicTo(w * 0.42f, h * 0.56f, w * 0.39f, h * 0.63f, w * 0.35f, h * 0.69f)
            }
            drawPath(leftGloss, color = mat.specularGleam, style = Stroke(width = w * 0.028f, cap = StrokeCap.Round))

            drawTurnedRing(h * 0.388f, 0.34f, 0.66f, 0.044f)
            drawSculptedBase(0.22f, 0.78f)

            val headCenter = Offset(w * 0.50f, h * 0.262f)
            drawCircle(brush = mat.headSphere, radius = w * 0.148f, center = headCenter)
            drawCircle(color = mat.edgeStroke, radius = w * 0.148f, center = headCenter, style = rimStyle)
            drawOval(
                color = mat.specularGleam,
                topLeft = Offset(w * 0.405f, h * 0.17f),
                size = Size(w * 0.09f, h * 0.056f)
            )
        }

        PieceType.ROOK -> {
            val shaft = Path().apply {
                moveTo(w * 0.28f, h * 0.73f)
                cubicTo(w * 0.31f, h * 0.60f, w * 0.32f, h * 0.47f, w * 0.33f, h * 0.36f)
                lineTo(w * 0.67f, h * 0.36f)
                cubicTo(w * 0.68f, h * 0.47f, w * 0.69f, h * 0.60f, w * 0.72f, h * 0.73f)
                close()
            }
            fillSculpted(shaft)
            drawLine(mat.specularGleam, Offset(w * 0.39f, h * 0.40f), Offset(w * 0.37f, h * 0.68f), strokeWidth = w * 0.042f, cap = StrokeCap.Round)
            drawLine(mat.rimBounce, Offset(w * 0.65f, h * 0.41f), Offset(w * 0.67f, h * 0.67f), strokeWidth = w * 0.018f, cap = StrokeCap.Round)

            val turret = Path().apply {
                moveTo(w * 0.25f, h * 0.33f)
                lineTo(w * 0.25f, h * 0.17f)
                lineTo(w * 0.37f, h * 0.17f)
                lineTo(w * 0.37f, h * 0.24f)
                lineTo(w * 0.44f, h * 0.24f)
                lineTo(w * 0.44f, h * 0.17f)
                lineTo(w * 0.56f, h * 0.17f)
                lineTo(w * 0.56f, h * 0.24f)
                lineTo(w * 0.63f, h * 0.24f)
                lineTo(w * 0.63f, h * 0.17f)
                lineTo(w * 0.75f, h * 0.17f)
                lineTo(w * 0.75f, h * 0.33f)
                cubicTo(w * 0.73f, h * 0.36f, w * 0.70f, h * 0.37f, w * 0.68f, h * 0.37f)
                lineTo(w * 0.32f, h * 0.37f)
                cubicTo(w * 0.30f, h * 0.37f, w * 0.27f, h * 0.36f, w * 0.25f, h * 0.33f)
                close()
            }
            fillSculpted(turret)
            drawTurnedRing(h * 0.345f, 0.29f, 0.71f, 0.038f)
            drawSculptedBase(0.19f, 0.81f)
        }

        PieceType.KNIGHT -> {
            val horse = Path().apply {
                moveTo(w * 0.27f, h * 0.73f)
                cubicTo(w * 0.33f, h * 0.61f, w * 0.44f, h * 0.53f, w * 0.48f, h * 0.43f)
                cubicTo(w * 0.44f, h * 0.47f, w * 0.37f, h * 0.51f, w * 0.27f, h * 0.54f)
                cubicTo(w * 0.20f, h * 0.56f, w * 0.16f, h * 0.50f, w * 0.19f, h * 0.43f)
                cubicTo(w * 0.23f, h * 0.34f, w * 0.31f, h * 0.24f, w * 0.41f, h * 0.19f)
                lineTo(w * 0.46f, h * 0.11f)
                lineTo(w * 0.53f, h * 0.18f)
                cubicTo(w * 0.73f, h * 0.24f, w * 0.78f, h * 0.49f, w * 0.72f, h * 0.73f)
                close()
            }
            fillSculpted(horse)

            val maneHighlight = Path().apply {
                moveTo(w * 0.49f, h * 0.23f)
                cubicTo(w * 0.61f, h * 0.31f, w * 0.65f, h * 0.50f, w * 0.60f, h * 0.68f)
            }
            drawPath(maneHighlight, color = mat.specularGleam, style = Stroke(width = w * 0.034f, cap = StrokeCap.Round))

            val cheekCrest = Path().apply {
                moveTo(w * 0.29f, h * 0.42f)
                cubicTo(w * 0.34f, h * 0.35f, w * 0.41f, h * 0.29f, w * 0.47f, h * 0.27f)
            }
            drawPath(cheekCrest, color = mat.collarLight, style = Stroke(width = w * 0.024f, cap = StrokeCap.Round))

            drawCircle(color = mat.edgeStroke, radius = w * 0.025f, center = Offset(w * 0.36f, h * 0.32f))
            drawSculptedBase(0.20f, 0.80f)
        }

        PieceType.BISHOP -> {
            val shaft = Path().apply {
                moveTo(w * 0.28f, h * 0.73f)
                cubicTo(w * 0.35f, h * 0.64f, w * 0.38f, h * 0.58f, w * 0.40f, h * 0.53f)
                lineTo(w * 0.60f, h * 0.53f)
                cubicTo(w * 0.62f, h * 0.58f, w * 0.65f, h * 0.64f, w * 0.72f, h * 0.73f)
                close()
            }
            fillSculpted(shaft)

            val mitre = Path().apply {
                moveTo(w * 0.38f, h * 0.54f)
                cubicTo(w * 0.29f, h * 0.44f, w * 0.32f, h * 0.27f, w * 0.50f, h * 0.18f)
                cubicTo(w * 0.68f, h * 0.27f, w * 0.71f, h * 0.44f, w * 0.62f, h * 0.54f)
                close()
            }
            fillSculpted(mitre)

            val mitreGleam = Path().apply {
                moveTo(w * 0.43f, h * 0.26f)
                cubicTo(w * 0.36f, h * 0.33f, w * 0.36f, h * 0.44f, w * 0.41f, h * 0.50f)
            }
            drawPath(mitreGleam, color = mat.specularGleam, style = Stroke(width = w * 0.032f, cap = StrokeCap.Round))
            drawLine(mat.edgeStroke, Offset(w * 0.59f, h * 0.29f), Offset(w * 0.48f, h * 0.42f), strokeWidth = rimW * 1.6f, cap = StrokeCap.Round)

            drawCircle(brush = mat.headSphere, radius = w * 0.056f, center = Offset(w * 0.50f, h * 0.135f))
            drawCircle(color = mat.edgeStroke, radius = w * 0.056f, center = Offset(w * 0.50f, h * 0.135f), style = rimStyle)

            drawTurnedRing(h * 0.52f, 0.35f, 0.65f, 0.044f)
            drawSculptedBase(0.20f, 0.80f)
        }

        PieceType.QUEEN -> {
            val crown = Path().apply {
                moveTo(w * 0.27f, h * 0.73f)
                cubicTo(w * 0.28f, h * 0.68f, w * 0.29f, h * 0.65f, w * 0.29f, h * 0.61f)
                lineTo(w * 0.16f, h * 0.27f)
                lineTo(w * 0.34f, h * 0.47f)
                lineTo(w * 0.36f, h * 0.21f)
                lineTo(w * 0.46f, h * 0.45f)
                lineTo(w * 0.50f, h * 0.18f)
                lineTo(w * 0.54f, h * 0.45f)
                lineTo(w * 0.64f, h * 0.21f)
                lineTo(w * 0.66f, h * 0.47f)
                lineTo(w * 0.84f, h * 0.27f)
                lineTo(w * 0.71f, h * 0.61f)
                cubicTo(w * 0.71f, h * 0.65f, w * 0.72f, h * 0.68f, w * 0.73f, h * 0.73f)
                close()
            }
            fillSculpted(crown)

            drawLine(mat.specularGleam, Offset(w * 0.36f, h * 0.49f), Offset(w * 0.35f, h * 0.63f), strokeWidth = w * 0.036f, cap = StrokeCap.Round)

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

            drawTurnedRing(h * 0.62f, 0.28f, 0.72f, 0.044f)
            drawSculptedBase(0.19f, 0.81f)
        }

        PieceType.KING -> {
            val cross = Path().apply {
                moveTo(w * 0.465f, h * 0.085f); lineTo(w * 0.535f, h * 0.085f); lineTo(w * 0.535f, h * 0.14f)
                lineTo(w * 0.60f, h * 0.14f); lineTo(w * 0.60f, h * 0.195f); lineTo(w * 0.535f, h * 0.195f)
                lineTo(w * 0.535f, h * 0.26f); lineTo(w * 0.465f, h * 0.26f); lineTo(w * 0.465f, h * 0.195f)
                lineTo(w * 0.40f, h * 0.195f); lineTo(w * 0.40f, h * 0.14f); lineTo(w * 0.465f, h * 0.14f); close()
            }
            fillSculpted(cross)

            val body = Path().apply {
                moveTo(w * 0.27f, h * 0.73f)
                cubicTo(w * 0.28f, h * 0.68f, w * 0.29f, h * 0.65f, w * 0.29f, h * 0.62f)
                cubicTo(w * 0.15f, h * 0.48f, w * 0.18f, h * 0.28f, w * 0.36f, h * 0.30f)
                cubicTo(w * 0.43f, h * 0.31f, w * 0.47f, h * 0.36f, w * 0.50f, h * 0.40f)
                cubicTo(w * 0.53f, h * 0.36f, w * 0.57f, h * 0.31f, w * 0.64f, h * 0.30f)
                cubicTo(w * 0.82f, h * 0.28f, w * 0.85f, h * 0.48f, w * 0.71f, h * 0.62f)
                cubicTo(w * 0.71f, h * 0.65f, w * 0.72f, h * 0.68f, w * 0.73f, h * 0.73f)
                close()
            }
            fillSculpted(body)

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

            val lobeGleam = Path().apply {
                moveTo(w * 0.30f, h * 0.36f)
                cubicTo(w * 0.26f, h * 0.45f, w * 0.29f, h * 0.54f, w * 0.35f, h * 0.60f)
            }
            drawPath(lobeGleam, color = mat.specularGleam, style = Stroke(width = w * 0.036f, cap = StrokeCap.Round))
            drawLine(mat.collarShadow, Offset(w * 0.50f, h * 0.40f), Offset(w * 0.50f, h * 0.62f), strokeWidth = rimW)

            drawTurnedRing(h * 0.62f, 0.28f, 0.72f, 0.044f)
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

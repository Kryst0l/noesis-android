package com.noesis.app.feature.eq

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.noesis.app.core.designsystem.NoesisThemeTokens

/**
 * Paul Ekman FACS Action Units parameters (0f..1f intensity).
 */
data class FacsWeights(
    val au1InnerBrowRaise: Float = 0f,
    val au2OuterBrowRaise: Float = 0f,
    val au4BrowLower: Float = 0f,
    val au5UpperLidRaise: Float = 0f,
    val au6CheekRaiseDuchenne: Float = 0f,
    val au7LidTighten: Float = 0f,
    val au9NoseWrinkle: Float = 0f,
    val au12LipCornerPull: Float = 0f,
    val au14ContemptAsym: Float = 0f,
    val au15LipCornerDepress: Float = 0f,
    val au17ChinRaise: Float = 0f,
    val au20LipStretch: Float = 0f,
    val au23LipTighten: Float = 0f,
    val au26JawDrop: Float = 0f
) {
    companion object {
        val Neutral = FacsWeights()
    }
}

/**
 * Clinical vector FACS anatomical face renderer.
 * Supports neutral <-> micro-expression flash and X-Ray muscle vector overlay after answer.
 */
@Composable
fun FacsAnatomicalCanvas(
    weights: FacsWeights,
    showXrayOverlay: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val xrayColor = colors.accentEq
    val secondaryXray = colors.accentFocus

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.15f)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.bgVoid)
            .border(
                1.dp,
                if (showXrayOverlay) xrayColor.copy(alpha = 0.5f) else colors.borderSubtle,
                RoundedCornerShape(18.dp)
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val rx = minOf(w, h) * 0.34f
            val ry = minOf(w, h) * 0.43f

            val baseLine = Color(0xFFD4D4DC)
            val subtleGrid = Color(0x18FFFFFF)

            // Clinical precision crosshair grid
            drawLine(subtleGrid, Offset(cx, h * 0.06f), Offset(cx, h * 0.94f), strokeWidth = 1f)
            drawLine(subtleGrid, Offset(w * 0.10f, cy), Offset(w * 0.90f, cy), strokeWidth = 1f)

            // Cranial / jaw contour
            val facePath = Path().apply {
                moveTo(cx, cy - ry)
                cubicTo(cx + rx * 1.05f, cy - ry * 0.95f, cx + rx * 1.08f, cy + ry * 0.15f, cx + rx * 0.65f, cy + ry * 0.72f)
                cubicTo(cx + rx * 0.35f, cy + ry * 1.02f, cx - rx * 0.35f, cy + ry * 1.02f, cx - rx * 0.65f, cy + ry * 0.72f)
                cubicTo(cx - rx * 1.08f, cy + ry * 0.15f, cx - rx * 1.05f, cy - ry * 0.95f, cx, cy - ry)
                close()
            }
            drawPath(facePath, color = Color(0xFF141418))
            drawPath(facePath, color = Color(0xFF3E3E4C), style = Stroke(width = 2.dp.toPx()))

            // === EYEBROWS (AU1, AU2, AU4) ===
            val browY = cy - ry * 0.34f
            val innerYShift = -weights.au1InnerBrowRaise * ry * 0.11f + weights.au4BrowLower * ry * 0.09f
            val outerYShift = -weights.au2OuterBrowRaise * ry * 0.10f + weights.au4BrowLower * ry * 0.03f
            val pinchX = weights.au4BrowLower * rx * 0.08f
            val browColor = if (showXrayOverlay && (weights.au1InnerBrowRaise > 0.2f || weights.au2OuterBrowRaise > 0.2f || weights.au4BrowLower > 0.2f))
                xrayColor else baseLine

            // Left brow
            val leftBrow = Path().apply {
                moveTo(cx - rx * 0.62f, browY + outerYShift + ry * 0.03f)
                quadraticBezierTo(
                    cx - rx * 0.38f,
                    browY - ry * 0.06f + (innerYShift + outerYShift) * 0.5f,
                    cx - rx * 0.14f + pinchX,
                    browY + innerYShift
                )
            }
            // Right brow
            val rightBrow = Path().apply {
                moveTo(cx + rx * 0.14f - pinchX, browY + innerYShift)
                quadraticBezierTo(
                    cx + rx * 0.38f,
                    browY - ry * 0.06f + (innerYShift + outerYShift) * 0.5f,
                    cx + rx * 0.62f,
                    browY + outerYShift + ry * 0.03f
                )
            }
            drawPath(leftBrow, color = browColor, style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round))
            drawPath(rightBrow, color = browColor, style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round))

            // Glabellar furrow lines (AU4 frown vertical creases)
            if (weights.au4BrowLower > 0.25f) {
                val c = if (showXrayOverlay) xrayColor else Color(0xAAFFFFFF)
                drawLine(c, Offset(cx - rx * 0.05f, browY - ry * 0.02f), Offset(cx - rx * 0.05f, browY + ry * 0.09f), strokeWidth = 1.8.dp.toPx())
                drawLine(c, Offset(cx + rx * 0.05f, browY - ry * 0.02f), Offset(cx + rx * 0.05f, browY + ry * 0.09f), strokeWidth = 1.8.dp.toPx())
            }

            // === EYES (AU5 upper lid raise, AU6 cheek raise / Duchenne, AU7 lid tighten) ===
            val eyeY = cy - ry * 0.14f
            val eyeSpan = rx * 0.24f
            val eyeOpen = (ry * 0.085f) * (1f + weights.au5UpperLidRaise * 0.55f - weights.au7LidTighten * 0.35f - weights.au6CheekRaiseDuchenne * 0.22f)
            val lowerLidLift = (weights.au6CheekRaiseDuchenne * 0.045f + weights.au7LidTighten * 0.035f) * ry
            val eyeColor = if (showXrayOverlay && (weights.au5UpperLidRaise > 0.2f || weights.au6CheekRaiseDuchenne > 0.2f || weights.au7LidTighten > 0.2f))
                secondaryXray else baseLine

            for (side in listOf(-1f, 1f)) {
                val ex = cx + side * rx * 0.38f
                val upperLid = Path().apply {
                    moveTo(ex - eyeSpan, eyeY)
                    quadraticBezierTo(ex, eyeY - eyeOpen * 1.4f, ex + eyeSpan, eyeY)
                }
                val lowerLid = Path().apply {
                    moveTo(ex - eyeSpan, eyeY)
                    quadraticBezierTo(ex, eyeY + eyeOpen - lowerLidLift, ex + eyeSpan, eyeY)
                }
                drawPath(upperLid, color = eyeColor, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
                drawPath(lowerLid, color = eyeColor, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))

                // Iris & pupil
                drawCircle(color = Color(0xFF9E9EB0), radius = rx * 0.08f, center = Offset(ex, eyeY - lowerLidLift * 0.2f), style = Stroke(1.6.dp.toPx()))
                drawCircle(color = baseLine, radius = rx * 0.035f, center = Offset(ex, eyeY - lowerLidLift * 0.2f))

                // AU6 Orbicularis oculi Duchenne crow's feet wrinkles!
                if (weights.au6CheekRaiseDuchenne > 0.3f) {
                    val crowColor = if (showXrayOverlay) xrayColor else Color(0x99FFFFFF)
                    val outerX = ex + side * (eyeSpan + rx * 0.05f)
                    drawLine(crowColor, Offset(outerX, eyeY - ry * 0.02f), Offset(outerX + side * rx * 0.12f, eyeY - ry * 0.06f), strokeWidth = 1.6.dp.toPx())
                    drawLine(crowColor, Offset(outerX, eyeY + ry * 0.02f), Offset(outerX + side * rx * 0.13f, eyeY + ry * 0.02f), strokeWidth = 1.6.dp.toPx())
                    drawLine(crowColor, Offset(outerX, eyeY + ry * 0.05f), Offset(outerX + side * rx * 0.11f, eyeY + ry * 0.09f), strokeWidth = 1.6.dp.toPx())
                }
            }

            // === NOSE (AU9 nose wrinkler) ===
            val noseTopY = cy - ry * 0.08f
            val noseBotY = cy + ry * 0.17f - weights.au9NoseWrinkle * ry * 0.05f
            val noseColor = if (showXrayOverlay && weights.au9NoseWrinkle > 0.25f) xrayColor else Color(0xFF7B7B8C)
            val nosePath = Path().apply {
                moveTo(cx, noseTopY)
                lineTo(cx - rx * 0.05f, noseBotY - ry * 0.04f)
                quadraticBezierTo(cx, noseBotY + ry * 0.03f, cx + rx * 0.05f, noseBotY - ry * 0.04f)
            }
            drawPath(nosePath, color = noseColor, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
            if (weights.au9NoseWrinkle > 0.3f) {
                val wrColor = if (showXrayOverlay) xrayColor else Color(0xAAFFFFFF)
                drawLine(wrColor, Offset(cx - rx * 0.12f, cy - ry * 0.02f), Offset(cx + rx * 0.12f, cy - ry * 0.02f), strokeWidth = 1.6.dp.toPx())
                drawLine(wrColor, Offset(cx - rx * 0.10f, cy + ry * 0.03f), Offset(cx + rx * 0.10f, cy + ry * 0.03f), strokeWidth = 1.6.dp.toPx())
            }

            // === MOUTH (AU12 smile, AU14 contempt asymmetric, AU15 sad frown, AU20 fear stretch, AU23 tighten, AU26 jaw drop) ===
            val mouthY = cy + ry * 0.44f
            val mouthHalfW = rx * (0.31f + weights.au12LipCornerPull * 0.09f + weights.au20LipStretch * 0.11f - weights.au23LipTighten * 0.07f)
            val leftCornerY = mouthY - weights.au12LipCornerPull * ry * 0.11f + weights.au15LipCornerDepress * ry * 0.11f
            val rightCornerY = mouthY - weights.au12LipCornerPull * ry * 0.11f + weights.au15LipCornerDepress * ry * 0.11f - weights.au14ContemptAsym * ry * 0.13f
            val jawOpen = weights.au26JawDrop * ry * 0.16f + weights.au20LipStretch * ry * 0.05f
            val upperLift = weights.au9NoseWrinkle * ry * 0.05f

            val mouthColor = if (showXrayOverlay && (weights.au12LipCornerPull > 0.2f || weights.au14ContemptAsym > 0.2f || weights.au15LipCornerDepress > 0.2f || weights.au20LipStretch > 0.2f || weights.au23LipTighten > 0.2f || weights.au26JawDrop > 0.2f))
                xrayColor else baseLine

            val upperLip = Path().apply {
                moveTo(cx - mouthHalfW, leftCornerY)
                quadraticBezierTo(cx, mouthY - ry * 0.04f - upperLift, cx + mouthHalfW, rightCornerY)
            }
            val lowerLip = Path().apply {
                moveTo(cx - mouthHalfW, leftCornerY)
                quadraticBezierTo(cx, mouthY + ry * 0.04f + jawOpen - weights.au23LipTighten * ry * 0.03f, cx + mouthHalfW, rightCornerY)
            }
            val lipThickness = if (weights.au23LipTighten > 0.4f) 1.6.dp.toPx() else 2.6.dp.toPx()
            drawPath(upperLip, color = mouthColor, style = Stroke(width = lipThickness, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(lowerLip, color = mouthColor, style = Stroke(width = lipThickness, cap = StrokeCap.Round, join = StrokeJoin.Round))

            // AU17 Chin raiser / pouting crease
            if (weights.au17ChinRaise > 0.3f) {
                val chinColor = if (showXrayOverlay) secondaryXray else Color(0x88FFFFFF)
                drawArc(
                    color = chinColor,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - rx * 0.16f, mouthY + ry * 0.14f),
                    size = Size(rx * 0.32f, ry * 0.12f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            // === X-RAY MUSCLE CONTRACTION VECTORS ===
            if (showXrayOverlay) {
                if (weights.au14ContemptAsym > 0.3f) {
                    // Highlight unilateral right buccinator/dimpler pull
                    drawCircle(xrayColor.copy(alpha = 0.25f), radius = rx * 0.16f, center = Offset(cx + mouthHalfW, rightCornerY))
                    drawLine(xrayColor, Offset(cx + mouthHalfW, rightCornerY + 18f), Offset(cx + mouthHalfW + 14f, rightCornerY - 14f), strokeWidth = 2.4.dp.toPx())
                }
                if (weights.au6CheekRaiseDuchenne > 0.3f) {
                    drawCircle(xrayColor.copy(alpha = 0.20f), radius = rx * 0.18f, center = Offset(cx - rx * 0.56f, eyeY + ry * 0.08f))
                    drawCircle(xrayColor.copy(alpha = 0.20f), radius = rx * 0.18f, center = Offset(cx + rx * 0.56f, eyeY + ry * 0.08f))
                }
                if (weights.au4BrowLower > 0.3f) {
                    drawCircle(xrayColor.copy(alpha = 0.22f), radius = rx * 0.18f, center = Offset(cx, browY + ry * 0.03f))
                }
                if (weights.au23LipTighten > 0.3f) {
                    drawCircle(xrayColor.copy(alpha = 0.20f), radius = rx * 0.22f, center = Offset(cx, mouthY))
                }
            }
        }
    }
}

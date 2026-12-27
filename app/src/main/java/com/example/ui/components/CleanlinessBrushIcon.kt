package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Custom modern cleaning brush icon with angled handle, golden ferrule band,
 * sculpted bristles, and crisp sparkle accents.
 */
@Composable
fun CleanlinessBrushIcon(
    modifier: Modifier = Modifier.size(20.dp),
    contentDescription: String? = null,
    handleColor: Color = MaterialTheme.colorScheme.primary,
    ferruleColor: Color = Color(0xFFD97706),
    bristleColor: Color = LocalContentColor.current,
    sparkleColor: Color = Color(0xFF0EA5E9),
) {
    val semanticsMod = if (contentDescription != null) {
        modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        modifier
    }

    Canvas(modifier = semanticsMod) {
        val w = size.width
        val h = size.height
        val stroke = (w * 0.065f).coerceAtLeast(1.4f)

        rotate(degrees = -34f, pivot = Offset(w * 0.5f, h * 0.5f)) {
            // 1. Ergonomic brush handle
            val handleWidth = w * 0.22f
            val handleHeight = h * 0.44f
            val handleLeft = (w - handleWidth) / 2f
            val handleTop = h * 0.06f
            drawRoundRect(
                color = handleColor,
                topLeft = Offset(handleLeft, handleTop),
                size = Size(handleWidth, handleHeight),
                cornerRadius = CornerRadius(handleWidth * 0.5f, handleWidth * 0.5f)
            )
            // Hang-loop dot at top of handle
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = w * 0.035f,
                center = Offset(w * 0.5f, handleTop + handleWidth * 0.42f)
            )

            // 2. Gold ferrule / collar band connecting handle to brush head
            val ferruleW = w * 0.44f
            val ferruleH = h * 0.11f
            val ferruleLeft = (w - ferruleW) / 2f
            val ferruleTop = handleTop + handleHeight - h * 0.02f
            drawRoundRect(
                color = ferruleColor,
                topLeft = Offset(ferruleLeft, ferruleTop),
                size = Size(ferruleW, ferruleH),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )

            // 3. Sculpted flared bristle block
            val bristleTop = ferruleTop + ferruleH
            val bristleBottom = h * 0.90f
            val topHalfW = w * 0.21f
            val botHalfW = w * 0.30f
            val bristlePath = Path().apply {
                moveTo(w * 0.5f - topHalfW, bristleTop)
                lineTo(w * 0.5f + topHalfW, bristleTop)
                lineTo(w * 0.5f + botHalfW, bristleBottom)
                quadraticTo(w * 0.5f, bristleBottom + h * 0.04f, w * 0.5f - botHalfW, bristleBottom)
                close()
            }
            drawPath(
                path = bristlePath,
                color = bristleColor.copy(alpha = 0.22f)
            )
            drawPath(
                path = bristlePath,
                color = bristleColor,
                style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Bristle strand texture lines
            listOf(-0.12f, 0f, 0.12f).forEach { offsetFactor ->
                drawLine(
                    color = bristleColor,
                    start = Offset(w * (0.5f + offsetFactor * 0.85f), bristleTop + h * 0.04f),
                    end = Offset(w * (0.5f + offsetFactor * 1.35f), bristleBottom - h * 0.02f),
                    strokeWidth = (stroke * 0.78f).coerceAtLeast(1.1f),
                    cap = StrokeCap.Round
                )
            }
        }

        // 4. Cleanliness sparkle accents (top-left and bottom-right)
        fun drawSparkle(cx: Float, cy: Float, r: Float) {
            val sp = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.28f, cy - r * 0.28f)
                lineTo(cx + r, cy)
                lineTo(cx + r * 0.28f, cy + r * 0.28f)
                lineTo(cx, cy + r)
                lineTo(cx - r * 0.28f, cy + r * 0.28f)
                lineTo(cx - r, cy)
                lineTo(cx - r * 0.28f, cy - r * 0.28f)
                close()
            }
            drawPath(sp, color = sparkleColor)
        }
        drawSparkle(w * 0.18f, h * 0.24f, w * 0.10f)
        drawSparkle(w * 0.84f, h * 0.70f, w * 0.085f)
    }
}

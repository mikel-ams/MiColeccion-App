package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.painterResource
import com.example.R

// Exact geometry of the existing Lucide vectors (ISC/MIT; see third-party-licenses/Lucide.txt).
// Closed accent paths get a tonal fill. The trace is internal; no icon translation, rotation or bounce.
private data class NavGlyph(val contours: List<String>, val accentIndex: Int)
private val navGlyphs = mapOf(
    R.drawable.nav_library_big to NavGlyph(
        contours = listOf(
            "M4.0,3.0 H10.0 Q11.0,3.0 11.0,4.0 V20.0 Q11.0,21.0 10.0,21.0 H4.0 Q3.0,21.0 3.0,20.0 V4.0 Q3.0,3.0 4.0,3.0 Z",
            "M7 3v18",
            "M20.4 18.9c.2.5-.1 1.1-.6 1.3l-1.9.7c-.5.2-1.1-.1-1.3-.6L11.1 5.1c-.2-.5.1-1.1.6-1.3l1.9-.7c.5-.2 1.1.1 1.3.6Z"
        ),
        accentIndex = 0
    ),
    R.drawable.nav_file_archive to NavGlyph(
        contours = listOf(
            "M13.659 22H18a2 2 0 0 0 2-2V8a2.4 2.4 0 0 0-.706-1.706l-3.588-3.588A2.4 2.4 0 0 0 14 2H6a2 2 0 0 0-2 2v11.5",
            "M14 2v5a1 1 0 0 0 1 1h5",
            "M8 7V6",
            "M8 12v-1",
            "M8 18v-2",
            "M6.0,20.0 a2.0,2.0 0 1,0 4.0,0 a2.0,2.0 0 1,0 -4.0,0 Z"
        ),
        accentIndex = 5
    ),
    R.drawable.nav_users to NavGlyph(
        contours = listOf(
            "M5.0,7.0 a4.0,4.0 0 1,0 8.0,0 a4.0,4.0 0 1,0 -8.0,0 Z",
            "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2",
            "M16 3.128a4 4 0 0 1 0 7.744",
            "M22 21v-2a4 4 0 0 0-3-3.87"
        ),
        accentIndex = 0
    ),
    R.drawable.nav_settings to NavGlyph(
        contours = listOf(
            "M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915",
            "M9.0,12.0 a3.0,3.0 0 1,0 6.0,0 a3.0,3.0 0 1,0 -6.0,0 Z"
        ),
        accentIndex = 1
    )
)

private class MeasuredContour(data: String) {
    val path: Path = PathParser().parsePathString(data).toPath()
    val measure = PathMeasure().apply { setPath(path, false) }
    val segment = Path()
}

@Composable
fun ExpressiveNavIcon(
    @DrawableRes drawable: Int,
    selected: Boolean,
    tint: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    pressed: Boolean = false,
    tapTrigger: Int = 0
) {
    val glyph = navGlyphs[drawable]
    if (glyph == null) {
        Icon(painterResource(drawable), contentDescription = null, tint = tint, modifier = modifier)
        return
    }
    val contours = remember(drawable) { glyph.contours.map(::MeasuredContour) }
    val progress = remember { Animatable(1f) }
    val fill by animateFloatAsState(
        targetValue = if (selected) 0.42f else 0f,
        animationSpec = tween(if (reduceMotion) 0 else 220),
        label = "nav_accent_fill"
    )
    val pressStroke by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 2.45f else 2f,
        animationSpec = tween(if (reduceMotion) 0 else 100),
        label = "nav_stroke_feedback"
    )
    LaunchedEffect(selected, tapTrigger, reduceMotion) {
        if (selected && !reduceMotion) {
            // Repeat only on selection or an explicit tap of the selected tab.
            progress.snapTo(0f)
            progress.animateTo(1f, tween(VisualPrefs.ms(540), easing = LinearEasing))
        } else {
            progress.snapTo(1f)
        }
    }

    Canvas(modifier = modifier) {
        val fraction = if (reduceMotion || !selected) 1f else progress.value
        val unit = size.minDimension / 24f
        withTransform({
            translate((size.width - 24f * unit) / 2f, (size.height - 24f * unit) / 2f)
            scale(unit, unit, pivot = Offset.Zero)
            val pulse = kotlin.math.sin(fraction * Math.PI).toFloat()
            val center = Offset(12f, 12f)
            when (drawable) {
                R.drawable.nav_settings -> rotate(26f * pulse, center)
                R.drawable.nav_library_big -> rotate(-6f * pulse, Offset(12f, 20f))
                R.drawable.nav_file_archive -> scale(1f + 0.05f * pulse, 1f - 0.08f * pulse, center)
                R.drawable.nav_users -> scale(1f + 0.07f * pulse, 1f + 0.07f * pulse, center)
            }
        }) {
            val stroke = Stroke(width = pressStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val last = (contours.lastIndex).coerceAtLeast(1).toFloat()
            contours.forEachIndexed { index, contour ->
                // Overlapping strokes give each symbol its own short, legible sequence.
                val start = 0.38f * index / last
                val reveal = ((fraction - start) / 0.62f).coerceIn(0f, 1f)
                if (index == glyph.accentIndex && fill > 0f) {
                    drawPath(contour.path, tint, alpha = fill * reveal)
                }
                // Keep a recognizable silhouette during the trace instead of hiding the icon.
                if (reveal >= 1f) {
                    drawPath(contour.path, tint, style = stroke)
                } else {
                    drawPath(contour.path, tint, alpha = 0.30f, style = stroke)
                    if (reveal > 0f) {
                        contour.segment.reset()
                        if (contour.measure.getSegment(0f, contour.measure.length * reveal, contour.segment, true)) {
                            drawPath(contour.segment, tint, style = stroke)
                        }
                    }
                }
            }
        }
    }
}

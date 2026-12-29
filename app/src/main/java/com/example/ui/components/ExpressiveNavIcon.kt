package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource

@Composable
fun ExpressiveNavIcon(
    @DrawableRes drawable: Int,
    selected: Boolean,
    tint: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    rotation: Float = 0f
) {
    val scale = remember { Animatable(1f) }
    val turn = remember { Animatable(0f) }
    LaunchedEffect(selected, reduceMotion) {
        scale.snapTo(1f)
        turn.snapTo(0f)
        if (selected && !reduceMotion) {
            scale.animateTo(0.84f, tween(70))
            turn.snapTo(-rotation)
            scale.animateTo(1.12f, GelMotion.snappy())
            turn.animateTo(0f, GelMotion.snappy())
            scale.animateTo(1f, GelMotion.bouncy())
        }
    }
    Icon(
        painter = painterResource(drawable),
        contentDescription = null,
        tint = tint,
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            rotationZ = turn.value
        }
    )
}

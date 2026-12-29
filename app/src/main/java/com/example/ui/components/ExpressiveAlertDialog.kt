package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassSettings
import kotlinx.coroutines.launch

class ExpressiveAlertActions internal constructor(private val dismiss: (() -> Unit) -> Unit) {
    fun close(action: () -> Unit) = dismiss(action)
}

/** Keep the dialog mounted until its exit finishes; execute the original action exactly once. */
@Composable
fun ExpressiveAlertDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable ExpressiveAlertActions.() -> Unit,
    dismissButton: (@Composable ExpressiveAlertActions.() -> Unit)? = null
) {
    val reduceMotion = LocalGlassSettings.current.reduceMotion
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    var closing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(reduceMotion) {
        if (!closing) {
            if (reduceMotion) progress.snapTo(1f) else progress.animateTo(1f, GelMotion.snappy())
        }
    }
    val actions = ExpressiveAlertActions { action ->
        if (!closing) {
            if (reduceMotion) action() else {
                closing = true
                scope.launch {
                    progress.animateTo(0f, tween(160))
                    action()
                    progress.snapTo(1f)
                    closing = false
                }
            }
        }
    }
    AlertDialog(
        onDismissRequest = { actions.close(onDismissRequest) },
        title = title,
        text = text,
        confirmButton = { actions.confirmButton() },
        dismissButton = { dismissButton?.invoke(actions) },
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier.graphicsLayer {
            val fraction = if (reduceMotion) 1f else progress.value
            alpha = fraction.coerceIn(0f, 1f)
            scaleX = 0.90f + 0.10f * fraction
            scaleY = scaleX
        }
    )
}

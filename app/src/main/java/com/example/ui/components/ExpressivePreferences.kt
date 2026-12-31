package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalGlassSettings
import kotlin.math.*

internal object VisualPrefs {
    private fun store(context: Context) = context.getSharedPreferences("catalog_visual", Context.MODE_PRIVATE)
    var lighting by mutableStateOf(true)
    var blur by mutableStateOf(true)
    var reduced by mutableStateOf(false)
    var speed by mutableFloatStateOf(1f)
    var tactile by mutableStateOf(true)
    val sections = linkedMapOf("groups" to "Grupos", "daily" to "Sugerencias", "new" to "Nuevos", "used" to "Usados")
    var hidden by mutableStateOf(emptySet<String>())
    fun load(context: Context) = with(store(context)) {
        lighting = getBoolean("lighting", true)
        blur = getBoolean("blur", true)
        reduced = getBoolean("reduced", false)
        tactile = getBoolean("tactile", true)
        speed = getFloat("speed", 1f).coerceIn(.75f, 1.5f)
        hidden = getStringSet("hidden", emptySet()).orEmpty().toSet()
    }
    fun save(context: Context) {
        store(context).edit().putBoolean("lighting", lighting).putBoolean("blur", blur)
            .putBoolean("reduced", reduced).putBoolean("tactile", tactile)
            .putFloat("speed", speed).putStringSet("hidden", hidden).apply()
    }
    fun ms(value: Int) = (value / speed).roundToInt()
}

internal val BloomShape = GenericShape { size, _ ->
    for (i in 0..120) {
        val a = i * PI / 60
        val r = .46 + .04 * cos(10 * a)
        val x = size.width * (.5 + r * cos(a)).toFloat()
        val y = size.height * (.5 + r * sin(a)).toFloat()
        if (i == 0) moveTo(x,y) else lineTo(x,y)
    }
    close()
}

@Composable
internal fun responsiveTitle(state: LazyListState): androidx.compose.ui.text.TextStyle {
    val threshold = with(androidx.compose.ui.platform.LocalDensity.current) { 24.dp.roundToPx() }
    val small by remember(state, threshold) { derivedStateOf {
        state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > threshold
    } }
    val value by animateFloatAsState(if (small) 22f else 28f,
        if (LocalGlassSettings.current.reduceMotion) snap() else GelMotion.smooth(), label = "header")
    return MaterialTheme.typography.headlineMedium.copy(fontSize = value.sp)
}

@Composable
internal fun choiceWeight(selected: Boolean): Float = animateFloatAsState(
    if (selected) 1.16f else 1f,
    if (LocalGlassSettings.current.reduceMotion) snap() else GelMotion.snappy(), label = "choice"
).value

@Composable
internal fun selectionPulse(selected: Boolean): Modifier {
    val scale by animateFloatAsState(if (selected) 1.09f else 1f,
        if (LocalGlassSettings.current.reduceMotion) snap() else GelMotion.bouncy(), label = "check")
    return Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
internal fun effectSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val haptic = LocalHapticFeedback.current
    Switch(checked, {
        if (VisualPrefs.tactile) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onChange(it)
    }, thumbContent = {
        Text(if (checked) "✓" else "–", style = MaterialTheme.typography.labelSmall,
            modifier = selectionPulse(checked))
    })
}

@Composable
internal fun VisualOptions() {
    val context = LocalContext.current
    val prefs = VisualPrefs
    @Composable fun option(title: String, detail: String, active: Boolean, change: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh,
            RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(detail, style = MaterialTheme.typography.bodySmall)
            }
            effectSwitch(active) { change(it); prefs.save(context) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        option("Bordes iluminados", "Reflejos en las superficies", prefs.lighting) { prefs.lighting = it }
        option("Desenfoque", "Los difuminados se conservan al apagarlo", prefs.blur) { prefs.blur = it }
        option("Respuesta háptica", "Vibración breve al interactuar", prefs.tactile) { prefs.tactile = it }
        option("Reducir movimiento", "Simplifica las transiciones", prefs.reduced) { prefs.reduced = it }
        Text("Velocidad de animación", style = MaterialTheme.typography.titleSmall)
        androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            listOf(.75f, 1f, 1.25f, 1.5f).forEach { rate ->
                item { FilterChip(prefs.speed == rate, { prefs.speed = rate; prefs.save(context) },
                    label = { Text("${rate}×", fontSize = 12.sp) },
                    enabled = !LocalGlassSettings.current.reduceMotion) }
            }
        }
        Text("Inicio", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth().height(44.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            prefs.sections.filterKeys { it !in prefs.hidden }.values.forEach {
                Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.secondaryContainer,
                    RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Text(it, style = MaterialTheme.typography.labelSmall)
                }
            }
            if (prefs.hidden.containsAll(prefs.sections.keys)) Text("Solo catálogo")
        }
        prefs.sections.forEach { (key, name) ->
            option(name, "Mostrar en Inicio", key !in prefs.hidden) {
                prefs.hidden = if (it) prefs.hidden - key else prefs.hidden + key
            }
        }
    }
}

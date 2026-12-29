package com.example

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

// Only the launcher aliases are toggled. The user's task belongs to MainActivity.
class IconEntryActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        })
        finish()
    }
}

private enum class CardIcon(val label: String, val image: Int) {
    F4("Dorado", R.drawable.cards_f4_art),
    F5("Coral", R.drawable.cards_f5_art);

    fun alias(context: Context) = ComponentName(context.packageName, "com.example.Launcher" + name)

    fun active(context: Context): Boolean =
        when (context.packageManager.getComponentEnabledSetting(alias(context))) {
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> this == F4
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            else -> false
        }

    fun select(context: Context) {
        val pm = context.packageManager
        val other = if (this == F4) F5 else F4
        val enable = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        val disable = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        val flags = PackageManager.DONT_KILL_APP
        if (Build.VERSION.SDK_INT >= 33) {
            pm.setComponentEnabledSettings(listOf(
                PackageManager.ComponentEnabledSetting(alias(context), enable, flags),
                PackageManager.ComponentEnabledSetting(other.alias(context), disable, flags)
            ))
        } else {
            val oldState = pm.getComponentEnabledSetting(alias(context))
            pm.setComponentEnabledSetting(alias(context), enable, flags)
            try {
                pm.setComponentEnabledSetting(other.alias(context), disable, flags)
            } catch (failure: RuntimeException) {
                if (other.active(context)) {
                    pm.setComponentEnabledSetting(alias(context), oldState, flags)
                }
                throw failure
            }
        }
    }
}

@Composable
internal fun LauncherIconPicker() {
    val context = LocalContext.current.applicationContext
    fun current() = CardIcon.entries.singleOrNull { it.active(context) }
    var selected by remember(context) { mutableStateOf(current()) }
    var failed by remember { mutableStateOf(false) }
    Text("Icono de la aplicación", style = MaterialTheme.typography.titleMedium)
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CardIcon.entries.forEach { item ->
            val chosen = item == selected
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(if (chosen) 28.dp else 18.dp),
                color = if (chosen) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().selectable(
                        selected = chosen, role = Role.RadioButton,
                        onClick = {
                            if (!chosen) {
                                failed = try {
                                    item.select(context)
                                    current() != item
                                } catch (_: RuntimeException) {
                                    true
                                }
                                selected = current()
                            }
                        }
                    ).padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(painterResource(item.image), contentDescription = null,
                        modifier = Modifier.size(80.dp).background(Color.White, CircleShape).padding(7.dp))
                    Text(item.label, style = MaterialTheme.typography.labelLarge)
                    RadioButton(selected = chosen, onClick = null)
                }
            }
        }
    }
    val error = failed || selected == null
    Text(
        if (error) "No se pudo confirmar el icono. Vuelve a elegir una opción."
        else "El lanzador puede tardar unos segundos en mostrar el cambio.",
        style = MaterialTheme.typography.bodySmall,
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

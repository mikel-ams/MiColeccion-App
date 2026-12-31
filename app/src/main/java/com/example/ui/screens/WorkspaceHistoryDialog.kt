package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.WorkspaceHistory
import com.example.data.local.PreferencesRepository
import com.example.domain.model.SubscriptionCacheCodec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
internal fun WorkspaceHistoryDialog(
    context: Context, payments: Boolean, onDismiss: () -> Unit,
    onRestore: suspend (JSONObject) -> Unit
) {
    val journal = remember(context) { WorkspaceHistory(context.applicationContext, PreferencesRepository(context.applicationContext)) }
    var records by remember { mutableStateOf<List<Pair<WorkspaceHistory.Item, JSONObject>>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var target by remember { mutableStateOf<JSONObject?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(journal, payments, reload) {
        loading = true
        error = null
        try {
            records = journal.list().filter { if (payments) "-pago-" in it.name else "-catalogo-" in it.name }.take(100)
                .map { it to journal.read(it) }
                .let { rows -> if (payments) rows.distinctBy { it.second.optString("paymentId").ifBlank { it.first.name } } else rows }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.message }
        finally { loading = false }
    }
    AlertDialog(onDismissRequest = { if (!busy) onDismiss() }, title = { Text(if (payments) "Historial de pagos" else "Historial del catálogo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (loading) CircularProgressIndicator()
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                    TextButton(enabled = !busy && !loading, onClick = { reload++ }) { Text("Volver a cargar") }
                }
                if (!loading && error == null && records.isEmpty()) Text("Sin registros. Vincula una carpeta de trabajo en Ajustes para guardar el historial físico.")
                LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(records, key = { it.first.name }) { (_, record) ->
                        val type = record.optString("type")
                        val date = java.text.DateFormat.getDateTimeInstance().format(java.util.Date(record.optLong("timestamp")))
                        Text(date, style = MaterialTheme.typography.labelMedium)
                        if (payments) {
                            val entry = SubscriptionCacheCodec.decode(record.optString("before"))?.first?.singleOrNull()
                            Text("${entry?.clientName.orEmpty()} · ${entry?.service.orEmpty()}")
                            val status = when (type) {
                                "pago-confirmado" -> "Confirmado"
                                "pago-pendiente" -> "Intento registrado"
                                else -> "No confirmado"
                            }
                            Text("${entry?.startDateRaw.orEmpty()} → ${record.optString("after")} · $status")
                        } else {
                            Text(record.optString("action"))
                            if (record.has("proposedLabel")) {
                                var expanded by remember(record) { mutableStateOf(false) }
                                TextButton(onClick = { expanded = !expanded }) {
                                    Text(if (expanded) "Ocultar cambios" else "Comparar cambios")
                                }
                                if (expanded) {
                                    Text("Antes · ${record.optString("priorLabel")}")
                                    Text("Edición solicitada · ${record.optString("proposedLabel")}")
                                }
                            }
                        }
                        if (type == "catalogo" || type == "pago-confirmado") {
                            TextButton(enabled = !busy, onClick = { target = record }) { Text(if (payments) "Revertir pago" else "Restaurar estado anterior") }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }, confirmButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cerrar") } })
    target?.let { record ->
        AlertDialog(onDismissRequest = { if (!busy) target = null }, title = { Text("Confirmar restauración") },
            text = { Text(if (payments) "Se comprobará el estado actual de la fila antes de cambiar la fecha." else "Se reemplazará el catálogo local completo por el estado anterior. Se guardará otro snapshot antes de restaurar.") },
            confirmButton = { TextButton(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    try { onRestore(record); target = null; onDismiss() }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) { error = e.message; target = null }
                    finally { busy = false }
                }
            }) { Text("Restaurar") } },
            dismissButton = { TextButton(enabled = !busy, onClick = { target = null }) { Text("Cancelar") } })
    }
}

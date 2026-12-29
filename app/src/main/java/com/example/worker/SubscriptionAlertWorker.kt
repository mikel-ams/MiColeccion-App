package com.example.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.PreferencesRepository
import com.example.domain.model.SubscriptionCacheCodec
import com.example.domain.model.SubscriptionDateParser
import com.example.domain.model.SubscriptionEntry
import com.example.domain.model.SubscriptionKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

enum class ClientAlertStage(val label: String) {
    ADVANCE_4D("Aviso previo (4 días)"),
    INVOICE_2D("Factura de pago (2 días)")
}

data class DueClientAlert(
    val entry: SubscriptionEntry,
    val stage: ClientAlertStage,
    val daysRemaining: Long,
    val dedupKey: String
)

object SubscriptionAlertEvaluator {
    fun findDueAlerts(
        entries: List<SubscriptionEntry>,
        today: LocalDate,
        alreadySentKeys: Set<String>
    ): List<DueClientAlert> {
        val alerts = mutableListOf<DueClientAlert>()
        entries
            .filter { it.kind == SubscriptionKind.CLIENT }
            .forEach { entry ->
                val dueDate = entry.dueDate ?: return@forEach
                val days = entry.daysUntilDue(today) ?: return@forEach
                val stage = when (days) {
                    in 3L..4L -> ClientAlertStage.ADVANCE_4D
                    in 1L..2L -> ClientAlertStage.INVOICE_2D
                    else -> null
                } ?: return@forEach

                val dedupKey = "${entry.sheetRowNumber}|$dueDate|${stage.name}"
                if (dedupKey !in alreadySentKeys) {
                    alerts.add(
                        DueClientAlert(
                            entry = entry,
                            stage = stage,
                            daysRemaining = days,
                            dedupKey = dedupKey
                        )
                    )
                }
            }
        return alerts.sortedBy { it.daysRemaining }
    }
}

class SubscriptionAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val prefsRepo = PreferencesRepository(applicationContext)
            val prefs = prefsRepo.preferencesFlow.first()
            if (!prefs.clientsNotificationsEnabled) {
                return Result.success()
            }

            val cached = SubscriptionCacheCodec.decode(prefs.gestionCachedEntriesJson)
                ?: return Result.success()
            val today = SubscriptionDateParser.todayInHavana()
            val pendingAlerts = SubscriptionAlertEvaluator.findDueAlerts(
                entries = cached.first,
                today = today,
                alreadySentKeys = prefs.clientsSentAlerts
            )
            if (pendingAlerts.isEmpty()) {
                return Result.success()
            }

            ensureChannel(applicationContext)
            if (!canPostNotifications(applicationContext)) {
                return Result.success()
            }

            val sentKeys = mutableSetOf<String>()
            val nm = NotificationManagerCompat.from(applicationContext)

            pendingAlerts.forEach { alert ->
                val entry = alert.entry
                val name = entry.clientName.ifBlank { entry.service.ifBlank { "Cliente" } }
                val service = entry.service.ifBlank { "suscripción" }
                val title = when (alert.stage) {
                    ClientAlertStage.ADVANCE_4D -> "Avisar a $name (${alert.daysRemaining} d)"
                    ClientAlertStage.INVOICE_2D -> "Mandar factura a $name (${alert.daysRemaining} d)"
                }
                val text = when (alert.stage) {
                    ClientAlertStage.ADVANCE_4D ->
                        "$service vence el ${entry.dueDateRaw}. Toca para abrir y avisar por WhatsApp."
                    ClientAlertStage.INVOICE_2D ->
                        "$service vence el ${entry.dueDateRaw}. Toca para enviar la factura de pago."
                }

                val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_OPEN_TAB, TAB_CLIENTS)
                    putExtra(EXTRA_CLIENT_STABLE_KEY, entry.stableKey)
                    putExtra(EXTRA_ALERT_STAGE, alert.stage.name)
                }
                val notificationId = alert.dedupKey.hashCode()
                val pendingIntent = PendingIntent.getActivity(
                    applicationContext,
                    notificationId,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build()

                nm.notify(notificationId, notification)
                sentKeys.add(alert.dedupKey)
            }

            prefsRepo.recordSentClientAlerts(sentKeys)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val CHANNEL_ID = "clientes_alerts"
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val EXTRA_CLIENT_STABLE_KEY = "extra_client_stable_key"
        const val EXTRA_ALERT_STAGE = "extra_alert_stage"
        const val TAB_CLIENTS = "CLIENTS"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(NotificationManager::class.java) ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Alertas de vencimientos",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Recordatorios 4 días antes (aviso) y 2 días antes (factura de pago)."
                }
                nm.createNotificationChannel(channel)
            }
        }

        private fun canPostNotifications(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }
    }
}

object SubscriptionAlertScheduler {
    private const val UNIQUE_WORK_NAME = "clientes_daily_alerts_work"
    private val MORNING_TARGET: LocalTime = LocalTime.of(8, 30)

    fun scheduleDailyMorningCheck(context: Context) {
        val now = ZonedDateTime.now(SubscriptionDateParser.HAVANA_ZONE)
        var nextRun = ZonedDateTime.of(
            LocalDateTime.of(now.toLocalDate(), MORNING_TARGET),
            SubscriptionDateParser.HAVANA_ZONE
        )
        if (!nextRun.isAfter(now)) {
            nextRun = nextRun.plusDays(1)
        }
        val initialDelayMinutes = Duration.between(now, nextRun).toMinutes().coerceAtLeast(15L)

        val request = PeriodicWorkRequestBuilder<SubscriptionAlertWorker>(24L, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}

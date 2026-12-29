package com.example.data.remote

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface GoogleAuthOutcome {
    data class Granted(val accessToken: String) : GoogleAuthOutcome
    data class NeedsResolution(val intentSender: IntentSender) : GoogleAuthOutcome
    data class Failed(val message: String) : GoogleAuthOutcome
}

/**
 * Manages progressive Google OAuth 2.0 authorization via Play Services `AuthorizationClient`.
 * - Keeps the short-lived OAuth access token strictly in memory (never saved to disk or logs).
 * - Uses the active `Activity` context when available (recommended by official Android guidance)
 *   without retaining it across calls.
 * - Requests `spreadsheets` read/write plus `userinfo.email` only on explicit user action.
 */
class GoogleSheetsAuthManager {

    private val requestedScopes: List<Scope> = listOf(
        Scope(SCOPE_SPREADSHEETS),
        Scope(SCOPE_USERINFO_EMAIL)
    )

    @Volatile
    private var cachedAccessToken: String? = null

    fun currentAccessTokenOrNull(): String? = cachedAccessToken?.takeIf { it.isNotBlank() }

    private fun authorizationClientFor(context: Context) =
        findActivity(context)?.let { Identity.getAuthorizationClient(it) }
            ?: Identity.getAuthorizationClient(context.applicationContext)

    suspend fun authorize(context: Context): GoogleAuthOutcome {
        val client = authorizationClientFor(context)
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(requestedScopes)
            .build()
        return try {
            val result: AuthorizationResult = client
                .authorize(request)
                .awaitResult()
            if (result.hasResolution()) {
                val sender = result.pendingIntent?.intentSender
                if (sender != null) {
                    GoogleAuthOutcome.NeedsResolution(sender)
                } else {
                    GoogleAuthOutcome.Failed("Google solicitó confirmación, pero no devolvió la pantalla de permisos.")
                }
            } else {
                val token = result.accessToken
                if (token.isNullOrBlank()) {
                    GoogleAuthOutcome.Failed("Google no devolvió un token de acceso válido.")
                } else {
                    cachedAccessToken = token
                    GoogleAuthOutcome.Granted(token)
                }
            }
        } catch (e: ApiException) {
            GoogleAuthOutcome.Failed(mapApiException(e))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            GoogleAuthOutcome.Failed("No se pudo iniciar la autorización con Google Play Services.")
        }
    }

    fun handleResolutionResult(context: Context, data: Intent?): GoogleAuthOutcome {
        if (data == null) {
            return GoogleAuthOutcome.Failed("Autorización cancelada o sin datos de respuesta de Google.")
        }
        return try {
            val result = authorizationClientFor(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (token.isNullOrBlank()) {
                GoogleAuthOutcome.Failed("Google no devolvió un token de acceso válido tras elegir la cuenta.")
            } else {
                cachedAccessToken = token
                GoogleAuthOutcome.Granted(token)
            }
        } catch (e: ApiException) {
            GoogleAuthOutcome.Failed(mapApiException(e))
        } catch (_: Exception) {
            GoogleAuthOutcome.Failed("No se pudo completar el inicio de sesión con Google.")
        }
    }

    suspend fun clearToken(context: Context, tokenOverride: String? = null) {
        val tokenToClear = tokenOverride ?: cachedAccessToken
        cachedAccessToken = null
        if (tokenToClear.isNullOrBlank()) return
        runCatching {
            authorizationClientFor(context)
                .clearToken(ClearTokenRequest.builder().setToken(tokenToClear).build())
                .awaitResult()
        }
    }

    suspend fun revokeAndClear(context: Context, accountEmail: String) {
        val tokenToClear = cachedAccessToken
        cachedAccessToken = null
        val authClient = authorizationClientFor(context)
        if (!tokenToClear.isNullOrBlank()) {
            runCatching {
                authClient.clearToken(ClearTokenRequest.builder().setToken(tokenToClear).build())
                    .awaitResult()
            }
        }
        val cleanEmail = accountEmail.trim()
        if (cleanEmail.isNotBlank()) {
            runCatching {
                val revokeReq = RevokeAccessRequest.builder()
                    .setAccount(Account(cleanEmail, GOOGLE_ACCOUNT_TYPE))
                    .setScopes(requestedScopes)
                    .build()
                authClient.revokeAccess(revokeReq).awaitResult()
            }
        }
    }

    private fun mapApiException(e: ApiException): String {
        val detail = e.status.statusMessage
            ?.trim()
            ?.takeIf { it.isNotEmpty() && !it.contains("ya29.", ignoreCase = true) }
        val suffix = if (detail != null) " ($detail)" else ""
        return when (e.statusCode) {
            CommonStatusCodes.DEVELOPER_ERROR ->
                "Configuración OAuth incompleta (código 10)$suffix. Verifica paquete y huella SHA-1 en Google Cloud Console."
            CommonStatusCodes.INTERNAL_ERROR ->
                "Error interno de Google (código 8)$suffix. Revisa en Google Cloud Console: cliente OAuth Android con SHA-1 y paquete, Google Sheets API habilitada, pantalla de consentimiento completa y tu correo en usuarios de prueba."
            CommonStatusCodes.CANCELED ->
                "Autorización cancelada."
            CommonStatusCodes.NETWORK_ERROR ->
                "Sin conexión para autorizar tu cuenta de Google."
            CommonStatusCodes.SIGN_IN_REQUIRED ->
                "Vuelve a conectar tu cuenta de Google para continuar."
            else ->
                "Error de autorización de Google (código ${e.statusCode})$suffix."
        }
    }

    private fun findActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { value ->
            if (cont.isActive) cont.resume(value)
        }
        addOnFailureListener { ex ->
            if (cont.isActive) cont.resumeWithException(ex)
        }
        addOnCanceledListener {
            cont.cancel()
        }
    }

    companion object {
        const val SCOPE_SPREADSHEETS = "https://www.googleapis.com/auth/spreadsheets"
        const val SCOPE_USERINFO_EMAIL = "https://www.googleapis.com/auth/userinfo.email"
        private const val GOOGLE_ACCOUNT_TYPE = "com.google"
    }
}

package com.example.data.remote

import android.content.Context
import com.example.domain.model.DEFAULT_TASAS_API_URL
import com.example.domain.model.SubscriptionPricing
import com.google.android.gms.net.CronetProviderInstaller
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.chromium.net.CronetEngine
import org.chromium.net.CronetException
import org.chromium.net.UrlRequest
import org.chromium.net.UrlResponseInfo
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class RateFetchResult(
    val rateCup: Double,
    val protocol: String
)

/**
 * Fetches USD/CUP exchange rates using HTTP/3 (QUIC) via Google Play Services Cronet,
 * with HTTP/2 disabled to avoid protocol errors on Cloudflare Workers endpoints.
 * Falls back cleanly to OkHttp forced to HTTP/1.1 when Cronet is unavailable on the device.
 */
class Http3RateClient(
    context: Context? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val appContext = context?.applicationContext
    private val callbackExecutor by lazy { Executors.newSingleThreadExecutor() }

    private val http1FallbackClient = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var cachedEngine: CronetEngine? = null

    @Volatile
    private var cachedHost: String? = null

    fun isValidHttpsUrl(rawUrl: String): Boolean {
        val parsed = rawUrl.trim().toHttpUrlOrNull() ?: return false
        return parsed.isHttps && parsed.host.isNotBlank()
    }

    suspend fun fetchBaseRate(
        rawUrl: String = DEFAULT_TASAS_API_URL
    ): Result<RateFetchResult> = withContext(ioDispatcher) {
        val normalizedRaw = normalizeTasasApiUrl(rawUrl)
        val url = normalizedRaw.toHttpUrlOrNull()
        if (url == null || !url.isHttps) {
            return@withContext Result.failure(
                IllegalArgumentException("La URL de tasa debe usar https://")
            )
        }

        // 1) Primary path: Cronet with HTTP/3 (QUIC) enabled and HTTP/2 disabled
        val cronetResult = tryFetchWithCronet(url.toString(), url.host)
        if (cronetResult != null) {
            return@withContext cronetResult
        }

        // 2) Fallback path: OkHttp forced to HTTP/1.1 (never HTTP/2)
        tryFetchWithHttp1Fallback(url.toString())
    }

    private suspend fun tryFetchWithCronet(url: String, host: String): Result<RateFetchResult>? {
        val ctx = appContext ?: return null
        val engine = getOrCreateCronetEngine(ctx, host) ?: return null

        return try {
            val outcome = withTimeoutOrNull(18_000L) {
                executeCronetGet(engine, url)
            } ?: return Result.failure(
                IllegalStateException("Tiempo de espera agotado consultando la tasa por HTTP/3.")
            )
            when (outcome) {
                is CronetOutcome.Success -> {
                    val code = outcome.statusCode
                    if (code !in 200..299) {
                        return Result.failure(
                            IllegalStateException("La API de tasas respondió HTTP $code (${outcome.protocol}).")
                        )
                    }
                    val rate = extractRateFromResponse(outcome.body)
                        ?: return Result.failure(
                            IllegalStateException("La API de tasas respondió sin un valor USD/CUP válido.")
                        )
                    Result.success(RateFetchResult(rateCup = rate, protocol = outcome.protocol))
                }
                is CronetOutcome.Failure -> {
                    // Fall back to HTTP/1.1 only when Cronet transport itself failed
                    null
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun tryFetchWithHttp1Fallback(url: String): Result<RateFetchResult> {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json, text/plain;q=0.9")
                .get()
                .build()
            http1FallbackClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return Result.failure(
                        IllegalStateException("No se pudo leer la tasa (HTTP ${response.code}).")
                    )
                }
                val body = response.body?.string().orEmpty().trim()
                val rate = extractRateFromResponse(body)
                    ?: return Result.failure(
                        IllegalStateException("La API de tasas respondió sin un valor USD/CUP válido.")
                    )
                Result.success(RateFetchResult(rateCup = rate, protocol = "HTTP/1.1"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Error de conexión al consultar la API de tasas."))
        }
    }

    @Synchronized
    private fun getOrCreateCronetEngine(context: Context, host: String): CronetEngine? {
        if (cachedEngine != null && cachedHost == host) return cachedEngine
        return runCatching {
            val installTask = CronetProviderInstaller.installProvider(context)
            // If GMS Core provider is already available it completes immediately; otherwise fallback below handles it.
            if (!CronetProviderInstaller.isInstalled() && !installTask.isComplete) {
                return@runCatching null
            }
            val engine = CronetEngine.Builder(context)
                .enableQuic(true)
                .enableHttp2(false)
                .addQuicHint(host, 443, 443)
                .build()
            cachedEngine = engine
            cachedHost = host
            engine
        }.getOrNull()
    }

    private sealed interface CronetOutcome {
        data class Success(val statusCode: Int, val protocol: String, val body: String) : CronetOutcome
        data class Failure(val error: CronetException) : CronetOutcome
    }

    private suspend fun executeCronetGet(engine: CronetEngine, url: String): CronetOutcome =
        suspendCancellableCoroutine { cont ->
            val buffer = ByteArrayOutputStream()
            val callback = object : UrlRequest.Callback() {
                override fun onRedirectReceived(
                    request: UrlRequest,
                    info: UrlResponseInfo,
                    newLocationUrl: String
                ) {
                    request.followRedirect()
                }

                override fun onResponseStarted(request: UrlRequest, info: UrlResponseInfo) {
                    request.read(ByteBuffer.allocateDirect(16 * 1024))
                }

                override fun onReadCompleted(
                    request: UrlRequest,
                    info: UrlResponseInfo,
                    byteBuffer: ByteBuffer
                ) {
                    byteBuffer.flip()
                    val bytes = ByteArray(byteBuffer.remaining())
                    byteBuffer.get(bytes)
                    buffer.write(bytes)
                    byteBuffer.clear()
                    request.read(byteBuffer)
                }

                override fun onSucceeded(request: UrlRequest, info: UrlResponseInfo) {
                    val protoRaw = info.negotiatedProtocol.orEmpty().lowercase()
                    val label = when {
                        protoRaw.startsWith("h3") || protoRaw.contains("quic") -> "HTTP/3"
                        protoRaw.startsWith("h2") -> "HTTP/2"
                        else -> "HTTP/1.1"
                    }
                    val text = buffer.toString(StandardCharsets.UTF_8.name()).trim()
                    if (cont.isActive) {
                        cont.resume(CronetOutcome.Success(info.httpStatusCode, label, text))
                    }
                }

                override fun onFailed(
                    request: UrlRequest,
                    info: UrlResponseInfo?,
                    error: CronetException
                ) {
                    if (cont.isActive) {
                        cont.resume(CronetOutcome.Failure(error))
                    }
                }
            }

            val req = engine.newUrlRequestBuilder(url, callback, callbackExecutor)
                .setHttpMethod("GET")
                .addHeader("Accept", "application/json, text/plain;q=0.9")
                .build()

            cont.invokeOnCancellation { req.cancel() }
            req.start()
        }

    companion object {
        private const val TASAS_HOST = "tasascup-api.appmovilhabana.workers.dev"

        fun normalizeTasasApiUrl(rawUrl: String?): String {
            val trimmed = rawUrl?.trim().orEmpty()
            if (trimmed.isEmpty()) return DEFAULT_TASAS_API_URL
            val parsed = trimmed.toHttpUrlOrNull() ?: return trimmed
            val isTasasHost = parsed.host.equals(TASAS_HOST, ignoreCase = true)
            val path = parsed.encodedPath.trimEnd('/').lowercase()
            return if (isTasasHost && (path.isEmpty() || path == "/api/v1/formal")) {
                DEFAULT_TASAS_API_URL
            } else {
                trimmed
            }
        }

        fun extractRateFromResponse(body: String): Double? {
            val trimmed = body.trim().removePrefix("\uFEFF")
            if (trimmed.isEmpty() || trimmed.startsWith("<")) return null
            if (trimmed.startsWith("{")) {
                val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return null

                // 1) Strongly prioritize informal USD nested containers (never formal/official rates)
                val nestedContainers = listOfNotNull(
                    obj.optJSONObject("informal"),
                    obj.optJSONObject("rates"),
                    obj.optJSONObject("tasas"),
                    obj.optJSONObject("divisas"),
                    obj.optJSONObject("data")?.optJSONObject("informal"),
                    obj.optJSONObject("data")?.optJSONObject("rates"),
                    obj.optJSONObject("data")?.optJSONObject("tasas"),
                    obj.optJSONObject("data"),
                    obj
                )
                val keyNames = listOf("USD", "usd", "rate", "tasa", "tasaBase", "venta", "compra", "medio", "valor", "value")
                for (container in nestedContainers) {
                    // Check TasasCUP /api/v1/rates "details" array first if present at this level
                    val details = container.optJSONArray("details")
                    if (details != null) {
                        for (i in 0 until details.length()) {
                            val item = details.optJSONObject(i) ?: continue
                            val moneda = item.optString("moneda").trim()
                            if (moneda.equals("USD", ignoreCase = true)) {
                                val parsed = parseJsonRateValue(item.opt("valor"))
                                    ?: parseJsonRateValue(item.opt("value"))
                                    ?: parseJsonRateValue(item.opt("rate"))
                                if (parsed != null && parsed in 1.0..100_000.0) {
                                    return parsed
                                }
                            }
                        }
                    }

                    for (key in keyNames) {
                        if (!container.has(key) || container.isNull(key)) continue
                        val parsed = parseJsonRateValue(container.opt(key))
                        if (parsed != null && parsed in 1.0..100_000.0) {
                            return parsed
                        }
                    }
                }
                return null
            }
            val plain = SubscriptionPricing.parseFlexibleNumber(trimmed)
            return plain?.takeIf { it in 1.0..100_000.0 }
        }

        private fun parseJsonRateValue(rawVal: Any?): Double? = when (rawVal) {
            is Number -> rawVal.toDouble().takeIf { it.isFinite() && it > 0.0 }
            is JSONObject -> {
                listOf("venta", "compra", "medio", "valor", "value", "rate", "tasa")
                    .firstNotNullOfOrNull { subKey ->
                        if (rawVal.has(subKey) && !rawVal.isNull(subKey)) {
                            SubscriptionPricing.parseFlexibleNumber(rawVal.opt(subKey)?.toString().orEmpty())
                        } else {
                            null
                        }
                    }
            }
            else -> SubscriptionPricing.parseFlexibleNumber(rawVal?.toString().orEmpty())
        }
    }
}

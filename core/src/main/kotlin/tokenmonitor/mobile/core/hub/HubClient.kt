package tokenmonitor.mobile.core.hub

import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import tokenmonitor.mobile.core.HubProtocol
import tokenmonitor.mobile.core.parse.HubParser
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.UnknownHostException
import java.net.UnknownServiceException
import java.time.Duration
import javax.net.ssl.SSLException

/**
 * Read-only HTTP access to one hub (AGENTS.md section 5): `GET` only, the secret only in the `Authorization`
 * header, redirects never followed so the secret cannot be carried to another host or downgraded to cleartext.
 * Calls block; run them off the main thread.
 */
class HubClient(
    private val address: HubAddress,
    secret: String?,
    internal val maxBodyBytes: Long = DEFAULT_MAX_BODY_BYTES,
    private val http: OkHttpClient = defaultHttpClient(),
) {
    private val authorization: String? = secret?.takeIf { it.isNotBlank() }?.let(HubProtocol::bearer)

    val hasSecret: Boolean get() = authorization != null

    fun get(endpoint: HubProtocol.Endpoint, authenticated: Boolean = true): HubResponse {
        require(endpoint != HubProtocol.Endpoint.STATS_STREAM) { "the stream needs an SSE client" }
        return try {
            http.newCall(request(endpoint, "application/json", authenticated).build()).execute().use(::toHubResponse)
        } catch (e: IOException) {
            HubResponse.Failure(failureKind(e))
        }
    }

    /**
     * The call behind [HubStream]. It has no overall time limit, because the response lasts as long as the
     * connection; [silence] without a single byte ends it instead.
     */
    internal fun newStreamCall(silence: Duration): Call = http.newBuilder()
        .callTimeout(Duration.ZERO)
        .readTimeout(silence)
        .build()
        .newCall(
            request(HubProtocol.Endpoint.STATS_STREAM, "text/event-stream", authenticated = true)
                .header(HubProtocol.STREAM_VERSION_HEADER, HubProtocol.STREAM_VERSION.toString())
                .build(),
        )

    private fun request(endpoint: HubProtocol.Endpoint, accept: String, authenticated: Boolean) = Request.Builder()
        .url(address.url.newBuilder().addPathSegments(endpoint.path.removePrefix("/")).build())
        .header("Accept", accept)
        .apply { if (authenticated && authorization != null) header(HubProtocol.AUTHORIZATION_HEADER, authorization) }
        .get()

    internal fun toHubResponse(response: Response): HubResponse {
        val source = response.body.source()
        if (source.request(maxBodyBytes + 1)) return HubResponse.Failure(HubResponse.FailureKind.TooLarge)
        val body = source.buffer.readUtf8()
        return when {
            response.isSuccessful -> HubResponse.Ok(body)
            response.isRedirect -> HubResponse.Redirect(response.code)
            else -> HubResponse.HttpError(response.code, HubParser.parseErrorCode(body))
        }
    }

    internal fun failureKind(e: IOException): HubResponse.FailureKind = when (e) {
        is EventTooLargeException -> HubResponse.FailureKind.TooLarge
        is UnknownHostException -> HubResponse.FailureKind.UnknownHost
        is ConnectException, is NoRouteToHostException -> HubResponse.FailureKind.Unreachable
        is InterruptedIOException -> HubResponse.FailureKind.Timeout
        is SSLException -> HubResponse.FailureKind.Tls
        is UnknownServiceException -> HubResponse.FailureKind.CleartextBlocked
        else -> HubResponse.FailureKind.Network
    }

    companion object {
        /** Large enough for an all-time `/api/stats` snapshot with sessions; anything bigger is refused. */
        const val DEFAULT_MAX_BODY_BYTES: Long = 32L * 1024 * 1024

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT_SECONDS))
            .readTimeout(Duration.ofSeconds(READ_TIMEOUT_SECONDS))
            .callTimeout(Duration.ofSeconds(CALL_TIMEOUT_SECONDS))
            .build()

        private const val CONNECT_TIMEOUT_SECONDS = 10L
        private const val READ_TIMEOUT_SECONDS = 20L
        private const val CALL_TIMEOUT_SECONDS = 60L
    }
}

sealed interface HubResponse {
    class Ok(val body: String) : HubResponse {
        override fun toString(): String = "Ok(${body.length} chars)"
    }

    data class HttpError(val code: Int, val errorCode: String?) : HubResponse

    data class Redirect(val code: Int) : HubResponse

    data class Failure(val kind: FailureKind) : HubResponse

    enum class FailureKind { UnknownHost, Unreachable, Timeout, Tls, CleartextBlocked, TooLarge, Network }
}

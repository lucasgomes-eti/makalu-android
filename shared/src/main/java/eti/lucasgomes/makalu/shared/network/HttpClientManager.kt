package eti.lucasgomes.makalu.shared.network

import MakaluConfig
import androidx.datastore.core.DataStore
import eti.lucasgomes.makalu.shared.MkLogger
import eti.lucasgomes.makalu.shared.settings.Settings
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.clearAuthTokens
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.observer.ResponseObserver
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.Url
import io.ktor.serialization.kotlinx.json.json
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

class HttpClientManager(
    private val mkLogger: MkLogger,
    private val dataStore: DataStore<Settings>,
    private val logoutUseCase: LogoutUseCase
) {

    @Volatile
    private var httpClient: HttpClient? = null
    private val clientLock = Any()

    fun getClient(): HttpClient = httpClient ?: synchronized(clientLock) {
        httpClient ?: createHttpClient().also { httpClient = it }
    }

    private fun createHttpClient(): HttpClient {
        return HttpClient(Android) {
            defaultRequest {
                url(MakaluConfig.BASE_URL)
            }
            val contentSerializer = Json {
                prettyPrint = true
                ignoreUnknownKeys = true
                isLenient = true
            }
            install(ContentNegotiation) {
                json(contentSerializer)
            }
            install(Logging) {
                level = LogLevel.HEADERS
                sanitizeHeader { header -> header == HttpHeaders.Authorization }
                logger = object : Logger {
                    override fun log(message: String) {
                        mkLogger.logDebug("HttpLogging", message)
                    }
                }
            }
            engine {
                connectTimeout = TIME_OUT
                socketTimeout = TIME_OUT
            }
            install(ResponseObserver) {
                onResponse { response ->
                    mkLogger.logDebug("HTTP status", "${response.status.value}")
                }
            }
            install(DefaultRequest) {
                header(HttpHeaders.ContentType, ContentType.Application.Json)
            }
            install(Auth) {
                bearer {
                    sendWithoutRequest { request ->
                        request.url.host ==
                            Url(MakaluConfig.BASE_URL).host
                    }
                    loadTokens {
                        val (accessToken, refreshToken) = dataStore.data.first()
                        accessToken?.let { BearerTokens(it, refreshToken) }
                    }
                    refreshTokens {
                        val refreshToken = oldTokens?.refreshToken ?: run {
                            client.clearAuthTokens()
                            logoutUseCase()
                            return@refreshTokens null
                        }
                        val response = client.post("auth/refresh") {
                            setBody(RefreshTokenRequest(refreshToken))
                            markAsRefreshTokenRequest()
                        }

                        val auth = when (response.status.value) {
                            in 200..299 -> {
                                response.body<TokenPairResponse>().also { auth ->
                                    dataStore.updateData { settings ->
                                        settings.copy(
                                            accessToken = auth.accessToken,
                                            refreshToken = auth.refreshToken
                                        )
                                    }
                                }
                            }

                            in REFRESH_REJECTED_STATUSES -> {
                                client.clearAuthTokens()
                                logoutUseCase()
                                null
                            }

                            else -> null
                        }

                        auth?.let {
                            BearerTokens(it.accessToken, it.refreshToken)
                        }
                    }
                }
            }
        }
    }

    fun installAuth() {
        refreshHttpClient()
    }

    private fun refreshHttpClient() {
        val previousClient = synchronized(clientLock) {
            httpClient.also { httpClient = createHttpClient() }
        }
        previousClient?.close()
    }

    suspend inline fun <reified T> withApiResource(
        noinline onSuccess: (suspend (T) -> Unit)? = null,
        noinline onFailure: (suspend (MakaluError) -> Unit)? = null,
        httpRequest: HttpClient.() -> HttpResponse
    ): Resource<T> {
        val response = try {
            getClient().httpRequest()
        } catch (e: Exception) {
            if (e is CancellationException) {
                throw e
            }
            return Resource.Error(unexpectedErrorWithException(e))
        }

        return when (response.status.value) {
            in 200..299 -> {
                val data = try {
                    response.body<T>().also { onSuccess?.invoke(it) }
                } catch (e: Exception) {
                    if (e is CancellationException) {
                        throw e
                    }
                    return Resource.Error(unexpectedErrorWithException(e))
                }
                Resource.Success(data)
            }

            in 400..599 -> {
                val error = try {
                    response.body<MakaluError>()
                } catch (e: Exception) {
                    if (e is CancellationException) {
                        throw e
                    }
                    unexpectedErrorWithHttpStatusCode(response.status.value)
                }
                onFailure?.invoke(error)
                Resource.Error(error)
            }

            else -> {
                val error = unexpectedErrorWithHttpStatusCode(response.status.value)
                onFailure?.invoke(error)
                Resource.Error(error)
            }
        }
    }

    companion object {
        private const val TIME_OUT = 6000
        private val REFRESH_REJECTED_STATUSES = setOf(400, 401, 403, 404)
    }
}

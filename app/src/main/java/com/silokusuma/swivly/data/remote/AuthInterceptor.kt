package com.silokusuma.swivly.data.remote

import com.silokusuma.swivly.data.local.SessionManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {

    private val _unauthorizedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val unauthorizedEvents: SharedFlow<Unit> = _unauthorizedEvents.asSharedFlow()

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath
        val isPublicAuth = path.endsWith("/auth/login") ||
            path.endsWith("/auth/register") ||
            path.endsWith("/auth/forgot-password") ||
            path.endsWith("/auth/reset-password")

        val token = if (!isPublicAuth) {
            runBlocking { sessionManager.getToken() }
        } else {
            null
        }

        val reqBuilder = original.newBuilder()
            .header("Accept", "application/json")
            .header(NetworkClient.HEADER_APP_SERIAL, NetworkClient.APP_SERIAL)

        if (!token.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $token")
        }

        val response = chain.proceed(reqBuilder.build())
        if (response.code == 401 && !isPublicAuth) {
            _unauthorizedEvents.tryEmit(Unit)
        }
        return response
    }
}

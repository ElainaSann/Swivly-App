package com.silokusuma.swivly.data.repository

import com.silokusuma.swivly.data.local.SessionManager
import com.silokusuma.swivly.data.remote.AuthDataDto
import com.silokusuma.swivly.data.remote.ForgotPasswordRequest
import com.silokusuma.swivly.data.remote.ForgotPasswordResponseDto
import com.silokusuma.swivly.data.remote.LoginRequest
import com.silokusuma.swivly.data.remote.RegisterRequest
import com.silokusuma.swivly.data.remote.ResetPasswordRequest
import com.silokusuma.swivly.data.remote.SwivlyApiService
import com.silokusuma.swivly.data.remote.UserDto

class AuthRepository(
    private val api: SwivlyApiService,
    private val sessionManager: SessionManager
) {
    suspend fun register(name: String, username: String, email: String, password: String): ApiResult<AuthDataDto> {
        val result = safeApiCall {
            api.register(RegisterRequest(name.trim(), username.trim(), email.trim(), password))
        }
        if (result is ApiResult.Success) {
            val user = result.data.user
            sessionManager.saveSession(result.data.token, user.id, user.name, user.username, user.avatarUrl)
        }
        return result
    }

    suspend fun login(identifier: String, password: String): ApiResult<AuthDataDto> {
        val result = safeApiCall {
            api.login(LoginRequest(identifier.trim(), password))
        }
        if (result is ApiResult.Success) {
            val user = result.data.user
            sessionManager.saveSession(result.data.token, user.id, user.name, user.username, user.avatarUrl)
        }
        return result
    }

    suspend fun forgotPassword(email: String): ApiResult<ForgotPasswordResponseDto> {
        return safeApiCall { api.forgotPassword(ForgotPasswordRequest(email.trim())) }
    }

    suspend fun resetPassword(token: String, newPassword: String): ApiResult<Unit> {
        val res = safeApiCall { api.resetPassword(ResetPasswordRequest(token.trim(), newPassword)) }
        return when (res) {
            is ApiResult.Success -> ApiResult.Success(Unit, res.message)
            is ApiResult.Error -> res
        }
    }

    suspend fun fetchMe(): ApiResult<UserDto> {
        val res = safeApiCall { api.me() }
        if (res is ApiResult.Success) {
            sessionManager.updateCachedProfile(res.data.name, res.data.username, res.data.avatarUrl)
        }
        return res
    }

    suspend fun logout() {
        try {
            api.logout()
        } catch (_: Exception) {
        } finally {
            sessionManager.clearSession()
        }
    }
}

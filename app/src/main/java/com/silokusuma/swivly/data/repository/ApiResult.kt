package com.silokusuma.swivly.data.repository

import com.silokusuma.swivly.data.remote.ApiResponse
import com.silokusuma.swivly.data.remote.NetworkClient
import com.squareup.moshi.Types
import retrofit2.HttpException
import java.io.IOException

sealed class ApiResult<out T> {
    data class Success<T>(val data: T, val message: String = "") : ApiResult<T>()
    data class Error(
        val message: String,
        val fieldErrors: Map<String, String> = emptyMap(),
        val code: Int? = null
    ) : ApiResult<Nothing>()
}

suspend fun <T> safeApiCall(block: suspend () -> ApiResponse<T>): ApiResult<T> {
    return try {
        val response = block()
        if (response.success && response.data != null) {
            ApiResult.Success(response.data, response.message)
        } else if (response.success) {
            @Suppress("UNCHECKED_CAST")
            ApiResult.Success(Unit as T, response.message)
        } else {
            ApiResult.Error(
                message = response.message.ifBlank { "Permintaan gagal diproses." },
                fieldErrors = response.errors.orEmpty()
            )
        }
    } catch (e: HttpException) {
        val rawBody = e.response()?.errorBody()?.string()
        val parsed = parseErrorBody(rawBody)
        ApiResult.Error(
            message = sanitizeUserErrorMessage(
                parsed?.message?.ifBlank { null } ?: "Gagal terhubung ke server (${e.code()})."
            ),
            fieldErrors = parsed?.errors.orEmpty(),
            code = e.code()
        )
    } catch (e: IOException) {
        ApiResult.Error(
            message = "Koneksi gagal. Periksa internet Anda dan coba lagi."
        )
    } catch (e: Exception) {
        ApiResult.Error(
            message = sanitizeUserErrorMessage(e.localizedMessage)
        )
    }
}

internal fun sanitizeUserErrorMessage(raw: String?): String {
    val msg = raw?.trim().orEmpty()
    if (msg.isBlank()) return "Terjadi kesalahan tidak terduga. Silakan coba lagi."
    val lower = msg.lowercase()
    if (lower.contains("silocihuy") ||
        lower.contains("orcanity") ||
        lower.contains("http://") ||
        lower.contains("https://") ||
        lower.contains("failed to connect to") ||
        lower.contains("unable to resolve host")
    ) {
        return "Koneksi gagal. Periksa internet Anda dan coba lagi."
    }
    return msg
}

private fun parseErrorBody(raw: String?): ApiResponse<Any?>? {
    if (raw.isNullOrBlank()) return null
    return try {
        val type = Types.newParameterizedType(ApiResponse::class.java, Any::class.java)
        val adapter = NetworkClient.moshi.adapter<ApiResponse<Any?>>(type)
        adapter.fromJson(raw)
    } catch (_: Exception) {
        null
    }
}

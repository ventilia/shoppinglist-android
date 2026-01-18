package com.example.shoppinglist.data.repository

import android.util.Log
import com.example.shoppinglist.data.local.CookieManager
import com.example.shoppinglist.data.model.AuthResponseDto
import com.example.shoppinglist.data.model.LoginResponse
import com.example.shoppinglist.data.remote.ApiService
import com.example.shoppinglist.data.remote.LoginRequest
import com.example.shoppinglist.data.remote.RegisterRequest
import retrofit2.Response
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val apiService: ApiService,
    private val cookieManager: CookieManager
) {
    suspend fun registerUser(
        email: String,
        password: String,
        firstName: String,
        lastName: String
    ): Result<AuthResponseDto> {
        return try {

            val response = apiService.registerUser(
                RegisterRequest(
                    email = email,
                    password = password,
                    firstName = firstName,
                    lastName = lastName
                )
            )
            handleDirectAuthResponse(response)
        } catch (e: Exception) {
            Log.e("AuthRepository", "Registration error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun loginUser(
        email: String,
        password: String
    ): Result<AuthResponseDto> {
        return try {
            val response = apiService.loginUser(
                LoginRequest(email, password)
            )
            handleLoginResponse(response)
        } catch (e: Exception) {
            Log.e("AuthRepository", "Login error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun logout(): Result<Unit> {
        return try {
            val response = apiService.logoutUser()
            if (response.isSuccessful) {
                cookieManager.clearCookie()
                Log.d("AuthRepository", "Logout successful, cookies cleared")
                Result.success(Unit)
            } else {
                Result.failure(Exception("Ошибка выхода: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e("AuthRepository", "Logout error: ${e.message}", e)

            cookieManager.clearCookie()
            Result.failure(e)
        }
    }

    suspend fun checkAuthStatus(): Result<AuthResponseDto> {
        return try {
            val response = apiService.getAuthStatus()
            if (response.isSuccessful) {
                response.body()?.let { user ->
                    Result.success(user)
                } ?: Result.failure(Exception("Пустой ответ от сервера"))
            } else {
                Result.failure(Exception("Не авторизован"))
            }
        } catch (e: Exception) {
            Log.e("AuthRepository", "Auth status check error: ${e.message}", e)
            Result.failure(e)
        }
    }


    private suspend fun handleDirectAuthResponse(response: Response<AuthResponseDto>): Result<AuthResponseDto> {
        return if (response.isSuccessful) {

            val cookieHeader = response.headers()["Set-Cookie"]
            if (cookieHeader != null) {
                Log.d("AuthRepository", "Saving cookie: ${cookieHeader.take(100)}...")
                cookieManager.saveCookie(cookieHeader)
            } else {
                Log.d("AuthRepository", "No Set-Cookie header found in response")
            }

            response.body()?.let { user ->
                if (user.id != null && user.email != null) {
                    Log.d("AuthRepository", "Registration successful for user: ${user.email}")
                    Result.success(user)
                } else {
                    Result.failure(Exception("Неполные данные пользователя"))
                }
            } ?: Result.failure(Exception("Пустой ответ от сервера"))
        } else {
            handleErrorResponse(response)
        }
    }

    private suspend fun handleLoginResponse(response: Response<LoginResponse>): Result<AuthResponseDto> {
        return if (response.isSuccessful) {

            val cookieHeader = response.headers()["Set-Cookie"]
            if (cookieHeader != null) {
                Log.d("AuthRepository", "Saving cookie: ${cookieHeader.take(100)}...")
                cookieManager.saveCookie(cookieHeader)
            } else {
                Log.d("AuthRepository", "No Set-Cookie header found in response")
            }

            response.body()?.let { loginResponse ->
                if (loginResponse.success) {
                    loginResponse.user?.let { user ->
                        Log.d("AuthRepository", "Login successful for user: ${user.email}")
                        Result.success(user)
                    } ?: Result.failure(Exception("Пользователь не найден в ответе"))
                } else {
                    Result.failure(Exception(loginResponse.message ?: "Ошибка авторизации"))
                }
            } ?: Result.failure(Exception("Пустой ответ от сервера"))
        } else {
            handleErrorResponse(response)
        }
    }

    private fun <T> handleErrorResponse(response: Response<T>): Result<AuthResponseDto> {
        var errorBody: String? = null
        try {
            errorBody = response.errorBody()?.string()
        } catch (e: Exception) {
            Log.e("AuthRepository", "Error reading error body", e)
        }
        Log.e("AuthRepository", "Server error: ${response.code()} - $errorBody")

        val errorMessage = when (response.code()) {
            401 -> "Неверные данные для входа"
            400 -> "Некорректные данные запроса"
            403 -> "Доступ запрещен"
            429 -> "Слишком много попыток. Попробуйте позже"
            500 -> "Внутренняя ошибка сервера"
            503 -> "Сервис временно недоступен"
            else -> "Ошибка сервера: ${response.code()}"
        }
        return Result.failure(Exception(errorMessage))
    }
}
package com.example.shoppinglist.presentation.auth

import android.app.Activity
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shoppinglist.data.local.CookieManager
import com.example.shoppinglist.data.model.AuthResponseDto
import com.example.shoppinglist.data.repository.AuthRepository
import com.example.shoppinglist.presentation.MainActivity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val cookieManager: CookieManager
) : ViewModel() {
    private val _authState = MutableStateFlow(AuthState(isAuthenticated = false))
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var authCheckJob: Job? = null

    private var activityRef: Activity? = null

    init {
        checkAuthStatus()
    }

    fun attachActivity(activity: Activity) {
        activityRef = activity
    }

    fun detachActivity() {
        activityRef = null
    }

    private fun checkAuthStatus() {
        authCheckJob?.cancel()
        authCheckJob = viewModelScope.launch {
            try {
                val result = authRepository.checkAuthStatus()
                if (result.isSuccess) {
                    val user = result.getOrNull()
                    _authState.value = AuthState(
                        isAuthenticated = true,
                        user = user,
                        isLoading = false
                    )
                    Log.d("AuthViewModel", "User already authenticated: ${user?.email}")
                } else {
                    _authState.value = AuthState(isAuthenticated = false, isLoading = false)
                    Log.d("AuthViewModel", "User not authenticated")
                }
            } catch (e: Exception) {
                _authState.value = AuthState(isAuthenticated = false, isLoading = false)
                Log.e("AuthViewModel", "Auth check failed: ${e.message}", e)
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            Log.d("AuthViewModel", "Starting login process for email: $email")
            _authState.value = _authState.value.copy(isLoading = true)
            _error.value = null

            try {
                val result = authRepository.loginUser(email, password)
                if (result.isSuccess) {
                    val authResponse = result.getOrThrow()
                    Log.d("AuthViewModel", "Login successful. User ID: ${authResponse?.id}")

                    _authState.value = AuthState(
                        isAuthenticated = true,
                        user = authResponse,
                        isLoading = false
                    )


                    delay(300)
                    restartApplication()
                } else {
                    val exception = result.exceptionOrNull()
                    val errorMsg = exception?.message ?: "Ошибка при входе"
                    Log.e("AuthViewModel", "Login failed: $errorMsg", exception)
                    _error.value = errorMsg
                    _authState.value = _authState.value.copy(
                        isAuthenticated = false,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                val errorMsg = "Ошибка входа: ${e.cause?.message ?: e.message ?: "Неизвестная ошибка"}"
                Log.e("AuthViewModel", errorMsg, e)
                _error.value = errorMsg
                _authState.value = _authState.value.copy(
                    isAuthenticated = false,
                    isLoading = false
                )
            }
        }
    }

    fun register(email: String, password: String, firstName: String, lastName: String) {
        viewModelScope.launch {
            Log.d("AuthViewModel", "Starting registration process for email: $email")
            _authState.value = _authState.value.copy(isLoading = true)
            _error.value = null

            try {
                val result = authRepository.registerUser(email, password, firstName, lastName)
                if (result.isSuccess) {
                    val authResponse = result.getOrThrow()
                    Log.d("AuthViewModel", "Registration successful. User ID: ${authResponse?.id}")

                    _authState.value = AuthState(
                        isAuthenticated = true,
                        user = authResponse,
                        isLoading = false
                    )

                    // Перезапускаем приложение после успешной регистрации
                    delay(300)
                    restartApplication()
                } else {
                    val exception = result.exceptionOrNull()
                    val errorMsg = exception?.message ?: "Ошибка при регистрации"
                    Log.e("AuthViewModel", "Registration failed: $errorMsg", exception)
                    _error.value = errorMsg
                    _authState.value = _authState.value.copy(
                        isAuthenticated = false,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                val errorMsg = "Ошибка регистрации: ${e.cause?.message ?: e.message ?: "Неизвестная ошибка"}"
                Log.e("AuthViewModel", errorMsg, e)
                _error.value = errorMsg
                _authState.value = _authState.value.copy(
                    isAuthenticated = false,
                    isLoading = false
                )
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            Log.d("AuthViewModel", "Starting logout process")
            _authState.value = _authState.value.copy(isLoading = true)

            try {
                val result = authRepository.logout()
                cookieManager.clearCookie()

                _authState.value = AuthState(isAuthenticated = false, isLoading = false)
                if (result.isSuccess) {
                    Log.d("AuthViewModel", "Logout successful")
                } else {
                    Log.d("AuthViewModel", "Logout completed (local cleanup)")
                }

                delay(100)
                restartApplication()
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error during logout", e)
                cookieManager.clearCookie()
                _authState.value = AuthState(isAuthenticated = false, isLoading = false)
                restartApplication()
            }
        }
    }

    private fun restartApplication() {
        val activity = activityRef ?: return
        val intent = Intent(activity, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        activity.startActivity(intent)
        activity.finish()
    }
}

data class AuthState(
    val isAuthenticated: Boolean,
    val user: AuthResponseDto? = null,
    val isLoading: Boolean = false
)
package com.example.shoppinglist.data.model

import android.annotation.SuppressLint
import kotlinx.serialization.Serializable

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class AuthResponseDto(
    val id: Long? = null,
    val email: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val message: String? = null
)

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class LoginResponse(
    val success: Boolean,
    val message: String?,
    val user: AuthResponseDto?,
    val blocked: Boolean = false,
    val remainingTime: Long = 0,
    val remainingAttempts: Int = 0
)

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class RegisterResponse(
    val success: Boolean,
    val message: String?,
    val user: AuthResponseDto?
)
package com.example.shoppinglist.data.model

import android.annotation.SuppressLint
import kotlinx.serialization.Serializable

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class ListDTO(
    val id: Long,
    val name: String,
    val inviteCode: String?,
    val createdAt: String,
    val owner: UserDTO,
    val members: List<UserDTO>?,
    val items: List<ItemDTO>
)

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class UserDTO(
    val id: Long,
    val email: String,
    val firstName: String?,
    val lastName: String?
)

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class ItemDTO(
    val id: Long,
    val name: String,
    val description: String?,
    val imageUrl: String?,
    val isChecked: Boolean,
    val createdAt: String
)

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class CreateListRequestDTO(
    val name: String
)

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class InviteResponseDTO(
    val success: Boolean,
    val message: String,
    val inviteCode: String?
)

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class ListItemResponseDTO(
    val id: Long,
    val name: String,
    val checkedCount: Int = 0,
    val totalCount: Int = 0,
    val memberCount: Int? = null,
    val inviteCode: String? = null,
    val createdAt: String? = null,
    val isOwner: Boolean = false
)
// FILE: data/remote/ApiService.kt
package com.example.shoppinglist.data.remote

import android.annotation.SuppressLint
import com.example.shoppinglist.data.model.*
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    @Multipart
    @POST("items/{listId}/with-image")
    suspend fun addItemWithImage(
        @Path("listId") listId: Long,
        @Part("name") name: RequestBody,
        @Part("description") description: RequestBody?,
        @Part file: MultipartBody.Part
    ): Response<ItemDTO>





    @POST("auth/register")
    suspend fun registerUser(
        @Body registerRequest: RegisterRequest
    ): Response<AuthResponseDto>

    @POST("auth/login")
    suspend fun loginUser(
        @Body loginRequest: LoginRequest
    ): Response<LoginResponse>

    @POST("auth/logout")
    suspend fun logoutUser(): Response<Unit>

    @GET("auth/status")
    suspend fun getAuthStatus(): Response<AuthResponseDto>

    @GET("lists/my")
    suspend fun getUserLists(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): Response<PaginatedResponse<ListItemResponseDTO>>

    @GET("lists/{id}")
    suspend fun getListDetails(
        @Path("id") listId: Long
    ): Response<ListDTO>

    @POST("lists")
    suspend fun createList(
        @Body createListRequest: CreateListRequestDTO
    ): Response<ListDTO>

    @POST("items/{listId}")
    suspend fun addItemToList(
        @Path("listId") listId: Long,
        @Body itemRequest: ItemRequest
    ): Response<ItemDTO>

    @PUT("items/{itemId}")
    suspend fun updateItem(
        @Path("itemId") itemId: Long,
        @Body itemUpdateRequest: ItemUpdateRequest
    ): Response<ItemDTO>

    @DELETE("items/{itemId}")
    suspend fun deleteItem(
        @Path("itemId") itemId: Long
    ): Response<Unit>

    @GET("items/list/{listId}")
    suspend fun getListItems(
        @Path("listId") listId: Long,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): Response<PaginatedResponse<ItemDTO>>

    @DELETE("items/list/{listId}")
    suspend fun clearList(
        @Path("listId") listId: Long
    ): Response<Unit>

    @POST("lists/join/{inviteCode}")
    suspend fun joinList(
        @Path("inviteCode") inviteCode: String
    ): Response<ListDTO>

    @DELETE("lists/{id}")
    suspend fun deleteList(
        @Path("id") listId: Long
    ): Response<Unit>

    @POST("lists/{id}/leave")
    suspend fun leaveList(
        @Path("id") listId: Long
    ): Response<Unit>

    @PUT("lists/{id}")
    suspend fun updateList(
        @Path("id") listId: Long,
        @Body updateRequest: UpdateListRequest
    ): Response<ListDTO>
}

// Классы запросов
@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val firstName: String,
    val lastName: String
)

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class ItemRequest(
    val name: String,
    val description: String? = null
)

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class ItemUpdateRequest(
    val name: String? = null,
    val description: String? = null,
    val isChecked: Boolean? = null
)

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class UpdateListRequest(
    val name: String
)
package com.example.shoppinglist.data.repository

import android.util.Log
import com.example.shoppinglist.data.model.*
import com.example.shoppinglist.data.remote.ApiService
import com.example.shoppinglist.data.remote.ItemRequest
import com.example.shoppinglist.data.remote.ItemUpdateRequest
import com.example.shoppinglist.data.remote.UpdateListRequest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.File
import javax.inject.Inject

class ListRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getUserLists(page: Int = 0, size: Int = 10): Result<PaginatedResponse<ListItemResponseDTO>> {
        return try {
            val response: Response<PaginatedResponse<ListItemResponseDTO>> = apiService.getUserLists(page, size)
            if (response.isSuccessful) {
                response.body()?.let { paginatedResponse ->
                    Result.success(paginatedResponse)
                } ?: Result.failure(Exception("Пустой ответ от сервера"))
            } else {
                Result.failure(Exception("Ошибка загрузки списков: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addItemWithImage(
        listId: Long,
        name: String,
        description: String?,
        imageFile: File
    ): Result<ItemDTO> {
        return try {
            Log.d("ListRepository", "Adding item with image to list $listId")
            Log.d("ListRepository", "Image file: ${imageFile.absolutePath}, size: ${imageFile.length()} bytes")


            val fileExtension = imageFile.name.substringAfterLast('.', "")
            val contentType = when (fileExtension.lowercase()) {
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                "gif" -> "image/gif"
                else -> {

                    val inputStream = imageFile.inputStream()
                    val headerBytes = inputStream.readBytes().take(4)
                    when {
                        headerBytes.size >= 3 && headerBytes[0] == 0xFF.toByte() && headerBytes[1] == 0xD8.toByte() && headerBytes[2] == 0xFF.toByte() -> "image/jpeg"
                        headerBytes.size >= 4 && headerBytes[0] == 0x89.toByte() && headerBytes[1] == 0x50.toByte() &&
                                headerBytes[2] == 0x4E.toByte() && headerBytes[3] == 0x47.toByte() -> "image/png"
                        headerBytes.size >= 3 && headerBytes[0] == 0x47.toByte() && headerBytes[1] == 0x49.toByte() &&
                                headerBytes[2] == 0x46.toByte() -> "image/gif"
                        else -> "image/jpeg"
                    }
                }
            }

            Log.d("ListRepository", "Determined content type: $contentType for file extension: $fileExtension")


            val namePart = name.toRequestBody("text/plain".toMediaTypeOrNull())
            val descriptionPart = description?.toRequestBody("text/plain".toMediaTypeOrNull())


            val requestBody = imageFile.asRequestBody(contentType.toMediaTypeOrNull())
            val imagePart = MultipartBody.Part.createFormData(
                "file",
                imageFile.name,
                requestBody
            )

            Log.d("ListRepository", "Sending multipart request...")
            val response = apiService.addItemWithImage(
                listId,
                namePart,
                descriptionPart,
                imagePart
            )

            if (response.isSuccessful) {
                response.body()?.let { item ->
                    Log.d("ListRepository", "✅ Item with image added successfully: ${item.id}")
                    Result.success(item)
                } ?: run {
                    Log.e("ListRepository", "❌ Empty response body")
                    Result.failure(Exception("Пустой ответ от сервера"))
                }
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e("ListRepository", "❌ Error response: ${response.code()} - $errorBody")
                val errorMessage = when (response.code()) {
                    400 -> "Неподдерживаемый тип файла. Поддерживаются: JPG, JPEG, PNG, GIF"
                    413 -> "Файл слишком большой. Максимальный размер - 5 МБ"
                    else -> "Ошибка добавления элемента: ${response.code()} ${response.message()}"
                }
                Result.failure(Exception(errorMessage))
            }
        } catch (e: Exception) {
            Log.e("ListRepository", "❌ Exception adding item with image", e)
            Result.failure(e)
        }
    }


    suspend fun getListDetails(listId: Long): Result<ListDTO> {
        return try {
            val response: Response<ListDTO> = apiService.getListDetails(listId)
            if (response.isSuccessful) {
                response.body()?.let { list ->
                    Result.success(list)
                } ?: Result.failure(Exception("Пустой ответ от сервера"))
            } else {
                Result.failure(Exception("Ошибка загрузки списка: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getListItems(listId: Long, page: Int = 0, size: Int = 20): Result<PaginatedResponse<ItemDTO>> {
        return try {
            val response: Response<PaginatedResponse<ItemDTO>> = apiService.getListItems(listId, page, size)
            if (response.isSuccessful) {
                response.body()?.let { paginatedResponse ->
                    Result.success(paginatedResponse)
                } ?: Result.failure(Exception("Пустой ответ от сервера"))
            } else {
                Result.failure(Exception("Ошибка загрузки элементов: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createList(name: String): Result<ListDTO> {
        return try {
            val response: Response<ListDTO> = apiService.createList(CreateListRequestDTO(name))
            if (response.isSuccessful) {
                response.body()?.let { list ->
                    Result.success(list)
                } ?: Result.failure(Exception("Пустой ответ от сервера"))
            } else {
                Result.failure(Exception("Ошибка создания списка: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addItemToList(listId: Long, name: String, description: String?): Result<ItemDTO> {
        return try {
            val request = ItemRequest(name = name, description = description)
            val response: Response<ItemDTO> = apiService.addItemToList(listId, request)
            if (response.isSuccessful) {
                response.body()?.let { item ->
                    Result.success(item)
                } ?: Result.failure(Exception("Пустой ответ от сервера"))
            } else {
                Result.failure(Exception("Ошибка добавления элемента: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateItem(itemId: Long, name: String?, description: String?, isChecked: Boolean?): Result<ItemDTO> {
        return try {
            val request = ItemUpdateRequest(name = name, description = description, isChecked = isChecked)
            val response: Response<ItemDTO> = apiService.updateItem(itemId, request)
            if (response.isSuccessful) {
                response.body()?.let { item ->
                    Result.success(item)
                } ?: Result.failure(Exception("Пустой ответ от сервера"))
            } else {
                Result.failure(Exception("Ошибка обновления элемента: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteItem(itemId: Long): Result<Unit> {
        return try {
            val response: Response<Unit> = apiService.deleteItem(itemId)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Ошибка удаления элемента: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearList(listId: Long): Result<Unit> {
        return try {
            val response: Response<Unit> = apiService.clearList(listId)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Ошибка очистки списка: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun joinList(inviteCode: String): Result<ListDTO> {
        return try {
            val response: Response<ListDTO> = apiService.joinList(inviteCode)
            if (response.isSuccessful) {
                response.body()?.let { list ->
                    Result.success(list)
                } ?: Result.failure(Exception("Пустой ответ от сервера"))
            } else {
                Result.failure(Exception("Ошибка присоединения к списку: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteList(listId: Long): Result<Unit> {
        return try {
            val response: Response<Unit> = apiService.deleteList(listId)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Ошибка удаления списка: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun leaveList(listId: Long): Result<Unit> {
        return try {
            val response: Response<Unit> = apiService.leaveList(listId)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Ошибка выхода из списка: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateList(listId: Long, name: String): Result<ListDTO> {
        return try {
            val request = UpdateListRequest(name = name)
            val response: Response<ListDTO> = apiService.updateList(listId, request)
            if (response.isSuccessful) {
                response.body()?.let { list ->
                    Result.success(list)
                } ?: Result.failure(Exception("Пустой ответ от сервера"))
            } else {
                Result.failure(Exception("Ошибка обновления списка: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
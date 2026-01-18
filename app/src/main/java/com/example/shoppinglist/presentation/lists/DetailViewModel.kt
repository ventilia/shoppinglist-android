package com.example.shoppinglist.presentation.list

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shoppinglist.data.model.ItemDTO
import com.example.shoppinglist.data.model.ListDTO
import com.example.shoppinglist.data.repository.ListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val listRepository: ListRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<ListUiState>(ListUiState.Loading)
    val uiState: StateFlow<ListUiState> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var listId: Long = 0
    private var currentPage = 0
    private var totalPages = 1
    private var hasMorePages = true


    fun addItemWithImage(name: String, description: String?, imageFile: File) {
        viewModelScope.launch {
            Log.d("DetailViewModel", "=== ADD ITEM WITH IMAGE ===")
            Log.d("DetailViewModel", "Name: $name, Description: $description")
            Log.d("DetailViewModel", "Image file: ${imageFile.absolutePath}, exists: ${imageFile.exists()}")

            try {
                val result = listRepository.addItemWithImage(listId, name, description, imageFile)
                result.onSuccess { newItem ->
                    Log.d("DetailViewModel", "✅ Item with image added: ${newItem.id}, imageUrl: ${newItem.imageUrl}")

                    val currentItems = (_uiState.value as? ListUiState.Success)?.items ?: emptyList()
                    val updatedItems = listOf(newItem) + currentItems
                    val sortedItems = updatedItems.sortedWith(compareBy({ it.isChecked }, { it.createdAt }))

                    val currentState = _uiState.value as? ListUiState.Success
                    if (currentState != null) {
                        _uiState.value = currentState.copy(items = sortedItems)
                    }
                }.onFailure { error ->
                    Log.e("DetailViewModel", "❌ Failed to add item with image: ${error.message}", error)
                    _uiState.value = ListUiState.Error(error.message ?: "Ошибка добавления элемента с изображением")
                    // Восстанавливаем предыдущее состояние
                    loadList(listId)
                }
            } catch (e: Exception) {
                Log.e("DetailViewModel", "❌ Exception adding item with image: ${e.message}", e)
                _uiState.value = ListUiState.Error(e.message ?: "Неизвестная ошибка")
                loadList(listId)
            }
        }
    }

    fun loadList(id: Long) {
        listId = id
        viewModelScope.launch {
            Log.d("DetailViewModel", "Loading list with ID: $id")
            _uiState.value = ListUiState.Loading
            try {
                val result = listRepository.getListDetails(id)
                result.onSuccess { list ->
                    Log.d("DetailViewModel", "Successfully loaded list: ${list.name}, owner: ${list.owner.email}")
                    _uiState.value = ListUiState.Success(
                        list = list,
                        items = list.items.sortedWith(compareBy({ it.isChecked }, { it.createdAt })),
                        currentPage = 0,
                        totalPages = 1,
                        hasMorePages = false
                    )
                }.onFailure { error ->
                    Log.e("DetailViewModel", "Failed to load list: ${error.message}", error)
                    _uiState.value = ListUiState.Error(error.message ?: "Ошибка загрузки списка")
                }
            } catch (e: Exception) {
                Log.e("DetailViewModel", "Exception loading list: ${e.message}", e)
                _uiState.value = ListUiState.Error(e.message ?: "Неизвестная ошибка")
            }
        }
    }

    fun refresh() {
        Log.d("DetailViewModel", "Refreshing list")
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                loadList(listId)
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun addItem(name: String, description: String?) {
        viewModelScope.launch {
            Log.d("DetailViewModel", "Adding item: $name")
            try {
                val result = listRepository.addItemToList(listId, name, description)
                result.onSuccess { newItem ->
                    Log.d("DetailViewModel", "Item added successfully: ${newItem.id}")
                    val currentItems = (_uiState.value as? ListUiState.Success)?.items ?: emptyList()
                    val updatedItems = listOf(newItem) + currentItems
                    val sortedItems = updatedItems.sortedWith(compareBy({ it.isChecked }, { it.createdAt }))
                    val currentState = _uiState.value as? ListUiState.Success
                    if (currentState != null) {
                        _uiState.value = currentState.copy(items = sortedItems)
                    }
                }.onFailure { error ->
                    Log.e("DetailViewModel", "Failed to add item: ${error.message}", error)
                    _uiState.value = ListUiState.Error(error.message ?: "Ошибка добавления элемента")
                    // Восстанавливаем предыдущее состояние
                    loadList(listId)
                }
            } catch (e: Exception) {
                Log.e("DetailViewModel", "Exception adding item: ${e.message}", e)
                _uiState.value = ListUiState.Error(e.message ?: "Неизвестная ошибка")
                loadList(listId)
            }
        }
    }

    fun updateItem(item: ItemDTO) {
        viewModelScope.launch {
            Log.d("DetailViewModel", "Updating item: ${item.id}, checked: ${item.isChecked}")
            try {
                val result = listRepository.updateItem(
                    itemId = item.id,
                    name = item.name,
                    description = item.description,
                    isChecked = item.isChecked
                )
                result.onSuccess { updatedItem ->
                    Log.d("DetailViewModel", "Item updated successfully")
                    val currentItems = (_uiState.value as? ListUiState.Success)?.items ?: emptyList()
                    val updatedItems = currentItems.map { existingItem ->
                        if (existingItem.id == updatedItem.id) updatedItem else existingItem
                    }
                    val sortedItems = updatedItems.sortedWith(compareBy({ it.isChecked }, { it.createdAt }))
                    val currentState = _uiState.value as? ListUiState.Success
                    if (currentState != null) {
                        _uiState.value = currentState.copy(items = sortedItems)
                    }
                }.onFailure { error ->
                    Log.e("DetailViewModel", "Failed to update item: ${error.message}", error)
                    _uiState.value = ListUiState.Error(error.message ?: "Ошибка обновления элемента")
                }
            } catch (e: Exception) {
                Log.e("DetailViewModel", "Exception updating item: ${e.message}", e)
                _uiState.value = ListUiState.Error(e.message ?: "Неизвестная ошибка")
            }
        }
    }

    fun deleteItem(itemId: Long) {
        viewModelScope.launch {
            Log.d("DetailViewModel", "Deleting item: $itemId")
            try {
                val result = listRepository.deleteItem(itemId)
                result.onSuccess {
                    Log.d("DetailViewModel", "Item deleted successfully")
                    val currentItems = (_uiState.value as? ListUiState.Success)?.items ?: emptyList()
                    val updatedItems = currentItems.filter { it.id != itemId }
                    val currentState = _uiState.value as? ListUiState.Success
                    if (currentState != null) {
                        _uiState.value = currentState.copy(items = updatedItems)
                    }
                }.onFailure { error ->
                    Log.e("DetailViewModel", "Failed to delete item: ${error.message}", error)
                    _uiState.value = ListUiState.Error(error.message ?: "Ошибка удаления элемента")
                }
            } catch (e: Exception) {
                Log.e("DetailViewModel", "Exception deleting item: ${e.message}", e)
                _uiState.value = ListUiState.Error(e.message ?: "Неизвестная ошибка")
            }
        }
    }

    fun leaveList(onSuccess: () -> Unit) {
        viewModelScope.launch {
            Log.d("DetailViewModel", "Leaving list: $listId")
            try {
                val result = listRepository.leaveList(listId)
                result.onSuccess {
                    Log.d("DetailViewModel", "Successfully left list")
                    _uiState.value = ListUiState.Empty
                    onSuccess()
                }.onFailure { error ->
                    Log.e("DetailViewModel", "Failed to leave list: ${error.message}", error)
                    _uiState.value = ListUiState.Error(error.message ?: "Ошибка выхода из списка")
                }
            } catch (e: Exception) {
                Log.e("DetailViewModel", "Exception leaving list: ${e.message}", e)
                _uiState.value = ListUiState.Error(e.message ?: "Неизвестная ошибка")
            }
        }
    }

    fun deleteList(onSuccess: () -> Unit) {
        viewModelScope.launch {
            Log.d("DetailViewModel", "Deleting list: $listId")
            try {
                val result = listRepository.deleteList(listId)
                result.onSuccess {
                    Log.d("DetailViewModel", "List deleted successfully")
                    _uiState.value = ListUiState.Empty
                    onSuccess()
                }.onFailure { error ->
                    Log.e("DetailViewModel", "Failed to delete list: ${error.message}", error)
                    _uiState.value = ListUiState.Error(error.message ?: "Ошибка удаления списка")
                }
            } catch (e: Exception) {
                Log.e("DetailViewModel", "Exception deleting list: ${e.message}", e)
                _uiState.value = ListUiState.Error(e.message ?: "Неизвестная ошибка")
            }
        }
    }

    fun loadMore() {
        if (hasMorePages) {
            Log.d("DetailViewModel", "Loading more items")
            viewModelScope.launch {
                val nextPage = currentPage + 1
                try {
                    val result = listRepository.getListItems(listId, nextPage, 20)
                    result.onSuccess { paginatedResponse ->
                        Log.d("DetailViewModel", "Loaded ${paginatedResponse.content.size} more items")
                        val currentItems = (_uiState.value as? ListUiState.Success)?.items ?: emptyList()
                        val newItems = paginatedResponse.content
                        val updatedItems = currentItems + newItems
                        val sortedItems = updatedItems.sortedWith(compareBy({ it.isChecked }, { it.createdAt }))
                        currentPage = paginatedResponse.number
                        totalPages = paginatedResponse.totalPages
                        hasMorePages = !paginatedResponse.last
                        val currentState = _uiState.value as? ListUiState.Success
                        if (currentState != null) {
                            _uiState.value = currentState.copy(
                                items = sortedItems,
                                currentPage = currentPage,
                                totalPages = totalPages,
                                hasMorePages = hasMorePages
                            )
                        }
                    }.onFailure { error ->
                        Log.e("DetailViewModel", "Failed to load more items: ${error.message}", error)
                    }
                } catch (e: Exception) {
                    Log.e("DetailViewModel", "Exception loading more items: ${e.message}", e)
                }
            }
        }
    }

    fun isOwner(userEmail: String): Boolean {
        val currentState = _uiState.value as? ListUiState.Success
        return currentState?.list?.owner?.email == userEmail
    }
}

sealed class ListUiState {
    object Loading : ListUiState()
    data class Success(
        val list: ListDTO,
        val items: List<ItemDTO>,
        val currentPage: Int,
        val totalPages: Int,
        val hasMorePages: Boolean
    ) : ListUiState()
    data class Error(val message: String) : ListUiState()
    object Empty : ListUiState()
}
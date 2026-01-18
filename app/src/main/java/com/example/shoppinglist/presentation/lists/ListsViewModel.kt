package com.example.shoppinglist.presentation.lists

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shoppinglist.data.model.ListItemResponseDTO
import com.example.shoppinglist.data.repository.ListRepository
import com.example.shoppinglist.data.model.PaginatedResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ListsViewModel @Inject constructor(
    private val listRepository: ListRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<ListsUiState>(ListsUiState.Loading)
    val uiState: StateFlow<ListsUiState> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()


    private val _navigationEvent = MutableSharedFlow<NavigationEvent>(extraBufferCapacity = 1)
    val navigationEvent: SharedFlow<NavigationEvent> = _navigationEvent

    sealed class NavigationEvent {
        data class NavigateToList(val listId: Long) : NavigationEvent()
    }

    private var currentPage = 0
    private var totalPages = 1
    private var hasMorePages = true
    private var loadJob: Job? = null
    private var initialLoadCompleted = false

    init {
        Log.d("ListsViewModel", "ViewModel initialized")
        loadLists(page = 0, clear = true)
    }

    fun refresh() {
        Log.d("ListsViewModel", "Manual refresh triggered")
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                loadLists(page = 0, clear = true)
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun loadLists(page: Int, clear: Boolean = false) {
        loadJob?.cancel()

        loadJob = viewModelScope.launch {
            Log.d("ListsViewModel", "Loading lists - page: $page, clear: $clear")
            if (clear) {
                currentPage = 0
                initialLoadCompleted = false
                _uiState.value = ListsUiState.Loading
            } else {
                currentPage = page
            }

            try {
                val result = listRepository.getUserLists(page, 10)
                result.onSuccess { paginatedResponse ->
                    Log.d("ListsViewModel", "Successfully loaded ${paginatedResponse.content.size} lists")
                    val currentState = _uiState.value
                    val currentLists = if (clear || currentState !is ListsUiState.Success) {
                        emptyList()
                    } else {
                        currentState.lists
                    }

                    val newLists = if (clear) {
                        paginatedResponse.content
                    } else {
                        currentLists + paginatedResponse.content
                    }

                    val hasMorePages = !paginatedResponse.last
                    Log.d("ListsViewModel", "Updated state - total lists: ${newLists.size}, hasMore: $hasMorePages")


                    _uiState.value = ListsUiState.Success(
                        lists = newLists,
                        currentPage = paginatedResponse.number,
                        totalPages = paginatedResponse.totalPages,
                        hasMorePages = hasMorePages,
                        totalElements = paginatedResponse.totalElements
                    )
                    initialLoadCompleted = true
                }.onFailure { error ->
                    Log.e("ListsViewModel", "Error loading lists: ${error.message}", error)
                    _uiState.value = ListsUiState.Error(error.message ?: "Ошибка загрузки списков")
                }
            } catch (e: Exception) {
                Log.e("ListsViewModel", "Exception loading lists: ${e.message}", e)
                _uiState.value = ListsUiState.Error("Неизвестная ошибка: ${e.message}")
            }
        }
    }

    fun loadMore() {
        if (!initialLoadCompleted || (_uiState.value as? ListsUiState.Success)?.hasMorePages == false) {
            return
        }

        loadLists(currentPage + 1, clear = false)
    }

    fun createList(name: String) {
        viewModelScope.launch {
            try {
                val result = listRepository.createList(name)
                result.onSuccess { createdList ->

                    Log.d("ListsViewModel", "List created successfully: ${createdList.id}")
                    _navigationEvent.emit(NavigationEvent.NavigateToList(createdList.id))

                    loadLists(page = 0, clear = true)
                }.onFailure { error ->
                    Log.e("ListsViewModel", "Error creating list: ${error.message}")
                }
            } catch (e: Exception) {
                Log.e("ListsViewModel", "Exception creating list: ${e.message}")
            }
        }
    }

    fun joinList(code: String) {
        viewModelScope.launch {
            try {
                val result = listRepository.joinList(code)
                result.onSuccess { joinedList ->

                    Log.d("ListsViewModel", "Joined list successfully: ${joinedList.id}")
                    _navigationEvent.emit(NavigationEvent.NavigateToList(joinedList.id))

                    loadLists(page = 0, clear = true)
                }.onFailure { error ->
                    Log.e("ListsViewModel", "Error joining list: ${error.message}")
                }
            } catch (e: Exception) {
                Log.e("ListsViewModel", "Exception joining list: ${e.message}")
            }
        }
    }

    fun deleteList(listId: Long) {
        viewModelScope.launch {
            try {
                val result = listRepository.deleteList(listId)
                result.onSuccess {
                    loadLists(page = 0, clear = true)
                }.onFailure { error ->
                    Log.e("ListsViewModel", "Error deleting list: ${error.message}")
                }
            } catch (e: Exception) {
                Log.e("ListsViewModel", "Exception deleting list: ${e.message}")
            }
        }
    }

    fun leaveList(listId: Long) {
        viewModelScope.launch {
            try {
                val result = listRepository.leaveList(listId)
                result.onSuccess {
                    loadLists(page = 0, clear = true)
                }.onFailure { error ->
                    Log.e("ListsViewModel", "Error leaving list: ${error.message}")
                }
            } catch (e: Exception) {
                Log.e("ListsViewModel", "Exception leaving list: ${e.message}")
            }
        }
    }
}

sealed class ListsUiState {
    data class Success(
        val lists: List<ListItemResponseDTO>,
        val currentPage: Int,
        val totalPages: Int,
        val hasMorePages: Boolean,
        val totalElements: Long
    ) : ListsUiState()
    object Loading : ListsUiState()
    data class Error(val message: String) : ListsUiState()
    object Empty : ListsUiState()
}
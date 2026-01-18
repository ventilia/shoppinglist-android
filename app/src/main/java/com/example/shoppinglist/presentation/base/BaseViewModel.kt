package com.example.shoppinglist.presentation.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shoppinglist.domain.model.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

abstract class BaseViewModel<T>(initialState: T) : ViewModel() {
    private val _uiState = MutableStateFlow<UiState<T>>(UiState.Loading)
    val uiState: StateFlow<UiState<T>> = _uiState.asStateFlow()

    private var job: Job? = null

    protected fun setState(newState: UiState<T>) {
        _uiState.value = newState
    }

    protected fun setLoading() {
        setState(UiState.Loading)
    }

    protected fun setSuccess(data: T) {
        setState(UiState.Success(data))
    }

    protected fun setError(message: String) {
        setState(UiState.Error(message))
    }

    protected fun executeAsync(block: suspend () -> Unit) {
        job?.cancel()
        job = viewModelScope.launch {
            setLoading()
            try {
                block()
            } catch (e: Exception) {
                setError(e.message ?: "Произошла неизвестная ошибка")
            }
        }
    }
}
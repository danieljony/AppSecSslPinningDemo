package com.example.appsecsslpinningdemo.presentation

import com.example.appsecsslpinningdemo.domain.RequestResult

sealed interface MainUiState {
    data object Idle : MainUiState
    data object Loading : MainUiState
    data class Success(val result: RequestResult) : MainUiState
    data class Error(val message: String, val isSslPinningError: Boolean) : MainUiState
}

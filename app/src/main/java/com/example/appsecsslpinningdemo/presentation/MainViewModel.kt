package com.example.appsecsslpinningdemo.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appsecsslpinningdemo.config.BuildConstants
import com.example.appsecsslpinningdemo.domain.DataWrapper
import com.example.appsecsslpinningdemo.domain.DefaultDispatcherProvider
import com.example.appsecsslpinningdemo.domain.DispatcherProvider
import com.example.appsecsslpinningdemo.domain.FetchZenQuoteInteractor
import com.example.appsecsslpinningdemo.domain.FetchZenQuoteInteractorImpl
import com.example.appsecsslpinningdemo.network.NetworkClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.net.ssl.SSLPeerUnverifiedException

private const val TARGET_DOMAIN: String = "https://api.github.com/zen"
class MainViewModel(
    private val fetchZenQuoteInteractor: FetchZenQuoteInteractor = FetchZenQuoteInteractorImpl(
        networkClient = NetworkClient(),
        dispatcherProvider = DefaultDispatcherProvider(),
    ),
    private val dispatcherProvider: DispatcherProvider = DefaultDispatcherProvider(),
) : ViewModel() {

    private val _uiState = MutableStateFlow<MainUiState>(MainUiState.Idle)
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val targetDomain: String = TARGET_DOMAIN
    val primaryPin: String = BuildConstants.SSL_PIN_PRIMARY
    val backupPin: String = BuildConstants.SSL_PIN_BACKUP

    fun sendHttpsRequest() {
        _uiState.value = MainUiState.Loading
        viewModelScope.launch(dispatcherProvider.main) {
            when (val result = fetchZenQuoteInteractor.execute()) {
                is DataWrapper.Success -> {
                    _uiState.value = MainUiState.Success(result.value)
                }
                is DataWrapper.Error -> {
                    val throwable = result.throwable
                    val isPinningError = throwable is SSLPeerUnverifiedException
                    val errorMessage = throwable.localizedMessage ?: throwable.message ?: "Unknown network error"
                    _uiState.value = MainUiState.Error(
                        message = errorMessage,
                        isSslPinningError = isPinningError,
                    )
                }
            }
        }
    }
}

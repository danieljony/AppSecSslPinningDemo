package com.example.appsecsslpinningdemo.domain

import com.example.appsecsslpinningdemo.network.NetworkClient
import kotlinx.coroutines.withContext

class FetchZenQuoteInteractorImpl(
    private val networkClient: NetworkClient,
    private val dispatcherProvider: DispatcherProvider,
) : FetchZenQuoteInteractor {

    override suspend fun execute(): DataWrapper<RequestResult> {
        return withContext(dispatcherProvider.io) {
            networkClient.fetchZenQuote()
        }
    }
}

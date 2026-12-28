package com.example.appsecsslpinningdemo.domain

interface NoInputInteractor<O> {
    suspend fun execute(): O
}

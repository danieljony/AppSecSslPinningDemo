package com.example.appsecsslpinningdemo.domain

sealed class DataWrapper<out T> {
    data class Success<out T>(val value: T) : DataWrapper<T>()
    data class Error(val throwable: Throwable) : DataWrapper<Nothing>()

    inline fun onSuccess(action: (T) -> Unit): DataWrapper<T> {
        if (this is Success) {
            action(value)
        }
        return this
    }

    inline fun onError(action: (Throwable) -> Unit): DataWrapper<T> {
        if (this is Error) {
            action(throwable)
        }
        return this
    }

    fun getOrNull(): T? {
        return when (this) {
            is Success -> value
            is Error -> null
        }
    }
}

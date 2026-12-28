package com.example.appsecsslpinningdemo.domain

data class RequestResult(
    val statusCode: Int,
    val responseSnippet: String,
    val targetDomain: String,
    val primaryPin: String,
    val backupPin: String
)

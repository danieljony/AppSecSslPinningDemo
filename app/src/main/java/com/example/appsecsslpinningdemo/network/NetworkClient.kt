package com.example.appsecsslpinningdemo.network

import com.example.appsecsslpinningdemo.config.BuildConstants
import com.example.appsecsslpinningdemo.domain.DataWrapper
import com.example.appsecsslpinningdemo.domain.RequestResult
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLPeerUnverifiedException

class NetworkClient {

    private val targetDomain: String = BuildConstants.SSL_PIN_DOMAIN
    private val primaryPin: String = BuildConstants.SSL_PIN_PRIMARY
    private val backupPin: String = BuildConstants.SSL_PIN_BACKUP

    private val certificatePinner: CertificatePinner = CertificatePinner.Builder()
        .add(targetDomain, "sha256/$primaryPin")
        .add(targetDomain, "sha256/$backupPin")
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .certificatePinner(certificatePinner)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun fetchZenQuote(): DataWrapper<RequestResult> {
        val request = Request.Builder()
            .url("https://$targetDomain/zen")
            .build()

        return try {
            val response = okHttpClient.newCall(request).execute()
            val rawBody = response.body?.string() ?: ""
            val snippet = if (rawBody.length > 200) {
                rawBody.substring(0, 200)
            } else {
                rawBody
            }
            val result = RequestResult(
                statusCode = response.code,
                responseSnippet = snippet,
                targetDomain = targetDomain,
                primaryPin = primaryPin,
                backupPin = backupPin,
            )
            DataWrapper.Success(result)
        } catch (exception: SSLPeerUnverifiedException) {
            val friendlyMessage = "SSL Pinning verification failed for domain $targetDomain! " +
                "The server's certificate public key does not match configured pins.\n" +
                "Details: ${exception.message}"
            DataWrapper.Error(SSLPeerUnverifiedException(friendlyMessage))
        } catch (exception: IOException) {
            DataWrapper.Error(exception)
        }
    }
}

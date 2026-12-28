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

/**
 * NetworkClient encapsulating OkHttpClient configured with SSL Pinning (Method A - Programmatic Approach).
 *
 * SubjectPublicKeyInfo (SPKI) & SSL Pinning Concepts:
 * 1. What is SPKI?
 *    SubjectPublicKeyInfo is the portion of an X.509 certificate that contains the public key
 *    and algorithm identifier. Hashing the SPKI with SHA-256 produces a cryptographic fingerprint
 *    (pin) that is agnostic of certificate metadata (such as validity dates or serial numbers).
 *
 * 2. Why Pin Intermediate Certificates instead of Leaf Certificates?
 *    - Leaf certificates (server certificates) are frequently renewed or rotated (e.g., every 90 days).
 *      Pinning a leaf certificate requires frequent app updates.
 *    - Root certificates are managed by operating system trust stores and rarely change.
 *    - Intermediate CA certificates rotate much less frequently (often valid for 5-10 years).
 *      Pinning the intermediate certificate strikes the ideal balance between security and stability.
 *
 * 3. Why is a Backup Pin Necessary?
 *    - If the primary CA rotates its intermediate certificate or key emergency, an app without a
 *      backup pin will immediately fail all TLS handshakes, effectively bricking network access
 *      for all users until an app update is released and installed.
 *    - Having at least one backup pin (from an alternate CA or planned rotation key) ensures
 *      uninterrupted service during key rotations.
 *
 * 4. Extracting Pins using OpenSSL:
 *    Run the following shell command to compute the SHA-256 SPKI base64 hash for any host:
 *    openssl s_client -connect api.github.com:443 -servername api.github.com | \
 *    openssl x509 -pubkey -noout | \
 *    openssl pkey -pubin -outform der | \
 *    openssl dgst -sha256 -binary | \
 *    openssl base64
 */

private const val TARGET_DOMAIN: String = "api.github.com"

class NetworkClient {


    private val primaryPin: String = BuildConstants.SSL_PIN_PRIMARY
    private val backupPin: String = BuildConstants.SSL_PIN_BACKUP

    private val certificatePinner: CertificatePinner = CertificatePinner.Builder()
        .add(TARGET_DOMAIN, "sha256/$primaryPin")
        .add(TARGET_DOMAIN, "sha256/$backupPin")
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .certificatePinner(certificatePinner)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun fetchZenQuote(): DataWrapper<RequestResult> {
        val request = Request.Builder()
            .url("https://$TARGET_DOMAIN/zen")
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
                targetDomain = TARGET_DOMAIN,
                primaryPin = primaryPin,
                backupPin = backupPin,
            )
            DataWrapper.Success(result)
        } catch (exception: SSLPeerUnverifiedException) {
            val friendlyMessage = "SSL Pinning verification failed for domain $TARGET_DOMAIN! " +
                "The server's certificate public key does not match configured pins.\n" +
                "Details: ${exception.message}"
            DataWrapper.Error(SSLPeerUnverifiedException(friendlyMessage))
        } catch (exception: IOException) {
            DataWrapper.Error(exception)
        }
    }
}

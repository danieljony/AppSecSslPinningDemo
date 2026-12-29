# AppSec SSL Pinning Demo (Android / Kotlin)

This Android example project in Kotlin (Jetpack Compose, Single Activity) demonstrates the implementation of **SSL Pinning** without a custom backend, using the public endpoint `https://api.github.com/zen`.

The repository adheres strictly to modern Android security and architecture best practices (Clean Architecture, MVVM with StateFlow, Coroutines, and Version Catalog).

---

## 📌 1. Fundamental Concepts of SSL Pinning

### What is SPKI (SubjectPublicKeyInfo)?
**SubjectPublicKeyInfo (SPKI)** is the portion of an X.509 digital certificate that contains the public key and the cryptographic algorithm identifier. By applying SSL Pinning with SPKI, we extract the **SHA-256** hash of the SPKI and encode it in **Base64**. This creates a cryptographic fingerprint strictly bound to the server's public key, independent of certificate metadata such as validity dates or serial numbers.

### Why Pin Intermediate Certificates Instead of Leaf Certificates?
- **Leaf Certificate:** Has a short lifespan (typically 90 days to 1 year). Pinning a leaf certificate requires frequent application updates on the Google Play Store, risking service disruption if users do not update in time.
- **Root CA:** Managed by the operating system trust store. Pinning root certificates reduces security by trusting any intermediate issued by that CA.
- **Intermediate CA:** Has a longer lifespan (typically 5 to 10 years) and is managed by the Certificate Authority. Pinning the Intermediate CA public key provides the optimal balance between **security** (protection against compromised root authorities) and **stability** (no need to update the app on every leaf certificate renewal).

### The Necessity of a Backup Pin
Certificate Authorities periodically rotate their intermediate keys or issue certificates from new intermediates. If an application contains only a primary pin and the CA rotates its key, **all TLS connections will immediately fail**, completely blocking network access ("bricking" the app) until an update is released.
A **Backup Pin** ensures that if the primary certificate public key is rotated or changed in an emergency, the application will continue establishing secure TLS connections using the pre-configured backup key.

---

## 🛠️ 2. Extracting Real Pins with OpenSSL

To obtain the SHA-256 SPKI Base64 public key pin for any HTTPS server (e.g., `api.github.com`), run the following OpenSSL command sequence in your terminal:

```bash
openssl s_client -connect api.github.com:443 -servername api.github.com | \
openssl x509 -pubkey -noout | \
openssl pkey -pubin -outform der | \
openssl dgst -sha256 -binary | \
openssl base64
```

---

## 🔑 3. Local Configuration Without Exposed Secrets (`local.properties`)

To prevent accidental commits of sensitive keys or pins to public repositories, keys and target domains can be configured locally in `local.properties` (which is ignored by Git via `.gitignore`).

If `local.properties` does not define these values, Gradle falls back to placeholder values (`AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=`) to safely demonstrate SSL Pinning verification failure out of the box.

### Example configuration in `local.properties`:

```properties
# Custom SSL Pinning configuration for development/testing
SSL_PIN_DOMAIN=api.github.com
SSL_PIN_PRIMARY=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=
SSL_PIN_BACKUP=BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB=
```

---

## 🏗️ 4. Implementation Methods

The project demonstrates two complementary SSL Pinning approaches:

### Method A (Programmatic - OkHttp CertificatePinner)
Implemented in [`NetworkClient.kt`](app/src/main/java/com/example/appsecsslpinningdemo/network/NetworkClient.kt). Programmatically builds an `OkHttpClient` configured with `CertificatePinner`:

```kotlin
val certificatePinner = CertificatePinner.Builder()
    .add("api.github.com", "sha256/$primaryPin")
    .add("api.github.com", "sha256/$backupPin")
    .build()

val okHttpClient = OkHttpClient.Builder()
    .certificatePinner(certificatePinner)
    .build()
```

### Method B (Declarative - Network Security Config)
Configured in [`network_security_config.xml`](app/src/main/res/xml/network_security_config.xml) and referenced in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) via `android:networkSecurityConfig="@xml/network_security_config"`:

```xml
<network-security-config>
    <domain-config cleartextTrafficPermitted="false">
        <domain includeSubdomains="true">api.github.com</domain>
        <pin-set expiration="2026-12-31">
            <pin digest="SHA-256">AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=</pin>
            <pin digest="SHA-256">BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB=</pin>
        </pin-set>
    </domain-config>
</network-security-config>
```

---

## 🚀 5. Build and Run Instructions

### Prerequisites:
- Android Studio Hedgehog (2023.1.1) or higher
- JDK 17
- Android SDK 34 (minSdk 24)

### Build Commands:

```bash
# Build Debug APK
./gradlew assembleDebug

# Run Unit Tests
./gradlew testDebugUnitTest
```

---

## 🧪 6. Practical Testing & Proxy Interception Guide (mitmproxy & Charles Proxy)

To verify SSL Pinning protection against Man-in-the-Middle (MitM) attacks, you can route emulator traffic through an HTTP/HTTPS proxy.

### Step 1: Start mitmproxy allowing external connections
Run mitmproxy on your host machine bound to all network interfaces so the emulator can reach it:
```bash
mitmweb --listen-host 0.0.0.0 --listen-port 8080
```

### Step 2: Install the Proxy Certificate via Drag & Drop (Easiest Method)
You do not need to download the certificate through the emulator browser:
1. Locate the generated mitmproxy CA certificate file on your host computer in the hidden folder:
   - Linux / macOS: `~/.mitmproxy/mitmproxy-ca-cert.cer` (or `.pem`)
   - Windows: `C:\Users\YOUR_USERNAME\.mitmproxy\mitmproxy-ca-cert.cer`
2. **Drag and drop** (`Drag & Drop`) the `mitmproxy-ca-cert.cer` file directly onto the running Android Emulator screen.
3. The emulator automatically copies the file to *Downloads* and opens the certificate installation prompt. Give it a name and confirm installation under **CA certificate**.

### Step 3: Configure Proxy in Android Wi-Fi Settings
1. Open the Android **Settings** app inside the emulator.
2. Go to **Network & internet** ➔ **Wi-Fi**.
3. Press and hold your connected Wi-Fi network (e.g., *AndroidWifi*) and tap **Modify network**.
4. Expand **Advanced options**.
5. Under **Proxy**, change from *None* to **Manual**.
6. Enter:
   - **Proxy hostname:** `10.0.2.2`
   - **Proxy port:** `8080`
7. Tap **Save**.

---

## ⚠️ 7. Known Limitations & Production Best Practices

1. **Third-Party Domain Pinning:**
   - Pinning third-party domains (such as `api.github.com`) is suitable **strictly for educational and demonstration purposes**.
   - **In Production:** Never pin third-party APIs over which your organization does not control private keys or certificate rotation cycles. Unannounced upstream certificate updates will break your application.
2. **Root & Frida Bypass:**
   - On rooted devices, attackers can use tools like Frida or Xposed to hook into runtime certificate validation methods (OkHttp TrustManager / Android system trust store), bypassing SSL Pinning.
   - For high-security production environments, combine SSL Pinning with **Root Detection**, **Tamper Detection**, and **Code Obfuscation (R8/ProGuard)**.

---

## Test Evidence

### 1. Proxy Configuration
Emulator configured with manual HTTP proxy at `10.0.2.2:8080`, matching mitmproxy listening on `*:8080`.

![Proxy configuration](screenshots/01-proxy-config.png)

### 2. Interception Blocked (Expected Failure)
With the proxy active, the app rejects the proxy's certificate (`CertPathValidatorException: Trust anchor for certification path not found`), and mitmproxy logs `Client TLS handshake failed ... tls alert certificate unknown`. The connection is blocked before any data is exposed.

![Interception blocked](screenshots/02-interception-blocked.png)

### 3. Direct Connection Succeeds
Without the proxy, the primary pin validates `api.github.com` and the request returns `200` (`"Favor focus over features."`), confirming the legitimate flow still works.

![Direct connection success](screenshots/03-direct-success.png)

> Note: The failure in step 2 occurs at certificate chain validation (`CertPathValidatorException`), which may be triggered by `network_security_config.xml` (Method B) before `CertificatePinner` (Method A) runs. Both layers are active and reinforce each other.

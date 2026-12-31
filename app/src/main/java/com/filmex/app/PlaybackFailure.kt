package com.filmex.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.media3.common.PlaybackException
import androidx.media3.datasource.HttpDataSource
import java.net.*
import java.security.cert.*
import javax.net.ssl.*

internal enum class FailureKind(val message: String, val transient: Boolean = false) {
    OFFLINE("ارتباط با اینترنت برقرار نیست. اتصال خود را بررسی کنید.", true),
    DNS("نشانی سرور پیدا نشد. اتصال اینترنت را بررسی کنید.", true),
    TIMEOUT("پاسخ منبع پخش بیش از حد طول کشید.", true),
    SERVER("در حال حاضر منبع پخش در دسترس نیست. لطفاً دوباره تلاش کنید.", true),
    LIMIT("تعداد درخواست‌ها زیاد است. کمی بعد دوباره تلاش کنید."),
    BLOCKED("مسیر اتصال این منبع امن نیست. منبع دیگری را انتخاب کنید."),
    CERT_TIME("گواهی این سرور در زمان فعلی معتبر نیست. اگر ساعت گوشی درست است، منبع دیگری را امتحان کنید."),
    CERT("گواهی امنیتی منبع پخش معتبر نیست."),
    HOSTNAME("گواهی امنیتی با نام سرور مطابقت ندارد."),
    TLS("امکان برقراری اتصال امن با این منبع وجود ندارد."),
    FORMAT("این نسخه از ویدئو با دستگاه شما سازگار نیست."),
    PERMISSION("اجازهٔ دسترسی به این منبع وجود ندارد."),
    UNAVAILABLE("منبع پخش انتخاب‌شده در دسترس نیست."),
    GENERIC("پخش این ویدئو ممکن نشد.")
}

internal data class PlaybackFailure(val kind: FailureKind, val code: Int, val status: Int?, val phase: Int?, val route: String? = null) {
    // Only sanitized transport fields may accompany the numeric error codes.
    fun report() = "Filmex " + BuildConfig.VERSION_NAME + " • Android " + android.os.Build.VERSION.SDK_INT +
        "\n" + kind.name + " • Media3 " + code + (status?.let { " • HTTP $it" } ?: "") +
        (phase?.let { " • phase $it" } ?: "") + (route?.let { "\n$it" } ?: "")
}

internal fun online(context: Context): Boolean {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    return cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}

// Conscrypt can omit the typed cause or use UNSPECIFIED while retaining the
// rejected X.509 path. Inspect dates only for diagnostics, never to grant trust.
private fun Throwable.hasInvalidCertificateDate(): Boolean {
    if (this is CertificateExpiredException || this is CertificateNotYetValidException) return true
    if (this !is CertPathValidatorException) return false
    if (reason == CertPathValidatorException.BasicReason.EXPIRED ||
        reason == CertPathValidatorException.BasicReason.NOT_YET_VALID) return true
    val now = java.util.Date()
    return certPath?.certificates?.any {
        it is X509Certificate && (now.before(it.notBefore) || now.after(it.notAfter))
    } == true
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun explainFailure(code: Int, cause: Throwable, connected: Boolean): PlaybackFailure {
    val chain = generateSequence(cause) { it.cause }.take(18).toList()
    val status = chain.filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()?.responseCode
    val phase = chain.filterIsInstance<HttpDataSource.HttpDataSourceException>().firstOrNull()?.type
    val kind = when {
        chain.any { it is UnsafeMediaRoute || it is HttpDataSource.CleartextNotPermittedException } || code == PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED -> FailureKind.BLOCKED
        chain.any { it.hasInvalidCertificateDate() } -> FailureKind.CERT_TIME
        chain.any { it is SSLPeerUnverifiedException } -> FailureKind.HOSTNAME
        chain.any { it is CertificateException || it is CertPathValidatorException } -> FailureKind.CERT
        chain.any { it is SSLException } -> FailureKind.TLS
        status in listOf(401, 403, 451) -> FailureKind.PERMISSION
        status == 429 -> FailureKind.LIMIT
        status == 408 || status in 500..599 -> FailureKind.SERVER
        status != null || code == 2005 || code == 2008 -> FailureKind.UNAVAILABLE
        code in 3000..5999 || code == 2003 -> FailureKind.FORMAT
        !connected && code in 2000..2002 -> FailureKind.OFFLINE
        chain.any { it is UnknownHostException } -> FailureKind.DNS
        chain.any { it is SocketTimeoutException } || code == 2002 -> FailureKind.TIMEOUT
        chain.any { it is SocketException || it is java.io.EOFException } || code == 2001 -> FailureKind.SERVER
        else -> FailureKind.GENERIC
    }
    return PlaybackFailure(kind, code, status, phase, chain.filterIsInstance<RouteFailure>().firstOrNull()?.summary)
}

package com.vigilant.core.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.vigilant.core.common.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

/** Downloads, verifies and hands an update APK to the system installer. */
@Singleton
class ApkInstaller @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    val currentVersion: String
        get() = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "0"

    suspend fun download(release: Release, onProgress: (Float) -> Unit): File = withContext(io) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() } // keep only one update on disk
        val target = File(dir, "vigilant-${release.version}.apk")
        val conn = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Vigilant-Android")
        }
        val sha = MessageDigest.getInstance("SHA-256")
        try {
            if (conn.responseCode !in 200..299) throw UpdateException("Download falhou (${conn.responseCode})")
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: release.apkSize
            conn.inputStream.use { input ->
                target.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var read = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        sha.update(buf, 0, n)
                        read += n
                        if (total > 0) onProgress((read.toFloat() / total).coerceAtMost(1f))
                    }
                }
            }
        } catch (t: Throwable) {
            target.delete()
            throw t
        } finally {
            conn.disconnect()
        }
        verify(target, release, sha.digest())
        target
    }

    /** Hash (when published), package name and signing certificate must all match. */
    private fun verify(apk: File, release: Release, sha256: ByteArray) {
        release.digest?.takeIf { it.startsWith("sha256:") }?.let { expected ->
            val actual = sha256.joinToString("") { "%02x".format(it) }
            if (!expected.removePrefix("sha256:").equals(actual, ignoreCase = true)) {
                apk.delete()
                throw UpdateException("Arquivo corrompido (hash não confere)")
            }
        }
        val pm = context.packageManager
        val archive = archiveInfo(pm, apk.path) ?: run { apk.delete(); throw UpdateException("APK inválido") }
        if (archive.packageName != context.packageName) {
            apk.delete()
            throw UpdateException("O APK não é do Vigilant")
        }
        if (Build.VERSION.SDK_INT >= 28 && !sameSigner(pm, archive)) {
            apk.delete()
            throw UpdateException("Assinatura diferente da versão instalada. Desinstale e instale manualmente")
        }
    }

    @Suppress("DEPRECATION")
    private fun archiveInfo(pm: PackageManager, path: String) =
        if (Build.VERSION.SDK_INT >= 28) pm.getPackageArchiveInfo(path, PackageManager.GET_SIGNING_CERTIFICATES)
        else pm.getPackageArchiveInfo(path, 0)

    @androidx.annotation.RequiresApi(28)
    private fun sameSigner(pm: PackageManager, archive: android.content.pm.PackageInfo): Boolean {
        val signers = archive.signingInfo?.apkContentsSigners ?: return false
        return signers.all { pm.hasSigningCertificate(context.packageName, it.toByteArray(), PackageManager.CERT_INPUT_RAW_X509) }
    }

    fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    fun unknownSourcesSettings(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun installIntent(apk: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun downloaded(release: Release): File? =
        File(context.cacheDir, "updates/vigilant-${release.version}.apk").takeIf { it.exists() }
}

package com.vigilant.core.update

import com.vigilant.core.common.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/** Port: where the latest release comes from. */
interface ReleaseSource {
    suspend fun latest(): Release
}

class UpdateException(message: String) : IOException(message)

/** GitHub Releases API (public repositories, no token). Plain HttpURLConnection: no extra HTTP stack. */
@Singleton
internal class GitHubReleaseSource @Inject constructor(
    private val config: UpdateConfig,
    @IoDispatcher private val io: CoroutineDispatcher,
) : ReleaseSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun latest(): Release = withContext(io) {
        val conn = (URL("https://api.github.com/repos/${config.repository}/releases/latest").openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Vigilant-Android")
        }
        try {
            when (conn.responseCode) {
                HttpURLConnection.HTTP_OK -> Unit
                HttpURLConnection.HTTP_NOT_FOUND -> throw UpdateException("Nenhuma versão publicada em ${config.repository} (o repositório precisa ser público)")
                403, 429 -> throw UpdateException("GitHub limitou as consultas. Tente de novo em alguns minutos")
                else -> throw UpdateException("GitHub respondeu ${conn.responseCode}")
            }
            val dto = conn.inputStream.bufferedReader().use { json.decodeFromString<ReleaseDto>(it.readText()) }
            val apk = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                ?: throw UpdateException("A versão ${dto.tagName} não tem APK anexado")
            Release(
                version = dto.tagName.removePrefix("v"),
                notes = dto.body.orEmpty().trim(),
                apkUrl = apk.downloadUrl,
                apkSize = apk.size,
                digest = apk.digest,
                pageUrl = dto.htmlUrl,
            )
        } finally {
            conn.disconnect()
        }
    }

    @Serializable
    private data class ReleaseDto(
        @SerialName("tag_name") val tagName: String,
        val body: String? = null,
        @SerialName("html_url") val htmlUrl: String,
        val assets: List<AssetDto> = emptyList(),
    )

    @Serializable
    private data class AssetDto(
        val name: String,
        val size: Long,
        @SerialName("browser_download_url") val downloadUrl: String,
        val digest: String? = null,
    )

    private companion object { const val TIMEOUT_MS = 15_000 }
}

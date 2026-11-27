package com.vigilant.core.system.apps

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.net.ConnectivityManager
import android.os.Process
import android.os.storage.StorageManager
import com.vigilant.core.common.Clock
import com.vigilant.core.common.IoDispatcher
import com.vigilant.core.model.AppStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Per-app storage and network accounting. Both need usage access. */
interface AppResourceSource {
    suspend fun storage(packageName: String): AppStorage?
    suspend fun networkBytes(uid: Int, sinceMs: Long): Long?
}

@Singleton
internal class AndroidAppResourceSource @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
    private val clock: Clock,
) : AppResourceSource {

    override suspend fun storage(packageName: String): AppStorage? = withContext(io) {
        runCatching {
            val ssm = context.getSystemService(StorageStatsManager::class.java)
            val stats = ssm.queryStatsForPackage(StorageManager.UUID_DEFAULT, packageName, Process.myUserHandle())
            AppStorage(appBytes = stats.appBytes, dataBytes = stats.dataBytes - stats.cacheBytes, cacheBytes = stats.cacheBytes)
        }.getOrNull()
    }

    override suspend fun networkBytes(uid: Int, sinceMs: Long): Long? = withContext(io) {
        runCatching {
            val nsm = context.getSystemService(NetworkStatsManager::class.java)
            val now = clock.nowMs()
            listOf(ConnectivityManager.TYPE_WIFI, ConnectivityManager.TYPE_MOBILE).sumOf { type ->
                @Suppress("DEPRECATION")
                nsm.queryDetailsForUid(type, null, sinceMs, now, uid).use { it.sumBytes() }
            }
        }.getOrNull()
    }

    private fun NetworkStats.sumBytes(): Long {
        val bucket = NetworkStats.Bucket()
        var total = 0L
        while (hasNextBucket()) {
            getNextBucket(bucket)
            total += bucket.rxBytes + bucket.txBytes
        }
        return total
    }

    private inline fun <T> NetworkStats.use(block: (NetworkStats) -> T): T = try { block(this) } finally { close() }
}

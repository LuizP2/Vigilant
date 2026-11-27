package com.vigilant.core.system.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.vigilant.core.common.IoDispatcher
import com.vigilant.core.model.AppComponent
import com.vigilant.core.model.InstalledApp
import com.vigilant.core.model.StartupTrigger
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class PackageMeta(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val uid: Int,
    val versionName: String?,
    val targetSdk: Int,
    val installedAtMs: Long,
    val updatedAtMs: Long,
    val services: List<AppComponent>,
)

/** One app that registers for at least one auto-start broadcast. */
data class StartupReceivers(
    val packageName: String,
    val label: String,
    val trigger: StartupTrigger,
    val receiverCount: Int,
    val triggers: List<String>,
)

interface PackageSource {
    /** Batch: labels + system flag for many packages in a single PackageManager pass. */
    suspend fun describe(packageNames: Collection<String>): Map<String, InstalledApp>
    suspend fun meta(packageName: String): PackageMeta?
    suspend fun launchableApps(): List<InstalledApp>
    suspend fun startupReceivers(): List<StartupReceivers>
    suspend fun bootReceiverCount(packageName: String): Int
    val selfPackage: String
}

@Singleton
internal class AndroidPackageSource @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) : PackageSource {
    private val pm: PackageManager = context.packageManager
    override val selfPackage: String = context.packageName

    override suspend fun describe(packageNames: Collection<String>): Map<String, InstalledApp> = withContext(io) {
        val wanted = packageNames.toHashSet()
        // Single installed-apps scan instead of one getApplicationInfo() per package.
        installedApplications()
            .filter { it.packageName in wanted }
            .associate { it.packageName to it.toInstalledApp() }
    }

    override suspend fun meta(packageName: String): PackageMeta? = withContext(io) {
        val info = runCatching { packageInfo(packageName, PackageManager.GET_SERVICES) }.getOrNull()
            ?: return@withContext null
        val app = info.applicationInfo ?: return@withContext null
        PackageMeta(
            packageName = packageName,
            label = app.loadLabel(pm).toString(),
            isSystem = app.isSystem(),
            uid = app.uid,
            versionName = info.versionName,
            targetSdk = app.targetSdkVersion,
            installedAtMs = info.firstInstallTime,
            updatedAtMs = info.lastUpdateTime,
            services = info.services.orEmpty().map { AppComponent(it.name, it.exported) },
        )
    }

    override suspend fun launchableApps(): List<InstalledApp> = withContext(io) {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        queryActivities(launcher)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != selfPackage }
            .map { it.toInstalledApp() }
            .sortedBy { it.label.lowercase() }
    }

    override suspend fun startupReceivers(): List<StartupReceivers> = withContext(io) {
        val boot = collect(BOOT_ACTIONS).mapValues { (pkg, hits) -> hits to StartupTrigger.BOOT }
        val wake = collect(WAKE_ACTIONS).filterKeys { it !in boot }.mapValues { (_, hits) -> hits to StartupTrigger.WAKE }
        val labels = describe(boot.keys + wake.keys)
        (boot + wake).mapNotNull { (pkg, value) ->
            val app = labels[pkg] ?: return@mapNotNull null
            if (app.isSystem || pkg == selfPackage) return@mapNotNull null
            val (hits, trigger) = value
            StartupReceivers(
                packageName = pkg,
                label = app.label,
                trigger = trigger,
                receiverCount = hits.map { it.first }.distinct().size,
                triggers = hits.map { it.second }.distinct(),
            )
        }
    }

    override suspend fun bootReceiverCount(packageName: String): Int = withContext(io) {
        collect(BOOT_ACTIONS)[packageName]?.map { it.first }?.distinct()?.size ?: 0
    }

    /** package -> list of (receiver class, human trigger label). */
    private fun collect(actions: Map<String, String>): Map<String, List<Pair<String, String>>> {
        val out = HashMap<String, MutableList<Pair<String, String>>>()
        actions.forEach { (action, label) ->
            queryReceivers(Intent(action)).forEach { ri ->
                val ai = ri.activityInfo ?: return@forEach
                out.getOrPut(ai.packageName) { mutableListOf() }.add(ai.name to label)
            }
        }
        return out
    }

    private fun ApplicationInfo.toInstalledApp() =
        InstalledApp(packageName, loadLabel(pm).toString(), isSystem())

    private fun ApplicationInfo.isSystem() =
        flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

    @Suppress("DEPRECATION")
    private fun installedApplications(): List<ApplicationInfo> =
        if (Build.VERSION.SDK_INT >= 33) pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        else pm.getInstalledApplications(0)

    @Suppress("DEPRECATION")
    private fun packageInfo(pkg: String, flags: Int): PackageInfo =
        if (Build.VERSION.SDK_INT >= 33) pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(flags.toLong()))
        else pm.getPackageInfo(pkg, flags)

    @Suppress("DEPRECATION")
    private fun queryReceivers(intent: Intent) =
        if (Build.VERSION.SDK_INT >= 33) pm.queryBroadcastReceivers(intent, PackageManager.ResolveInfoFlags.of(0))
        else pm.queryBroadcastReceivers(intent, 0)

    @Suppress("DEPRECATION")
    private fun queryActivities(intent: Intent) =
        if (Build.VERSION.SDK_INT >= 33) pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        else pm.queryIntentActivities(intent, 0)

    private companion object {
        val BOOT_ACTIONS = mapOf(
            Intent.ACTION_BOOT_COMPLETED to "Ao ligar",
            Intent.ACTION_LOCKED_BOOT_COMPLETED to "Ao ligar (bloqueado)",
            "android.intent.action.QUICKBOOT_POWERON" to "Ao ligar (rápido)",
        )
        val WAKE_ACTIONS = mapOf(
            "android.net.conn.CONNECTIVITY_CHANGE" to "Rede conectada",
            "android.net.wifi.STATE_CHANGE" to "Wi-Fi conectado",
            Intent.ACTION_POWER_CONNECTED to "Carregador conectado",
            Intent.ACTION_POWER_DISCONNECTED to "Carregador desconectado",
            Intent.ACTION_USER_PRESENT to "Desbloqueio da tela",
            "android.location.PROVIDERS_CHANGED" to "Localização alterada",
        )
    }
}

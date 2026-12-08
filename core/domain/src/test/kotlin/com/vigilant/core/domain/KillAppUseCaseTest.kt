package com.vigilant.core.domain

import androidx.paging.PagingData
import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.ProcessRepository
import com.vigilant.core.data.repository.ProcessSummary
import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.model.AppProcess
import com.vigilant.core.model.AppRule
import com.vigilant.core.model.InstalledApp
import com.vigilant.core.model.KillMode
import com.vigilant.core.model.KillResult
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.model.ProcessFilter
import com.vigilant.core.model.ProcessSort
import com.vigilant.core.system.apps.PackageMeta
import com.vigilant.core.system.apps.PackageSource
import com.vigilant.core.system.apps.StartupReceivers
import com.vigilant.core.system.apps.UsageRecord
import com.vigilant.core.system.apps.UsageSource
import com.vigilant.core.model.UsageBucket
import com.vigilant.core.system.control.PrivilegedController
import com.vigilant.core.system.control.ProcessController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class KillAppUseCaseTest {
    private val killed = mutableListOf<String>()
    private val marked = mutableListOf<String>()

    private val controller = object : ProcessController {
        override fun killBackground(packageName: String) = killed.add(packageName)
    }
    private val noPrivilege = object : PrivilegedController {
        override fun status() = PrivilegeStatus.UNAVAILABLE
        override val statusChanges = kotlinx.coroutines.flow.flowOf(PrivilegeStatus.UNAVAILABLE)
        override fun requestAccess() = Unit
        override suspend fun stopService(packageName: String, className: String) = false
        override suspend fun forceStop(packageName: String) = false
        override suspend fun setBackgroundRestricted(packageName: String, restricted: Boolean) = false
        override suspend fun forceDeepIdle() = false
        override suspend fun processStats() = emptyMap<String, com.vigilant.core.model.ProcessStat>()
        override suspend fun tweaks(): com.vigilant.core.model.SystemTweaksState? = null
        override suspend fun setAnimationScale(scale: Float) = false
        override suspend fun setCachedAppsFreezer(enabled: Boolean) = false
        override suspend fun setBatterySaver(enabled: Boolean) = false
        override suspend fun privateDns(): com.vigilant.core.model.PrivateDns? = null
        override suspend fun setPrivateDns(dns: com.vigilant.core.model.PrivateDns) = false
    }
    private fun rules(neverKill: Set<String>) = object : RuleRepository {
        override fun observe(packageName: String) = flowOf(AppRule(packageName, neverKill = packageName in neverKill))
        override fun neverKill(): Flow<PagingData<InstalledApp>> = emptyFlow()
        override suspend fun setNeverKill(packageName: String, label: String, value: Boolean) = Unit
        override suspend fun setRestricted(packageName: String, label: String, value: Boolean) = Unit
        override suspend fun setStartupBlocked(packageName: String, label: String, value: Boolean) = Unit
        override suspend fun blockStartup(apps: Map<String, String>) = Unit
        override suspend fun startupBlocked() = emptyList<String>()
        override suspend fun restricted() = emptyList<String>()
    }
    private val processes = object : ProcessRepository {
        override fun paged(filter: ProcessFilter, sort: ProcessSort): Flow<PagingData<AppProcess>> = emptyFlow()
        override val summary: Flow<ProcessSummary> = emptyFlow()
        override fun hasUsageAccess() = true
        override suspend fun refresh(withStats: Boolean) = Unit
        override suspend fun markKilled(packageName: String) { marked += packageName }
        override suspend fun killableBackground(keep: Int) = emptyList<String>()
        override suspend fun idleBackground(idleMinutes: Int, exclude: Collection<String>) = emptyList<String>()
        override fun countIdleBackground(idleMinutes: Int): Flow<Int> = emptyFlow()
    }
    private val packages = object : PackageSource {
        override suspend fun describe(packageNames: Collection<String>) = emptyMap<String, InstalledApp>()
        override suspend fun meta(packageName: String): PackageMeta? = null
        override suspend fun launchableApps() = emptyList<InstalledApp>()
        override suspend fun startupReceivers() = emptyList<StartupReceivers>()
        override suspend fun bootReceiverCount(packageName: String) = 0
        override val selfPackage = "com.vigilant"
    }

    private var onScreen: String? = null
    private val usage = object : UsageSource {
        override fun hasAccess() = true
        override suspend fun recentApps(windowMs: Long) = emptyList<UsageRecord>()
        override suspend fun dailyUsage(packageName: String, days: Int) = emptyList<UsageBucket>()
        override suspend fun foregroundPackage() = onScreen
    }

    private fun useCase(neverKill: Set<String> = emptySet()) =
        KillAppUseCase(controller, noPrivilege, rules(neverKill), processes, packages, usage)

    @Test fun killsAndHidesUnprotectedApp() = runTest {
        assertThat(useCase()("com.app")).isEqualTo(KillResult.Killed("com.app"))
        assertThat(killed).containsExactly("com.app")
        assertThat(marked).containsExactly("com.app")
    }

    @Test fun neverKillsExceptionsOrItself() = runTest {
        assertThat(useCase(setOf("com.wa"))("com.wa")).isInstanceOf(KillResult.Protected::class.java)
        assertThat(useCase()("com.vigilant")).isInstanceOf(KillResult.Protected::class.java)
        assertThat(killed).isEmpty()
    }

    @Test fun neverKillsTheAppOnScreen() = runTest {
        // A stale snapshot may still list the app in use as background; the live check wins.
        onScreen = "com.game"
        assertThat(useCase()("com.game")).isInstanceOf(KillResult.Protected::class.java)
        assertThat(killed).isEmpty()
        assertThat(marked).isEmpty()
    }

    @Test fun servicesOnlyNeedsPrivilege() = runTest {
        assertThat(useCase()("com.app", KillMode.SERVICES_ONLY)).isInstanceOf(KillResult.Unsupported::class.java)
        assertThat(killed).isEmpty()
    }
}

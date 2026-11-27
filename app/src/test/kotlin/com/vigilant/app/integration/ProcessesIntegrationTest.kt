package com.vigilant.app.integration

import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.ProcessRepository
import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.domain.KillAppUseCase
import com.vigilant.core.model.AppKind
import com.vigilant.core.model.KillResult
import com.vigilant.core.model.ProcessFilter
import com.vigilant.core.model.ProcessSort
import com.vigilant.core.testing.FakePackageSource
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class ProcessesIntegrationTest : IntegrationTest() {
    @Inject lateinit var processes: ProcessRepository
    @Inject lateinit var rules: RuleRepository
    @Inject lateinit var kill: KillAppUseCase
    @Inject lateinit var packages: FakePackageSource

    private suspend fun list(filter: ProcessFilter = ProcessFilter.ALL, sort: ProcessSort = ProcessSort.RECENT) =
        processes.paged(filter, sort).asSnapshot()

    @Test fun refreshStoresRecentAppsWithForegroundFirst() = runTest {
        installTypicalPhone()
        processes.refresh()

        val all = list()
        assertThat(all.map { it.label }).containsExactly(
            "Chrome", "Google Play Services", "WhatsApp", "Spotify", "Instagram", "TikTok",
        ).inOrder()
        assertThat(all.first().kind).isEqualTo(AppKind.FOREGROUND)
        // Stale (8 h) apps and Vigilant itself are left out.
        assertThat(all.map { it.packageName }).containsNoneOf("com.old.app", "com.vigilant")
        assertThat(processes.summary.first().total).isEqualTo(6)
    }

    @Test fun labelsAreResolvedInOneBatchPerRefresh() = runTest {
        installTypicalPhone()
        processes.refresh()
        processes.refresh()
        assertThat(packages.describeCalls).isEqualTo(2)
    }

    @Test fun filtersAndUsageSortRunInSql() = runTest {
        installTypicalPhone()
        processes.refresh()

        assertThat(list(ProcessFilter.SYSTEM).map { it.label }).containsExactly("Google Play Services")
        assertThat(list(ProcessFilter.BACKGROUND).map { it.label })
            .containsExactly("WhatsApp", "Spotify", "Instagram", "TikTok").inOrder()
        assertThat(list(sort = ProcessSort.USAGE_TODAY).drop(1).first().label).isEqualTo("Instagram")
    }

    @Test fun rulesAreJoinedIntoTheList() = runTest {
        installTypicalPhone()
        processes.refresh()
        rules.setNeverKill("com.whatsapp", "WhatsApp", true)

        val wa = list().single { it.packageName == "com.whatsapp" }
        assertThat(wa.rule.neverKill).isTrue()
        assertThat(wa.canKill).isFalse()
    }

    @Test fun killedAppDisappearsUntilUsedAgain() = runTest {
        installTypicalPhone()
        processes.refresh()

        assertThat(kill("com.instagram.android")).isEqualTo(KillResult.Killed("com.instagram.android"))
        assertThat(device.killed).containsExactly("com.instagram.android")
        assertThat(list().map { it.label }).doesNotContain("Instagram")

        // Simulates the system still reporting the old usage: must stay hidden.
        device.install(device.apps.getValue("com.instagram.android").copy(lastUsedAgoMin = 12))
        processes.refresh()
        assertThat(list().map { it.label }).doesNotContain("Instagram")

        // Opened again after the kill: back in the list.
        clock.advanceMinutes(1)
        device.install(device.apps.getValue("com.instagram.android").copy(lastUsedAgoMin = 0))
        processes.refresh()
        assertThat(list().map { it.label }).contains("Instagram")
    }

    @Test fun protectedAppsAreNeverKilled() = runTest {
        installTypicalPhone()
        processes.refresh()
        rules.setNeverKill("com.whatsapp", "WhatsApp", true)

        assertThat(kill("com.whatsapp")).isInstanceOf(KillResult.Protected::class.java)
        assertThat(kill("com.vigilant")).isInstanceOf(KillResult.Protected::class.java)
        assertThat(device.killed).isEmpty()
    }

    @Test fun withoutUsageAccessTheListIsEmpty() = runTest {
        installTypicalPhone()
        device.usageAccess = false
        processes.refresh()
        assertThat(processes.hasUsageAccess()).isFalse()
        assertThat(list()).isEmpty()
    }
}

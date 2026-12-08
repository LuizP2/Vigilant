package com.vigilant.core.testing

import android.content.Context
import androidx.room.Room
import com.vigilant.core.common.Clock
import com.vigilant.core.common.ClockModule
import com.vigilant.core.database.DatabaseModule
import com.vigilant.core.database.VigilantDatabase
import com.vigilant.core.system.SystemModule
import com.vigilant.core.system.apps.AppResourceSource
import com.vigilant.core.system.apps.PackageSource
import com.vigilant.core.system.apps.UsageSource
import com.vigilant.core.system.control.AppLauncher
import com.vigilant.core.system.control.FocusController
import com.vigilant.core.system.control.PermissionSource
import com.vigilant.core.system.control.PrivilegedController
import com.vigilant.core.system.control.ProcessController
import com.vigilant.core.system.metrics.DeviceMetricsSource
import com.vigilant.core.update.Release
import com.vigilant.core.update.ReleaseSource
import com.vigilant.core.update.UpdateException
import com.vigilant.core.update.UpdateModule
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Inject
import javax.inject.Singleton

/** Manually advanced clock, starts at a fixed instant. */
@Singleton
class TestClock @Inject constructor() : Clock {
    var now = 1_800_000_000_000L
    override fun nowMs() = now
    fun advanceMinutes(minutes: Long) { now += minutes * 60_000 }
}

@Singleton
class FakeReleaseSource @Inject constructor() : ReleaseSource {
    var release: Release? = null
    var error: String? = null
    override suspend fun latest(): Release = error?.let { throw UpdateException(it) } ?: release ?: throw UpdateException("sem release")
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [SystemModule::class])
abstract class FakeSystemModule {
    @Binds abstract fun metrics(f: FakeDeviceMetricsSource): DeviceMetricsSource
    @Binds abstract fun usage(f: FakeUsageSource): UsageSource
    @Binds abstract fun packages(f: FakePackageSource): PackageSource
    @Binds abstract fun resources(f: FakeAppResourceSource): AppResourceSource
    @Binds abstract fun process(f: FakeProcessController): ProcessController
    /** The real controller: only the shell underneath is fake. */
    @Binds abstract fun privileged(real: com.vigilant.core.system.privileged.ShellPrivilegedController): PrivilegedController
    @Binds abstract fun permissions(f: FakePermissionSource): PermissionSource
    @Binds abstract fun focus(f: FakeFocusController): FocusController
    @Binds abstract fun launcher(f: FakeAppLauncher): AppLauncher
    @Binds abstract fun sync(f: FakeSyncController): com.vigilant.core.system.control.SyncController
    @Binds abstract fun self(f: FakeSelfUsageSource): com.vigilant.core.system.self.SelfUsageSource
    @Binds abstract fun power(f: FakePowerModeSource): com.vigilant.core.system.control.PowerModeSource
    @Binds abstract fun storage(f: FakeStorageAccess): com.vigilant.core.system.storage.StorageAccess
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [com.vigilant.core.system.privileged.ShellModule::class])
abstract class FakeShellModule {
    @Binds abstract fun shell(f: FakeShell): com.vigilant.core.system.privileged.ShellExecutor
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [UpdateModule::class])
abstract class FakeUpdateModule {
    @Binds abstract fun source(f: FakeReleaseSource): ReleaseSource
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [ClockModule::class])
abstract class TestClockModule {
    @Binds abstract fun clock(c: TestClock): Clock
}

/** Real Room schema and DAOs, in memory. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object InMemoryDatabaseModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): VigilantDatabase =
        Room.inMemoryDatabaseBuilder(context, VigilantDatabase::class.java).allowMainThreadQueries().build()

    @Provides fun appSnapshotDao(db: VigilantDatabase) = db.appSnapshotDao()
    @Provides fun appRuleDao(db: VigilantDatabase) = db.appRuleDao()
    @Provides fun startupDao(db: VigilantDatabase) = db.startupDao()
    @Provides fun metricSampleDao(db: VigilantDatabase) = db.metricSampleDao()
    @Provides fun presetDao(db: VigilantDatabase) = db.presetDao()
    @Provides fun storageDao(db: VigilantDatabase) = db.storageDao()
    @Provides fun appUsageStatDao(db: VigilantDatabase) = db.appUsageStatDao()
}

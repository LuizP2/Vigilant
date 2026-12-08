package com.vigilant.core.system

import com.vigilant.core.system.apps.AndroidAppResourceSource
import com.vigilant.core.system.apps.AndroidPackageSource
import com.vigilant.core.system.apps.AndroidUsageSource
import com.vigilant.core.system.apps.AppResourceSource
import com.vigilant.core.system.apps.PackageSource
import com.vigilant.core.system.apps.UsageSource
import com.vigilant.core.system.control.AndroidPermissionSource
import com.vigilant.core.system.control.AndroidAppLauncher
import com.vigilant.core.system.control.AndroidFocusController
import com.vigilant.core.system.control.AppLauncher
import com.vigilant.core.system.control.FocusController
import com.vigilant.core.system.control.AndroidProcessController
import com.vigilant.core.system.control.PermissionSource
import com.vigilant.core.system.control.PrivilegedController
import com.vigilant.core.system.control.ProcessController
import com.vigilant.core.system.privileged.ShellPrivilegedController
import com.vigilant.core.system.metrics.AndroidDeviceMetricsSource
import com.vigilant.core.system.metrics.DeviceMetricsSource
import dagger.Binds
import com.vigilant.core.system.storage.AndroidStorageAccess
import com.vigilant.core.system.storage.StorageAccess
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
/** Public so tests can replace it with @TestInstallIn; bindings stay internal. */
abstract class SystemModule {
    @Binds internal abstract fun metrics(impl: AndroidDeviceMetricsSource): DeviceMetricsSource
    @Binds internal abstract fun usage(impl: AndroidUsageSource): UsageSource
    @Binds internal abstract fun packages(impl: AndroidPackageSource): PackageSource
    @Binds internal abstract fun resources(impl: AndroidAppResourceSource): AppResourceSource
    @Binds internal abstract fun process(impl: AndroidProcessController): ProcessController
    @Binds internal abstract fun privileged(impl: ShellPrivilegedController): PrivilegedController
    @Binds internal abstract fun permissions(impl: AndroidPermissionSource): PermissionSource
    @Binds internal abstract fun focus(impl: AndroidFocusController): FocusController
    @Binds internal abstract fun sync(impl: com.vigilant.core.system.control.AndroidSyncController): com.vigilant.core.system.control.SyncController
    @Binds internal abstract fun storage(impl: AndroidStorageAccess): StorageAccess
    @Binds internal abstract fun launcher(impl: AndroidAppLauncher): AppLauncher
    @Binds internal abstract fun self(impl: com.vigilant.core.system.self.AndroidSelfUsageSource): com.vigilant.core.system.self.SelfUsageSource
    @Binds internal abstract fun power(impl: com.vigilant.core.system.control.AndroidPowerModeSource): com.vigilant.core.system.control.PowerModeSource
}

package com.vigilant.core.data

import com.vigilant.core.data.repository.AppRepository
import com.vigilant.core.data.repository.DefaultAppRepository
import com.vigilant.core.data.repository.DefaultMetricsRepository
import com.vigilant.core.data.repository.DefaultProcessRepository
import com.vigilant.core.data.repository.DefaultPresetRepository
import com.vigilant.core.data.repository.PresetRepository
import com.vigilant.core.data.repository.DefaultStorageRepository
import com.vigilant.core.data.repository.StorageRepository
import com.vigilant.core.data.repository.DefaultRuleRepository
import com.vigilant.core.data.repository.DefaultSettingsRepository
import com.vigilant.core.data.repository.DefaultStartupRepository
import com.vigilant.core.data.repository.MetricsRepository
import com.vigilant.core.data.repository.ProcessRepository
import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.data.repository.StartupRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {
    @Binds abstract fun metrics(impl: DefaultMetricsRepository): MetricsRepository
    @Binds abstract fun processes(impl: DefaultProcessRepository): ProcessRepository
    @Binds abstract fun rules(impl: DefaultRuleRepository): RuleRepository
    @Binds abstract fun startup(impl: DefaultStartupRepository): StartupRepository
    @Binds abstract fun apps(impl: DefaultAppRepository): AppRepository
    @Binds abstract fun settings(impl: DefaultSettingsRepository): SettingsRepository
    @Binds abstract fun presets(impl: DefaultPresetRepository): PresetRepository
    @Binds abstract fun storage(impl: DefaultStorageRepository): StorageRepository
    @Binds abstract fun dnsBackup(impl: com.vigilant.core.data.repository.DefaultDnsBackupRepository): com.vigilant.core.data.repository.DnsBackupRepository
    @Binds abstract fun consumption(impl: com.vigilant.core.data.repository.DefaultConsumptionRepository): com.vigilant.core.data.repository.ConsumptionRepository
}

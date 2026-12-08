package com.vigilant.core.data.repository

import com.vigilant.core.datastore.DnsBackupDataSource
import com.vigilant.core.model.PrivateDns
import javax.inject.Inject
import javax.inject.Singleton

/** The Private DNS to restore on "Reverter". Survives restarts and app updates. */
interface DnsBackupRepository {
    suspend fun get(): PrivateDns?
    suspend fun set(dns: PrivateDns?)
}

@Singleton
internal class DefaultDnsBackupRepository @Inject constructor(private val source: DnsBackupDataSource) : DnsBackupRepository {
    override suspend fun get() = source.get()
    override suspend fun set(dns: PrivateDns?) = source.set(dns)
}

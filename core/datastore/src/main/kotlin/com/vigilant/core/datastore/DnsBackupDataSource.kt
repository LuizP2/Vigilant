package com.vigilant.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.vigilant.core.model.PrivateDns
import com.vigilant.core.model.PrivateDnsMode
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** The Private DNS the phone had before Vigilant first changed it: what "Reverter" restores. */
@Singleton
class DnsBackupDataSource @Inject constructor(
    @SettingsStore private val store: DataStore<Preferences>,
) {
    suspend fun get(): PrivateDns? {
        val raw = store.data.first()[KEY] ?: return null
        val mode = PrivateDnsMode.entries.firstOrNull { it.name == raw.substringBefore('|') } ?: return null
        return PrivateDns(mode, raw.substringAfter('|', "").ifEmpty { null })
    }

    suspend fun set(dns: PrivateDns?) {
        store.edit { prefs ->
            if (dns == null) prefs.remove(KEY) else prefs[KEY] = dns.mode.name + "|" + dns.hostname.orEmpty()
        }
    }

    private companion object { val KEY = stringPreferencesKey("private_dns_backup_v1") }
}

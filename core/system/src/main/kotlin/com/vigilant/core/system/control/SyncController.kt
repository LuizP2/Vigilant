package com.vigilant.core.system.control

import android.content.ContentResolver
import javax.inject.Inject
import javax.inject.Singleton

/** Port: the account "auto-sync" master switch (Gmail, Drive, backups…). Normal permissions only. */
interface SyncController {
    fun isMasterSyncOn(): Boolean
    fun setMasterSyncEnabled(enabled: Boolean)
}

@Singleton
internal class AndroidSyncController @Inject constructor() : SyncController {
    override fun isMasterSyncOn() = ContentResolver.getMasterSyncAutomatically()
    override fun setMasterSyncEnabled(enabled: Boolean) = ContentResolver.setMasterSyncAutomatically(enabled)
}

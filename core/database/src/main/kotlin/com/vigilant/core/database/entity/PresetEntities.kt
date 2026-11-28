package com.vigilant.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.vigilant.core.model.BackgroundLimit
import com.vigilant.core.model.InstalledApp
import com.vigilant.core.model.LaunchTarget
import com.vigilant.core.model.Preset
import com.vigilant.core.model.PresetIcon
import com.vigilant.core.model.UsageProfile

@Entity(tableName = "preset", indices = [Index("sort_order")])
data class PresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: PresetIcon,
    @ColumnInfo(name = "built_in") val builtIn: Boolean,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "clean_background") val cleanBackground: Boolean,
    @ColumnInfo(name = "idle_minutes") val idleMinutes: Int,
    val profile: UsageProfile?,
    @ColumnInfo(name = "background_limit") val backgroundLimit: BackgroundLimit?,
    @ColumnInfo(name = "floating_monitor") val floatingMonitor: Boolean?,
    @ColumnInfo(name = "do_not_disturb") val doNotDisturb: Boolean?,
    /** null = nothing, [CAMERA] = default camera, otherwise a package name. */
    @ColumnInfo(name = "launch_target") val launchTarget: String?,
    @ColumnInfo(name = "launch_label") val launchLabel: String?,
    @ColumnInfo(name = "pause_sync", defaultValue = "0") val pauseSync: Boolean = false,
    @ColumnInfo(name = "animation_scale") val animationScale: Float? = null,
    @ColumnInfo(name = "battery_saver", defaultValue = "0") val batterySaver: Boolean = false,
) {
    companion object {
        const val CAMERA = "@camera"

        fun from(p: Preset, sortOrder: Int) = PresetEntity(
            id = p.id, name = p.name.trim(), icon = p.icon, builtIn = p.builtIn, sortOrder = sortOrder,
            cleanBackground = p.cleanBackground, idleMinutes = p.idleMinutes, profile = p.profile,
            backgroundLimit = p.backgroundLimit, floatingMonitor = p.floatingMonitor, doNotDisturb = p.doNotDisturb,
            launchTarget = when (val l = p.launch) { null -> null; LaunchTarget.Camera -> CAMERA; is LaunchTarget.App -> l.packageName },
            launchLabel = (p.launch as? LaunchTarget.App)?.label,
            pauseSync = p.pauseSync,
            animationScale = p.animationScale,
            batterySaver = p.batterySaver,
        )
    }
}

@Entity(
    tableName = "preset_keep_app",
    primaryKeys = ["preset_id", "package_name"],
    foreignKeys = [ForeignKey(entity = PresetEntity::class, parentColumns = ["id"], childColumns = ["preset_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("preset_id")],
)
data class PresetKeepAppEntity(
    @ColumnInfo(name = "preset_id") val presetId: Long,
    @ColumnInfo(name = "package_name") val packageName: String,
    val label: String,
)

/** List row: preset columns + keep-list size from one grouped JOIN. */
data class PresetRow(
    val id: Long,
    val name: String,
    val icon: PresetIcon,
    @ColumnInfo(name = "built_in") val builtIn: Boolean,
    @ColumnInfo(name = "clean_background") val cleanBackground: Boolean,
    @ColumnInfo(name = "idle_minutes") val idleMinutes: Int,
    val profile: UsageProfile?,
    @ColumnInfo(name = "background_limit") val backgroundLimit: BackgroundLimit?,
    @ColumnInfo(name = "floating_monitor") val floatingMonitor: Boolean?,
    @ColumnInfo(name = "do_not_disturb") val doNotDisturb: Boolean?,
    @ColumnInfo(name = "launch_target") val launchTarget: String?,
    @ColumnInfo(name = "launch_label") val launchLabel: String?,
    @ColumnInfo(name = "keep_count") val keepCount: Int,
    @ColumnInfo(name = "pause_sync") val pauseSync: Boolean,
    @ColumnInfo(name = "animation_scale") val animationScale: Float?,
    @ColumnInfo(name = "trigger_count") val triggerCount: Int,
    @ColumnInfo(name = "battery_saver") val batterySaver: Boolean = false,
) {
    fun toModel(keep: List<InstalledApp> = emptyList(), triggers: List<InstalledApp>? = null) = Preset(
        id = id, name = name, icon = icon, builtIn = builtIn, cleanBackground = cleanBackground,
        idleMinutes = idleMinutes, profile = profile, backgroundLimit = backgroundLimit,
        floatingMonitor = floatingMonitor, doNotDisturb = doNotDisturb,
        launch = when (launchTarget) {
            null -> null
            PresetEntity.CAMERA -> LaunchTarget.Camera
            else -> LaunchTarget.App(launchTarget, launchLabel ?: launchTarget)
        },
        keepApps = keep,
        keepCount = if (keep.isEmpty()) keepCount else keep.size,
        triggerApps = triggers.orEmpty(),
        triggerCount = triggers?.size ?: triggerCount,
        pauseSync = pauseSync,
        animationScale = animationScale,
        batterySaver = batterySaver,
    )
}

/** App that turns a preset on when opened. An app belongs to one preset only (unique package). */
@Entity(
    tableName = "preset_trigger_app",
    foreignKeys = [ForeignKey(entity = PresetEntity::class, parentColumns = ["id"], childColumns = ["preset_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("preset_id")],
)
data class PresetTriggerAppEntity(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "preset_id") val presetId: Long,
    val label: String,
)

package com.vigilant.core.model

enum class StartupTrigger { BOOT, WAKE }

enum class Impact { LOW, MEDIUM, HIGH;
    companion object {
        /**
         * Heuristic: more receivers / more distinct wake-up triggers = higher cost on boot.
         */
        fun estimate(receiverCount: Int, distinctTriggers: Int): Impact {
            val score = receiverCount + distinctTriggers * 2
            return when {
                score >= 7 -> HIGH
                score >= 4 -> MEDIUM
                else -> LOW
            }
        }
    }
}

data class StartupEntry(
    val packageName: String,
    val label: String,
    val trigger: StartupTrigger,
    val triggerSummary: String,
    val receiverCount: Int,
    val impact: Impact,
    val blocked: Boolean,
) {
    val enabled: Boolean get() = !blocked
}

data class StartupSummary(
    val total: Int,
    val enabled: Int,
    val highImpactEnabled: Int,
)

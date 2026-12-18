package com.ivantorbey.ecran.domain

/** Phone battery, as shown in the footer. */
data class BatteryState(
    /** 0..100 */
    val percent: Int,
    val charging: Boolean,
) {
    /** Low and not plugged in: shown in red. */
    val isLow: Boolean get() = !charging && percent <= LOW_PERCENT

    companion object {
        const val LOW_PERCENT = 20

        /**
         * Builds the state from the extras of Android's ACTION_BATTERY_CHANGED broadcast
         * (level / scale, plugged). Returns null when the values are missing or invalid.
         */
        fun fromBroadcast(level: Int, scale: Int, plugged: Int): BatteryState? {
            if (level < 0 || scale <= 0) return null
            val percent = Math.round(level * 100f / scale).coerceIn(0, 100)
            return BatteryState(percent, charging = plugged > 0)
        }
    }
}

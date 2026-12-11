package dev.dfd.xenolith.core

/**
 * What the HUD can show beside the frame rate, each switched on or off by the player in the
 * in-game menu. The frame rate itself is always there.
 */
enum class HudMetric(val label: String) {
    /** The last frame's time beside the frame rate ("60 · 16.7 ms"). */
    FRAME_TIME("Frame time"),
    HOST_SUBMISSIONS("Vulkan submissions"), CPU("CPU"), GPU("GPU"), RAM("RAM"),
    BATTERY_TEMPERATURE("Battery temperature"), SOC_TEMPERATURE("SoC temperature"),
    /** Watts from the battery, or charging ([BatteryReadout]). */
    POWER("Power"),
    /** The battery's charge level. */
    BATTERY_LEVEL("Battery charge"),
    /** How long the battery lasts at the current draw, or how long until it is full. */
    BATTERY_TIME("Battery time"),
    /** 15g: what KGSL (the Adreno driver) has allocated, for every app ([KgslMemory]). */
    GPU_MEMORY("GPU memory"),
    /** Bluetooth / USB controller battery percentage on Android 12+ ([InputDevice.getBatteryState]). */
    CONTROLLER_BATTERY("Controller battery"),
    ;

    companion object {
        /**
         * What the HUD shows until the player chooses: how the game runs (frame time) and what is
         * holding it back (CPU, GPU, heat). Memory, battery and the rest are one tap away in the menu.
         */
        val DEFAULT: Set<HudMetric> = setOf(FRAME_TIME, CPU, GPU, SOC_TEMPERATURE)

        /**
         * The player's rows from the names saved in the preferences ([saved], null when nothing was
         * ever chosen: [DEFAULT]). Rows that were split out of another after a set was saved are
         * added once, so nothing the player was seeing goes away: the power row became power, charge
         * and battery time ([powerSplit] false: saved before that), and the frame time used to be a
         * part of the FPS row ([frameTimeSplit] false).
         */
        fun restore(saved: Set<String>?, powerSplit: Boolean, frameTimeSplit: Boolean): Set<HudMetric> {
            if (saved == null) return DEFAULT
            var names: Set<String> = saved
            if (!powerSplit && POWER.name in names) names = names + setOf(BATTERY_LEVEL.name, BATTERY_TIME.name)
            if (!frameTimeSplit) names = names + FRAME_TIME.name
            return entries.filter { it.name in names }.toSet()
        }
    }
}

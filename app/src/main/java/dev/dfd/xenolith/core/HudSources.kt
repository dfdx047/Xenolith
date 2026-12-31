// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.xenolith.core

import java.io.File
import java.util.Locale

/**
 * Where the HUD's hardware figures come from, and the rules that keep a wrong one off the screen:
 * a figure with no trustworthy source on a phone is left out (null), never guessed. The choosing
 * and parsing are pure and tested on the JVM; the readers only open the files.
 */

/** The phone's sources, looked for once per game process and shared by the HUD and the in-game menu. */
object HudSources {
    val thermometer = SocThermometer()
    val gpuLoad = GpuLoadReader()
    val gpuMemory = GpuMemoryReader()

    /**
     * The rows this phone can never fill, which the menu does not offer. Looks for the sources
     * (files are read): call it off the main thread. [sdk]: Build.VERSION.SDK_INT.
     */
    fun missing(sdk: Int): Set<HudMetric> = missing(gpuLoad.available, gpuMemory.available, thermometer.read() != null, sdk)

    internal fun missing(gpuLoad: Boolean, gpuMemory: Boolean, socTemperature: Boolean, sdk: Int): Set<HudMetric> = buildSet {
        if (!gpuLoad) add(HudMetric.GPU)
        if (!gpuMemory) add(HudMetric.GPU_MEMORY)
        if (!socTemperature) add(HudMetric.SOC_TEMPERATURE)
        // A controller's battery is only reported from Android 12 on (InputDevice.getBatteryState).
        if (sdk < 31) add(HudMetric.CONTROLLER_BATTERY)
    }
}

/**
 * Which of the kernel's thermal zones say how hot the SoC is. The zones' names differ by vendor
 * ("cpu-1-3-usr" and "gpu-usr" on Qualcomm, "cpu-big-core1" and "soc_max" on MediaTek, "BIG" and
 * "G3D" on Exynos/Tensor), and some names mislead: Qualcomm's zone called exactly "soc" is the
 * battery's state of charge in percent, not a temperature (a full battery read as "100 °C").
 */
object ThermalZones {
    /**
     * The zones to read, as indices into [types]; the HUD shows the hottest of them. The CPU and
     * GPU sensors on the die when the kernel names them; otherwise a zone for the SoC as a whole;
     * none when nothing says what it measures.
     */
    fun socZones(types: List<String>): List<Int> {
        val named = types.map { it.trim().lowercase(Locale.ROOT) }
        val usable = named.indices.filter { i -> named[i].isNotEmpty() && NOT_A_SOC_TEMPERATURE.none { it in named[i] } && named[i] != "soc" }
        val die = usable.filter { i -> "cpu" in named[i] || "gpu" in named[i] || named[i] in EXYNOS_DIE }
        if (die.isNotEmpty()) {
            // Qualcomm mirrors each sensor as "-step" and "-lowf" zones (other polling, same sensor).
            val real = die.filter { i -> MIRRORS.none { named[i].endsWith(it) } }
            return real.ifEmpty { die }
        }
        return usable.filter { i -> "soc" in named[i] || "tsens" in named[i] }
    }

    /**
     * Degrees Celsius from a zone's "temp" (millidegrees on almost every kernel, whole degrees on a
     * few); null for what a running SoC cannot be (a disconnected sensor's -40, a stuck 0).
     */
    fun celsius(raw: String?): Float? {
        val value = raw?.trim()?.toFloatOrNull() ?: return null
        val degrees = if (value >= 1000f || value <= -1000f) value / 1000f else value
        return degrees.takeIf { it in 10f..125f }
    }

    /** Battery, charger and limit zones whose names also hold "cpu", "gpu" or "soc". */
    private val NOT_A_SOC_TEMPERATURE = listOf("bcl", "socd", "batt", "ibat", "vbat", "lmh")
    private val EXYNOS_DIE = setOf("big", "mid", "little", "g3d")
    private val MIRRORS = listOf("-step", "-lowf")
}

/** The SoC's temperature: its zones are chosen once ([ThermalZones.socZones]), then only read. */
class SocThermometer(private val root: File = File("/sys/class/thermal")) {
    private val zones: List<File> by lazy {
        runCatching {
            val all = root.listFiles { f -> f.name.startsWith("thermal_zone") }.orEmpty()
                .sortedBy { it.name.removePrefix("thermal_zone").toIntOrNull() ?: Int.MAX_VALUE }
            val types = all.map { runCatching { File(it, "type").readText() }.getOrDefault("") }
            ThermalZones.socZones(types).map { File(all[it], "temp") }
        }.getOrDefault(emptyList())
    }

    /** The hottest of the SoC's sensors now; null where the phone lets no app read them. */
    fun read(): Float? = zones.mapNotNull { zone -> ThermalZones.celsius(runCatching { zone.readText() }.getOrNull()) }.maxOrNull()
}

/** GPU load as the drivers publish it in sysfs. Android has no API for it, and many phones let no app read these files. */
object GpuLoad {
    /**
     * A percent file's text: "37", "37 %", "37.5", or MediaTek's "37 0 63" (loading, blocked,
     * idle), whose first number is the load. Null when it is not a number.
     */
    fun percent(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val value = FIRST_NUMBER.find(raw.trim())?.groupValues?.get(1)?.toFloatOrNull() ?: return null
        if (!value.isFinite() || value < 0f) return null
        return Math.round(value.coerceIn(0f, 100f))
    }

    /**
     * KGSL's "gpubusy": the microseconds the GPU was busy and the length of the driver's last
     * window (about a second), "busy total". Not running counters: each read is already one
     * window's share, so nothing is subtracted between reads. "0 0" is an idle (powered down) GPU.
     */
    fun kgslBusy(raw: String?): Int? {
        val values = raw?.trim()?.split(SPACES).orEmpty()
        if (values.size < 2) return null
        val busy = values[0].toLongOrNull() ?: return null
        val total = values[1].toLongOrNull() ?: return null
        if (busy < 0L || total < 0L) return null
        if (total == 0L) return 0
        return Math.round(busy.coerceAtMost(total) * 100f / total)
    }

    private val FIRST_NUMBER = Regex("(\\d+(?:\\.\\d+)?)")
    private val SPACES = Regex("\\s+")
}

/** Reads the GPU's load: the file is looked for once (never again when there is none), then only read. */
class GpuLoadReader {
    private class Source(val file: File, val parse: (String?) -> Int?)

    private val source: Source? by lazy { runCatching { find() }.getOrNull() }

    /** Whether this phone publishes a GPU load an app may read. */
    val available: Boolean get() = source != null

    /** Percent of the last window; null where the phone publishes none an app may read. */
    fun read(): Int? = source?.let { s -> s.parse(runCatching { s.file.readText() }.getOrNull()) }

    private fun find(): Source? {
        fun readable(file: File) = file.isFile && file.canRead()
        // A file that is there but does not hold a number is no source.
        fun percentFile(file: File) = Source(file, GpuLoad::percent).takeIf { readable(file) && GpuLoad.percent(runCatching { file.readText() }.getOrNull()) != null }
        PERCENT_FILES.forEach { path -> percentFile(File(path))?.let { return it } }
        File("/sys/class/devfreq").listFiles()?.forEach { node ->
            val name = node.name.lowercase(Locale.ROOT)
            if (DEVFREQ_GPU.any { it in name }) DEVFREQ_LOAD.forEach { leaf -> percentFile(File(node, leaf))?.let { return it } }
        }
        val busy = File("/sys/class/kgsl/kgsl-3d0/gpubusy")
        if (readable(busy) && GpuLoad.kgslBusy(runCatching { busy.readText() }.getOrNull()) != null) return Source(busy, GpuLoad::kgslBusy)
        return null
    }

    private companion object {
        /** Qualcomm (KGSL), Samsung, Mali (ARM's driver, then MediaTek's GED). */
        val PERCENT_FILES = listOf(
            "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",
            "/sys/class/kgsl/kgsl-3d0/devfreq/gpu_load",
            "/sys/kernel/gpu/gpu_busy",
            "/sys/class/misc/mali0/device/utilization",
            "/sys/devices/platform/soc/mali0/utilization",
            "/sys/module/ged/parameters/gpu_loading",
            "/sys/kernel/ged/hal/gpu_utilization",
        )
        val DEVFREQ_GPU = listOf("gpu", "kgsl", "3d", "mali", "sgpu", "xclipse")
        val DEVFREQ_LOAD = listOf("load", "utilization", "cur_load")
    }
}

/** GPU memory as KGSL counts it ([KgslMemory]): whether an app may read it is asked once, not every second. */
class GpuMemoryReader(private val file: File = File(KgslMemory.PATH)) {
    private val readable: Boolean by lazy { bytes() != null }

    /** Whether this phone lets an app read the driver's total. */
    val available: Boolean get() = readable

    /** Bytes allocated for every app; null off Adreno and where the phone denies the file. */
    fun read(): Long? = if (readable) bytes() else null

    private fun bytes(): Long? = runCatching { KgslMemory.parse(file.readText()) }.getOrNull()
}

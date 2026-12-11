package dev.dfd.xenolith.core

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HudSourcesTest {
    private fun picked(types: List<String>) = ThermalZones.socZones(types).map { types[it] }

    /** The Mi A3's zones (Snapdragon 665), as the "type" file of each /sys/class/thermal zone names them. */
    private val miA3 = listOf("pmi632-tz", "pmi632-ibat-lvl0", "pmi632-ibat-lvl1", "pmi632-vbat-lvl0", "pmi632-bcl-lvl0", "soc",
        "pm6125-tz", "rf-pa0-therm-adc", "quiet-therm-adc", "xo-therm-adc", "skin-therm-adc", "aoss0-usr", "cdsp-usr", "wlan-usr",
        "camera-usr", "video-usr", "cpuss-0-usr", "cpuss-1-usr", "cpuss-2-usr", "cpu-1-0-usr", "cpu-1-1-usr", "cpu-1-2-usr",
        "cpu-1-3-usr", "mdm-core-usr", "display-usr", "gpu-usr", "lmh-dcvs-00", "gpu-step", "hepta-cpu-max-step", "cpuss-1-step",
        "cpu-1-0-step", "aoss0-lowf", "cpu-1-0-lowf", "cpuss-0-lowf", "gpu-lowf", "bms", "battery")

    @Test fun qualcommReadsItsCpuAndGpuSensorsAndNeverTheBatteryCharge() {
        assertEquals(listOf("cpuss-0-usr", "cpuss-1-usr", "cpuss-2-usr", "cpu-1-0-usr", "cpu-1-1-usr", "cpu-1-2-usr", "cpu-1-3-usr",
            "gpu-usr"), picked(miA3))
        // "soc" is the battery's charge in percent on Qualcomm: alone, it is no temperature at all.
        assertEquals(emptyList<String>(), picked(listOf("soc", "battery", "bms", "pmi632-bcl-lvl0", "socd")))
        // Snapdragon 8 Elite style names, with the battery-limit zones that mention the CPU.
        assertEquals(listOf("cpu-0-0-0", "cpu-1-1-0", "cpuss-0", "gpuss-0"),
            picked(listOf("aoss-0", "cpu-0-0-0", "cpu-1-1-0", "cpuss-0", "gpuss-0", "ddr", "socd", "pmih010x-bcl-lvl0", "sys-therm-0")))
    }

    @Test fun onlyMirrorZonesAreStillReadAndOtherVendorsAreKnown() {
        assertEquals(listOf("cpu-1-0-step", "gpu-lowf"), picked(listOf("cpu-1-0-step", "gpu-lowf", "battery")))
        assertEquals(listOf("cpu-little-core1", "cpu-big-core1", "gpu-0"),
            picked(listOf("soc_max", "cpu-little-core1", "cpu-big-core1", "gpu-0", "ap_ntc", "battery")))
        assertEquals(listOf("BIG", "MID", "LITTLE", "G3D"), picked(listOf("BIG", "MID", "LITTLE", "G3D", "ISP", "battery")))
        // No sensor named after the CPU or the GPU: a zone for the whole SoC is the next best.
        assertEquals(listOf("soc_max", "soc-thermal"), picked(listOf("soc_max", "soc-thermal", "soc", "battery", "ap_ntc")))
        assertEquals(listOf("tsens_tz_sensor1"), picked(listOf("tsens_tz_sensor1", "battery")))
        assertEquals(emptyList<String>(), picked(listOf("battery", "usb", "ap_ntc", "")))
    }

    @Test fun temperaturesAreMillidegreesOrDegreesAndJunkIsDropped() {
        assertEquals(55.4f, ThermalZones.celsius("55400\n")!!, 0.01f)
        assertEquals(47f, ThermalZones.celsius("47")!!, 0.01f)
        assertNull(ThermalZones.celsius("-40000"))   // a sensor that is not connected
        assertNull(ThermalZones.celsius("0"))
        assertNull(ThermalZones.celsius("273"))      // a current or a voltage, not degrees
        assertNull(ThermalZones.celsius("abc"))
        assertNull(ThermalZones.celsius(null))
    }

    @Test fun theThermometerShowsTheHottestSocSensor() {
        val root = File("build/tmp/hud-sources-test/thermal").apply { deleteRecursively(); mkdirs() }
        try {
            listOf("soc" to "100", "cpu-1-0-usr" to "53500", "cpu-1-3-usr" to "55400", "gpu-usr" to "53800", "battery" to "25000",
                "cpu-1-0-step" to "58300", "lmh-dcvs-00" to "75000").forEachIndexed { i, (type, temp) ->
                File(root, "thermal_zone$i").apply { mkdirs() }.also { File(it, "type").writeText("$type\n"); File(it, "temp").writeText("$temp\n") }
            }
            assertEquals(55.4f, SocThermometer(root).read()!!, 0.01f)
            assertNull(SocThermometer(File(root, "missing")).read())
        } finally {
            assertTrue(root.deleteRecursively())
        }
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.drivers

import android.os.Build
import androidx.annotation.StringRes
import dev.dfd.xenolith.R

/** The GPU families the app knows custom drivers for, from the Vulkan device name. */
enum class GpuFamily(@StringRes val recommendation: Int, @StringRes val customFamily: Int?) {
    ADRENO(R.string.x_drv_rec_adreno, R.string.x_drv_family_turnip),
    MALI(R.string.x_drv_rec_mali, R.string.x_drv_family_panvk),
    XCLIPSE(R.string.x_drv_rec_xclipse, R.string.x_drv_family_radv),
    OTHER(R.string.x_drv_rec_other, null);

    companion object {
        fun of(gpuName: String?): GpuFamily {
            val n = gpuName.orEmpty().lowercase()
            return when {
                "adreno" in n || "turnip" in n -> ADRENO
                "mali" in n || "immortalis" in n || "panvk" in n -> MALI
                "xclipse" in n || "radv" in n || "samsung" in n -> XCLIPSE
                else -> OTHER
            }
        }

        /** The model number in the name ("Adreno (TM) 650" -> 650, "Mali-G57 MC4" -> 57). */
        fun model(gpuName: String?): Int? =
            Regex("(?:adreno[^0-9]*|mali-?g|immortalis-?g|xclipse\\s*)(\\d{2,3})", RegexOption.IGNORE_CASE)
                .find(gpuName.orEmpty())?.groupValues?.get(1)?.toIntOrNull()
    }
}

/**
 * A GitHub repository that publishes driver packages, credited by name on screen. [accepts]
 * keeps the packages that load in an Android app on this GPU (the same repositories often ship
 * Linux-container or proprietary packs too).
 */
data class CatalogSource(
    val owner: String,
    val repo: String,
    val family: GpuFamily,
    val description: String,
    val experimental: Boolean = false,
    val supports: (model: Int?) -> Boolean = { true },
    val accepts: (asset: String, model: Int?) -> Boolean = { a, _ -> a.lowercase().endsWith(".zip") },
) {
    val key get() = "$owner/$repo"
}

/**
 * The curated sources (the same people the other DFD projects credit): Turnip for Adreno, PanVK
 * and malisx2 for Mali, RADV ports for Xclipse.
 */
object DriverCatalog {
    private fun zip(n: String) = n.lowercase().endsWith(".zip")

    private fun turnip(name: String, model: Int?): Boolean {
        val n = name.lowercase()
        if (!zip(n) || "turnip" !in n) return false
        if ("oneui" in n && !Build.MANUFACTURER.equals("samsung", ignoreCase = true)) return false
        val gen8 = "a8xx" in n || "gen8" in n
        val generation = model?.let { it / 100 } ?: return !gen8
        return if (generation >= 8) gen8 else !gen8
    }

    private fun radv(name: String): Boolean {
        val n = name.lowercase()
        return zip(n) && n.startsWith("radv") && listOf("glibc", "wayland", "opengl", "source").none { it in n }
    }

    private fun maliValhallJm(m: Int?) = m in setOf(57, 68, 77, 78)
    private fun maliBifrost(m: Int?) = m in setOf(31, 51, 52, 71, 72, 76)
    private fun maliCsf(m: Int?) = m != null && (m >= 300 || m == 1)

    val all = listOf(
        // Adreno
        CatalogSource("K11MCH1", "AdrenoToolsDrivers", GpuFamily.ADRENO, "Turnip (Mesa) builds for adrenotools apps", accepts = ::turnip),
        CatalogSource("MrPurple666", "purple-turnip", GpuFamily.ADRENO, "Turnip tuned for emulation on Adreno 6xx and 7xx",
            supports = { (it?.div(100) ?: 6) in 6..7 }, accepts = ::turnip),
        CatalogSource("StevenMXZ", "Adreno-Tools-Drivers", GpuFamily.ADRENO, "Turnip built from Mesa main", accepts = ::turnip),
        CatalogSource("faux123", "turnip-faux123-driver", GpuFamily.ADRENO, "Turnip with speed and stability fixes",
            accepts = { a, _ -> zip(a) && "turnip" in a.lowercase() }),
        CatalogSource("whitebelyash", "AdrenoToolsDrivers", GpuFamily.ADRENO, "Mainline Turnip for Adreno 8xx",
            supports = { (it ?: 0) >= 800 }, accepts = { a, _ -> zip(a) && "turnip" in a.lowercase() }),
        CatalogSource("The412Banner", "Banners-Turnip", GpuFamily.ADRENO, "Turnip from Mesa main, built every day", experimental = true,
            accepts = { a, m -> !a.lowercase().let { "-linux" in it || "-wayland" in it } && turnip(a, m) }),
        // Mali
        CatalogSource("zenithblue-oss", "panvk-kbase-android", GpuFamily.MALI, "PanVK (Mesa) for Bifrost, Valhall and 5th gen Mali",
            accepts = { a, _ -> a.lowercase().endsWith("-adrenotools.zip") }),
        CatalogSource("FristOneRR", "FristOneRR-Panvk-Driver", GpuFamily.MALI, "PanVK tuned for Bifrost and Valhall (G57, G68, G77, G78)",
            supports = { it == null || maliBifrost(it) || maliValhallJm(it) }),
        CatalogSource("faux123", "panvk-faux123-driver-ace", GpuFamily.MALI, "PanVK by faux123 for G57, G77, G610 and G710 class GPUs",
            supports = { it == null || maliValhallJm(it) || maliCsf(it) }),
        CatalogSource("JimVulkan", "mali-panvk", GpuFamily.MALI, "PanVK (Mesa) for Bifrost, Valhall and 5th gen Mali"),
        CatalogSource("MineGraph-bilibili", "panvk-Android", GpuFamily.MALI, "PanVK for Mali with the command stream frontend (G610+)",
            supports = { it == null || maliCsf(it) }),
        CatalogSource("bmdhacks", "malisx2", GpuFamily.MALI, "malisx2 Vulkan driver (no MSAA: some games may not start)", experimental = true,
            supports = { it == null || it in setOf(52, 76, 57, 68, 77, 78, 615, 715) }),
        // Xclipse
        CatalogSource("JimVulkan", "radv-xclipse", GpuFamily.XCLIPSE, "RADV (Mesa) port for Samsung Xclipse GPUs", accepts = { a, _ -> radv(a) }),
        CatalogSource("JesusChapman", "radv-xclipse-mainline", GpuFamily.XCLIPSE, "RADV for Xclipse following Mesa main", accepts = { a, _ -> radv(a) }),
        CatalogSource("paulowesll", "mesa", GpuFamily.XCLIPSE, "RADV (Mesa) for Samsung Xclipse GPUs",
            accepts = { a, _ -> zip(a) && "xclipse" in a.lowercase() }),
    )

    /** The sources for this GPU, in the order shown. */
    fun forGpu(gpuName: String?): List<CatalogSource> {
        val family = GpuFamily.of(gpuName)
        val model = GpuFamily.model(gpuName)
        return all.filter { it.family == family && it.supports(model) }
    }

    /** [CatalogSource.description] in the app's language (English stays as written). */
    fun describe(source: CatalogSource, language: String): String = when (language) {
        "pt" -> PT[source.description]
        "es" -> ES[source.description]
        else -> null
    } ?: source.description

    private val PT = mapOf(
        "Turnip (Mesa) builds for adrenotools apps" to "Turnip (Mesa) para apps com adrenotools",
        "Turnip tuned for emulation on Adreno 6xx and 7xx" to "Turnip ajustado para emulação no Adreno 6xx e 7xx",
        "Turnip built from Mesa main" to "Turnip compilado do Mesa mais recente",
        "Turnip with speed and stability fixes" to "Turnip com melhorias de velocidade e estabilidade",
        "Mainline Turnip for Adreno 8xx" to "Turnip oficial para Adreno 8xx",
        "Turnip from Mesa main, built every day" to "Turnip do Mesa mais recente, compilado todo dia",
        "PanVK (Mesa) for Bifrost, Valhall and 5th gen Mali" to "PanVK (Mesa) para Mali Bifrost, Valhall e 5ª geração",
        "PanVK tuned for Bifrost and Valhall (G57, G68, G77, G78)" to "PanVK ajustado para Bifrost e Valhall (G57, G68, G77, G78)",
        "PanVK by faux123 for G57, G77, G610 and G710 class GPUs" to "PanVK do faux123 para GPUs da linha G57, G77, G610 e G710",
        "PanVK for Mali with the command stream frontend (G610+)" to "PanVK para Mali com command stream (G610 em diante)",
        "malisx2 Vulkan driver (no MSAA: some games may not start)" to "Driver Vulkan malisx2 (sem MSAA: alguns jogos podem não abrir)",
        "RADV (Mesa) port for Samsung Xclipse GPUs" to "RADV (Mesa) adaptado para GPUs Samsung Xclipse",
        "RADV for Xclipse following Mesa main" to "RADV para Xclipse seguindo o Mesa mais recente",
        "RADV (Mesa) for Samsung Xclipse GPUs" to "RADV (Mesa) para GPUs Samsung Xclipse",
    )
    private val ES = mapOf(
        "Turnip (Mesa) builds for adrenotools apps" to "Turnip (Mesa) para apps con adrenotools",
        "Turnip tuned for emulation on Adreno 6xx and 7xx" to "Turnip ajustado para emulación en Adreno 6xx y 7xx",
        "Turnip built from Mesa main" to "Turnip compilado del Mesa más reciente",
        "Turnip with speed and stability fixes" to "Turnip con mejoras de velocidad y estabilidad",
        "Mainline Turnip for Adreno 8xx" to "Turnip oficial para Adreno 8xx",
        "Turnip from Mesa main, built every day" to "Turnip del Mesa más reciente, compilado cada día",
        "PanVK (Mesa) for Bifrost, Valhall and 5th gen Mali" to "PanVK (Mesa) para Mali Bifrost, Valhall y 5.ª generación",
        "PanVK tuned for Bifrost and Valhall (G57, G68, G77, G78)" to "PanVK ajustado para Bifrost y Valhall (G57, G68, G77, G78)",
        "PanVK by faux123 for G57, G77, G610 and G710 class GPUs" to "PanVK de faux123 para GPUs tipo G57, G77, G610 y G710",
        "PanVK for Mali with the command stream frontend (G610+)" to "PanVK para Mali con command stream (G610 en adelante)",
        "malisx2 Vulkan driver (no MSAA: some games may not start)" to "Controlador Vulkan malisx2 (sin MSAA: algunos juegos pueden no abrir)",
        "RADV (Mesa) port for Samsung Xclipse GPUs" to "RADV (Mesa) adaptado para GPUs Samsung Xclipse",
        "RADV for Xclipse following Mesa main" to "RADV para Xclipse siguiendo el Mesa más reciente",
        "RADV (Mesa) for Samsung Xclipse GPUs" to "RADV (Mesa) para GPUs Samsung Xclipse",
    )

    fun byKey(key: String): CatalogSource? = all.firstOrNull { it.key.equals(key, ignoreCase = true) }

    /** Whether [asset] of [sourceKey] is a package for this GPU; unknown sources keep every .zip. */
    fun keeps(sourceKey: String, asset: String, gpuName: String?): Boolean =
        byKey(sourceKey)?.accepts?.invoke(asset, GpuFamily.model(gpuName)) ?: asset.lowercase().endsWith(".zip")
}

// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.xenolith.ui.settings

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import dev.dfd.xenolith.settings.SettingsSchema

class OptionStringsTest {
    private val resDir = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }
    private val locales = listOf("values", "values-pt", "values-es")
    private val appKeys = listOf("app_input_mode", "app_menu_buttons", "app_ui_size", "app_text_size", "app_language")

    private fun loadOptions(locale: String): Map<String, String> {
        val file = File(resDir, "$locale/strings_options.xml")
        assertTrue("Missing $file", file.isFile)
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val map = LinkedHashMap<String, String>(nodes.length)
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as Element
            map[el.getAttribute("name")] = el.textContent
        }
        return map
    }

    @Test fun everySchemaSettingHasSummaryAndHelpResourceMappings() {
        for (s in SettingsSchema.allSettings) {
            assertNotNull("Missing summary res mapping for ${s.name}", settingSummaryRes(s.name))
            assertNotNull("Missing help res mapping for ${s.name}", settingHelpRes(s.name))
        }
    }

    @Test fun allThreeLocalesCoverAllOptionsWithinLimitsAndWithoutEmojis() {
        val en = loadOptions("values")
        val expectedNames = buildSet {
            for (s in SettingsSchema.allSettings) {
                add("opt_${s.name.lowercase()}_summary")
                add("opt_${s.name.lowercase()}_help")
            }
            for (a in appKeys) {
                add("opt_${a}_summary")
                add("opt_${a}_help")
            }
        }
        assertEquals(expectedNames, en.keys)

        val emojiRegex = Regex("[\\x{1F300}-\\x{1FAFF}\\u2600-\\u27BF]")
        for (locale in locales) {
            val map = loadOptions(locale)
            assertEquals("$locale key parity mismatch", en.keys, map.keys)
            for ((key, raw) in map) {
                assertTrue("$locale/$key must not be blank", raw.isNotBlank())
                assertTrue("$locale/$key must not contain emojis", !emojiRegex.containsMatchIn(raw))
                if (key.endsWith("_summary")) {
                    val unescaped = raw.replace("\\'", "'").replace("\\\"", "\"")
                    assertTrue(
                        "$locale/$key exceeds 90 chars (${unescaped.length}): $unescaped",
                        unescaped.length <= 90,
                    )
                }
            }
        }
    }
}

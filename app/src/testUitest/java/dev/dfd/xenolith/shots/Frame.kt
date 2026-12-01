package dev.dfd.xenolith.shots

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import dev.dfd.xenolith.ui.design.InputMode
import dev.dfd.xenolith.ui.design.LocalInputMode
import dev.dfd.xenolith.ui.design.LocalXdToast
import dev.dfd.xenolith.ui.design.XdToastState
import dev.dfd.xenolith.ui.theme.XenolithTheme

/** Composes [content] as the app does: theme in [mode], toasts, and waits for images to load. */
fun ComposeContentTestRule.app(mode: InputMode = InputMode.TOUCH, content: @Composable () -> Unit) {
    // As on a phone: used by touch the screen is in touch mode, so nothing (a sheet's first field)
    // takes focus by itself; driven by a controller it is not.
    androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(mode == InputMode.TOUCH)
    setContent {
        CompositionLocalProvider(LocalInputMode provides mode, LocalXdToast provides XdToastState()) {
            XenolithTheme(mode = mode) { content() }
        }
    }
    waitForIdle()
    Thread.sleep(250)
    waitForIdle()
}

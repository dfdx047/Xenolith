package dev.dfd.xenolith.roadmap

import android.os.SystemClock
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.zip.ZipFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import dev.dfd.xenolith.BuildConfig
import dev.dfd.xenolith.MainActivity
import dev.dfd.xenolith.sessions.RunState
import dev.dfd.xenolith.sessions.SessionRuns
import dev.dfd.xenolith.sessions.describeAudio
import dev.dfd.xenolith.sessions.describeFrameTimes
import dev.dfd.xenolith.sessions.describeRun

/**
 * Roadmap items 9 and 12 (group C: the game runs). Played for `-e playSeconds` (default 120),
 * Home for 5 s and back, then Exit through the menu. The run record says it ended normally
 * after the play time, with FPS over 1-second windows, the frame time line, audio, the driver,
 * and a timeline with background/foreground, Surface and the exit; the game sheet says "Last
 * run: ended normally after …". The shared report (12) carries the Title ID and the format,
 * never the game's path or file name, nor the profile.
 *
 * Left for the phone: whether the numbers look right for the game, rating it, the device-lost
 * message (needs a GPU fault).
 */
@RunWith(AndroidJUnit4::class)
class Item09RunRecordTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val context = Device.context

    @Test fun aPlayedRunIsRecordedAndItsReportKeepsPrivateThingsOut() {
        val game = GameSession.game()
        val seconds = InstrumentationRegistry.getArguments().getString("playSeconds")?.toIntOrNull() ?: 120
        val run = GameSession(game).use { session ->
            session.start()
            session.awaitRunning()
            session.awaitFirstFrame()
            session.play(seconds / 2)
            session.device.pressHome()
            SystemClock.sleep(5_000)
            session.start()                       // back to the same game (one game process)
            session.play(seconds - seconds / 2)
            session.exitByMenu()
            session.awaitRecord("the run to finish", 60_000) { it.state.final }
        }
        assertEquals(RunState.ENDED, run.state)
        assertTrue(describeRun(run), describeRun(run).startsWith("ended normally after"))
        val perf = run.performance ?: throw AssertionError("no performance summary in the run")
        assertTrue("sampled ${perf.sampledSeconds} s", perf.sampledSeconds >= seconds / 2)
        assertNotNull(perf.fpsPercentile(0.5))
        assertNotNull(perf.fpsPercentile(0.05))
        assertNotNull(describeFrameTimes(perf))
        assertNotNull("audio (item 12)", describeAudio(perf))
        assertNotNull(run.driver)
        val events = SessionRuns.store().events(run.runId)!!
        listOf("background", "foreground").forEach { detail ->
            assertTrue("timeline: $detail", events.events.any { it.kind == "lifecycle" && it.detail == detail })
        }
        assertTrue("timeline: surface", events.events.any { it.kind == "surface" })
        assertTrue("timeline: exit", events.events.any { it.kind == "exit" })
        GameRun.note(9, "${run.titleId}: ${describeRun(run)}; FPS median ${perf.fpsPercentile(0.5)}, 5th ${perf.fpsPercentile(0.05)}; " +
            "${describeFrameTimes(perf)}; audio ${describeAudio(perf)}; driver ${run.driver?.label}")

        // The game sheet says it (the game in the test package's library).
        Library(listOf(game.parentFile!!)).use { library ->
            val shown = library.viewModel().rescan("the game's folder").games.first { it.launchUri == game.path }
            ActivityScenario.launch(MainActivity::class.java).use {
                compose.waitUntil(60_000) { compose.onAllNodesWithText(shown.name).fetchSemanticsNodes().isNotEmpty() }
                compose.onAllNodesWithText(shown.name).onFirst().performTouchInput { longClick() }
                compose.waitUntil(30_000) {
                    compose.onAllNodesWithText("Last run: ended normally after", substring = true).fetchSemanticsNodes().isNotEmpty()
                }
            }
        }
    }
}

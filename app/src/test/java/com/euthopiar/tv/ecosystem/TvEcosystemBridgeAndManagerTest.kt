package com.euthopiar.tv.ecosystem

import android.app.Application
import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicLong

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class TvEcosystemBridgeAndManagerTest {

    @After
    fun tearDown() {
        TvEcosystemBridge.setCompanionSettingsVisible(false)
        TvEcosystemBridge.clearPlayerCallbacks()
    }

    @Test
    fun companionSettingsVisible_autoApprovesValidPinAndRotatesPin() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val manager = TvEcosystemCompanionManager.getInstance(app)
        manager.ensureMetadataLoaded()
        manager.regeneratePin()

        val initialPin = manager.uiState.value.pairingPin
        assertEquals(6, initialPin.length)

        // When settings pane is NOT visible and no Activity is attached, pairing is rejected (no silent auto-approve).
        TvEcosystemBridge.setCompanionSettingsVisible(false)
        assertFalse(TvEcosystemBridge.isCompanionSettingsVisible())
        val rejected = manager.handlePairAttempt(initialPin, "Pixel 9", "192.168.1.50")
        assertTrue(rejected is TvMobileCompanionServer.PairResult.Rejected)
        assertEquals(initialPin, manager.uiState.value.pairingPin)

        // When settings pane IS visible, valid PIN auto-approves immediately and rotates the PIN.
        TvEcosystemBridge.setCompanionSettingsVisible(true)
        assertTrue(TvEcosystemBridge.isCompanionSettingsVisible())
        val accepted = manager.handlePairAttempt(initialPin, "Pixel 9", "192.168.1.50")
        assertTrue(accepted is TvMobileCompanionServer.PairResult.Accepted)
        val newPin = manager.uiState.value.pairingPin
        assertEquals(6, newPin.length)
        assertNotEquals("PIN must rotate after auto-approved pairing", initialPin, newPin)
        assertTrue(manager.uiState.value.pairedDevices.any { it.deviceName == "Pixel 9" })

        // Replaying the old PIN must fail.
        val replay = manager.handlePairAttempt(initialPin, "Pixel 9", "192.168.1.50")
        assertTrue(replay is TvMobileCompanionServer.PairResult.Rejected)
    }

    @Test
    fun bridge_dispatchesSeekToMenuAndInfoCommands() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val recordedSeekTo = AtomicLong(-1L)
        val dispatchedKeyCodes = mutableListOf<Int>()

        val controller = Robolectric.buildActivity(RecordingActivity::class.java).setup()
        val activity = controller.get().also { it.onKeyDispatched = { code -> dispatchedKeyCodes.add(code) } }
        TvEcosystemBridge.attachActivity(activity)
        TvEcosystemBridge.registerPlayerCallbacks(
            onPlay = {},
            onPause = {},
            onStop = {},
            onSeekRelative = {},
            onPrevEpisode = {},
            onNextEpisode = {},
            onSeekTo = { pos -> recordedSeekTo.set(pos) }
        )

        TvEcosystemBridge.dispatchRemoteCommand(app, TvRemoteCommand(command = "seek_to", valueMs = 92_500L))
        TvEcosystemBridge.dispatchRemoteCommand(app, TvRemoteCommand(command = "menu"))
        TvEcosystemBridge.dispatchRemoteCommand(app, TvRemoteCommand(command = "info"))
        Shadows.shadowOf(app.mainLooper).idle()

        assertEquals(92_500L, recordedSeekTo.get())
        assertTrue(dispatchedKeyCodes.contains(KeyEvent.KEYCODE_MENU))
        assertTrue(dispatchedKeyCodes.contains(KeyEvent.KEYCODE_INFO))

        TvEcosystemBridge.detachActivity(activity)
        controller.pause().stop().destroy()
    }

    private class RecordingActivity : android.app.Activity() {
        var onKeyDispatched: ((Int) -> Unit)? = null

        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            if (event.action == KeyEvent.ACTION_UP) {
                onKeyDispatched?.invoke(event.keyCode)
            }
            return true
        }
    }
}

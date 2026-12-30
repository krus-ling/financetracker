package ru.krusling.limito.update

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.krusling.limito.core.model.AppUpdateState

class AppUpdatePolicyTest {

    @Test
    fun shouldShowAvailable_returnsTrue_whenVersionIsNewerAndPositive() {
        assertTrue(AppUpdatePolicy.shouldShowAvailable(availableVersionCode = 3L, dismissedVersionCode = 0L))
        assertTrue(AppUpdatePolicy.shouldShowAvailable(availableVersionCode = 5L, dismissedVersionCode = 3L))
    }

    @Test
    fun shouldShowAvailable_returnsFalse_whenVersionAlreadyDismissedOrOlder() {
        assertFalse(AppUpdatePolicy.shouldShowAvailable(availableVersionCode = 3L, dismissedVersionCode = 3L))
        assertFalse(AppUpdatePolicy.shouldShowAvailable(availableVersionCode = 2L, dismissedVersionCode = 3L))
    }

    @Test
    fun shouldShowAvailable_returnsFalse_whenVersionIsNonPositive() {
        assertFalse(AppUpdatePolicy.shouldShowAvailable(availableVersionCode = 0L, dismissedVersionCode = 0L))
        assertFalse(AppUpdatePolicy.shouldShowAvailable(availableVersionCode = -1L, dismissedVersionCode = 0L))
    }

    @Test
    fun computeProgressPercent_handlesNormalAndEdgeValues() {
        assertEquals(64, AppUpdatePolicy.computeProgressPercent(bytesDownloaded = 64L, totalBytesToDownload = 100L))
        assertEquals(0, AppUpdatePolicy.computeProgressPercent(bytesDownloaded = 0L, totalBytesToDownload = 100L))
        assertEquals(100, AppUpdatePolicy.computeProgressPercent(bytesDownloaded = 150L, totalBytesToDownload = 100L))
        assertNull(AppUpdatePolicy.computeProgressPercent(bytesDownloaded = 10L, totalBytesToDownload = 0L))
        assertNull(AppUpdatePolicy.computeProgressPercent(bytesDownloaded = -5L, totalBytesToDownload = 100L))
        // Большие Long-значения без переполнения Long * 100
        assertEquals(
            50,
            AppUpdatePolicy.computeProgressPercent(
                bytesDownloaded = Long.MAX_VALUE / 2,
                totalBytesToDownload = Long.MAX_VALUE,
            ),
        )
    }

    @Test
    fun noOpController_alwaysRemainsHidden() = runTest {
        val controller = NoOpAppUpdateController()
        assertEquals(AppUpdateState.Hidden, controller.state.value)
        controller.dismissUpdate()
        controller.completeUpdate()
        controller.stop()
        assertEquals(AppUpdateState.Hidden, controller.state.value)
    }
}

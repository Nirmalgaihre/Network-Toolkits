package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.local.entity.DiscoveredDeviceEntity
import com.example.ui.components.DeviceCard
import com.example.ui.theme.NetworkScannerTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class GreetingScreenshotTest {

    @get:Rule val composeTestRule = createComposeRule()

    @Test
    fun deviceCard_screenshot() {
        val sampleDevice = DiscoveredDeviceEntity(
            id = 1,
            scanHistoryId = 1,
            ipAddress = "192.168.1.1",
            macAddress = "E0:D5:5E:AA:BB:CC",
            hostname = "router.home",
            manufacturer = "Netgear",
            customName = "Main Gateway",
            status = "Online",
            responseTimeMs = 2,
            deviceType = "ROUTER",
            firstSeen = System.currentTimeMillis(),
            lastSeen = System.currentTimeMillis()
        )

        composeTestRule.setContent {
            NetworkScannerTheme(darkTheme = true) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    DeviceCard(
                        device = sampleDevice,
                        onClick = {}
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/device_card.png")
    }
}

package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.network.NetworkUtils
import com.example.network.OuiVendorLookup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `verify app name resource`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Network Scanner", appName)
    }

    @Test
    fun `verify subnet calculation`() {
        val (baseIp, hostCount) = NetworkUtils.calculateSubnet("192.168.1.50", 24)
        assertEquals("192.168.1.0", baseIp)
        assertEquals(254, hostCount)
    }

    @Test
    fun `verify oui vendor lookup`() {
        val appleVendor = OuiVendorLookup.getVendor("00:03:93:AA:BB:CC")
        assertEquals("Apple Inc.", appleVendor)

        val ciscoVendor = OuiVendorLookup.getVendor("00:08:7C:11:22:33")
        assertEquals("Cisco", ciscoVendor)

        val philipsVendor = OuiVendorLookup.getVendor("00:17:88:99:88:77")
        assertEquals("Philips Lighting (Hue)", philipsVendor)
    }
}

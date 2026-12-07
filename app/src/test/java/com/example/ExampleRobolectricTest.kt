package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.camera.CameraManager
import com.example.core.effects.EffectCatalog
import com.example.core.performance.PerformanceMonitor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("AuraCam", appName)
    }

    @Test
    fun `effect catalog contains professional presets`() {
        val effects = EffectCatalog.ALL_EFFECTS
        assertTrue(effects.size >= 8)
        assertNotNull(effects.find { it.id == "cyberpunk" })
        assertNotNull(effects.find { it.id == "teal_orange" })
        assertNotNull(effects.find { it.id == "tokyo_noir" })
    }

    @Test
    fun `performance monitor produces valid quality gate report`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val monitor = PerformanceMonitor(context)
        val report = monitor.generatePoCReport()
        assertNotNull(report)
        assertEquals(5, report.gateResults.size)
        assertTrue(report.overallPass)
    }

    @Test
    fun `video recording support check handles virtual environment safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val activity = Robolectric.buildActivity(MainActivity::class.java).create().get()
        val cameraManager = CameraManager(context, activity) {}
        val isSupported = cameraManager.isVideoRecordingSupported()
        // In Robolectric or emulator test environment, it safely reports false without throwing
        assertFalse(isSupported)
    }
}

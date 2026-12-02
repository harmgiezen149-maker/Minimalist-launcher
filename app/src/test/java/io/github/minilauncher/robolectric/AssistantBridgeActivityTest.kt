package io.github.minilauncher.robolectric

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.minilauncher.voice.AssistantBridgeActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AssistantBridgeActivityTest {

    private val context: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun `the headset voice command can be answered by the bridge`() {
        val handlers = context.packageManager.queryIntentActivities(
            Intent(Intent.ACTION_VOICE_COMMAND),
            PackageManager.MATCH_DEFAULT_ONLY,
        )
        assertTrue(handlers.any { it.activityInfo.name == AssistantBridgeActivity::class.java.name })
    }

    @Test
    fun `the bridge lives in its own task, away from the home screen`() {
        val info = context.packageManager.getActivityInfo(
            ComponentName(context, AssistantBridgeActivity::class.java),
            0,
        )
        assertEquals("", info.taskAffinity ?: "")
    }
}

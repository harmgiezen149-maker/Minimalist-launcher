package io.github.minilauncher.voice

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import io.github.minilauncher.R

/**
 * Answers the voice-assistant button of a Bluetooth headset (Shokz, Galaxy
 * Buds and the like) with the phone's default digital assistant.
 *
 * A headset button does not go through the "Digital assistant app" setting:
 * it sends android.intent.action.VOICE_COMMAND, which on Samsung phones only
 * Bixby and Google answer. This screen answers it too, so it can be picked
 * once in the "Complete action with" sheet, and hands the request on:
 *
 * 1. to the default assistant, the same way the side key does
 *    ([showAssist]); with Claude as the default, that is Claude;
 * 2. if no assistant appears, to Claude's assistant screen (ACTION_ASSIST);
 * 3. failing that, to Claude's normal start screen.
 *
 * The screen itself is invisible and closes as soon as the assistant has
 * taken over, so it never sits on top of another app catching touches.
 */
class AssistantBridgeActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private var handedOff = false
    private var assistantTookFocus = false

    /** Runs when the assistant did not show up within [ASSISTANT_GRACE_MILLIS]. */
    private val noAssistantAppeared = Runnable {
        if (!assistantTookFocus && !isFinishing) openClaudeAndFinish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A restored instance (process death) has nothing left to hand off.
        if (savedInstanceState != null) finish()
    }

    override fun onResume() {
        super.onResume()
        if (handedOff) return
        handedOff = true
        // showAssist only works for the activity in the foreground, which this is now.
        if (showAssist(null)) {
            handler.postDelayed(noAssistantAppeared, ASSISTANT_GRACE_MILLIS)
        } else {
            openClaudeAndFinish()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        when {
            // The assistant's panel took the focus: it is showing.
            !hasFocus && handedOff -> assistantTookFocus = true
            // The panel was closed and this invisible screen is on top again.
            hasFocus && assistantTookFocus -> finish()
        }
    }

    override fun onStop() {
        super.onStop()
        // The assistant opened as a full screen of its own.
        if (handedOff) finish()
    }

    override fun onDestroy() {
        handler.removeCallbacks(noAssistantAppeared)
        super.onDestroy()
    }

    private fun openClaudeAndFinish() {
        val opened = claudeIntents().any { tryStart(it) }
        if (!opened) Toast.makeText(this, R.string.voice_bridge_no_claude, Toast.LENGTH_LONG).show()
        finish()
    }

    /** Claude's assistant screen first, then its normal start screen. */
    private fun claudeIntents(): List<Intent> = listOfNotNull(
        Intent(Intent.ACTION_ASSIST).setPackage(CLAUDE_PACKAGE)
            .takeIf { it.resolveActivity(packageManager) != null },
        packageManager.getLaunchIntentForPackage(CLAUDE_PACKAGE),
    ).map { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

    private fun tryStart(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    companion object {
        /** Package of the Claude app by Anthropic on Google Play. */
        const val CLAUDE_PACKAGE = "com.anthropic.claude"

        /** How long the default assistant gets to appear before Claude is opened directly. */
        private const val ASSISTANT_GRACE_MILLIS = 2_500L
    }
}

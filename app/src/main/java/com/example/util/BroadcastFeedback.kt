package com.example.util

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.View

enum class BroadcastCue {
    CLICK,
    LOTTERY_TICK,
    DRAFT_PICK,
    TRADE_ALERT,
    CRISIS_BREAK,
    GAVEL,
    FANFARE,
    RELOCATE
}

/**
 * Tactile haptics and toggleable synthesized broadcast audio cues.
 * Uses Android's built-in ToneGenerator and View haptics with zero extra
 * permissions or bundled audio assets; safely no-ops on headless JVMs.
 */
object BroadcastFeedback {

    private var toneGenerator: ToneGenerator? = null
    private val mainHandler by lazy { runCatching { Handler(Looper.getMainLooper()) }.getOrNull() }

    private fun generator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, 48)
            }.getOrNull()
        }
        return toneGenerator
    }

    fun trigger(
        view: View?,
        cue: BroadcastCue,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean
    ) {
        if (hapticsEnabled && view != null) {
            runCatching {
                val feedback = when (cue) {
                    BroadcastCue.CLICK, BroadcastCue.LOTTERY_TICK -> HapticFeedbackConstants.CLOCK_TICK
                    BroadcastCue.GAVEL, BroadcastCue.CRISIS_BREAK -> HapticFeedbackConstants.LONG_PRESS
                    BroadcastCue.DRAFT_PICK, BroadcastCue.FANFARE, BroadcastCue.TRADE_ALERT, BroadcastCue.RELOCATE ->
                        HapticFeedbackConstants.CONFIRM
                }
                view.performHapticFeedback(feedback)
            }
        }
        if (soundEnabled) {
            playTone(cue)
        }
    }

    private fun playTone(cue: BroadcastCue) {
        runCatching {
            val tg = generator() ?: return
            when (cue) {
                BroadcastCue.CLICK -> tg.startTone(ToneGenerator.TONE_PROP_BEEP, 35)
                BroadcastCue.LOTTERY_TICK -> tg.startTone(ToneGenerator.TONE_PROP_ACK, 55)
                BroadcastCue.DRAFT_PICK -> {
                    tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 110)
                    mainHandler?.postDelayed({ runCatching { tg.startTone(ToneGenerator.TONE_PROP_ACK, 150) } }, 125L)
                }
                BroadcastCue.TRADE_ALERT -> {
                    tg.startTone(ToneGenerator.TONE_SUP_PIP, 140)
                    mainHandler?.postDelayed({ runCatching { tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 120) } }, 160L)
                }
                BroadcastCue.CRISIS_BREAK -> {
                    tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 180)
                    mainHandler?.postDelayed({ runCatching { tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 180) } }, 210L)
                }
                BroadcastCue.GAVEL -> tg.startTone(ToneGenerator.TONE_CDMA_LOW_L, 120)
                BroadcastCue.FANFARE -> {
                    tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 95)
                    mainHandler?.postDelayed({ runCatching { tg.startTone(ToneGenerator.TONE_PROP_ACK, 115) } }, 110L)
                    mainHandler?.postDelayed({ runCatching { tg.startTone(ToneGenerator.TONE_CDMA_ANSWER, 210) } }, 240L)
                }
                BroadcastCue.RELOCATE -> {
                    tg.startTone(ToneGenerator.TONE_CDMA_CONFIRM, 140)
                    mainHandler?.postDelayed({ runCatching { tg.startTone(ToneGenerator.TONE_PROP_ACK, 140) } }, 165L)
                }
            }
        }
    }
}

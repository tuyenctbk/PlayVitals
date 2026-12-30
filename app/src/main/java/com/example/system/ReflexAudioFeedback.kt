package com.example.system

import android.media.AudioManager
import android.media.ToneGenerator

class ReflexAudioFeedback {

    private var toneGenerator: ToneGenerator? = null

    private fun ensureGenerator(): ToneGenerator? {
        if (toneGenerator != null) return toneGenerator
        toneGenerator = runCatching {
            ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        }.getOrNull()
        return toneGenerator
    }

    fun playGoCue(enabled: Boolean) {
        if (!enabled) return
        runCatching {
            ensureGenerator()?.startTone(ToneGenerator.TONE_PROP_BEEP2, 75)
        }
    }

    fun playHitCue(enabled: Boolean) {
        if (!enabled) return
        runCatching {
            ensureGenerator()?.startTone(ToneGenerator.TONE_PROP_ACK, 40)
        }
    }

    fun playMissCue(enabled: Boolean) {
        if (!enabled) return
        runCatching {
            ensureGenerator()?.startTone(ToneGenerator.TONE_PROP_NACK, 85)
        }
    }

    fun playCompleteCue(enabled: Boolean) {
        if (!enabled) return
        runCatching {
            ensureGenerator()?.startTone(ToneGenerator.TONE_PROP_PROMPT, 120)
        }
    }

    fun release() {
        runCatching {
            toneGenerator?.release()
        }
        toneGenerator = null
    }
}

package com.example.game

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticManager(context: Context) {
    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    fun trigger(cue: HapticCue) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            val (ms, amp) = when (cue) {
                HapticCue.LIGHT_HIT -> 22L to 110
                HapticCue.HEAVY_HIT -> 55L to 240
                HapticCue.PERFECT_DODGE -> 40L to 210
                HapticCue.BOSS_SLAM -> 70L to 255
                HapticCue.SPELL_CAST -> 32L to 165
                HapticCue.STANCE_SWITCH -> 14L to 80
                HapticCue.PLAYER_HURT -> 50L to 220
                HapticCue.GOURD_SIP -> 20L to 100
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, amp))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (_: Throwable) {
            // Safe fallback
        }
    }
}

package com.example.hardware

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Handles tactile button click haptics, alarm vibration pulses, and optional flashlight blink
 * using CameraManager.setTorchMode (requires NO CAMERA permission on Android 6.0+ / API 23+).
 */
class FeedbackController(context: Context) {

    private val appContext = context.applicationContext

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private val cameraManager: CameraManager? = runCatching {
        appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    }.getOrNull()

    private val torchCameraId: String? = runCatching {
        val hasFlashFeature = appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
        if (!hasFlashFeature || cameraManager == null) return@runCatching null
        cameraManager.cameraIdList.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            val flashAvailable = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
            flashAvailable && lensFacing == CameraCharacteristics.LENS_FACING_BACK
        } ?: cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    val isFlashlightAvailable: Boolean
        get() = torchCameraId != null

    private var lastTorchOn = false

    fun clickHaptic() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(14L, 110))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(14L)
            }
        }
    }

    fun alarmVibrationPulse() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(75L, 210))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(75L)
            }
        }
    }

    fun setTorchState(on: Boolean) {
        val id = torchCameraId ?: return
        if (on == lastTorchOn) return
        runCatching {
            cameraManager?.setTorchMode(id, on)
            lastTorchOn = on
        }
    }

    fun turnOffTorch() {
        setTorchState(false)
    }
}

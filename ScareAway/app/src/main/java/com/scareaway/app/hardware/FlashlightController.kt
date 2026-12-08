package com.scareaway.app.hardware

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager

/**
 * Controls the torch through CameraManager.setTorchMode().
 * That call needs no CAMERA permission. All failures are reported as `false`
 * instead of exceptions so the strobe loop can keep retrying.
 */
class FlashlightController(context: Context) {

    private val appContext = context.applicationContext
    private val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val torchCameraId: String? = findTorchCameraId()

    val hasFlash: Boolean get() = torchCameraId != null

    /** @return true if the torch state was changed, false if unavailable or in use by another app. */
    fun set(on: Boolean): Boolean {
        val id = torchCameraId ?: return false
        return try {
            cameraManager.setTorchMode(id, on)
            true
        } catch (e: CameraAccessException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    /** Always safe to call, any number of times. */
    fun turnOff() {
        val id = torchCameraId ?: return
        try {
            cameraManager.setTorchMode(id, false)
        } catch (e: Exception) {
            // Nothing else we can do; the torch is either already off or owned by another app.
        }
    }

    private fun findTorchCameraId(): String? {
        if (!deviceHasFlash(appContext)) return null
        return try {
            val withFlash = cameraManager.cameraIdList.filter { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            withFlash.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_BACK
            } ?: withFlash.firstOrNull()
        } catch (e: CameraAccessException) {
            null
        } catch (e: RuntimeException) {
            null
        }
    }

    companion object {
        fun deviceHasFlash(context: Context): Boolean =
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
    }
}

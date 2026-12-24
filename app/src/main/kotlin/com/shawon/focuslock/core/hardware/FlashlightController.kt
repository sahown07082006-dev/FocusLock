package com.shawon.focuslock.core.hardware

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FlashlightController(context: Context) {

    private val cameraManager = context.applicationContext
        .getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val cameraId: String? = findFlashCameraId()

    private val _isAvailable = MutableStateFlow(cameraId != null)
    val isAvailable: StateFlow<Boolean> = _isAvailable.asStateFlow()

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    init {
        if (cameraId != null) {
            try {
                cameraManager?.registerTorchCallback(
                    object : CameraManager.TorchCallback() {
                        override fun onTorchModeChanged(id: String, enabled: Boolean) {
                            if (id == cameraId) _isTorchOn.value = enabled
                        }

                        override fun onTorchModeUnavailable(id: String) {
                            if (id == cameraId) _isTorchOn.value = false
                        }
                    },
                    Handler(Looper.getMainLooper()),
                )
            } catch (_: Exception) {
                // Safe ignore on restricted hardware
            }
        }
    }

    fun toggle() {
        setEnabled(!_isTorchOn.value)
    }

    fun turnOffSafely() {
        if (_isTorchOn.value) setEnabled(false)
    }

    private fun setEnabled(enabled: Boolean) {
        val id = cameraId ?: return
        try {
            cameraManager?.setTorchMode(id, enabled)
            _isTorchOn.value = enabled
        } catch (_: Exception) {
            _isTorchOn.value = false
        }
    }

    private fun findFlashCameraId(): String? {
        val cm = cameraManager ?: return null
        return try {
            cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) {
            null
        }
    }
}

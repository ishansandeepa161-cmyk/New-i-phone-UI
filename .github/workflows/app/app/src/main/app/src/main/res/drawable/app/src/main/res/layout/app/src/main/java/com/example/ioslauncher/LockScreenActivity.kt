package com.example.ioslauncher

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LockScreenActivity : AppCompatActivity() {

    private var isTorchOn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lock)

        val tvLockNotifs = findViewById<TextView>(R.id.tv_lock_notifications)
        val list = NotificationListener.activeNotificationsList
        tvLockNotifs.text = if (list.isEmpty()) {
            "No new notifications"
        } else {
            list.take(4).joinToString("\n") { "• $it" }
        }

        findViewById<Button>(R.id.btn_unlock).setOnClickListener {
            finish()
        }

        findViewById<Button>(R.id.btn_lock_torch).setOnClickListener {
            toggleTorch()
        }

        findViewById<Button>(R.id.btn_lock_camera).setOnClickListener {
            try {
                startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            } catch (e: Exception) {
                Toast.makeText(this, "Camera unavailable", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun toggleTorch() {
        try {
            val camManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = camManager.cameraIdList.firstOrNull() ?: return
            isTorchOn = !isTorchOn
            camManager.setTorchMode(cameraId, isTorchOn)
        } catch (e: Exception) {
            Toast.makeText(this, "Flashlight unavailable", Toast.LENGTH_SHORT).show()
        }
    }
}

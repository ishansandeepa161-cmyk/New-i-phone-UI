package com.example.ioslauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var tvNotifications: TextView
    private lateinit var tvIslandStatus: TextView
    private lateinit var tvBattery: TextView
    private lateinit var adapter: AppRecyclerAdapter
    private var allApps: List<AppItem> = emptyList()
    private var isTorchOn = false

    private val notifReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshNotifications()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvNotifications = findViewById(R.id.tv_notifications)
        tvIslandStatus = findViewById(R.id.tv_island_status)
        tvBattery = findViewById(R.id.tv_battery)

        val rvApps = findViewById<RecyclerView>(R.id.rv_apps)
        val dockBar = findViewById<LinearLayout>(R.id.dock_bar)
        val etSearch = findViewById<EditText>(R.id.et_search)
        val seekBrightness = findViewById<SeekBar>(R.id.seek_brightness)

        rvApps.layoutManager = GridLayoutManager(this, 4)

        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        allApps = pm.queryIntentActivities(mainIntent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { resolve ->
                AppItem(
                    name = resolve.loadLabel(pm).toString(),
                    packageName = resolve.activityInfo.packageName,
                    icon = resolve.loadIcon(pm)
                )
            }
            .sortedBy { it.name.lowercase() }

        adapter = AppRecyclerAdapter(allApps) { launchApp(it.packageName) }
        rvApps.adapter = adapter

        // Build iOS Rounded Dock with first 4 apps
        val density = resources.displayMetrics.density
        allApps.take(4).forEach { dockApp ->
            val card = CardView(this).apply {
                radius = 14 * density
                cardElevation = 0f
                setCardBackgroundColor(0x00000000)
                val size = (50 * density).toInt()
                val margin = (10 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    setMargins(margin, 0, margin, 0)
                }
            }
            val iconView = ImageView(this).apply {
                setImageDrawable(dockApp.icon)
                scaleType = ImageView.ScaleType.CENTER_CROP
                setOnClickListener { launchApp(dockApp.packageName) }
            }
            card.addView(iconView)
            dockBar.addView(card)
        }

        // Spotlight App Search
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim()?.lowercase() ?: ""
                val filtered = if (query.isEmpty()) {
                    allApps
                } else {
                    allApps.filter { it.name.lowercase().contains(query) }
                }
                adapter.updateList(filtered)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Control Center Buttons
        findViewById<Button>(R.id.btn_wifi).setOnClickListener {
            startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
        }

        findViewById<Button>(R.id.btn_torch).setOnClickListener {
            toggleTorch()
        }

        findViewById<Button>(R.id.btn_lock_ui).setOnClickListener {
            startActivity(Intent(this, LockScreenActivity::class.java))
        }

        findViewById<Button>(R.id.btn_alerts).setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        // Window Brightness Control
        seekBrightness.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val lp = window.attributes
                lp.screenBrightness = (progress.coerceAtLeast(15)) / 255f
                window.attributes = lp
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        updateBatteryLevel()
    }

    override fun onResume() {
        super.onResume()
        refreshNotifications()
        updateBatteryLevel()
        val filter = IntentFilter(NotificationListener.ACTION_NOTIF_UPDATED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(notifReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(notifReceiver, filter)
        }
    }

    override fun onPause() {
        super.onPause()
        try {
            unregisterReceiver(notifReceiver)
        } catch (_: Exception) {}
    }

    private fun refreshNotifications() {
        val list = NotificationListener.activeNotificationsList
        if (list.isEmpty()) {
            tvNotifications.text = "No notifications • Tap Alerts to allow access"
            tvIslandStatus.text = "iOS 18 • Ready"
        } else {
            tvNotifications.text = list.take(3).joinToString("\n") { "• $it" }
            tvIslandStatus.text = list.first()
        }
    }

    private fun updateBatteryLevel() {
        val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        if (pct in 1..100) {
            tvBattery.text = "$pct%"
        }
    }

    private fun toggleTorch() {
        try {
            val camManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = camManager.cameraIdList.firstOrNull() ?: return
            isTorchOn = !isTorchOn
            camManager.setTorchMode(cameraId, isTorchOn)
            tvIslandStatus.text = if (isTorchOn) "Flashlight ON" else "iOS 18 • Ready"
        } catch (e: Exception) {
            Toast.makeText(this, "Torch unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchApp(packageName: String) {
        packageManager.getLaunchIntentForPackage(packageName)?.let { startActivity(it) }
    }
}

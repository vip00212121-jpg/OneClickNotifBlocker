package com.example.oneclicknotifblocker

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

data class AppItem(val name: String, val packageName: String)

class MainActivity : AppCompatActivity() {

    private lateinit var btnPermission: Button
    private lateinit var btnOneClickToggle: Button
    private lateinit var listViewApps: ListView

    private val appList = mutableListOf<AppItem>()
    private val selectedPackages = mutableSetOf<String>()
    private var isBlockingActive = false
    private lateinit var adapter: AppAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        btnPermission = findViewById(R.id.btnPermission)
        btnOneClickToggle = findViewById(R.id.btnOneClickToggle)
        listViewApps = findViewById(R.id.listViewApps)

        val prefs = getSharedPreferences(NotificationBlockerService.PREFS_NAME, Context.MODE_PRIVATE)
        isBlockingActive = prefs.getBoolean(NotificationBlockerService.KEY_BLOCKING_ACTIVE, false)
        selectedPackages.addAll(prefs.getStringSet(NotificationBlockerService.KEY_BLOCKED_APPS, emptySet()) ?: emptySet())

        adapter = AppAdapter()
        listViewApps.adapter = adapter

        btnPermission.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        btnOneClickToggle.setOnClickListener {
            if (!isNotificationServiceEnabled()) {
                Toast.makeText(this, "আগে উপরের বাটন থেকে Notification Access দিন!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            isBlockingActive = !isBlockingActive
            prefs.edit().putBoolean(NotificationBlockerService.KEY_BLOCKING_ACTIVE, isBlockingActive).apply()
            updateToggleButtonUI()

            if (isBlockingActive) {
                val intent = Intent(NotificationBlockerService.ACTION_CLEAR_EXISTING).apply {
                    setPackage(packageName)
                }
                sendBroadcast(intent)
                Toast.makeText(this, "${selectedPackages.size} টি অ্যাপের Notification বন্ধ করা হয়েছে", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "সব অ্যাপের Notification চালু করা হয়েছে", Toast.LENGTH_SHORT).show()
            }
        }

        updateToggleButtonUI()
        loadInstalledApps()
    }

    override fun onResume() {
        super.onResume()
        val prefs = getSharedPreferences(NotificationBlockerService.PREFS_NAME, Context.MODE_PRIVATE)
        isBlockingActive = prefs.getBoolean(NotificationBlockerService.KEY_BLOCKING_ACTIVE, false)
        updateToggleButtonUI()
        btnPermission.visibility = if (isNotificationServiceEnabled()) View.GONE else View.VISIBLE
    }

    private fun updateToggleButtonUI() {
        if (isBlockingActive) {
            btnOneClickToggle.text = "নোটিফিকেশন এখন OFF আছে (চালু করতে ক্লিক করুন)"
            btnOneClickToggle.setBackgroundColor(Color.parseColor("#D32F2F"))
        } else {
            btnOneClickToggle.text = "১ ক্লিকে সিলেক্টেড অ্যাপের Notification OFF করুন"
            btnOneClickToggle.setBackgroundColor(Color.parseColor("#388E3C"))
        }
    }

    private fun isNotificationServiceEnabled(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        return flat != null && flat.contains(packageName)
    }

    private fun loadInstalledApps() {
        Thread {
            val pm = packageManager
            val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
                .filter { it.packageName != packageName && pm.getLaunchIntentForPackage(it.packageName) != null }
                .map { AppItem(pm.getApplicationLabel(it).toString(), it.packageName) }
                .sortedBy { it.name.lowercase() }

            runOnUiThread {
                appList.clear()
                appList.addAll(apps)
                adapter.notifyDataSetChanged()
            }
        }.start()
    }

    inner class AppAdapter : BaseAdapter() {
        override fun getCount(): Int = appList.size
        override fun getItem(position: Int): Any = appList[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(this@MainActivity)
                .inflate(android.R.layout.simple_list_item_multiple_choice, parent, false)

            val checkedTextView = view.findViewById<CheckedTextView>(android.R.id.text1)
            val app = appList[position]

            checkedTextView.text = app.name
            checkedTextView.isChecked = selectedPackages.contains(app.packageName)

            view.setOnClickListener {
                if (selectedPackages.contains(app.packageName)) {
                    selectedPackages.remove(app.packageName)
                    checkedTextView.isChecked = false
                } else {
                    selectedPackages.add(app.packageName)
                    checkedTextView.isChecked = true
                }
                getSharedPreferences(NotificationBlockerService.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putStringSet(NotificationBlockerService.KEY_BLOCKED_APPS, selectedPackages.toSet())
                    .apply()
            }
            return view
        }
    }
}

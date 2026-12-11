package com.example.customwidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.ListView
import android.widget.RadioButton
import android.widget.TextView

class WidgetConfigActivity : Activity() {
    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // If the user backs out, don't add the widget
        setResult(RESULT_CANCELED)
        setContentView(R.layout.activity_widget_config)

        val intent = intent
        val extras = intent.extras
        if (extras != null) {
            appWidgetId = extras.getInt(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            )
        }

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val prefs = getSharedPreferences("WidgetPrefs", Context.MODE_PRIVATE)
        val currentSelectedPackage = prefs.getString("app_$appWidgetId", null)

        val listView: ListView = findViewById(R.id.app_list)
        val progressBar: View = findViewById(R.id.loading_spinner)
        val pm = packageManager
        
        Thread {
            // Query all apps that appear in the launcher
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            
            val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
            
            // Remove duplicate packages by mapping to a distinct package set first
            val appList = resolveInfos
                .distinctBy { it.activityInfo.packageName }
                .map {
                    AppItem(
                        it.loadLabel(pm).toString(),
                        it.activityInfo.packageName,
                        it.loadIcon(pm) // Load Drawable once into memory
                    )
                }.sortedBy { it.name.lowercase() }

            // Ensure activity is not destroyed before modifying UI
            if (!isFinishing && !isDestroyed) {
                runOnUiThread {
                    val adapter = AppListAdapter(this@WidgetConfigActivity, appList, currentSelectedPackage)
                    listView.adapter = adapter
                    
                    progressBar.visibility = View.GONE
                    listView.visibility = View.VISIBLE

                    listView.setOnItemClickListener { _, _, position, _ ->
                        val selectedApp = appList[position]
                        
                        // Visually update the selection
                        adapter.setSelectedPackage(selectedApp.packageName)
                        
                        // Save package name to SharedPreferences using the specific appWidgetId
                        prefs.edit().putString("app_$appWidgetId", selectedApp.packageName).apply()

                        // Trigger a manual update for this specific widget
                        val updateIntent = Intent(this@WidgetConfigActivity, CalendarWidgetProvider::class.java).apply {
                            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(appWidgetId))
                        }
                        sendBroadcast(updateIntent)

                        // Return OK to Android so it actually places the widget
                        val resultValue = Intent().apply {
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        }
                        setResult(RESULT_OK, resultValue)
                        finish()
                    }
                }
            }
        }.start()
    }

    data class AppItem(val name: String, val packageName: String, val icon: Drawable)

    inner class AppListAdapter(
        context: Context,
        private val apps: List<AppItem>,
        private var selectedPackage: String?
    ) : ArrayAdapter<AppItem>(context, 0, apps) {

        fun setSelectedPackage(pkg: String) {
            selectedPackage = pkg
            notifyDataSetChanged()
        }

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_app_list, parent, false)
            val app = apps[position]

            view.findViewById<ImageView>(R.id.app_icon).setImageDrawable(app.icon)
            view.findViewById<TextView>(R.id.app_name).text = app.name
            view.findViewById<RadioButton>(R.id.app_radio).isChecked = (app.packageName == selectedPackage)

            return view
        }
    }
}
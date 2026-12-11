package com.example.customwidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Icon
import android.widget.RemoteViews
import java.util.*

open class CalendarWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_MIDNIGHT_UPDATE = "com.example.customwidget.ACTION_MIDNIGHT_UPDATE"

        private fun getAlarmPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, CalendarWidgetProvider::class.java).apply {
                action = ACTION_MIDNIGHT_UPDATE
            }
            return PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun scheduleNextMidnightAlarm(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            
            // Calculate next midnight
            val calendar = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC,
                calendar.timeInMillis,
                getAlarmPendingIntent(context)
            )
        }

        private fun cancelMidnightAlarm(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(getAlarmPendingIntent(context))
        }

        private fun getAllActiveWidgetIds(context: Context): IntArray {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val digitalComponentName = ComponentName(context, DigitalCalendarWidgetProvider::class.java)
            val mechanicalComponentName = ComponentName(context, MechanicalCalendarWidgetProvider::class.java)

            val digitalIds = appWidgetManager.getAppWidgetIds(digitalComponentName) ?: IntArray(0)
            val mechanicalIds = appWidgetManager.getAppWidgetIds(mechanicalComponentName) ?: IntArray(0)

            return (digitalIds + mechanicalIds).distinct().toIntArray()
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleNextMidnightAlarm(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        // Only cancel the alarm if NO widgets of ANY managed type remain
        if (getAllActiveWidgetIds(context).isEmpty()) {
            cancelMidnightAlarm(context)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        
        if (intent.action == ACTION_MIDNIGHT_UPDATE || intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = getAllActiveWidgetIds(context)

            if (appWidgetIds.isNotEmpty()) {
                for (id in appWidgetIds) {
                    updateAppWidget(context, appWidgetManager, id)
                }
                scheduleNextMidnightAlarm(context)
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateAppWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val info = appWidgetManager.getAppWidgetInfo(appWidgetId)
        val isMechanical = info?.provider?.className == MechanicalCalendarWidgetProvider::class.java.name

        val layoutId = if (isMechanical) {
            R.layout.calendar_widget_mechanical
        } else {
            R.layout.calendar_widget_digital
        }

        val views = RemoteViews(context.packageName, layoutId)

        if (isMechanical) {
            val dialIcon = Icon.createWithResource(context, R.drawable.clock_dial_minimal)
            val hourIcon = Icon.createWithResource(context, R.drawable.clock_hand_hour)
            val minuteIcon = Icon.createWithResource(context, R.drawable.clock_hand_minute)

            views.setIcon(R.id.clock_text, "setDial", dialIcon)
            views.setIcon(R.id.clock_text, "setHourHand", hourIcon)
            views.setIcon(R.id.clock_text, "setMinuteHand", minuteIcon)
        }

        val calendar = Calendar.getInstance()
        val currentDay = calendar.get(Calendar.DAY_OF_MONTH)

        // Reset calendar to the first day of the month
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        val firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) // 1 = Sunday, 7 = Saturday
        val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)

        // The grid has 42 cells, index 1 to 42
        // firstDayOfWeek offset: Sunday(1) -> starts at cell 1
        val offset = firstDayOfWeek - 1

        var saturdayCount = 0
        val redColor = Color.parseColor("#FF5252")

        for (i in 1..42) {
            val cellId = context.resources.getIdentifier("cell_$i", "id", context.packageName)
            if (cellId == 0) continue

            val dayOfMonth = i - offset
            if (dayOfMonth in 1..daysInMonth) {
                views.setTextViewText(cellId, dayOfMonth.toString())
                
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
                
                val isSunday = dayOfWeek == Calendar.SUNDAY
                val isSaturday = dayOfWeek == Calendar.SATURDAY
                
                if (isSaturday) {
                    saturdayCount++
                }
                
                if (isSunday || (isSaturday && saturdayCount == 2)) {
                    views.setTextColor(cellId, redColor)
                } else {
                    views.setTextColor(cellId, Color.WHITE)
                }

                if (dayOfMonth == currentDay) {
                    views.setInt(cellId, "setBackgroundResource", R.drawable.current_day_bg)
                } else {
                    views.setInt(cellId, "setBackgroundResource", 0)
                }
            } else {
                views.setTextViewText(cellId, "")
                views.setInt(cellId, "setBackgroundResource", 0)
            }
        }

        // Left Side Click: Launch User-Selected App
        val prefs = context.getSharedPreferences("WidgetPrefs", Context.MODE_PRIVATE)
        val selectedPackage = prefs.getString("app_$appWidgetId", null)

        if (selectedPackage != null) {
            val leftIntent = context.packageManager.getLaunchIntentForPackage(selectedPackage)
            if (leftIntent != null) {
                leftIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val leftPendingIntent = PendingIntent.getActivity(
                    context,
                    appWidgetId, // Unique request code per widget instance
                    leftIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.left_calendar_container, leftPendingIntent)
            }
        }

        // Right Side Click: Launch System Clock
        val clockIntent = context.packageManager.getLaunchIntentForPackage("com.android.deskclock")

        if (clockIntent != null) {
            val rightPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 10000, // Distinct request code from the left side
                clockIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.right_clock_overlay, rightPendingIntent)
        }

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
class DigitalCalendarWidgetProvider : CalendarWidgetProvider()
class MechanicalCalendarWidgetProvider : CalendarWidgetProvider()

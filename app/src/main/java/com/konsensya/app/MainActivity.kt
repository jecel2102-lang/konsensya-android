package com.konsensya.app

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import java.util.Calendar

class MainActivity : Activity() {
    private lateinit var message: EditText
    private lateinit var dateText: TextView
    private lateinit var timeText: TextView
    private val calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createChannel()
        requestNotificationPermission()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 48, 36, 32)
            setBackgroundColor(0xFFF4EFFF.toInt())
        }

        layout.addView(TextView(this).apply {
            text = "KONSENSYA ♡"
            textSize = 28f
            setTextColor(0xFF75459B.toInt())
        })

        layout.addView(TextView(this).apply {
            text = "A gentle reminder for your day."
            textSize = 16f
            setPadding(0, 12, 0, 20)
        })

        message = EditText(this).apply {
            hint = "Reminder message"
            setSingleLine(true)
        }
        layout.addView(message)

        dateText = TextView(this).apply {
            textSize = 16f
            setPadding(0, 18, 0, 10)
        }
        layout.addView(dateText)

        layout.addView(Button(this).apply {
            text = "Choose date"
            setOnClickListener { chooseDate() }
        })

        timeText = TextView(this).apply {
            textSize = 16f
            setPadding(0, 18, 0, 10)
        }
        layout.addView(timeText)

        layout.addView(Button(this).apply {
            text = "Choose time"
            setOnClickListener { chooseTime() }
        })

        layout.addView(Button(this).apply {
            text = "Save reminder"
            setOnClickListener { scheduleReminder() }
        })

        layout.addView(TextView(this).apply {
            text = "Allow notifications when asked. Android may also ask you to allow exact alarms in Settings."
            textSize = 13f
            setPadding(0, 18, 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(layout) })
        updateDate()
        updateTime()
    }

    private fun chooseDate() {
        DatePickerDialog(
            this,
            { _, year, month, day ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, day)
                updateDate()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun chooseTime() {
        TimePickerDialog(
            this,
            { _, hour, minute ->
                calendar.set(Calendar.HOUR_OF_DAY, hour)
                calendar.set(Calendar.MINUTE, minute)
                calendar.set(Calendar.SECOND, 0)
                updateTime()
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false
        ).show()
    }

    private fun updateDate() {
        dateText.text = "Date: %04d-%02d-%02d".format(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun updateTime() {
        timeText.text = "Time: %02d:%02d".format(
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE)
        )
    }

    private fun scheduleReminder() {
        val text = message.text.toString().trim()

        if (text.isEmpty()) {
            message.error = "Enter a reminder"
            return
        }

        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            Toast.makeText(this, "Choose a future date and time.", Toast.LENGTH_LONG).show()
            return
        }

        val alarm = getSystemService(ALARM_SERVICE) as AlarmManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !alarm.canScheduleExactAlarms()) {
            startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            Toast.makeText(
                this,
                "Allow alarms in Settings, then save the reminder again.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val intent = Intent(this, ReminderReceiver::class.java)
            .putExtra("message", text)

        val pending = PendingIntent.getBroadcast(
            this,
            calendar.timeInMillis.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarm.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            pending
        )

        Toast.makeText(this, "Reminder scheduled!", Toast.LENGTH_LONG).show()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                101
            )
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "reminders",
                "KONSENSYA reminders",
                NotificationManager.IMPORTANCE_HIGH
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }
}
package com.vexoriant.ovix

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("ovix_reminders", "OVIX reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val text = intent.getStringExtra("text") ?: "Your reminder is due."
        val notification = NotificationCompat.Builder(context, "ovix_reminders")
            .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("OVIX reminder").setContentText(text)
            .setAutoCancel(true).build()
        manager.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }
}

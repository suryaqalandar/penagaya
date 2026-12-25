package com.penagaya.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.penagaya.data.ReminderPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first

/**
 * Receiver untuk menjadwalkan ulang notifikasi setelah device reboot
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || 
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            intent.action == Intent.ACTION_PACKAGE_REPLACED) {
            
            // Buat channel notifikasi
            ReminderNotificationManager.createNotificationChannel(context)
            
            // Jadwalkan ulang notifikasi harian
            ReminderNotificationManager.scheduleDailyActivityReminder(context)

            // Jadwalkan ulang pengingat presensi
            PresensiReminder.schedule(context)
            SkpPengingat.jadwalkan(context)
            
            // Jadwalkan ulang semua reminder dari penyimpanan
            try {
                runBlocking {
                    val remindersJson = ReminderPreferences.getRemindersJson(context).first()
                    remindersJson?.let { json ->
                        if (json.isNotEmpty()) {
                            val gson = Gson()
                            val type = object : TypeToken<Map<String, List<String>>>() {}.type
                            val parsed: Map<String, List<String>> = gson.fromJson(json, type)
                            val remindersMap = mutableMapOf<LocalDate, List<String>>()
                            parsed.forEach { (k, v) -> 
                                remindersMap[LocalDate.parse(k)] = v
                            }
                            ReminderNotificationManager.rescheduleAllReminders(context, remindersMap)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("BootReceiver", "Error rescheduling reminders: ${e.message}")
            }
        }
    }
}


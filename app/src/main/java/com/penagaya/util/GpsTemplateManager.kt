package com.penagaya.util

import android.content.Context
import org.json.JSONArray

object GpsTemplateManager {
    private const val PREFS_NAME = "penagaya_gps_templates"
    private const val KEY_CUSTOM_TEMPLATES = "custom_templates_list"

    fun getCustomTemplates(context: Context): List<String> {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val jsonStr = prefs.getString(KEY_CUSTOM_TEMPLATES, null) ?: return emptyList()
            val array = JSONArray(jsonStr)
            val list = mutableListOf<String>()
            for (i in 0 until array.length()) {
                val item = array.optString(i)
                if (item.isNotBlank()) list.add(item)
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun addCustomTemplate(context: Context, template: String): Boolean {
        val trimmed = template.trim()
        if (trimmed.isBlank()) return false
        val current = getCustomTemplates(context).toMutableList()
        if (!current.contains(trimmed)) {
            current.add(0, trimmed) // Tambahkan ke paling depan
            saveList(context, current)
            return true
        }
        return false
    }

    fun removeCustomTemplate(context: Context, template: String) {
        val current = getCustomTemplates(context).toMutableList()
        if (current.remove(template)) {
            saveList(context, current)
        }
    }

    fun setAllTemplates(context: Context, list: List<String>) {
        saveList(context, list)
    }

    private fun saveList(context: Context, list: List<String>) {
        val array = JSONArray()
        list.forEach { array.put(it) }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CUSTOM_TEMPLATES, array.toString()).apply()
    }
}

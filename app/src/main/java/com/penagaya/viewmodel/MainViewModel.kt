package com.penagaya.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.penagaya.data.database.entity.Activity
import com.penagaya.data.database.entity.Note
import com.penagaya.data.database.entity.UserProfile
import com.penagaya.data.repository.PenagayaRepository
import com.penagaya.util.Logger
import com.penagaya.util.AppMonitor
import com.penagaya.data.ReminderPreferences
import com.penagaya.util.ErrorHandler
import com.penagaya.util.ReminderNotificationManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Calendar
import android.content.Context
import com.penagaya.data.ProfilePreferences
import com.penagaya.data.FormHistoryPreferences
import com.penagaya.data.TemplatePreferences
import com.penagaya.data.CalendarPreferences
import com.penagaya.data.AiPreferences
import com.penagaya.util.GpsTemplateManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first

class MainViewModel(private val repository: PenagayaRepository, private val context: Context) : ViewModel() {

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()

    private val _activities = MutableStateFlow<List<Activity>>(emptyList())
    val activities: StateFlow<List<Activity>> = _activities.asStateFlow()

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterDate = MutableStateFlow<Long?>(null)
    val filterDate: StateFlow<Long?> = _filterDate.asStateFlow()

    private val _selectedMonth = MutableStateFlow<Int?>(null)
    val selectedMonth: StateFlow<Int?> = _selectedMonth.asStateFlow()
    private val _selectedYear = MutableStateFlow<Int?>(null)
    val selectedYear: StateFlow<Int?> = _selectedYear.asStateFlow()

    private val _profileImageUri = MutableStateFlow<String?>(null)
    val profileImageUri: StateFlow<String?> = _profileImageUri.asStateFlow()

    private val _customWallpaperUri = MutableStateFlow<String?>(null)
    val customWallpaperUri: StateFlow<String?> = _customWallpaperUri.asStateFlow()

    private val _navigateToPusaka = MutableStateFlow(false)
    val navigateToPusaka: StateFlow<Boolean> = _navigateToPusaka.asStateFlow()

    // Teks yang dibagikan dari aplikasi lain → dibuka sebagai catatan baru
    private val _sharedNoteText = MutableStateFlow<String?>(null)
    val sharedNoteText: StateFlow<String?> = _sharedNoteText.asStateFlow()

    fun receiveSharedText(text: String) {
        _sharedNoteText.value = text
    }

    fun onSharedTextConsumed() {
        _sharedNoteText.value = null
    }

    fun requestNavigateToPusaka() {
        _navigateToPusaka.value = true
    }

    fun onPusakaNavigated() {
        _navigateToPusaka.value = false
    }

    init {
        Logger.info("MainViewModel initialized", "PenagayaApp-ViewModel")
        
        viewModelScope.launch {
            try {
                repository.getUserProfile().collectLatest {
                    _userProfile.value = it
                    Logger.debug("User profile loaded: ${it?.name}", "PenagayaApp-ViewModel")
                }
            } catch (e: Exception) {
                ErrorHandler.handleError(null, "MainViewModel", "loadUserProfile", e)
            }
        }
        
        viewModelScope.launch {
            try {
                combine(_searchQuery, _filterDate, _selectedMonth, _selectedYear) { query, date, month, year ->
                    Triple(query, date, month to year)
                }.collectLatest { (query, date, monthYear) ->
                    val (month, year) = monthYear
                    when {
                        date != null -> {
                            Logger.debug("Loading activities by date: $date", "PenagayaApp-ViewModel")
                            repository.getActivitiesByDate(date).collectLatest {
                                _activities.value = it
                                Logger.debug("Loaded ${it.size} activities for date", "PenagayaApp-ViewModel")
                            }
                        }
                        query.isNotBlank() -> {
                            Logger.debug("Searching activities with query: $query", "PenagayaApp-ViewModel")
                            repository.searchActivities(query).collectLatest {
                                _activities.value = it
                                Logger.debug("Found ${it.size} activities for search", "PenagayaApp-ViewModel")
                            }
                        }
                        month != null && year != null -> {
                            Logger.info("Loading activities for month: $month, year: $year", "PenagayaApp-ViewModel")
                            repository.getAllActivities().collectLatest { allActs ->
                                Logger.info("DEBUG: Total activities in database: ${allActs.size}", "PenagayaApp-ViewModel")
                                
                                val filteredActs = allActs.filter { act ->
                                    val cal = Calendar.getInstance().apply { timeInMillis = act.date }
                                    val actMonth = cal.get(Calendar.MONTH)
                                    val actYear = cal.get(Calendar.YEAR)
                                    val matches = actMonth == month && actYear == year
                                    
                                    if (allActs.size <= 10) { // Log detail jika data sedikit
                                        Logger.info("DEBUG: Activity ${act.id} - Month: $actMonth, Year: $actYear, Matches: $matches", "PenagayaApp-ViewModel")
                                    }
                                    
                                    matches
                                }
                                
                                _activities.value = filteredActs
                                Logger.info("Loaded ${filteredActs.size} activities for month $month, year $year", "PenagayaApp-ViewModel")
                                
                                if (filteredActs.isEmpty() && allActs.isNotEmpty()) {
                                    Logger.warning("No activities found for month $month, year $year, but database has ${allActs.size} total activities", "PenagayaApp-ViewModel")
                                }
                            }
                        }
                        else -> {
                            Logger.debug("Loading activities for current month", "PenagayaApp-ViewModel")
                            repository.getAllActivities().collectLatest { allActs ->
                                val calNow = Calendar.getInstance()
                                val thisMonth = calNow.get(Calendar.MONTH)
                                val thisYear = calNow.get(Calendar.YEAR)
                                _activities.value = allActs.filter { act ->
                                    val cal = Calendar.getInstance().apply { timeInMillis = act.date }
                                    cal.get(Calendar.MONTH) == thisMonth && cal.get(Calendar.YEAR) == thisYear
                                }
                                Logger.debug("Loaded ${_activities.value.size} activities for current month", "PenagayaApp-ViewModel")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                ErrorHandler.handleError(null, "MainViewModel", "loadActivities", e)
            }
        }

        // Load notes
        viewModelScope.launch {
            try {
                repository.getAllNotes().collectLatest {
                    _notes.value = it
                    Logger.debug("Loaded ${it.size} notes", "PenagayaApp-ViewModel")
                }
            } catch (e: Exception) {
                ErrorHandler.handleError(null, "MainViewModel", "loadNotes", e)
            }
        }

        // Ambil URI foto profil dari DataStore
        viewModelScope.launch {
            ProfilePreferences.getProfileImageUri(context).collectLatest { uri ->
                _profileImageUri.value = uri
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        _filterDate.value = null // Clear date filter when searching
    }

    fun onFilterDateChanged(date: Long?) {
        _filterDate.value = date
        _searchQuery.value = "" // Clear search query when filtering
    }

    fun selectMonthYear(month: Int, year: Int) {
        _selectedMonth.value = month
        _selectedYear.value = year
        _searchQuery.value = ""
        _filterDate.value = null
    }

    fun clearMonthYear() {
        _selectedMonth.value = null
        _selectedYear.value = null
    }

    // Fungsi untuk mendapatkan semua activities untuk backup (tanpa filter)
    suspend fun getAllActivitiesForBackup(): List<Activity> {
        return try {
            repository.getAllActivities().first()
        } catch (e: Exception) {
            Logger.error("Failed to get all activities for backup", e, "PenagayaApp-ViewModel")
            emptyList()
        }
    }

    // Fungsi untuk mendapatkan semua notes untuk backup
    suspend fun getAllNotesForBackup(): List<Note> {
        return try {
            repository.getAllNotes().first()
        } catch (e: Exception) {
            Logger.error("Failed to get all notes for backup", e, "PenagayaApp-ViewModel")
            emptyList()
        }
    }



    fun saveUserProfile(
        name: String,
        nip: String,
        position: String,
        rank: String,
        group: String,
        pejabatKuaName: String,
        pejabatKuaNip: String,
        pejabatKuaJabatan: String,
        lokasi: String,
        penyuluhName: String,
        penyuluhNip: String,
        jabatanPegawai: String
    ) {
        viewModelScope.launch {
            try {
                Logger.info("Saving user profile: $name", "PenagayaApp-ViewModel")
                AppMonitor.trackFeatureUsage("Profile", "Save")
                
                val profile = UserProfile(
                    name = name,
                    nip = nip,
                    position = position,
                    rank = rank,
                    group = group,
                    pejabatKuaName = pejabatKuaName,
                    pejabatKuaNip = pejabatKuaNip,
                    pejabatKuaJabatan = pejabatKuaJabatan,
                    lokasi = lokasi,
                    penyuluhName = penyuluhName,
                    penyuluhNip = penyuluhNip,
                    jabatanPegawai = jabatanPegawai
                )
                repository.saveUserProfile(profile)
                
                Logger.info("User profile saved successfully", "PenagayaApp-ViewModel")
                
            } catch (e: Exception) {
                ErrorHandler.handleError(null, "MainViewModel", "saveUserProfile", e)
                throw e
            }
        }
    }

    fun addActivity(activityName: String, workDescription: String, quantity: String = "", date: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            try {
                Logger.info("Adding new activity: $activityName", "PenagayaApp-ViewModel")
                AppMonitor.trackFeatureUsage("Activity", "Add")
                
                val activity = Activity(activityName = activityName, workDescription = workDescription, quantity = quantity, date = date)
                repository.addActivity(activity)
                
                Logger.info("Activity added successfully", "PenagayaApp-ViewModel")
                
            } catch (e: Exception) {
                ErrorHandler.handleError(null, "MainViewModel", "addActivity", e)
                throw e
            }
        }
    }

    fun addActivity(activityName: String, workDescription: String, date: Long) {
        addActivity(activityName, workDescription, "", date)
    }

    fun updateActivity(activity: Activity) {
        viewModelScope.launch {
            try {
                Logger.info("Updating activity: ${activity.id}", "PenagayaApp-ViewModel")
                AppMonitor.trackFeatureUsage("Activity", "Update")
                
                repository.updateActivity(activity)
                
                Logger.info("Activity updated successfully", "PenagayaApp-ViewModel")
                
            } catch (e: Exception) {
                ErrorHandler.handleError(null, "MainViewModel", "updateActivity", e)
                throw e
            }
        }
    }

    fun deleteActivity(activity: Activity) {
        viewModelScope.launch {
            try {
                Logger.info("Deleting activity: ${activity.id}", "PenagayaApp-ViewModel")
                AppMonitor.trackFeatureUsage("Activity", "Delete")
                
                repository.deleteActivity(activity)
                
                Logger.info("Activity deleted successfully", "PenagayaApp-ViewModel")
                
            } catch (e: Exception) {
                ErrorHandler.handleError(null, "MainViewModel", "deleteActivity", e)
                throw e
            }
        }
    }

    fun saveProfileImageUri(uri: String) {
        viewModelScope.launch {
            ProfilePreferences.setProfileImageUri(context, uri)
        }
    }

    fun setCustomWallpaperUri(uri: String?) {
        _customWallpaperUri.value = uri
    }

    // Note functions
    fun addNote(title: String, content: String, iconName: String, color: String, alignment: String, textSize: Float) {
        viewModelScope.launch {
            try {
                Logger.info("Adding new note: $title", "PenagayaApp-ViewModel")
                AppMonitor.trackFeatureUsage("Note", "Add")
                
                val note = Note(
                    title = title,
                    content = content,
                    iconName = iconName,
                    color = color,
                    alignment = alignment,
                    textSize = textSize
                )
                repository.addNote(note)
                
                Logger.info("Note added successfully", "PenagayaApp-ViewModel")
                
            } catch (e: Exception) {
                ErrorHandler.handleError(null, "MainViewModel", "addNote", e)
                throw e
            }
        }
    }

    fun updateNote(note: Note, alignment: String, textSize: Float) {
        viewModelScope.launch {
            try {
                Logger.info("Updating note: ${note.id}", "PenagayaApp-ViewModel")
                AppMonitor.trackFeatureUsage("Note", "Update")
                
                val updatedNote = note.copy(updatedAt = System.currentTimeMillis(), alignment = alignment, textSize = textSize)
                repository.updateNote(updatedNote)
                
                Logger.info("Note updated successfully", "PenagayaApp-ViewModel")
                
            } catch (e: Exception) {
                ErrorHandler.handleError(null, "MainViewModel", "updateNote", e)
                throw e
            }
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            try {
                Logger.info("Deleting note: ${note.id}", "PenagayaApp-ViewModel")
                AppMonitor.trackFeatureUsage("Note", "Delete")
                
                repository.deleteNote(note)
                
                Logger.info("Note deleted successfully", "PenagayaApp-ViewModel")
                
            } catch (e: Exception) {
                ErrorHandler.handleError(null, "MainViewModel", "deleteNote", e)
                throw e
            }
        }
    }

    fun toggleNoteFavorite(note: Note) {
        viewModelScope.launch {
            try {
                val updatedNote = note.copy(isFavorite = !note.isFavorite, updatedAt = System.currentTimeMillis())
                repository.updateNote(updatedNote)
            } catch (e: Exception) {
                ErrorHandler.handleError(null, "MainViewModel", "toggleNoteFavorite", e)
            }
        }
    }

    fun clearAllActivities() {
        viewModelScope.launch {
            try {
                Logger.info("Clearing all activities", "PenagayaApp-ViewModel")
                repository.deleteAllActivities()
                Logger.info("All activities cleared successfully", "PenagayaApp-ViewModel")
            } catch (e: Exception) {
                ErrorHandler.handleError(null, "MainViewModel", "clearAllActivities", e)
            }
        }
    }

    // Fungsi restore data dari backup
    /** Selama data sedang dimasukkan, backup otomatis menunggu: berkasnya tidak boleh terisi data yang baru separuh masuk. */
    @Volatile var memulihkan = false
        private set

    fun restoreFromBackup(backupData: Map<*, *>): kotlinx.coroutines.Job {
        memulihkan = true
        return viewModelScope.launch {
            try {
                Logger.info("Starting restore from backup", "PenagayaApp-ViewModel")
                
                // Log struktur backup data
                Logger.info("Backup data keys: ${backupData.keys}", "PenagayaApp-ViewModel")
                Logger.info("Activities type: ${backupData["activities"]?.javaClass?.simpleName}", "PenagayaApp-ViewModel")
                Logger.info("Notes type: ${backupData["notes"]?.javaClass?.simpleName}", "PenagayaApp-ViewModel")
                
                // Restore userProfile
                val userProfileMap = backupData["userProfile"] as? Map<*, *>
                userProfileMap?.let {
                    val profile = UserProfile(
                        name = it["name"]?.toString() ?: "",
                        nip = it["nip"]?.toString() ?: "",
                        position = it["position"]?.toString() ?: "",
                        rank = it["rank"]?.toString() ?: "",
                        group = it["group"]?.toString() ?: "",
                        pejabatKuaName = it["pejabatKuaName"]?.toString() ?: "",
                        pejabatKuaNip = it["pejabatKuaNip"]?.toString() ?: "",
                        pejabatKuaJabatan = it["pejabatKuaJabatan"]?.toString() ?: "",
                        lokasi = it["lokasi"]?.toString() ?: "",
                        penyuluhName = it["penyuluhName"]?.toString() ?: "",
                        penyuluhNip = it["penyuluhNip"]?.toString() ?: "",
                        jabatanPegawai = it["jabatanPegawai"]?.toString() ?: ""
                    )
                    repository.saveUserProfile(profile)
                    Logger.info("UserProfile restored successfully", "PenagayaApp-ViewModel")
                }
                
                // Restore activities
                val activitiesList = backupData["activities"] as? List<Map<*, *>>
                activitiesList?.let { list ->
                    repository.deleteAllActivities()
                    var successCount = 0
                    list.forEach { map ->
                        try {
                            val activity = Activity(
                                id = when (val idValue = map["id"]) {
                                    is Long -> idValue
                                    is Int -> idValue.toLong()
                                    is Double -> idValue.toLong()
                                    is String -> idValue.toLongOrNull() ?: 0L
                                    else -> 0L
                                },
                                activityName = map["activityName"]?.toString() ?: "",
                                workDescription = map["workDescription"]?.toString() ?: "",
                                date = when (val dateValue = map["date"]) {
                                    is Long -> dateValue
                                    is Int -> dateValue.toLong()
                                    is Double -> dateValue.toLong()
                                    is String -> dateValue.toLongOrNull() ?: 0L
                                    else -> 0L
                                }
                            )
                            repository.addActivity(activity)
                            successCount++
                        } catch (e: Exception) {
                            Logger.error("Failed to restore activity: ${map}", e, "PenagayaApp-ViewModel")
                        }
                    }
                    Logger.info("$successCount/${list.size} activities restored successfully", "PenagayaApp-ViewModel")
                } ?: run {
                    Logger.warning("No activities found in backup data", "PenagayaApp-ViewModel")
                }
                
                // Restore notes
                val notesList = backupData["notes"] as? List<Map<*, *>>
                notesList?.let { list ->
                    repository.deleteAllNotes()
                    list.forEach { map ->
                        val note = Note(
                            id = when (val idValue = map["id"]) {
                                is Long -> idValue
                                is Int -> idValue.toLong()
                                is Double -> idValue.toLong()
                                is String -> idValue.toLongOrNull() ?: 0L
                                else -> 0L
                            },
                            title = map["title"]?.toString() ?: "",
                            content = map["content"]?.toString() ?: "",
                            iconName = map["iconName"]?.toString() ?: "Note",
                            color = map["color"]?.toString() ?: "#2196F3",
                            alignment = map["alignment"]?.toString() ?: "Start",
                            textSize = when (val textSizeValue = map["textSize"]) {
                                is Float -> textSizeValue
                                is Double -> textSizeValue.toFloat()
                                is Int -> textSizeValue.toFloat()
                                is String -> textSizeValue.toFloatOrNull() ?: 16f
                                else -> 16f
                            },
                            isFavorite = map["isFavorite"] as? Boolean ?: false,
                            createdAt = when (val createdAtValue = map["createdAt"]) {
                                is Long -> createdAtValue
                                is Int -> createdAtValue.toLong()
                                is Double -> createdAtValue.toLong()
                                is String -> createdAtValue.toLongOrNull() ?: System.currentTimeMillis()
                                else -> System.currentTimeMillis()
                            },
                            updatedAt = when (val updatedAtValue = map["updatedAt"]) {
                                is Long -> updatedAtValue
                                is Int -> updatedAtValue.toLong()
                                is Double -> updatedAtValue.toLong()
                                is String -> updatedAtValue.toLongOrNull() ?: System.currentTimeMillis()
                                else -> System.currentTimeMillis()
                            }
                        )
                        repository.addNote(note)
                    }
                    Logger.info("${list.size} notes restored successfully", "PenagayaApp-ViewModel")
                }
                
                // Restore reminders (calendar notes)
                val remindersJson = backupData["reminders"] as? String
                remindersJson?.let { json ->
                    try {
                        ReminderPreferences.setRemindersJson(context, json)
                        // Jadwalkan ulang notifikasi untuk semua reminders yang di-restore
                        val gson = Gson()
                        val type = object : TypeToken<Map<String, List<String>>>() {}.type
                        val parsed: Map<String, List<String>> = gson.fromJson(json, type)
                        val remindersMap = mutableMapOf<LocalDate, List<String>>()
                        parsed.forEach { (k, v) -> 
                            remindersMap[LocalDate.parse(k)] = v
                        }
                        ReminderNotificationManager.rescheduleAllReminders(context, remindersMap)
                    } catch (_: Exception) { }
                }
                
                // Restore form auto-fill history
                val formHistory = backupData["formHistory"] as? Map<*, *>
                if (formHistory != null) {
                    try {
                        FormHistoryPreferences.restoreAllHistoryFromBackup(context, formHistory)
                        Logger.info("Form auto-fill history restored successfully", "PenagayaApp-ViewModel")
                    } catch (e: Exception) {
                        Logger.error("Failed to restore form history", e, "PenagayaApp-ViewModel")
                    }
                }

                // Restore custom templates (bukti dukung)
                val templatesJson = backupData["templates"] as? String
                if (!templatesJson.isNullOrEmpty()) {
                    try {
                        TemplatePreferences.restoreTemplatesJson(context, templatesJson)
                        Logger.info("Bukti dukung templates restored successfully", "PenagayaApp-ViewModel")
                    } catch (e: Exception) {
                        Logger.error("Failed to restore templates", e, "PenagayaApp-ViewModel")
                    }
                }

                // Restore web autofill credentials
                val autofillCredentials = backupData["autofillCredentials"] as? Map<*, *>
                if (autofillCredentials != null) {
                    try {
                        (autofillCredentials["epa"] as? Map<*, *>)?.let { epa ->
                            context.getSharedPreferences("epa_account_prefs", Context.MODE_PRIVATE).edit()
                                .putString("saved_username", epa["saved_username"]?.toString())
                                .putString("saved_password", epa["saved_password"]?.toString())
                                .apply()
                        }
                        (autofillCredentials["pusaka"] as? Map<*, *>)?.let { pusaka ->
                            context.getSharedPreferences("pusaka_credentials", Context.MODE_PRIVATE).edit()
                                .putString("saved_username", pusaka["saved_username"]?.toString())
                                .putString("saved_password", pusaka["saved_password"]?.toString())
                                .apply()
                        }
                        (autofillCredentials["asnDigital"] as? Map<*, *>)?.let { asn ->
                            context.getSharedPreferences("asn_digital_credentials", Context.MODE_PRIVATE).edit()
                                .putString("saved_username", asn["saved_username"]?.toString())
                                .putString("saved_password", asn["saved_password"]?.toString())
                                .apply()
                        }
                        (autofillCredentials["ssoKemenag"] as? Map<*, *>)?.let { sso ->
                            context.getSharedPreferences("sso_kemenag_credentials", Context.MODE_PRIVATE).edit()
                                .putString("saved_username", sso["saved_username"]?.toString())
                                .putString("saved_password", sso["saved_password"]?.toString())
                                .apply()
                        }
                        Logger.info("Web autofill credentials restored", "PenagayaApp-ViewModel")
                    } catch (e: Exception) {
                        Logger.error("Failed to restore web credentials", e, "PenagayaApp-ViewModel")
                    }
                }

                // Restore Pusaka browser prefs (presensi & ghost location)
                val pusakaPrefs = backupData["pusakaPrefs"] as? Map<*, *>
                if (pusakaPrefs != null) {
                    try {
                        val editor = context.getSharedPreferences("pusaka_browser_prefs", Context.MODE_PRIVATE).edit()
                        if (pusakaPrefs.containsKey("ghost_active")) {
                            editor.putBoolean("ghost_active", pusakaPrefs["ghost_active"] as? Boolean ?: false)
                        }
                        if (pusakaPrefs.containsKey("ghost_lat")) {
                            editor.putString("ghost_lat", pusakaPrefs["ghost_lat"]?.toString())
                        }
                        if (pusakaPrefs.containsKey("ghost_lng")) {
                            editor.putString("ghost_lng", pusakaPrefs["ghost_lng"]?.toString())
                        }
                        if (pusakaPrefs.containsKey("ghost_acc")) {
                            editor.putString("ghost_acc", pusakaPrefs["ghost_acc"]?.toString() ?: "3.0")
                        }
                        if (pusakaPrefs.containsKey("ghost_label")) {
                            editor.putString("ghost_label", pusakaPrefs["ghost_label"]?.toString())
                        }
                        editor.apply()
                    } catch (e: Exception) {
                        Logger.error("Failed to restore Pusaka prefs", e, "PenagayaApp-ViewModel")
                    }
                }

                // Restore GPS templates
                val gpsTemplatesList = backupData["gpsTemplates"] as? List<*>
                if (gpsTemplatesList != null) {
                    try {
                        val templates = gpsTemplatesList.mapNotNull { it?.toString() }
                        GpsTemplateManager.setAllTemplates(context, templates)
                    } catch (e: Exception) {
                        Logger.error("Failed to restore GPS templates", e, "PenagayaApp-ViewModel")
                    }
                }

                // Restore Pi7 prefs
                val pi7Prefs = backupData["pi7Prefs"] as? Map<*, *>
                if (pi7Prefs != null) {
                    try {
                        val editor = context.getSharedPreferences("pi7_prefs", Context.MODE_PRIVATE).edit()
                        pi7Prefs.forEach { (k, v) ->
                            val key = k?.toString() ?: return@forEach
                            when (v) {
                                is Boolean -> editor.putBoolean(key, v)
                                is Float -> editor.putFloat(key, v)
                                is Number -> editor.putInt(key, v.toInt())
                                is String -> editor.putString(key, v)
                            }
                        }
                        editor.apply()
                    } catch (e: Exception) {
                        Logger.error("Failed to restore Pi7 prefs", e, "PenagayaApp-ViewModel")
                    }
                }

                // Restore Theme prefs
                val themePrefs = backupData["themePrefs"] as? Map<*, *>
                if (themePrefs != null) {
                    try {
                        val editor = context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).edit()
                        themePrefs.forEach { (k, v) ->
                            val key = k?.toString() ?: return@forEach
                            when (v) {
                                is Boolean -> editor.putBoolean(key, v)
                                is Float -> editor.putFloat(key, v)
                                is Number -> editor.putInt(key, v.toInt())
                                is String -> editor.putString(key, v)
                            }
                        }
                        editor.apply()
                    } catch (e: Exception) {
                        Logger.error("Failed to restore theme prefs", e, "PenagayaApp-ViewModel")
                    }
                }

                // Restore App prefs
                val appPrefs = backupData["appPrefs"] as? Map<*, *>
                if (appPrefs != null) {
                    try {
                        val editor = context.getSharedPreferences("penagaya_prefs", Context.MODE_PRIVATE).edit()
                        appPrefs.forEach { (k, v) ->
                            val key = k?.toString() ?: return@forEach
                            if (key == "backup_uri") return@forEach
                            if (key == "note_text_size") {
                                val floatVal = (v as? Number)?.toFloat() ?: v?.toString()?.toFloatOrNull() ?: 16f
                                editor.putFloat(key, floatVal)
                            } else {
                                when (v) {
                                    is Boolean -> editor.putBoolean(key, v)
                                    is Float -> editor.putFloat(key, v)
                                    is Number -> editor.putInt(key, v.toInt())
                                    is String -> editor.putString(key, v)
                                }
                            }
                        }
                        editor.apply()
                    } catch (e: Exception) {
                        Logger.error("Failed to restore app prefs", e, "PenagayaApp-ViewModel")
                    }
                }

                // Restore signatures
                val signatures = backupData["signatures"] as? Map<*, *>
                if (signatures != null) {
                    try {
                        signatures["signature_pegawai"]?.toString()?.let { b64 ->
                            if (b64.isNotBlank()) {
                                val bytes = android.util.Base64.decode(b64, android.util.Base64.NO_WRAP)
                                val file = java.io.File(context.filesDir, "signature_pegawai.png")
                                file.writeBytes(bytes)
                            }
                        }
                        signatures["signature_atasan"]?.toString()?.let { b64 ->
                            if (b64.isNotBlank()) {
                                val bytes = android.util.Base64.decode(b64, android.util.Base64.NO_WRAP)
                                val file = java.io.File(context.filesDir, "signature_atasan.png")
                                file.writeBytes(bytes)
                            }
                        }
                        Logger.info("Signatures restored successfully", "PenagayaApp-ViewModel")
                    } catch (e: Exception) {
                        Logger.error("Failed to restore signatures", e, "PenagayaApp-ViewModel")
                    }
                }

                // Restore RT/RW Kamera GPS (digabung dengan yang sudah ada)
                (backupData["rtRw"] as? String)?.let { raw ->
                    try {
                        val n = com.penagaya.util.RtRwStore.importJson(context, raw)
                        Logger.info("Restored $n RT/RW points", "PenagayaApp-ViewModel")
                    } catch (e: Exception) {
                        Logger.error("Failed to restore RT/RW", e, "PenagayaApp-ViewModel")
                    }
                }

                // RHK yang disusun untuk SKP tahun baru
                (backupData["skpSusunan"] as? String)?.let { raw -> runCatching { com.penagaya.util.SkpSusun.pulihkan(context, raw) }.onFailure { Logger.error("Failed to restore SKP plan", null, "PenagayaApp-ViewModel") } }
                (backupData["skpFolder"] as? String)?.let { raw -> runCatching { com.penagaya.util.SkpSusun.pulihkanFolder(context, raw) }.onFailure { Logger.error("Failed to restore SKP folders", null, "PenagayaApp-ViewModel") } }
                (backupData["skpLampiran"] as? String)?.let { raw -> runCatching { com.penagaya.util.SkpSusun.pulihkanLampiran(context, raw) }.onFailure { Logger.error("Failed to restore SKP attachment", null, "PenagayaApp-ViewModel") } }

                (backupData["penaSampai"] as? String)?.let { raw -> runCatching { com.penagaya.util.PenaSampai.pulihkan(context, raw) }.onFailure { Logger.error("Failed to restore Pena deliveries", null, "PenagayaApp-ViewModel") } }
                (backupData["penaKoreksi"] as? String)?.let { raw -> runCatching { com.penagaya.util.PenaKoreksi.pulihkan(context, raw) }.onFailure { Logger.error("Failed to restore Pena corrections", null, "PenagayaApp-ViewModel") } }

                // Restore Hijri offset
                val hijriOffset = when (val h = backupData["hijriOffset"]) {
                    is Number -> h.toInt()
                    is String -> h.toIntOrNull()
                    else -> null
                }
                if (hijriOffset != null) {
                    try {
                        CalendarPreferences.setHijriOffsetDays(context, hijriOffset)
                    } catch (e: Exception) {
                        Logger.error("Failed to restore Hijri offset", e, "PenagayaApp-ViewModel")
                    }
                }

                // Restore AI API Key
                val aiApiKey = backupData["aiApiKey"]?.toString()
                if (!aiApiKey.isNullOrEmpty()) {
                    try {
                        AiPreferences.saveApiKey(context, aiApiKey)
                    } catch (e: Exception) {
                        Logger.error("Failed to restore AI key", e, "PenagayaApp-ViewModel")
                    }
                }
                
                // Restore kunci Claude & ChatGPT untuk Pena AI
                listOf(
                    "claudeApiKey" to com.penagaya.util.PenaAi.Provider.CLAUDE,
                    "openaiApiKey" to com.penagaya.util.PenaAi.Provider.OPENAI,
                    "sandbaseApiKey" to com.penagaya.util.PenaAi.Provider.SANDBASE,
                    "mnemonicApiKey" to com.penagaya.util.PenaAi.Provider.MNEMONIC
                ).forEach { (field, provider) ->
                    val k = backupData[field]?.toString()
                    if (!k.isNullOrEmpty()) runCatching { AiPreferences.saveKey(context, provider, k) }
                }
                // Foto profil beranda (bila ada di cadangan)
                runCatching { com.penagaya.ui.ProfilePhoto.importBase64(context, backupData["profilePhoto"]?.toString()) }
                AiPreferences.parseOrder(backupData["aiProviderOrder"]?.toString()).takeIf { it.isNotEmpty() }?.let { o -> runCatching { AiPreferences.saveOrder(context, o) } }

                Logger.info("Restore completed successfully", "PenagayaApp-ViewModel")
            } catch (e: Exception) {
                Logger.error("Restore failed", e, "PenagayaApp-ViewModel")
                ErrorHandler.handleError(null, "MainViewModel", "restoreFromBackup", e)
            } finally {
                memulihkan = false
            }
        }
    }
}

class MainViewModelFactory(private val repository: PenagayaRepository, private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
} 
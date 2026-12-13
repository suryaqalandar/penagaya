package com.penagaya.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.penagaya.data.ActivityDayKey
import com.penagaya.data.ActivityWorkTemplate
import com.penagaya.data.ActivityWorkTemplatePreferences
import java.util.Calendar

/**
 * Helper untuk mengganti bagian nama materi di dalam kalimat uraian pekerjaan secara cerdas tanpa merusak struktur kalimat.
 */
fun replaceMateriInWork(currentWork: String, targetMateri: String): String {
    if (currentWork.isBlank()) {
        return "Melaksanakan bimbingan dan penyuluhan agama Islam materi $targetMateri kepada jamaah [Nama Majelis] secara tatap muka."
    }
    val regexKepada = Regex("""materi\s+.*?\s+kepada""", RegexOption.IGNORE_CASE)
    if (regexKepada.containsMatchIn(currentWork)) {
        return currentWork.replace(regexKepada, "materi $targetMateri kepada")
    }
    val regexSecara = Regex("""materi\s+.*?\s+secara""", RegexOption.IGNORE_CASE)
    if (regexSecara.containsMatchIn(currentWork)) {
        return currentWork.replace(regexSecara, "materi $targetMateri secara")
    }
    val regexMateri = Regex("""materi\s+[^,\.\n]+""", RegexOption.IGNORE_CASE)
    if (regexMateri.containsMatchIn(currentWork)) {
        return currentWork.replace(regexMateri, "materi $targetMateri")
    }
    return "$currentWork (materi $targetMateri)"
}

@Composable
fun ActivityWorkTemplateSection(
    isDarkTheme: Boolean,
    selectedDate: Long,
    activityName: String,
    workDescription: String,
    onApplyTemplate: (String, String) -> Unit,
    onUpdateWorkDescription: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Data semua template dari SharedPreferences
    var templates by remember {
        mutableStateOf(ActivityWorkTemplatePreferences.getTemplates(context))
    }

    // Hari dari tanggal yang sedang dipilih pada form
    val dayKeyFromDate = remember(selectedDate) {
        val cal = Calendar.getInstance().apply { timeInMillis = selectedDate }
        ActivityDayKey.fromCalendarDay(cal.get(Calendar.DAY_OF_WEEK))
    }

    // Tab yang sedang aktif dilihat oleh user
    var activeTabCode by rememberSaveable {
        mutableStateOf(dayKeyFromDate.code)
    }

    // Sinkronkan tab ketika selectedDate berganti (kecuali jika user sedang sengaja melihat KONDISIONAL)
    LaunchedEffect(selectedDate) {
        val newDay = ActivityDayKey.fromCalendarDay(
            Calendar.getInstance().apply { timeInMillis = selectedDate }.get(Calendar.DAY_OF_WEEK)
        )
        if (activeTabCode != ActivityDayKey.KONDISIONAL.code) {
            activeTabCode = newDay.code
        }
    }

    // Dialog state: Tambah / Edit template
    var templateToEdit by remember { mutableStateOf<ActivityWorkTemplate?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }

    // Dialog state: Pindah Hari
    var templateToMove by remember { mutableStateOf<ActivityWorkTemplate?>(null) }
    var showMoveDayDialog by remember { mutableStateOf(false) }

    // Dialog state: Salin ke Hari Lain
    var templateToCopy by remember { mutableStateOf<ActivityWorkTemplate?>(null) }
    var showCopyDayDialog by remember { mutableStateOf(false) }

    // Dialog state: Reset ke Default
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    // Dialog state: Konfirmasi Hapus
    var templateToDelete by remember { mutableStateOf<ActivityWorkTemplate?>(null) }

    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textMuted = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    // Palet warna chip materi
    val materiList = remember {
        listOf(
            "Al-Qur'an" to "Al-Qur'an (tajwid/tahsin)",
            "Fikih Ibadah" to "Fikih Ibadah praktis",
            "Aqidah & Akhlak" to "Aqidah dan Akhlakul Karimah",
            "Keluarga Sakinah" to "pembinaan Keluarga Sakinah",
            "Moderasi Beragama" to "Moderasi Beragama dan wawasan kebangsaan",
            "Zakat & Wakaf" to "literasi Zakat, Infaq, Sedekah, dan Wakaf"
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
    ) {
        // --- 1. PINNED: BARIS TAB HARI & AKSI (DI ATAS GARIS MERAH, TETAP DIAM SAAT SCROLL) ---
        val scrollState = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tombol Tambah Template Baru
            Box(
                modifier = Modifier
                    .shadow(3.dp, RoundedCornerShape(50), spotColor = Color(0xFF0284C7).copy(alpha = 0.3f))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF00C6FF), Color(0xFF0072FF))
                        ),
                        RoundedCornerShape(50)
                    )
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        templateToEdit = null
                        showEditDialog = true
                    }
                    .padding(horizontal = 14.dp, vertical = 7.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Tambah",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Tambah",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Tab Hari (Kondisional, Senin s/d Minggu)
            ActivityDayKey.values().forEach { dayKey ->
                val isSelected = activeTabCode == dayKey.code
                val isKondisional = dayKey == ActivityDayKey.KONDISIONAL

                val tabBg = when {
                    isSelected && isKondisional -> Brush.horizontalGradient(
                        listOf(Color(0xFFF59E0B), Color(0xFFD97706)) // Amber/Gold
                    )
                    isSelected -> Brush.horizontalGradient(
                        listOf(Color(0xFF00C6FF), Color(0xFF0072FF)) // Vibrant Blue
                    )
                    isDarkTheme -> Brush.horizontalGradient(
                        listOf(Color(0xFF1E293B), Color(0xFF1E293B))
                    )
                    else -> Brush.horizontalGradient(
                        listOf(Color.White, Color.White)
                    )
                }

                val borderModifier = if (!isSelected) {
                    Modifier.border(
                        1.2.dp,
                        if (isKondisional) Color(0xFFF59E0B).copy(alpha = 0.45f)
                        else if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                        RoundedCornerShape(50)
                    )
                } else Modifier

                Box(
                    modifier = Modifier
                        .shadow(
                            elevation = if (isSelected) 5.dp else 1.dp,
                            shape = RoundedCornerShape(50),
                            spotColor = if (isKondisional) Color(0xFFF59E0B).copy(alpha = 0.35f) else Color(0xFF0072FF).copy(alpha = 0.3f)
                        )
                        .then(borderModifier)
                        .background(tabBg, RoundedCornerShape(50))
                        .clip(RoundedCornerShape(50))
                        .clickable { activeTabCode = dayKey.code }
                        .padding(horizontal = 14.dp, vertical = 7.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dayKey.chipLabel,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isSelected -> Color.White
                            isKondisional -> if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFD97706)
                            else -> textColor
                        }
                    )
                }
            }

            // Tombol Reset Bawaan di ujung tab
            Surface(
                onClick = { showResetConfirmDialog = true },
                shape = CircleShape,
                color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                modifier = Modifier.size(32.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Kembalikan Contoh Awal",
                        tint = textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- 2. SCROLLABLE: KONTEN DI BAWAH GARIS MERAH (HANYA INI YANG DI-SCROLL, TAB HARI TETAP DIAM) ---
        val contentScrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(contentScrollState)
                .padding(bottom = 24.dp)
        ) {
            // --- CHIP GANTI MATERI CEPAT (NEUMORPHIC CARD) ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0xFF0F172A).copy(alpha = 0.05f))
                .background(
                    if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.7f) else Color(0xFFF8FAFC),
                    RoundedCornerShape(18.dp)
                )
                .border(
                    1.dp,
                    if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                    RoundedCornerShape(18.dp)
                )
                .padding(13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Ganti Materi Cepat",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
                Text(
                    text = "1x klik untuk ganti tema",
                    fontSize = 11.sp,
                    color = textMuted
                )
            }

            Spacer(modifier = Modifier.height(9.dp))

            val materiScroll = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(materiScroll),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                materiList.forEach { (label, valueString) ->
                    Surface(
                        onClick = {
                            val newWork = replaceMateriInWork(workDescription, valueString)
                            onUpdateWorkDescription(newWork)
                            Toast.makeText(context, "Materi diubah: $label", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(50),
                        color = if (isDarkTheme) Color(0xFF0F172A) else Color.White,
                        shadowElevation = 1.dp,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
                        )
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = textColor,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // --- DAFTAR KARTU TEMPLATE UNTUK TAB AKTIF ---
        val currentTabTemplates = remember(templates, activeTabCode) {
            templates.filter { it.dayKey.equals(activeTabCode, ignoreCase = true) }
        }

        if (currentTabTemplates.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.4f) else Color(0xFFF8FAFC),
                        RoundedCornerShape(18.dp)
                    )
                    .border(
                        1.dp,
                        if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(vertical = 24.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Belum ada template untuk kategori ini.",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = textMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(onClick = {
                        templateToEdit = null
                        showEditDialog = true
                    }) {
                        Text(
                            text = "+ Tambah Template Hari Ini",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                var lastColorIdx = -1
                currentTabTemplates.forEachIndexed { index, tpl ->
                    val (palette, colorIdx) = getPastelTheme(tpl, index, lastColorIdx)
                    lastColorIdx = colorIdx

                    TemplateItemCard(
                        template = tpl,
                        palette = palette,
                        isDarkTheme = isDarkTheme,
                        onApply = {
                            onApplyTemplate(tpl.activityName, tpl.workDescription)
                            Toast.makeText(context, "Template berhasil diterapkan!", Toast.LENGTH_SHORT).show()
                        },
                        onEdit = {
                            templateToEdit = tpl
                            showEditDialog = true
                        },
                        onCopy = {
                            templateToCopy = tpl
                            showCopyDayDialog = true
                        },
                        onMove = {
                            templateToMove = tpl
                            showMoveDayDialog = true
                        },
                        onDelete = {
                            templateToDelete = tpl
                        }
                    )
                }
            }
        }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // --- DIALOG EDIT / TAMBAH TEMPLATE (MODERN PREMIUM) ---
    if (showEditDialog) {
        ModernAddEditTemplateDialog(
            template = templateToEdit,
            defaultDayKey = activeTabCode,
            isDarkTheme = isDarkTheme,
            onDismiss = { showEditDialog = false },
            onSave = { updatedTpl ->
                if (templateToEdit == null) {
                    templates = ActivityWorkTemplatePreferences.addTemplate(context, updatedTpl)
                    Toast.makeText(context, "Template baru ditambahkan", Toast.LENGTH_SHORT).show()
                } else {
                    templates = ActivityWorkTemplatePreferences.updateTemplate(context, updatedTpl)
                    Toast.makeText(context, "Template diperbarui", Toast.LENGTH_SHORT).show()
                }
                showEditDialog = false
            }
        )
    }

    // --- DIALOG PINDAH HARI CEPAT (MODERN PREMIUM) ---
    if (showMoveDayDialog && templateToMove != null) {
        val targetTpl = templateToMove!!
        ModernMoveDayDialog(
            currentDayKey = targetTpl.dayKey,
            isDarkTheme = isDarkTheme,
            onDismiss = { showMoveDayDialog = false },
            onSelectNewDay = { newDayKey ->
                templates = ActivityWorkTemplatePreferences.moveTemplateDay(context, targetTpl.id, newDayKey)
                val dayName = ActivityDayKey.values().firstOrNull { it.code == newDayKey }?.displayName ?: newDayKey
                Toast.makeText(context, "Template dipindahkan ke $dayName", Toast.LENGTH_SHORT).show()
                showMoveDayDialog = false
            }
        )
    }

    // --- DIALOG SALIN KE HARI LAIN (MODERN PREMIUM) ---
    if (showCopyDayDialog && templateToCopy != null) {
        val targetTpl = templateToCopy!!
        ModernCopyDayDialog(
            currentDayKey = targetTpl.dayKey,
            isDarkTheme = isDarkTheme,
            onDismiss = { showCopyDayDialog = false },
            onSelectTargetDay = { targetDayKey ->
                templates = ActivityWorkTemplatePreferences.copyTemplateToDay(context, targetTpl.id, targetDayKey)
                val dayName = ActivityDayKey.values().firstOrNull { it.code == targetDayKey }?.displayName ?: targetDayKey
                Toast.makeText(context, "Template disalin ke $dayName", Toast.LENGTH_SHORT).show()
                showCopyDayDialog = false
            }
        )
    }

    // --- DIALOG KONFIRMASI RESET BAWAAN ---
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = {
                Text("Kembalikan Template Awal?", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Text(
                    "Semua template akan dikembalikan ke daftar bawaan awal standar penyuluh (Majelis Taklim rutin harian, Khutbah Jumat, dan Kondisional). Lanjutkan?",
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        templates = ActivityWorkTemplatePreferences.resetToDefaults(context)
                        showResetConfirmDialog = false
                        Toast.makeText(context, "Template dikembalikan ke bawaan awal", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("Reset", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // --- DIALOG KONFIRMASI HAPUS TEMPLATE ---
    if (templateToDelete != null) {
        val target = templateToDelete!!
        AlertDialog(
            onDismissRequest = { templateToDelete = null },
            title = {
                Text("Hapus Template?", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Text(
                    "Apakah Anda yakin ingin menghapus template \"${target.activityName}\"?",
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        templates = ActivityWorkTemplatePreferences.deleteTemplate(context, target.id)
                        templateToDelete = null
                        Toast.makeText(context, "Template dihapus", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("Hapus", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { templateToDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

/**
 * Palet Warna Pastel Modern untuk Kartu Template Kegiatan
 */
private data class PastelCardTheme(
    val lightBg: Color,
    val lightBorder: Color,
    val darkBg: Color,
    val darkBorder: Color,
    val accentTag: Color,
    val buttonGradient: List<Color>,
    val lightActionBg: Color,
    val darkActionBg: Color
)

private val PASTEL_CARD_THEMES = listOf(
    // 0: Sky Blue (Biru Langit Pastel Lembut)
    PastelCardTheme(
        lightBg = Color(0xFFF0F9FF),
        lightBorder = Color(0xFFBAE6FD),
        darkBg = Color(0xFF0F253B),
        darkBorder = Color(0xFF1E3A8A).copy(alpha = 0.65f),
        accentTag = Color(0xFF0284C7),
        buttonGradient = listOf(Color(0xFF00C6FF), Color(0xFF0072FF)),
        lightActionBg = Color(0xFFE0F2FE),
        darkActionBg = Color(0xFF1E3A8A).copy(alpha = 0.4f)
    ),
    // 1: Mint Emerald (Hijau Daun Mint Pastel)
    PastelCardTheme(
        lightBg = Color(0xFFF0FDF4),
        lightBorder = Color(0xFFBBF7D0),
        darkBg = Color(0xFF0D291F),
        darkBorder = Color(0xFF065F46).copy(alpha = 0.65f),
        accentTag = Color(0xFF16A34A),
        buttonGradient = listOf(Color(0xFF10B981), Color(0xFF059669)),
        lightActionBg = Color(0xFFDCFCE7),
        darkActionBg = Color(0xFF064E3B).copy(alpha = 0.4f)
    ),
    // 2: Warm Peach / Amber (Krem / Oranye Peach Pastel)
    PastelCardTheme(
        lightBg = Color(0xFFFFFBEB),
        lightBorder = Color(0xFFFDE68A),
        darkBg = Color(0xFF2C210E),
        darkBorder = Color(0xFF78350F).copy(alpha = 0.65f),
        accentTag = Color(0xFFD97706),
        buttonGradient = listOf(Color(0xFFF59E0B), Color(0xFFD97706)),
        lightActionBg = Color(0xFFFEF3C7),
        darkActionBg = Color(0xFF78350F).copy(alpha = 0.35f)
    ),
    // 3: Lavender Lilac (Ungu Lavender Pastel)
    PastelCardTheme(
        lightBg = Color(0xFFFAF5FF),
        lightBorder = Color(0xFFE9D5FF),
        darkBg = Color(0xFF25153A),
        darkBorder = Color(0xFF581C87).copy(alpha = 0.65f),
        accentTag = Color(0xFF9333EA),
        buttonGradient = listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9)),
        lightActionBg = Color(0xFFF3E8FF),
        darkActionBg = Color(0xFF581C87).copy(alpha = 0.35f)
    ),
    // 4: Coral Rose (Mawar Coral Pastel)
    PastelCardTheme(
        lightBg = Color(0xFFFFF1F2),
        lightBorder = Color(0xFFFECDD3),
        darkBg = Color(0xFF2E131C),
        darkBorder = Color(0xFF881337).copy(alpha = 0.65f),
        accentTag = Color(0xFFE11D48),
        buttonGradient = listOf(Color(0xFFF43F5E), Color(0xFFBE123C)),
        lightActionBg = Color(0xFFFFE4E6),
        darkActionBg = Color(0xFF881337).copy(alpha = 0.35f)
    ),
    // 5: Ocean Teal (Biru Laut / Toska Pastel)
    PastelCardTheme(
        lightBg = Color(0xFFF0FDFA),
        lightBorder = Color(0xFF99F6E4),
        darkBg = Color(0xFF0C2628),
        darkBorder = Color(0xFF134E4A).copy(alpha = 0.65f),
        accentTag = Color(0xFF0D9488),
        buttonGradient = listOf(Color(0xFF14B8A6), Color(0xFF0F766E)),
        lightActionBg = Color(0xFFCCFBF1),
        darkActionBg = Color(0xFF134E4A).copy(alpha = 0.35f)
    ),
    // 6: Royal Indigo / Periwinkle (Nila Pastel)
    PastelCardTheme(
        lightBg = Color(0xFFEEF2FF),
        lightBorder = Color(0xFFC7D2FE),
        darkBg = Color(0xFF181B3D),
        darkBorder = Color(0xFF312E81).copy(alpha = 0.65f),
        accentTag = Color(0xFF4F46E5),
        buttonGradient = listOf(Color(0xFF6366F1), Color(0xFF4338CA)),
        lightActionBg = Color(0xFFE0E7FF),
        darkActionBg = Color(0xFF312E81).copy(alpha = 0.35f)
    ),
    // 7: Butter Yellow (Kuning Mentega Pastel)
    PastelCardTheme(
        lightBg = Color(0xFFFEFCE8),
        lightBorder = Color(0xFFFEF08A),
        darkBg = Color(0xFF2A2510),
        darkBorder = Color(0xFF713F12).copy(alpha = 0.65f),
        accentTag = Color(0xFFCA8A04),
        buttonGradient = listOf(Color(0xFFEAB308), Color(0xFFCA8A04)),
        lightActionBg = Color(0xFFFEF9C3),
        darkActionBg = Color(0xFF713F12).copy(alpha = 0.35f)
    )
)

/**
 * Menghasilkan tema pastel yang konsisten dan selalu berselang-seling untuk setiap kartu template
 */
private fun getPastelTheme(template: ActivityWorkTemplate, index: Int, prevIndex: Int = -1): Pair<PastelCardTheme, Int> {
    val hash = Math.abs(template.id.hashCode() + template.activityName.hashCode())
    var selectedIdx = (index + hash) % PASTEL_CARD_THEMES.size
    if (selectedIdx == prevIndex) {
        selectedIdx = (selectedIdx + 1) % PASTEL_CARD_THEMES.size
    }
    return PASTEL_CARD_THEMES[selectedIdx] to selectedIdx
}

/**
 * Komponen kartu template individual (Desain Modern Bersih dengan Nuansa Pastel Cantik)
 */
@Composable
private fun TemplateItemCard(
    template: ActivityWorkTemplate,
    palette: PastelCardTheme,
    isDarkTheme: Boolean,
    onApply: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit
) {
    val cardBg = if (isDarkTheme) palette.darkBg else palette.lightBg
    val cardBorder = if (isDarkTheme) palette.darkBorder else palette.lightBorder
    val titleColor = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val descColor = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF334155)
    val actionBg = if (isDarkTheme) palette.darkActionBg else palette.lightActionBg
    val actionAccent = if (isDarkTheme) palette.buttonGradient[0] else palette.accentTag

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(18.dp),
                spotColor = Color(0xFF0F172A).copy(alpha = 0.08f)
            )
            .background(cardBg, RoundedCornerShape(18.dp))
            .border(1.2.dp, cardBorder, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable { onApply() }
            .padding(15.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Nama Kegiatan
                Text(
                    text = template.activityName,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Tombol Terapkan Cepat
                Box(
                    modifier = Modifier
                        .shadow(2.dp, RoundedCornerShape(50), spotColor = palette.buttonGradient[0].copy(alpha = 0.25f))
                        .background(
                            Brush.horizontalGradient(palette.buttonGradient),
                            RoundedCornerShape(50)
                        )
                        .clip(RoundedCornerShape(50))
                        .clickable { onApply() }
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Gunakan",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            // Uraian Tugas / Pekerjaan
            Text(
                text = template.workDescription,
                fontSize = 12.sp,
                lineHeight = 17.5.sp,
                color = descColor,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(11.dp))

            // Baris Aksi Manajemen (Salin, Pindah, Edit, Hapus)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Tombol Salin ke Hari
                Surface(
                    onClick = { onCopy() },
                    shape = RoundedCornerShape(8.dp),
                    color = actionBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Salin ke Hari",
                            tint = actionAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Salin",
                            fontSize = 11.sp,
                            color = actionAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Tombol Pindah Hari
                Surface(
                    onClick = { onMove() },
                    shape = RoundedCornerShape(8.dp),
                    color = actionBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = "Pindah Hari",
                            tint = actionAccent,
                            modifier = Modifier.size(13.5.dp)
                        )
                        Text(
                            text = "Pindah Hari",
                            fontSize = 11.sp,
                            color = actionAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Tombol Edit
                Surface(
                    onClick = { onEdit() },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.5f) else Color(0xFFF1F5F9)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                            modifier = Modifier.size(13.5.dp)
                        )
                        Text(
                            text = "Edit",
                            fontSize = 11.sp,
                            color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Tombol Hapus
                Surface(
                    onClick = { onDelete() },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.5f) else Color(0xFFFEE2E2).copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Hapus",
                            tint = Color(0xFFEF4444).copy(alpha = 0.85f),
                            modifier = Modifier.size(13.5.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog Modern untuk Tambah / Edit Template Kegiatan & Pekerjaan
 */
@Composable
private fun ModernAddEditTemplateDialog(
    template: ActivityWorkTemplate?,
    defaultDayKey: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onSave: (ActivityWorkTemplate) -> Unit
) {
    var dayKey by remember { mutableStateOf(template?.dayKey ?: defaultDayKey) }
    var activityName by remember { mutableStateOf(template?.activityName ?: "") }
    var workDescription by remember { mutableStateOf(template?.workDescription ?: "") }

    val isValid = activityName.isNotBlank() && workDescription.isNotBlank()
    val dialogBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textMuted = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 440.dp)
                .shadow(16.dp, RoundedCornerShape(26.dp), spotColor = Color(0xFF0F172A).copy(alpha = 0.2f))
                .background(dialogBg, RoundedCornerShape(26.dp))
                .border(
                    1.2.dp,
                    if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                    RoundedCornerShape(26.dp)
                )
                .clip(RoundedCornerShape(26.dp))
                .padding(22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header Dialog dengan Icon Badge & Tombol Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .shadow(4.dp, CircleShape, spotColor = Color(0xFF0284C7).copy(alpha = 0.35f))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
                                    ),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (template == null) Icons.Default.Add else Icons.Default.Edit,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (template == null) "Tambah Template" else "Edit Template Kegiatan",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                            Text(
                                text = "Atur jadwal dan kalimat kegiatan",
                                fontSize = 11.5.sp,
                                color = textMuted
                            )
                        }
                    }

                    // Tombol Silang Bulat (X)
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = if (isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Pemilih Hari (Pill Horizontal Scroll)
                Text(
                    text = "Pilih Kategori / Hari Jadwal:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )

                Spacer(modifier = Modifier.height(8.dp))

                val dayScroll = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(dayScroll),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActivityDayKey.values().forEach { d ->
                        val isChosen = dayKey.equals(d.code, ignoreCase = true)
                        val isKond = d == ActivityDayKey.KONDISIONAL

                        val bgBrush = when {
                            isChosen && isKond -> Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706)))
                            isChosen -> Brush.horizontalGradient(listOf(Color(0xFF00C6FF), Color(0xFF0072FF)))
                            isDarkTheme -> Brush.horizontalGradient(listOf(Color(0xFF334155), Color(0xFF334155)))
                            else -> Brush.horizontalGradient(listOf(Color(0xFFF1F5F9), Color(0xFFF1F5F9)))
                        }

                        Box(
                            modifier = Modifier
                                .shadow(if (isChosen) 3.dp else 0.dp, RoundedCornerShape(50), spotColor = Color(0xFF0284C7).copy(alpha = 0.3f))
                                .background(bgBrush, RoundedCornerShape(50))
                                .clip(RoundedCornerShape(50))
                                .clickable { dayKey = d.code }
                                .padding(horizontal = 12.dp, vertical = 6.5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = d.displayName,
                                fontSize = 11.5.sp,
                                fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                color = if (isChosen) Color.White else if (isKond) Color(0xFFD97706) else textColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Input Nama Kegiatan
                Text(
                    text = "Nama Kegiatan",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                Spacer(modifier = Modifier.height(5.dp))
                OutlinedTextField(
                    value = activityName,
                    onValueChange = { activityName = it },
                    placeholder = {
                        Text(
                            "Contoh: Bimbingan Majelis Taklim [Nama Majelis]",
                            fontSize = 12.5.sp,
                            color = textMuted.copy(alpha = 0.7f)
                        )
                    },
                    textStyle = TextStyle(fontSize = 13.sp, color = textColor),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF0284C7),
                        unfocusedBorderColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFCBD5E1),
                        focusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                        unfocusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                    ),
                    trailingIcon = {
                        if (activityName.isNotBlank()) {
                            IconButton(onClick = { activityName = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Hapus", tint = textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Input Uraian Tugas / Pekerjaan
                Text(
                    text = "Uraian Tugas / Pekerjaan",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                Spacer(modifier = Modifier.height(5.dp))
                OutlinedTextField(
                    value = workDescription,
                    onValueChange = { workDescription = it },
                    placeholder = {
                        Text(
                            "Contoh: Melaksanakan bimbingan dan penyuluhan materi...",
                            fontSize = 12.5.sp,
                            color = textMuted.copy(alpha = 0.7f)
                        )
                    },
                    textStyle = TextStyle(fontSize = 13.sp, color = textColor, lineHeight = 18.sp),
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF0284C7),
                        unfocusedBorderColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFCBD5E1),
                        focusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                        unfocusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Baris Tombol Aksi Bawah (Batal & Simpan)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tombol Batal
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isDarkTheme) Color(0xFF475569) else Color(0xFFCBD5E1)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = textMuted
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("Batal", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    // Tombol Simpan
                    Button(
                        onClick = {
                            if (isValid) {
                                val result = template?.copy(
                                    dayKey = dayKey,
                                    activityName = activityName.trim(),
                                    workDescription = workDescription.trim()
                                ) ?: ActivityWorkTemplate(
                                    dayKey = dayKey,
                                    activityName = activityName.trim(),
                                    workDescription = workDescription.trim()
                                )
                                onSave(result)
                            }
                        },
                        enabled = isValid,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent
                        ),
                        contentPadding = PaddingValues(),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(46.dp)
                            .shadow(
                                if (isValid) 6.dp else 0.dp,
                                RoundedCornerShape(50),
                                spotColor = Color(0xFF0072FF).copy(alpha = 0.4f)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (isValid) {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF00C6FF), Color(0xFF0072FF))
                                        )
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(
                                                if (isDarkTheme) Color(0xFF334155) else Color(0xFFCBD5E1),
                                                if (isDarkTheme) Color(0xFF1E293B) else Color(0xFF94A3B8)
                                            )
                                        )
                                    },
                                    RoundedCornerShape(50)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Simpan",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dialog Modern untuk Memindahkan Template ke Hari Lain
 */
@Composable
private fun ModernMoveDayDialog(
    currentDayKey: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onSelectNewDay: (String) -> Unit
) {
    val dialogBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textMuted = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .shadow(16.dp, RoundedCornerShape(26.dp), spotColor = Color(0xFF0F172A).copy(alpha = 0.2f))
                .background(dialogBg, RoundedCornerShape(26.dp))
                .border(
                    1.2.dp,
                    if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                    RoundedCornerShape(26.dp)
                )
                .clip(RoundedCornerShape(26.dp))
                .padding(22.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .shadow(4.dp, CircleShape, spotColor = Color(0xFFF59E0B).copy(alpha = 0.35f))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFF59E0B), Color(0xFFD97706))
                                    ),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Pindah Hari Template",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                            Text(
                                text = "Pilih jadwal hari tujuan",
                                fontSize = 11.5.sp,
                                color = textMuted
                            )
                        }
                    }

                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = if (isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ActivityDayKey.values().forEach { d ->
                        val isCurrent = currentDayKey.equals(d.code, ignoreCase = true)
                        val isKond = d == ActivityDayKey.KONDISIONAL

                        Surface(
                            onClick = { onSelectNewDay(d.code) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) {
                                if (isDarkTheme) Color(0xFF0369A1).copy(alpha = 0.3f) else Color(0xFFE0F2FE)
                            } else {
                                if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.6f) else Color(0xFFF8FAFC)
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                1.2.dp,
                                if (isCurrent) Color(0xFF0284C7) else if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isKond) {
                                        Text("⭐", fontSize = 13.sp)
                                    }
                                    Text(
                                        text = d.displayName,
                                        fontSize = 13.sp,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isCurrent) Color(0xFF0284C7) else textColor
                                    )
                                }

                                if (isCurrent) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Hari Saat Ini",
                                            fontSize = 11.sp,
                                            color = Color(0xFF0284C7),
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF0284C7),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dialog Modern untuk Menyalin Template ke Hari Lain
 */
@Composable
private fun ModernCopyDayDialog(
    currentDayKey: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onSelectTargetDay: (String) -> Unit
) {
    val dialogBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textMuted = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .shadow(16.dp, RoundedCornerShape(26.dp), spotColor = Color(0xFF0F172A).copy(alpha = 0.2f))
                .background(dialogBg, RoundedCornerShape(26.dp))
                .border(
                    1.2.dp,
                    if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                    RoundedCornerShape(26.dp)
                )
                .clip(RoundedCornerShape(26.dp))
                .padding(22.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .shadow(4.dp, CircleShape, spotColor = Color(0xFF0284C7).copy(alpha = 0.35f))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
                                    ),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Salin Template ke Hari Lain",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                            Text(
                                text = "Pilih hari jadwal untuk menduplikasi",
                                fontSize = 11.5.sp,
                                color = textMuted
                            )
                        }
                    }

                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = if (isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ActivityDayKey.values().forEach { d ->
                        val isCurrent = currentDayKey.equals(d.code, ignoreCase = true)
                        val isKond = d == ActivityDayKey.KONDISIONAL

                        Surface(
                            onClick = { onSelectTargetDay(d.code) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) {
                                if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.5f) else Color(0xFFF1F5F9)
                            } else {
                                if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.6f) else Color(0xFFF8FAFC)
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                1.2.dp,
                                if (isCurrent) (if (isDarkTheme) Color(0xFF475569) else Color(0xFFCBD5E1)) else if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isKond) {
                                        Text("⭐", fontSize = 13.sp)
                                    }
                                    Text(
                                        text = d.displayName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = textColor
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (isCurrent) "Salin di hari sama" else "Salin ke sini",
                                        fontSize = 11.sp,
                                        color = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

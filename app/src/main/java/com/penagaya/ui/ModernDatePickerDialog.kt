package com.penagaya.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Modern, premium, glassmorphic calendar dialog modal (Date Picker)
 * Featuring tactile circular badges, 3D gradient glowing selection,
 * Sunday highlight, subtle activity indicator dots, and sleek action buttons.
 */
@Composable
fun ModernDatePickerDialog(
    initialDateMillis: Long? = null,
    onDateSelected: (Long) -> Unit,
    onDismissRequest: () -> Unit,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    hasActivityDates: Set<String> = emptySet() // format "yyyy-MM-dd"
) {
    val initialCalendar = remember(initialDateMillis) {
        Calendar.getInstance().apply {
            if (initialDateMillis != null && initialDateMillis > 0) {
                timeInMillis = initialDateMillis
            }
        }
    }

    var selectedCalendar by remember {
        mutableStateOf(
            Calendar.getInstance().apply {
                if (initialDateMillis != null && initialDateMillis > 0) {
                    timeInMillis = initialDateMillis
                }
            }
        )
    }

    var displayCalendar by remember {
        mutableStateOf(
            Calendar.getInstance().apply {
                time = selectedCalendar.time
                set(Calendar.DAY_OF_MONTH, 1)
            }
        )
    }

    var showYearSelector by remember { mutableStateOf(false) }

    val todayCalendar = remember { Calendar.getInstance() }

    // Theme Colors
    val cardBackground = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val cardBorder = WarnaTombol.garis(isDarkTheme)
    val textColorPrimary = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textColorSecondary = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    val configuration = LocalConfiguration.current
    val isShortScreen = configuration.screenHeightDp < 680
    val isNarrowScreen = configuration.screenWidthDp < 360
    // HP mendatar: judul dan tombol di kiri, tanggalnya di kanan, supaya minggu terakhir dan tombol OK tidak hilang
    val pendek = layarPendek()
    val sel = if (pendek) 32.dp else 38.dp
    val dialogPadding = if (isShortScreen || isNarrowScreen) 14.dp else 20.dp

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // Latar gelapnya dari sistem, supaya menutup layar sampai ke belakang bilah status dan navigasi
        Box(contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier
                    .padding(horizontal = if (isNarrowScreen) 12.dp else 20.dp, vertical = if (isShortScreen) 12.dp else 20.dp)
                    .widthIn(max = if (pendek) 620.dp else 380.dp)
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .clickable(enabled = false) { }
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(24.dp),
                        spotColor = Color.Black.copy(alpha = 0.35f)
                    ),
                shape = RoundedCornerShape(24.dp),
                color = cardBackground,
                border = BorderStroke(1.2.dp, cardBorder)
            ) {
                @Composable fun kepala() {
                    // --- TOP HEADER (Month/Year Picker + Pagination) ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Month & Year pill-shaped dropdown badge
                        Surface(
                            onClick = { showYearSelector = !showYearSelector },
                            shape = RoundedCornerShape(50),
                            color = WarnaTombol.datar(isDarkTheme),
                            border = BorderStroke(
                                1.dp,
                                if (showYearSelector) WarnaTombol.aksen(isDarkTheme) else WarnaTombol.garis(isDarkTheme)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale("id", "ID"))
                                Text(
                                    text = monthYearFormat.format(displayCalendar.time),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = cappedSp(if (pendek) 14.5f else 15.5f, 1.05f),
                                    maxLines = 1,
                                    color = textColorPrimary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Pilih Tahun",
                                    tint = if (showYearSelector) WarnaTombol.aksen(isDarkTheme) else textColorSecondary,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(if (showYearSelector) 180f else 0f)
                                )
                            }
                        }

                        // Circular Pagination Buttons (< and >)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Prev Month
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .tombolDatar(CircleShape, isDarkTheme)
                                    .clickable {
                                        val newCal = Calendar.getInstance().apply {
                                            time = displayCalendar.time
                                            add(Calendar.MONTH, -1)
                                        }
                                        displayCalendar = newCal
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChevronLeft,
                                    contentDescription = "Bulan Sebelumnya",
                                    tint = WarnaTombol.teks(isDarkTheme),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Next Month
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .tombolDatar(CircleShape, isDarkTheme)
                                    .clickable {
                                        val newCal = Calendar.getInstance().apply {
                                            time = displayCalendar.time
                                            add(Calendar.MONTH, 1)
                                        }
                                        displayCalendar = newCal
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Bulan Berikutnya",
                                    tint = WarnaTombol.teks(isDarkTheme),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                @Composable fun isi() {
                    // --- YEAR SELECTOR OR CALENDAR GRID ---
                    if (showYearSelector) {
                        // Quick Year Selector Grid
                        val currentYear = displayCalendar.get(Calendar.YEAR)
                        val yearRange = (currentYear - 6)..(currentYear + 6)
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (pendek) 236.dp else 260.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(yearRange.toList()) { yr ->
                                val isSelectedYear = yr == currentYear
                                Box(
                                    modifier = Modifier
                                        .then(if (isSelectedYear) Modifier.tombolTimbul(RoundedCornerShape(14.dp), isDarkTheme) else Modifier.tombolDatar(RoundedCornerShape(14.dp), isDarkTheme))
                                        .clickable {
                                            val newCal = Calendar.getInstance().apply {
                                                time = displayCalendar.time
                                                set(Calendar.YEAR, yr)
                                            }
                                            displayCalendar = newCal
                                            showYearSelector = false
                                        }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = yr.toString(),
                                        fontWeight = if (isSelectedYear) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 15.sp,
                                        color = if (isSelectedYear) Color.White else WarnaTombol.teks(isDarkTheme)
                                    )
                                }
                            }
                        }
                    } else {
                        // --- NAMA HARI, dimulai Ahad seperti di Kalender ---
                        val dayHeaders = listOf("Ahd", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            dayHeaders.forEachIndexed { index, day ->
                                Text(
                                    text = day,
                                    fontSize = cappedSp(12.5f, 1.1f),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (index == 0) (if (isDarkTheme) Color(0xFFF87171) else Color(0xFFEF4444)) else textColorSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(38.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (pendek) 4.dp else 10.dp))

                        // --- NUMERICAL DATES GRID ---
                        val cal = Calendar.getInstance().apply {
                            time = displayCalendar.time
                            set(Calendar.DAY_OF_MONTH, 1)
                        }
                        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1=Sunday, 2=Monday, ...
                        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                        val totalCells = ((firstDayOfWeek - 1 + daysInMonth + 6) / 7) * 7

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(if (!pendek) 6.dp else if (totalCells > 35) 2.dp else 9.dp)
                        ) {
                            for (row in 0 until (totalCells / 7)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    for (col in 0 until 7) {
                                        val dayIndex = row * 7 + col
                                        val dayOfMonth = dayIndex - (firstDayOfWeek - 1) + 1

                                        if (dayOfMonth in 1..daysInMonth) {
                                            // Determine date state
                                            val isSelected = selectedCalendar.get(Calendar.YEAR) == displayCalendar.get(Calendar.YEAR) &&
                                                    selectedCalendar.get(Calendar.MONTH) == displayCalendar.get(Calendar.MONTH) &&
                                                    selectedCalendar.get(Calendar.DAY_OF_MONTH) == dayOfMonth

                                            val isToday = todayCalendar.get(Calendar.YEAR) == displayCalendar.get(Calendar.YEAR) &&
                                                    todayCalendar.get(Calendar.MONTH) == displayCalendar.get(Calendar.MONTH) &&
                                                    todayCalendar.get(Calendar.DAY_OF_MONTH) == dayOfMonth

                                            val tanggal = java.time.LocalDate.of(displayCalendar.get(Calendar.YEAR), displayCalendar.get(Calendar.MONTH) + 1, dayOfMonth)
                                            // Merah: Ahad dan libur nasional, sama seperti di Kalender; Sabtu tidak
                                            val merah = col == 0 || com.penagaya.util.HolidayUtils.holidayFor(tanggal)?.type == com.penagaya.util.HolidayUtils.Type.LIBUR_NASIONAL

                                            // Check indicator dot
                                            val dateKey = String.format(
                                                Locale.US,
                                                "%04d-%02d-%02d",
                                                displayCalendar.get(Calendar.YEAR),
                                                displayCalendar.get(Calendar.MONTH) + 1,
                                                dayOfMonth
                                            )
                                            val hasDot = hasActivityDates.contains(dateKey)

                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.width(38.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(sel)
                                                        .then(
                                                            when {
                                                                isSelected -> Modifier.tombolTimbul(CircleShape, isDarkTheme)
                                                                isToday -> Modifier.border(1.5.dp, WarnaTombol.aksen(isDarkTheme), CircleShape).clip(CircleShape)
                                                                else -> Modifier.clip(CircleShape)
                                                            }
                                                        )
                                                        .clickable {
                                                            val newSelected = Calendar.getInstance().apply {
                                                                time = displayCalendar.time
                                                                set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                                            }
                                                            selectedCalendar = newSelected
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = dayOfMonth.toString(),
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                        fontSize = 14.5.sp,
                                                        color = when {
                                                            isSelected -> Color.White
                                                            merah -> if (isDarkTheme) Color(0xFFF87171) else Color(0xFFEF4444)
                                                            else -> textColorPrimary
                                                        }
                                                    )
                                                }

                                                // Tiny subtle visual indicator dot below date
                                                Spacer(modifier = Modifier.height(if (pendek) 0.dp else 2.dp))
                                                if (hasDot && !isSelected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.dp)
                                                            .clip(CircleShape)
                                                            .background(WarnaTombol.aksen(isDarkTheme))
                                                    )
                                                } else {
                                                    Spacer(modifier = Modifier.size(4.dp))
                                                }
                                            }
                                        } else {
                                            // Empty cell for alignment
                                            Spacer(modifier = Modifier.width(38.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                @Composable fun tombol() {
                    // --- ACTION BUTTONS (Batal & OK) ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TombolDatar(onClick = onDismissRequest, gelap = isDarkTheme, modifier = Modifier.height(44.dp), isi = PaddingValues(horizontal = 24.dp)) {
                            Text(text = "Batal", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        TombolTimbul(
                            onClick = {
                                onDateSelected(selectedCalendar.timeInMillis)
                                onDismissRequest()
                            },
                            gelap = isDarkTheme, modifier = Modifier.height(44.dp), isi = PaddingValues(horizontal = 34.dp)
                        ) {
                            Text(text = "OK", style = teksTimbul(), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (pendek) Row(Modifier.fillMaxWidth().padding(dialogPadding).height((configuration.screenHeightDp - 56).coerceIn(160, 252).dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                        kepala()
                        val pilihan = selectedCalendar.time; val id = Locale("id", "ID")
                        Column(Modifier.padding(start = 14.dp)) {
                            Text(SimpleDateFormat("EEEE", id).format(pilihan).replace("Minggu", "Ahad"), color = textColorSecondary, fontSize = cappedSp(14f, 1.1f), maxLines = 1)
                            Text(SimpleDateFormat("d MMMM yyyy", id).format(pilihan), color = textColorPrimary, fontSize = cappedSp(20f, 1.1f), fontWeight = FontWeight.Medium, maxLines = 1)
                        }
                        tombol()
                    }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { isi() }
                } else Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(dialogPadding)
                ) { kepala(); Spacer(modifier = Modifier.height(18.dp)); isi(); Spacer(modifier = Modifier.height(20.dp)); tombol() }
            }
        }
    }
}

package com.penagaya.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
 * weekend highlights, subtle activity indicator dots, and sleek action buttons.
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
    val cardBackground = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.95f) else Color.White.copy(alpha = 0.95f)
    val cardBorder = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.35f) else Color(0xFF3B82F6).copy(alpha = 0.25f)
    val textColorPrimary = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val textColorSecondary = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    val configuration = LocalConfiguration.current
    val isShortScreen = configuration.screenHeightDp < 680
    val isNarrowScreen = configuration.screenWidthDp < 360
    val dialogPadding = if (isShortScreen || isNarrowScreen) 14.dp else 20.dp

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable { onDismissRequest() },
            contentAlignment = Alignment.Center
        ) {
            // Glassmorphic Modal Card
            Surface(
                modifier = Modifier
                    .padding(horizontal = if (isNarrowScreen) 12.dp else 20.dp, vertical = if (isShortScreen) 12.dp else 20.dp)
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .clickable(enabled = false) { }
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(24.dp),
                        spotColor = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.35f) else Color(0xFF2563EB).copy(alpha = 0.25f)
                    ),
                shape = RoundedCornerShape(24.dp),
                color = cardBackground,
                border = BorderStroke(1.2.dp, cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(dialogPadding)
                ) {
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
                            color = if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFF1F5F9),
                            border = BorderStroke(
                                1.dp,
                                if (showYearSelector) (if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF3B82F6)) else (if (isDarkTheme) Color(0xFF475569) else Color(0xFFE2E8F0))
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                                Text(
                                    text = monthYearFormat.format(displayCalendar.time),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = textColorPrimary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Pilih Tahun",
                                    tint = if (showYearSelector) (if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF3B82F6)) else textColorSecondary,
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
                                    .shadow(2.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(if (isDarkTheme) Color(0xFF334155) else Color(0xFFF8FAFC))
                                    .border(1.dp, if (isDarkTheme) Color(0xFF475569) else Color(0xFFE2E8F0), CircleShape)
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
                                    tint = textColorPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Next Month
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .shadow(2.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(if (isDarkTheme) Color(0xFF334155) else Color(0xFFF8FAFC))
                                    .border(1.dp, if (isDarkTheme) Color(0xFF475569) else Color(0xFFE2E8F0), CircleShape)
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
                                    tint = textColorPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // --- YEAR SELECTOR OR CALENDAR GRID ---
                    if (showYearSelector) {
                        // Quick Year Selector Grid
                        val currentYear = displayCalendar.get(Calendar.YEAR)
                        val yearRange = (currentYear - 6)..(currentYear + 6)
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(yearRange.toList()) { yr ->
                                val isSelectedYear = yr == currentYear
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isSelectedYear) {
                                                Brush.horizontalGradient(
                                                    if (isDarkTheme) listOf(Color(0xFF4F46E5), Color(0xFF6366F1))
                                                    else listOf(Color(0xFF1D4ED8), Color(0xFF3B82F6))
                                                )
                                            } else {
                                                if (isDarkTheme) Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
                                                else Brush.linearGradient(listOf(Color(0xFFF1F5F9), Color(0xFFE2E8F0)))
                                            }
                                        )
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
                                        color = if (isSelectedYear) Color.White else textColorPrimary
                                    )
                                }
                            }
                        }
                    } else {
                        // --- DAY HEADERS (S M T W T F S) ---
                        val dayHeaders = listOf("S", "M", "T", "W", "T", "F", "S")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            dayHeaders.forEachIndexed { index, day ->
                                // Weekend highlight (Sunday index 0 and Saturday index 6)
                                val isWeekend = index == 0 || index == 6
                                Text(
                                    text = day,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isWeekend) Color(0xFFEF4444) else textColorSecondary,
                                    modifier = Modifier.width(36.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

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
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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

                                            val isWeekend = col == 0 || col == 6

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
                                                        .size(38.dp)
                                                        .then(
                                                            if (isSelected) {
                                                                // Glowing 3D-like circular badge with outer drop shadow
                                                                Modifier.shadow(
                                                                    elevation = 10.dp,
                                                                    shape = CircleShape,
                                                                    spotColor = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.75f) else Color(0xFF2563EB).copy(alpha = 0.65f)
                                                                )
                                                            } else Modifier
                                                        )
                                                        .clip(CircleShape)
                                                        .then(
                                                            if (isSelected) {
                                                                Modifier.background(
                                                                    Brush.radialGradient(
                                                                        if (isDarkTheme) listOf(Color(0xFF818CF8), Color(0xFF4F46E5))
                                                                        else listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))
                                                                    )
                                                                )
                                                            } else if (isToday) {
                                                                Modifier.border(1.5.dp, if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF3B82F6), CircleShape)
                                                            } else {
                                                                Modifier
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
                                                            isWeekend -> if (isDarkTheme) Color(0xFFF87171) else Color(0xFFEF4444)
                                                            else -> textColorPrimary
                                                        }
                                                    )
                                                }

                                                // Tiny subtle visual indicator dot below date
                                                Spacer(modifier = Modifier.height(2.dp))
                                                if (hasDot && !isSelected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF3B82F6))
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

                    Spacer(modifier = Modifier.height(20.dp))

                    // --- ACTION BUTTONS (Batal & OK) ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // "Cancel" / "Batal" soft ghost button
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onDismissRequest() }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Batal",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDarkTheme) Color(0xFFF87171) else Color(0xFFEF4444)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // "OK" prominent pill-shaped primary button with rich Royal Sapphire/Indigo gradient
                        Box(
                            modifier = Modifier
                                .shadow(
                                    elevation = 10.dp,
                                    shape = RoundedCornerShape(50),
                                    spotColor = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.5f) else Color(0xFF2563EB).copy(alpha = 0.5f)
                                )
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        if (isDarkTheme) listOf(
                                            Color(0xFF4F46E5),
                                            Color(0xFF6366F1)
                                        ) else listOf(
                                            Color(0xFF1D4ED8),
                                            Color(0xFF2563EB),
                                            Color(0xFF3B82F6)
                                        )
                                    )
                                )
                                .clickable {
                                    onDateSelected(selectedCalendar.timeInMillis)
                                    onDismissRequest()
                                }
                                .padding(horizontal = 26.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "OK",
                                fontSize = 14.5.sp,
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

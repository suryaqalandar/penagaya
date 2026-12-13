package com.penagaya.util

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.util.Locale

object CalendarUtils {

    private val idLocale: Locale = Locale("id", "ID")
    @Volatile private var hijriOffsetDays: Long = 0 // Default aligned to Kemenag RI (no offset)

    fun todayLocalDate(): LocalDate = LocalDate.now(ZoneId.systemDefault())

    fun formatIndonesianDate(date: LocalDate): String {
        val formatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", idLocale)
        return date.format(formatter)
    }

    fun setHijriOffsetDays(offsetDays: Long) { hijriOffsetDays = offsetDays }
    fun getHijriOffsetDays(): Long = hijriOffsetDays

    private fun hijriAdjusted(date: LocalDate): HijrahDate {
        val base = HijrahDate.from(date)
        return base.plus(hijriOffsetDays, java.time.temporal.ChronoUnit.DAYS)
    }

    fun formatHijriDate(date: LocalDate): String {
        // Example: 14 Jumadilawal 1447 (using Indonesian locale)
        val hijri = hijriAdjusted(date)
        val formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", idLocale).withChronology(HijrahChronology.INSTANCE)
        return formatter.format(hijri)
    }

    fun hijriDayOfMonth(date: LocalDate): Int {
        return hijriAdjusted(date).get(java.time.temporal.ChronoField.DAY_OF_MONTH)
    }

    private val pasaranNames = arrayOf("Legi", "Pahing", "Pon", "Wage", "Kliwon")

    // Hitung pasaran berdasarkan Julian Day Number (JDN)
    // Rumus (kalender Gregorian):
    // JDN = d + (153*m + 2)/5 + 365*y + y/4 - y/100 + y/400 - 32045
    // dengan: a = (14 - month)/12; y = year + 4800 - a; m = month + 12*a - 3
    // Index pasaran = (JDN + 1) mod 5 dengan urutan: Legi, Pahing, Pon, Wage, Kliwon
    fun javanesePasaran(date: LocalDate): String {
        val year = date.year
        val month = date.monthValue
        val day = date.dayOfMonth

        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3

        val jdn = day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        val index = Math.floorMod(jdn, 5)
        return pasaranNames[index]
    }
}



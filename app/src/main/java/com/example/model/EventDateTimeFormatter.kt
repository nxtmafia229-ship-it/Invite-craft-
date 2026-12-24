package com.example.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Formats structured event date (UTC epoch millis at day boundary) and time (hour/minute)
 * into localized English or Hindi strings supporting both 12-hour and 24-hour clocks.
 */
object EventDateTimeFormatter {

  private val utcTimeZone: TimeZone = TimeZone.getTimeZone("UTC")
  private val hindiLocale: Locale = Locale.forLanguageTag("hi-IN")

  fun formatDate(
    dateMillis: Long,
    language: TemplateLanguage,
  ): String {
    val locale = if (language == TemplateLanguage.HINDI) hindiLocale else Locale.ENGLISH
    val pattern = if (language == TemplateLanguage.HINDI) "EEE, d MMMM yyyy" else "EEE, d MMM yyyy"
    val formatter =
      SimpleDateFormat(pattern, locale).apply {
        timeZone = utcTimeZone
      }
    return formatter.format(Date(dateMillis))
  }

  fun formatTime(
    hourOfDay: Int,
    minute: Int,
    use24HourFormat: Boolean,
    language: TemplateLanguage,
  ): String {
    val safeHour = hourOfDay.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    val calendar =
      Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, safeHour)
        set(Calendar.MINUTE, safeMinute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val locale = if (language == TemplateLanguage.HINDI) hindiLocale else Locale.ENGLISH
    val pattern = if (use24HourFormat) "HH:mm" else "h:mm a"
    return SimpleDateFormat(pattern, locale).format(calendar.time)
  }

  fun formatCombined(
    dateMillis: Long?,
    hourOfDay: Int?,
    minute: Int?,
    use24HourFormat: Boolean,
    language: TemplateLanguage,
  ): String? {
    val formattedDate = dateMillis?.let { formatDate(it, language) }
    val formattedTime =
      if (hourOfDay != null && minute != null) {
        formatTime(hourOfDay, minute, use24HourFormat, language)
      } else {
        null
      }
    return when {
      formattedDate != null && formattedTime != null -> "$formattedDate · $formattedTime"
      formattedDate != null -> formattedDate
      formattedTime != null -> formattedTime
      else -> null
    }
  }

  fun utcDateMillisFor(year: Int, monthZeroIndexed: Int, dayOfMonth: Int): Long {
    val cal =
      Calendar.getInstance(utcTimeZone).apply {
        clear()
        set(year, monthZeroIndexed, dayOfMonth, 0, 0, 0)
      }
    return cal.timeInMillis
  }
}

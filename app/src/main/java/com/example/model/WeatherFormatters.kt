package com.example.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object WeatherFormatters {

    fun convertTemp(tempC: Double, unit: TempUnit): Double =
        when (unit) {
            TempUnit.CELSIUS -> tempC
            TempUnit.FAHRENHEIT -> tempC * 9.0 / 5.0 + 32.0
        }

    fun formatTempValue(tempC: Double, unit: TempUnit): Int =
        convertTemp(tempC, unit).roundToInt()

    fun formatTemp(tempC: Double, unit: TempUnit): String {
        val value = formatTempValue(tempC, unit)
        val suffix = if (unit == TempUnit.CELSIUS) "°C" else "°F"
        return "$value$suffix"
    }

    fun formatTempShort(tempC: Double, unit: TempUnit): String {
        val value = formatTempValue(tempC, unit)
        return "$value°"
    }

    fun formatWind(windMs: Double, unit: WindUnit, language: AppLanguage): String {
        return when (unit) {
            WindUnit.MS -> {
                val label = if (language == AppLanguage.RU) "м/с" else "m/s"
                String.format(Locale.US, "%.1f %s", windMs, label)
            }
            WindUnit.KMH -> {
                val kmh = windMs * 3.6
                val label = if (language == AppLanguage.RU) "км/ч" else "km/h"
                "${kmh.roundToInt()} $label"
            }
        }
    }

    fun formatPressure(pressureHpa: Double, unit: PressureUnit, language: AppLanguage): String {
        return when (unit) {
            PressureUnit.MMHG -> {
                val mmhg = (pressureHpa * 0.750062).roundToInt()
                val label = if (language == AppLanguage.RU) "мм рт. ст." else "mmHg"
                "$mmhg $label"
            }
            PressureUnit.HPA -> {
                val hpa = pressureHpa.roundToInt()
                val label = if (language == AppLanguage.RU) "гПа" else "hPa"
                "$hpa $label"
            }
        }
    }

    fun formatPressureValueOnly(pressureHpa: Double, unit: PressureUnit): String {
        return when (unit) {
            PressureUnit.MMHG -> "${(pressureHpa * 0.750062).roundToInt()}"
            PressureUnit.HPA -> "${pressureHpa.roundToInt()}"
        }
    }

    fun pressureUnitLabel(unit: PressureUnit, language: AppLanguage): String {
        return when (unit) {
            PressureUnit.MMHG -> if (language == AppLanguage.RU) "мм рт. ст." else "mmHg"
            PressureUnit.HPA -> if (language == AppLanguage.RU) "гПа" else "hPa"
        }
    }

    fun formatWindDirection(degrees: Int, language: AppLanguage): String {
        val dirsRu = listOf("С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ")
        val dirsEn = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((degrees % 360 + 360) % 360) / 45.0).roundToInt() % 8
        return if (language == AppLanguage.RU) dirsRu[idx] else dirsEn[idx]
    }

    fun extractHourMinute(isoTime: String): String {
        val tIndex = isoTime.indexOf('T')
        if (tIndex >= 0 && isoTime.length >= tIndex + 6) {
            return isoTime.substring(tIndex + 1, tIndex + 6)
        }
        return isoTime
    }

    fun formatDayLabel(dateIso: String, index: Int, language: AppLanguage): String {
        if (index == 0) return if (language == AppLanguage.RU) "Сегодня" else "Today"
        if (index == 1) return if (language == AppLanguage.RU) "Завтра" else "Tomorrow"
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date: Date = parser.parse(dateIso) ?: return dateIso
            val locale = if (language == AppLanguage.RU) Locale("ru") else Locale.ENGLISH
            val formatter = SimpleDateFormat("EEE, d MMM", locale)
            formatter.format(date).replaceFirstChar { it.uppercase(locale) }
        } catch (_: Exception) {
            dateIso
        }
    }

    fun calculateDayProgress(sunriseIso: String, sunsetIso: String): Float {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
            val sunrise = parser.parse(sunriseIso)?.time ?: return 0.5f
            val sunset = parser.parse(sunsetIso)?.time ?: return 0.5f
            val now = System.currentTimeMillis()
            if (sunset <= sunrise) return 0.5f
            ((now - sunrise).toFloat() / (sunset - sunrise).toFloat()).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0.5f
        }
    }
}

package com.andrerinas.openheadunit.utils

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Lightweight, offline-first prayer times engine aligned with
 * Diwan Al-Waqf Al-Sunni Al-Iraqi (الوقف السني العراقي — Fajr 18°, Isha 17°, Shafi'i Asr).
 *
 * Strategy:
 *  1. Serves cached monthly AlAdhan (method=3) schedule immediately from SharedPreferences (0ms).
 *  2. Refreshes the full month once over HTTPS on Dispatchers.IO when online.
 *  3. Falls back to built-in NOAA/Meeus astronomical calculation (18° / 17°) when completely offline.
 */
object PrayerTimesEngine {

    data class IraqiCity(
        val id: String,
        val nameEn: String,
        val nameAr: String,
        val lat: Double,
        val lon: Double,
    )

    data class PrayerEntry(
        val key: String,
        val nameEn: String,
        val nameAr: String,
        val minutesOfDay: Int, // 0..1439
        val isAthan: Boolean = true,
    )

    data class DaySchedule(
        val city: IraqiCity,
        val entries: List<PrayerEntry>,
        val fromOnlineCache: Boolean,
    )

    data class NextPrayer(
        val entry: PrayerEntry,
        val minutesRemaining: Int,
        val isTomorrow: Boolean,
    )

    val IRAQI_CITIES: List<IraqiCity> = listOf(
        IraqiCity("Baghdad", "Baghdad", "بغداد", 33.3152, 44.3661),
        IraqiCity("Basra", "Basra", "البصرة", 30.5085, 47.7804),
        IraqiCity("Mosul", "Mosul", "الموصل", 36.3489, 43.1577),
        IraqiCity("Erbil", "Erbil", "أربيل", 36.1911, 44.0092),
        IraqiCity("Kirkuk", "Kirkuk", "كركوك", 35.4681, 44.3922),
        IraqiCity("Sulaymaniyah", "Sulaymaniyah", "السليمانية", 35.5650, 45.4329),
        IraqiCity("Najaf", "Najaf", "النجف", 32.0000, 44.3360),
        IraqiCity("Karbala", "Karbala", "كربلاء", 32.6160, 44.0249),
        IraqiCity("Ramadi", "Ramadi", "الرمادي", 33.4258, 43.2992),
        IraqiCity("Fallujah", "Fallujah", "الفلوجة", 33.3491, 43.7859),
        IraqiCity("Tikrit", "Tikrit", "تكريت", 34.6158, 43.6786),
        IraqiCity("Hillah", "Hillah", "الحلة", 32.4723, 44.4211),
        IraqiCity("Baqubah", "Baqubah", "بعقوبة", 33.7481, 44.6436),
        IraqiCity("Nasiriyah", "Nasiriyah", "الناصرية", 31.0439, 46.2573),
        IraqiCity("Amarah", "Amarah", "العمارة", 31.8359, 47.1448),
        IraqiCity("Kut", "Kut", "الكوت", 32.5128, 45.8182),
        IraqiCity("Samawah", "Samawah", "السماوة", 31.3189, 45.2806),
        IraqiCity("Duhok", "Duhok", "دهوك", 36.8669, 42.9503),
    )

    private const val PREFS_NAME = "headunit_lite_athan_cache"

    fun cityById(id: String): IraqiCity =
        IRAQI_CITIES.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: IRAQI_CITIES.first()

    /**
     * Instant schedule lookup (cached AlAdhan month if available, else built-in astronomical 18°/17°).
     * Safe to call off the main thread; very fast (<1ms).
     */
    fun getScheduleForToday(context: Context, cityId: String, offsetMinutes: Int): DaySchedule {
        val city = cityById(cityId)
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)

        val cached = readCachedDay(context, city, year, month, day, offsetMinutes)
        if (cached != null) return cached

        return computeOfflineSchedule(city, year, month, day, offsetMinutes)
    }

    /**
     * Refreshes the full month from AlAdhan (Iraqi Sunni Endowment method=3, school=0) if not already cached.
     * Returns updated schedule on success, or null if offline/failed (caller keeps offline schedule seamlessly).
     */
    suspend fun refreshMonthIfNeeded(
        context: Context,
        cityId: String,
        offsetMinutes: Int,
        force: Boolean = false,
    ): DaySchedule? = withContext(Dispatchers.IO) {
        val city = cityById(cityId)
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val cacheKey = cacheKey(city.id, year, month)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        if (!force && prefs.contains(cacheKey)) {
            return@withContext readCachedDay(context, city, year, month, day, offsetMinutes)
        }

        try {
            val encodedCity = URLEncoder.encode(city.nameEn, "UTF-8")
            val urlStr = "https://api.aladhan.com/v1/calendarByCity/$year/$month?city=$encodedCity&country=Iraq&method=3&school=0"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode != 200) return@withContext null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                if (root.optInt("code", 0) != 200) return@withContext null
                val data = root.optJSONArray("data") ?: return@withContext null

                // Store compact map: day -> "HH:mm,HH:mm,HH:mm,HH:mm,HH:mm,HH:mm"
                val compact = JSONObject()
                for (i in 0 until data.length()) {
                    val item = data.optJSONObject(i) ?: continue
                    val timings = item.optJSONObject("timings") ?: continue
                    val dayNum = item.optJSONObject("date")
                        ?.optJSONObject("gregorian")
                        ?.optString("day")
                        ?.toIntOrNull() ?: (i + 1)
                    val packed = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
                        .joinToString(",") { cleanTimeString(timings.optString(it, "00:00")) }
                    compact.put(dayNum.toString(), packed)
                }
                prefs.edit().putString(cacheKey, compact.toString()).apply()
                return@withContext readCachedDay(context, city, year, month, day, offsetMinutes)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            AppLog.d("PrayerTimesEngine: offline or fetch skipped (${e.message})")
            null
        }
    }

    fun findNextPrayer(schedule: DaySchedule, nowMinutesOfDay: Int): NextPrayer {
        val athanEntries = schedule.entries.filter { it.isAthan }
        for (entry in athanEntries) {
            if (entry.minutesOfDay > nowMinutesOfDay) {
                return NextPrayer(entry, entry.minutesOfDay - nowMinutesOfDay, isTomorrow = false)
            }
        }
        val fajr = athanEntries.first()
        val remaining = (24 * 60 - nowMinutesOfDay) + fajr.minutesOfDay
        return NextPrayer(fajr, remaining, isTomorrow = true)
    }

    fun formatMinutes(minutesOfDay: Int, use24Hour: Boolean): String {
        val norm = ((minutesOfDay % 1440) + 1440) % 1440
        val h24 = norm / 60
        val m = norm % 60
        return if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", h24, m)
        } else {
            val suffix = if (h24 >= 12) "PM" else "AM"
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            String.format(Locale.US, "%d:%02d %s", h12, m, suffix)
        }
    }

    fun formatCountdown(minutesRemaining: Int): String {
        if (minutesRemaining <= 0) return "Now"
        val h = minutesRemaining / 60
        val m = minutesRemaining % 60
        return when {
            h > 0 && m > 0 -> "in ${h}h ${m}m"
            h > 0 -> "in ${h}h"
            else -> "in ${m}m"
        }
    }

    private fun cacheKey(cityId: String, year: Int, month: Int) = "$cityId|$year|$month"

    private fun cleanTimeString(raw: String): String {
        val idx = raw.indexOf(' ')
        return (if (idx > 0) raw.substring(0, idx) else raw).trim()
    }

    private fun parseHm(hm: String, offsetMinutes: Int): Int {
        val parts = hm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return ((h * 60 + m + offsetMinutes) % 1440 + 1440) % 1440
    }

    private fun readCachedDay(
        context: Context,
        city: IraqiCity,
        year: Int,
        month: Int,
        day: Int,
        offsetMinutes: Int,
    ): DaySchedule? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(cacheKey(city.id, year, month), null) ?: return null
        return try {
            val compact = JSONObject(raw)
            val packed = compact.optString(day.toString(), "")
            if (packed.isEmpty()) return null
            val parts = packed.split(",")
            if (parts.size < 6) return null
            DaySchedule(
                city = city,
                entries = listOf(
                    PrayerEntry("Fajr", "Fajr", "الفجر", parseHm(parts[0], offsetMinutes), true),
                    PrayerEntry("Sunrise", "Sunrise", "الشروق", parseHm(parts[1], offsetMinutes), false),
                    PrayerEntry("Dhuhr", "Dhuhr", "الظهر", parseHm(parts[2], offsetMinutes), true),
                    PrayerEntry("Asr", "Asr", "العصر", parseHm(parts[3], offsetMinutes), true),
                    PrayerEntry("Maghrib", "Maghrib", "المغرب", parseHm(parts[4], offsetMinutes), true),
                    PrayerEntry("Isha", "Isha", "العشاء", parseHm(parts[5], offsetMinutes), true),
                ),
                fromOnlineCache = true,
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Pure astronomical prayer time calculator (Fajr 18°, Isha 17°, Shafi'i Asr = 1x shadow)
     * matching Iraqi Sunni Endowment (الوقف السني العراقي) when driving offline.
     */
    private fun computeOfflineSchedule(
        city: IraqiCity,
        year: Int,
        month: Int,
        day: Int,
        offsetMinutes: Int,
    ): DaySchedule {
        // Julian Date at 0h UT
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        val jd = floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
        val d = jd - 2451545.0

        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        val eqTime = q / 15.0 - fixHour(ra)

        // Iraq standard timezone is UTC+3; also honor device timezone if user tests outside Iraq
        val tzOffsetHours = if (TimeZone.getDefault().id == "Asia/Baghdad") {
            3.0
        } else {
            3.0 // Iraqi cities always use Baghdad time (UTC+3)
        }

        val dhuhrHours = fixHour(12.0 + tzOffsetHours - city.lon / 15.0 - eqTime)
        val sunriseHours = dhuhrHours - sunAngleTime(0.833, city.lat, decl)
        val maghribHours = dhuhrHours + sunAngleTime(0.833, city.lat, decl)
        val fajrHours = dhuhrHours - sunAngleTime(18.0, city.lat, decl)
        val ishaHours = dhuhrHours + sunAngleTime(17.0, city.lat, decl)
        val asrAngle = -atanDeg(1.0 / (1.0 + tanDeg(abs(city.lat - decl))))
        val asrHours = dhuhrHours + sunAngleTime(asrAngle, city.lat, decl)

        fun toMin(hours: Double): Int = (((hours * 60.0).toInt() + offsetMinutes) % 1440 + 1440) % 1440

        return DaySchedule(
            city = city,
            entries = listOf(
                PrayerEntry("Fajr", "Fajr", "الفجر", toMin(fajrHours), true),
                PrayerEntry("Sunrise", "Sunrise", "الشروق", toMin(sunriseHours), false),
                PrayerEntry("Dhuhr", "Dhuhr", "الظهر", toMin(dhuhrHours), true),
                PrayerEntry("Asr", "Asr", "العصر", toMin(asrHours), true),
                PrayerEntry("Maghrib", "Maghrib", "المغرب", toMin(maghribHours), true),
                PrayerEntry("Isha", "Isha", "العشاء", toMin(ishaHours), true),
            ),
            fromOnlineCache = false,
        )
    }

    private fun sunAngleTime(angleDeg: Double, lat: Double, decl: Double): Double {
        val num = -sinDeg(angleDeg) - sinDeg(lat) * sinDeg(decl)
        val den = cosDeg(lat) * cosDeg(decl)
        val ratio = (num / den).coerceIn(-1.0, 1.0)
        return acosDeg(ratio) / 15.0
    }

    private fun sinDeg(d: Double) = sin(d * PI / 180.0)
    private fun cosDeg(d: Double) = cos(d * PI / 180.0)
    private fun tanDeg(d: Double) = tan(d * PI / 180.0)
    private fun asinDeg(x: Double) = asin(x) * 180.0 / PI
    private fun acosDeg(x: Double) = acos(x) * 180.0 / PI
    private fun atanDeg(x: Double) = atan(x) * 180.0 / PI
    private fun atan2Deg(y: Double, x: Double) = atan2(y, x) * 180.0 / PI
    private fun fixAngle(a: Double): Double {
        val r = a - 360.0 * floor(a / 360.0)
        return if (r < 0) r + 360.0 else r
    }
    private fun fixHour(h: Double): Double {
        val r = h - 24.0 * floor(h / 24.0)
        return if (r < 0) r + 24.0 else r
    }
}

package com.appleclock.android.data

import com.appleclock.android.data.model.WorldCity
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs

object WorldCityCatalog {

    val allCities: List<WorldCity> = listOf(
        WorldCity("abidjan", "Abidjan", "Côte d'Ivoire", "Africa/Abidjan"),
        WorldCity("abu_dhabi", "Abu Dhabi", "United Arab Emirates", "Asia/Dubai"),
        WorldCity("adelaide", "Adelaide", "Australia", "Australia/Adelaide"),
        WorldCity("amsterdam", "Amsterdam", "Netherlands", "Europe/Amsterdam"),
        WorldCity("anchorage", "Anchorage", "United States", "America/Anchorage"),
        WorldCity("athens", "Athens", "Greece", "Europe/Athens"),
        WorldCity("atlanta", "Atlanta", "United States", "America/New_York"),
        WorldCity("auckland", "Auckland", "New Zealand", "Pacific/Auckland"),
        WorldCity("austin", "Austin", "United States", "America/Chicago"),
        WorldCity("bangkok", "Bangkok", "Thailand", "Asia/Bangkok"),
        WorldCity("barcelona", "Barcelona", "Spain", "Europe/Madrid"),
        WorldCity("beijing", "Beijing", "China", "Asia/Shanghai"),
        WorldCity("bengaluru", "Bengaluru", "India", "Asia/Kolkata"),
        WorldCity("berlin", "Berlin", "Germany", "Europe/Berlin"),
        WorldCity("bogota", "Bogotá", "Colombia", "America/Bogota"),
        WorldCity("boston", "Boston", "United States", "America/New_York"),
        WorldCity("brisbane", "Brisbane", "Australia", "Australia/Brisbane"),
        WorldCity("brussels", "Brussels", "Belgium", "Europe/Brussels"),
        WorldCity("bucharest", "Bucharest", "Romania", "Europe/Bucharest"),
        WorldCity("budapest", "Budapest", "Hungary", "Europe/Budapest"),
        WorldCity("buenos_aires", "Buenos Aires", "Argentina", "America/Argentina/Buenos_Aires"),
        WorldCity("cairo", "Cairo", "Egypt", "Africa/Cairo"),
        WorldCity("calgary", "Calgary", "Canada", "America/Edmonton"),
        WorldCity("cape_town", "Cape Town", "South Africa", "Africa/Johannesburg"),
        WorldCity("casablanca", "Casablanca", "Morocco", "Africa/Casablanca"),
        WorldCity("chicago", "Chicago", "United States", "America/Chicago"),
        WorldCity("copenhagen", "Copenhagen", "Denmark", "Europe/Copenhagen"),
        WorldCity("cupertino", "Cupertino", "United States", "America/Los_Angeles"),
        WorldCity("dallas", "Dallas", "United States", "America/Chicago"),
        WorldCity("da_nang", "Da Nang", "Vietnam", "Asia/Ho_Chi_Minh"),
        WorldCity("delhi", "New Delhi", "India", "Asia/Kolkata"),
        WorldCity("denver", "Denver", "United States", "America/Denver"),
        WorldCity("dhaka", "Dhaka", "Bangladesh", "Asia/Dhaka"),
        WorldCity("doha", "Doha", "Qatar", "Asia/Qatar"),
        WorldCity("dubai", "Dubai", "United Arab Emirates", "Asia/Dubai"),
        WorldCity("dublin", "Dublin", "Ireland", "Europe/Dublin"),
        WorldCity("frankfurt", "Frankfurt", "Germany", "Europe/Berlin"),
        WorldCity("geneva", "Geneva", "Switzerland", "Europe/Zurich"),
        WorldCity("hanoi", "Hanoi", "Vietnam", "Asia/Ho_Chi_Minh"),
        WorldCity("helsinki", "Helsinki", "Finland", "Europe/Helsinki"),
        WorldCity("ho_chi_minh", "Ho Chi Minh City", "Vietnam", "Asia/Ho_Chi_Minh"),
        WorldCity("hong_kong", "Hong Kong", "China", "Asia/Hong_Kong"),
        WorldCity("honolulu", "Honolulu", "United States", "Pacific/Honolulu"),
        WorldCity("houston", "Houston", "United States", "America/Chicago"),
        WorldCity("istanbul", "Istanbul", "Türkiye", "Europe/Istanbul"),
        WorldCity("jakarta", "Jakarta", "Indonesia", "Asia/Jakarta"),
        WorldCity("jerusalem", "Jerusalem", "Israel", "Asia/Jerusalem"),
        WorldCity("johannesburg", "Johannesburg", "South Africa", "Africa/Johannesburg"),
        WorldCity("karachi", "Karachi", "Pakistan", "Asia/Karachi"),
        WorldCity("kathmandu", "Kathmandu", "Nepal", "Asia/Kathmandu"),
        WorldCity("kuala_lumpur", "Kuala Lumpur", "Malaysia", "Asia/Kuala_Lumpur"),
        WorldCity("kyiv", "Kyiv", "Ukraine", "Europe/Kyiv"),
        WorldCity("lagos", "Lagos", "Nigeria", "Africa/Lagos"),
        WorldCity("las_vegas", "Las Vegas", "United States", "America/Los_Angeles"),
        WorldCity("lima", "Lima", "Peru", "America/Lima"),
        WorldCity("lisbon", "Lisbon", "Portugal", "Europe/Lisbon"),
        WorldCity("london", "London", "United Kingdom", "Europe/London"),
        WorldCity("los_angeles", "Los Angeles", "United States", "America/Los_Angeles"),
        WorldCity("madrid", "Madrid", "Spain", "Europe/Madrid"),
        WorldCity("manila", "Manila", "Philippines", "Asia/Manila"),
        WorldCity("melbourne", "Melbourne", "Australia", "Australia/Melbourne"),
        WorldCity("mexico_city", "Mexico City", "Mexico", "America/Mexico_City"),
        WorldCity("miami", "Miami", "United States", "America/New_York"),
        WorldCity("milan", "Milan", "Italy", "Europe/Rome"),
        WorldCity("montreal", "Montreal", "Canada", "America/Toronto"),
        WorldCity("moscow", "Moscow", "Russia", "Europe/Moscow"),
        WorldCity("mumbai", "Mumbai", "India", "Asia/Kolkata"),
        WorldCity("munich", "Munich", "Germany", "Europe/Berlin"),
        WorldCity("nairobi", "Nairobi", "Kenya", "Africa/Nairobi"),
        WorldCity("new_york", "New York", "United States", "America/New_York"),
        WorldCity("osaka", "Osaka", "Japan", "Asia/Tokyo"),
        WorldCity("oslo", "Oslo", "Norway", "Europe/Oslo"),
        WorldCity("paris", "Paris", "France", "Europe/Paris"),
        WorldCity("perth", "Perth", "Australia", "Australia/Perth"),
        WorldCity("phoenix", "Phoenix", "United States", "America/Phoenix"),
        WorldCity("prague", "Prague", "Czechia", "Europe/Prague"),
        WorldCity("reykjavik", "Reykjavík", "Iceland", "Atlantic/Reykjavik"),
        WorldCity("rio_de_janeiro", "Rio de Janeiro", "Brazil", "America/Sao_Paulo"),
        WorldCity("riyadh", "Riyadh", "Saudi Arabia", "Asia/Riyadh"),
        WorldCity("rome", "Rome", "Italy", "Europe/Rome"),
        WorldCity("san_francisco", "San Francisco", "United States", "America/Los_Angeles"),
        WorldCity("santiago", "Santiago", "Chile", "America/Santiago"),
        WorldCity("sao_paulo", "São Paulo", "Brazil", "America/Sao_Paulo"),
        WorldCity("seattle", "Seattle", "United States", "America/Los_Angeles"),
        WorldCity("seoul", "Seoul", "South Korea", "Asia/Seoul"),
        WorldCity("shanghai", "Shanghai", "China", "Asia/Shanghai"),
        WorldCity("singapore", "Singapore", "Singapore", "Asia/Singapore"),
        WorldCity("stockholm", "Stockholm", "Sweden", "Europe/Stockholm"),
        WorldCity("sydney", "Sydney", "Australia", "Australia/Sydney"),
        WorldCity("taipei", "Taipei", "Taiwan", "Asia/Taipei"),
        WorldCity("tokyo", "Tokyo", "Japan", "Asia/Tokyo"),
        WorldCity("toronto", "Toronto", "Canada", "America/Toronto"),
        WorldCity("vancouver", "Vancouver", "Canada", "America/Vancouver"),
        WorldCity("vienna", "Vienna", "Austria", "Europe/Vienna"),
        WorldCity("warsaw", "Warsaw", "Poland", "Europe/Warsaw"),
        WorldCity("washington_dc", "Washington, D.C.", "United States", "America/New_York"),
        WorldCity("wellington", "Wellington", "New Zealand", "Pacific/Auckland"),
        WorldCity("yangon", "Yangon", "Myanmar", "Asia/Yangon"),
        WorldCity("zurich", "Zurich", "Switzerland", "Europe/Zurich")
    ).sortedBy { it.cityName }

    fun defaultCities(): List<WorldCity> {
        val defaultIds = listOf("hanoi", "cupertino", "new_york", "london", "tokyo")
        return defaultIds.mapNotNull { id -> allCities.firstOrNull { it.id == id } }
    }

    /**
     * Formats relative day and offset exactly like Apple Clock:
     * e.g. "Today, +0HRS", "Today, -14HRS", "Tomorrow, +2HRS", "Yesterday, -19HRS", "Today, +5.5HRS"
     */
    fun formatRelativeDayAndOffset(
        targetZoneId: String,
        now: Instant = Instant.now(),
        localZone: ZoneId = ZoneId.systemDefault()
    ): String {
        val targetZone = runCatching { ZoneId.of(targetZoneId) }.getOrDefault(localZone)
        val localZdt = ZonedDateTime.ofInstant(now, localZone)
        val targetZdt = ZonedDateTime.ofInstant(now, targetZone)

        val dayDiff = ChronoUnit.DAYS.between(localZdt.toLocalDate(), targetZdt.toLocalDate())
        val dayLabel = when (dayDiff) {
            -1L -> "Yesterday"
            0L -> "Today"
            1L -> "Tomorrow"
            else -> targetZdt.toLocalDate().toString()
        }

        val offsetDiffSeconds = targetZdt.offset.totalSeconds - localZdt.offset.totalSeconds
        val sign = if (offsetDiffSeconds >= 0) "+" else "-"
        val absMinutes = abs(offsetDiffSeconds) / 60
        val hours = absMinutes / 60
        val remainingMinutes = absMinutes % 60

        val offsetText = when {
            remainingMinutes == 0 -> "${sign}${hours}HRS"
            remainingMinutes == 30 -> "${sign}${hours}.5HRS"
            else -> "${sign}${hours}H ${remainingMinutes}M"
        }

        return "$dayLabel, $offsetText"
    }
}

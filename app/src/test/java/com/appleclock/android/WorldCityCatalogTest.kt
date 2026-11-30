package com.appleclock.android

import com.appleclock.android.data.WorldCityCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class WorldCityCatalogTest {

    @Test
    fun allCatalogCitiesHaveValidZoneIds() {
        assertTrue(WorldCityCatalog.allCities.size >= 80)
        WorldCityCatalog.allCities.forEach { city ->
            ZoneId.of(city.zoneId) // throws ZoneRulesException if invalid
        }
    }

    @Test
    fun relativeOffsetFormatsSameDayTomorrowYesterdayAndHalfHours() {
        // 2026-11-26 23:00 in Asia/Ho_Chi_Minh (+07:00)
        val localZone = ZoneId.of("Asia/Ho_Chi_Minh")
        val now: Instant = ZonedDateTime.of(2026, 11, 26, 23, 0, 0, 0, localZone).toInstant()

        assertEquals(
            "Today, +0HRS",
            WorldCityCatalog.formatRelativeDayAndOffset("Asia/Ho_Chi_Minh", now, localZone)
        )
        // Tokyo (+09:00) -> 01:00 on Nov 27 => Tomorrow, +2HRS
        assertEquals(
            "Tomorrow, +2HRS",
            WorldCityCatalog.formatRelativeDayAndOffset("Asia/Tokyo", now, localZone)
        )
        // Kolkata (+05:30) -> 21:30 on Nov 26 => Today, -1.5HRS
        assertEquals(
            "Today, -1.5HRS",
            WorldCityCatalog.formatRelativeDayAndOffset("Asia/Kolkata", now, localZone)
        )
        // Honolulu (-10:00) -> 06:00 on Nov 26 => Today, -17HRS
        assertEquals(
            "Today, -17HRS",
            WorldCityCatalog.formatRelativeDayAndOffset("Pacific/Honolulu", now, localZone)
        )
    }
}

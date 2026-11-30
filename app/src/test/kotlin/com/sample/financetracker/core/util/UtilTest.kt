package com.sample.financetracker.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Locale

class PercentTest {
    @Test
    fun computesIncreaseAndDecrease() {
        assertEquals(50.0, percentChange(150, 100)!!, 0.0001)
        assertEquals(-25.0, percentChange(75, 100)!!, 0.0001)
        assertEquals(0.0, percentChange(100, 100)!!, 0.0001)
    }

    @Test
    fun returnsNullWithoutAPositiveBaseline() {
        assertNull(percentChange(100, 0))
        assertNull(percentChange(100, -5))
    }
}

class MonthRangeTest {
    @Test
    fun startAndEndSpanExactlyOneMonth() {
        val october = YearMonth.of(2024, 10)
        val start = october.startMillis(ZoneOffset.UTC)
        val end = october.endMillis(ZoneOffset.UTC)
        assertEquals(31L * 24 * 3600 * 1000, end - start)
        assertEquals(YearMonth.of(2024, 11).startMillis(ZoneOffset.UTC), end)
    }

    @Test
    fun februaryRespectsLeapYears() {
        val leap = YearMonth.of(2024, 2)
        assertEquals(29L * 24 * 3600 * 1000, leap.endMillis(ZoneOffset.UTC) - leap.startMillis(ZoneOffset.UTC))
    }
}

class DateFormatTest {
    private val zone = ZoneOffset.UTC
    private val now = ZonedDateTime.of(2024, 10, 25, 15, 0, 0, 0, zone)

    private fun format(day: Int, hour: Int, minute: Int = 30) = formatRecentDate(
        ZonedDateTime.of(2024, 10, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli(),
        now,
        zone,
        Locale.US,
    )

    @Test
    fun labelsToday() = assertEquals("Today, 9:30 AM", format(25, 9))

    @Test
    fun labelsYesterday() = assertEquals("Yesterday, 6:05 PM", format(24, 18, 5))

    @Test
    fun usesShortDateForOlderDays() = assertEquals("Oct 20, 12:30 PM", format(20, 12))

    @Test
    fun instantHelperIsConsistent() {
        assertEquals(Instant.parse("2024-10-25T00:00:00Z").toEpochMilli(), YearMonth.of(2024, 10).atDay(25).atStartOfDay(zone).toInstant().toEpochMilli())
    }
}

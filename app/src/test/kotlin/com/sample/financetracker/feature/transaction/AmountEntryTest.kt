package com.sample.financetracker.feature.transaction

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountEntryTest {
    @Test
    fun quickAddStartsFromZero() {
        assertEquals("500", addToAmount("", 500))
    }

    @Test
    fun quickAddAccumulatesAndKeepsPaise() {
        assertEquals("1600.50", addToAmount("1000.50", 600))
    }

    @Test
    fun quickAddIsCappedAtMaximum() {
        assertEquals("999999999", addToAmount("999999000", 2000))
    }
}

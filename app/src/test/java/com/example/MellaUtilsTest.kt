package com.example

import com.example.data.model.AppLanguage
import com.example.data.model.approximatePropertyCoordinates
import com.example.data.model.formatDistance
import com.example.data.model.formatEtb
import com.example.data.model.formatEthiopianPhone
import com.example.data.model.haversineKm
import com.example.data.model.isValidEthiopianPhone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MellaUtilsTest {
    @Test
    fun formatsEtbInEnglishAndAmharic() {
        assertEquals("ETB 12,500", formatEtb(12500L, AppLanguage.EN))
        assertEquals("12,500 ብር", formatEtb(12500L, AppLanguage.AM))
    }

    @Test
    fun validatesAndFormatsEthiopianPhones() {
        assertTrue(isValidEthiopianPhone("+251 911 234 567"))
        assertTrue(isValidEthiopianPhone("0911234567"))
        assertTrue(isValidEthiopianPhone("0712345678"))
        assertFalse(isValidEthiopianPhone("12345"))
        assertEquals("+251 911 234 567", formatEthiopianPhone("0911234567"))
    }

    @Test
    fun computesReasonableAddisDistance() {
        val km = haversineKm(8.9974, 38.7867, 9.0156, 38.7689) // Bole to Kazanchis
        assertTrue("Expected Bole-Kazanchis distance ~2.8km, got $km", km in 2.0..4.0)
        assertTrue(formatDistance(km, AppLanguage.AM).contains("ኪ.ሜ"))
    }

    @Test
    fun fuzzesPropertyCoordinatesWithinSafeNeighborhoodRange() {
        val lat = 9.0068
        val lng = 38.7745
        val (fLat, fLng) = approximatePropertyCoordinates(lat, lng, "lst_prop_99")
        val offsetKm = haversineKm(lat, lng, fLat, fLng)
        assertTrue("Expected fuzzed offset < 1.0km, got $offsetKm", offsetKm < 1.0)
    }

    @Test
    fun resolvesNearestEthiopianLocationFromGpsCoords() {
        val resolved = com.example.data.model.nearestEthiopianLocation(8.9980, 38.7860)
        assertEquals("bole", resolved.id)
        assertEquals("8.9980, 38.7860", com.example.data.model.formatCoordinatesShort(8.9980, 38.7860))
    }
}

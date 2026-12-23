package com.catalyst.ai.util

import com.catalyst.ai.data.toEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test untuk logika tanggal murni di DateHelper.
 * Fokus ke kasus rawan bug: pergantian tahun, akhir bulan, dan tahun kabisat.
 */
class DateHelperTest {

    @Test
    fun firstDayOfMonth_appendsDay01() {
        assertEquals("2026-05-01", firstDayOfMonth("2026-05"))
    }

    @Test
    fun lastDayOfMonth_handlesVaryingLengths() {
        assertEquals("2026-01-31", lastDayOfMonth("2026-01"))
        assertEquals("2026-04-30", lastDayOfMonth("2026-04"))
        // Februari non-kabisat vs kabisat
        assertEquals("2026-02-28", lastDayOfMonth("2026-02"))
        assertEquals("2024-02-29", lastDayOfMonth("2024-02"))
    }

    @Test
    fun addMonths_movesForwardAndBackwardAcrossYearBoundary() {
        assertEquals("2026-06", addMonths("2026-05", 1))
        assertEquals("2027-01", addMonths("2026-12", 1))
        assertEquals("2025-12", addMonths("2026-01", -1))
        assertEquals("2026-05", addMonths("2026-05", 0))
        assertEquals("2027-05", addMonths("2026-05", 12))
    }

    @Test
    fun monthYMOf_extractsYearMonth() {
        assertEquals("2026-05", monthYMOf("2026-05-29"))
    }

    @Test
    fun daysInMonth_matchesCalendar() {
        assertEquals(31, daysInMonth(2026, 1))
        assertEquals(28, daysInMonth(2026, 2))
        assertEquals(29, daysInMonth(2024, 2))
        assertEquals(30, daysInMonth(2026, 4))
        assertEquals(31, daysInMonth(2026, 12))
    }

    @Test
    fun isLeap_followsGregorianRules() {
        assertTrue(isLeap(2024))
        assertFalse(isLeap(2026))
        assertFalse(isLeap(1900)) // habis dibagi 100 tapi bukan 400
        assertTrue(isLeap(2000))  // habis dibagi 400
    }

    @Test
    fun monthsBetween_countsCalendarMonths() {
        assertEquals(0, monthsBetween("2026-05-01", "2026-05-31"))
        assertEquals(1, monthsBetween("2026-05-15", "2026-06-01"))
        assertEquals(12, monthsBetween("2025-05-10", "2026-05-10"))
        // Mundur menghasilkan nilai negatif
        assertEquals(-2, monthsBetween("2026-05-10", "2026-03-10"))
    }

    @Test
    fun parseIsoDate_returnsNullForGarbage() {
        assertNull(parseIsoDate("bukan-tanggal"))
        // round-trip parse lalu format harus konsisten
        val d = parseIsoDate("2026-05-29")
        requireNotNull(d)
        assertEquals("2026-05-29", formatIsoDate(d))
    }

    @Test
    fun normalizeIsoDate_handlesVariants() {
        assertEquals("", normalizeIsoDate("   "))
        assertEquals("2026-05-09", normalizeIsoDate("2026-5-9"))
        assertEquals("2026-05-09", normalizeIsoDate("2026/05/09"))
        assertEquals("2026-05-09", normalizeIsoDate("2026-05-09T14:30:00.000Z"))
        assertEquals("2026-05-09", normalizeIsoDate("09/05/2026"))
    }

    @Test
    fun normalizeYearMonth_handlesVariants() {
        assertEquals("", normalizeYearMonth("   "))
        assertEquals("2026-05", normalizeYearMonth("2026-5"))
        assertEquals("2026-05", normalizeYearMonth("2026-05-01T00:00:00Z"))
        assertEquals("2026-11", normalizeYearMonth("2026/11"))
    }

    @Test
    fun recurringDto_handlesShiftedEpochDateOverflowSafely() {
        val json = kotlinx.serialization.json.Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            isLenient = true
        }
        val raw = """{"id":"rec-1","tipe":"Pengeluaran","kategori":"Tagihan","merchant":"PLN","jumlah":42000,"frequency":"MONTHLY","dayOfMonth":5,"dayOfWeek":1757030400000,"monthOfYear":1759622400000,"startDate":"Ya","nextRunDate":"2026-10-05"}"""
        val dto = json.decodeFromString<com.catalyst.ai.data.RecurringDto>(raw)
        val entity = dto.toEntity()
        assertEquals("rec-1", entity.id)
        assertEquals(5, entity.dayOfMonth)
        assertEquals(1, entity.dayOfWeek)
        assertEquals(1, entity.monthOfYear)
        assertEquals("2026-10-05", entity.startDate)
        assertEquals("2026-10-05", entity.nextRunDate)
    }

    @Test
    fun shortDeploymentTag_extractsTailAndIgnoresSameCustomEnvelopeUrl() {
        val url = "https://script.google.com/macros/s/AKfycb90LsOFNGFE9Y97s4pWViuiAfbO4Yn27x4AG/exec"
        assertEquals(
            "...O4Yn27x4AG/exec",
            com.catalyst.ai.network.WebhookClient.shortDeploymentTag(url)
        )
        val sameUrlSettings = com.catalyst.ai.data.AppSettings(
            webhookUrl = url,
            webhookSecret = "secret1234",
            envelopeWebhookUrl = url,
            envelopeWebhookSecret = "secret1234"
        )
        assertEquals(false, sameUrlSettings.hasCustomEnvelopeBackend)
    }

    @Test
    fun envelopeAndGiftDto_normalizeDatesAndTrimFields() {
        val env = com.catalyst.ai.data.EnvelopeDto(
            id = " env-1 ",
            personName = " Budi Santoso ",
            address = " Jl. Merdeka ",
            amount = 250000.0,
            tanggal = "29/11/2026",
            replied = true,
            repliedAt = "2026-11-30T10:00:00Z"
        ).toEntity()
        assertEquals("env-1", env.id)
        assertEquals("Budi Santoso", env.personName)
        assertEquals("2026-11-29", env.tanggal)
        assertEquals("2026-11-30", env.repliedAt)

        val gift = com.catalyst.ai.data.GiftDto(
            id = " gift-1 ",
            recipientName = " Siti ",
            eventName = "  ",
            giftType = "UANG",
            amount = 300000.0,
            tanggal = "2026/11/29",
            isReply = true,
            linkedEnvelopeId = " env-1 "
        ).toEntity()
        assertEquals("gift-1", gift.id)
        assertEquals("Siti", gift.recipientName)
        assertEquals("Pernikahan", gift.eventName)
        assertEquals("2026-11-29", gift.tanggal)
        assertEquals("env-1", gift.linkedEnvelopeId)
    }

    @Test
    fun normalizeIsoDate_rejectsNullAndInvalidTokens() {
        assertEquals("", normalizeIsoDate("null"))
        assertEquals("", normalizeIsoDate("NULL"))
        assertEquals("", normalizeIsoDate("undefined"))
        assertEquals("", normalizeIsoDate("N/A"))
    }

    @Test
    fun sanitizeIsoDate_fallsBackOnNullOrGarbage() {
        val fb = "2026-12-05"
        assertEquals(fb, sanitizeIsoDate("null", fb))
        assertEquals(fb, sanitizeIsoDate("undefined", fb))
        assertEquals(fb, sanitizeIsoDate("bukan-tanggal", fb))
        assertEquals(fb, sanitizeIsoDate("2026-02-30", fb))
        assertEquals("2026-12-04", sanitizeIsoDate("04-12-2026", fb))
        assertEquals("2026-12-05", sanitizeIsoDate("2026-12-5", fb))
    }

    @Test
    fun geminiParseReceiptJsonObject_handlesJsonNullFieldsSafely() {
        val jsonPayload = """
            {
              "merchant": "null",
              "tanggal": null,
              "total": 50000,
              "kategori": "Transfer",
              "deskripsi": null,
              "tipe": "Pemasukan",
              "akun": "GoPay"
            }
        """.trimIndent()
        val parsed = com.catalyst.ai.network.GeminiClient.parseReceiptJsonObject(jsonPayload)
        assertEquals("", parsed.merchant)
        assertEquals("", parsed.tanggal)
        assertEquals("", parsed.deskripsi)
        assertEquals(50000.0, parsed.total, 0.01)
        assertEquals("Transfer", parsed.kategori)
        assertEquals("Pemasukan", parsed.tipe)
        assertEquals("GoPay", parsed.akun)
    }
}

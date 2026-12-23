package com.catalyst.ai.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakCalculatorTest {

    @Test
    fun `empty history yields zero streak and spark tier`() {
        val res = StreakCalculator.calculate(emptyList(), emptyList(), today = "2026-12-07")
        assertEquals(0, res.currentStreak)
        assertEquals(0, res.bestStreak)
        assertEquals(FlameTier.SPARK, res.tier)
        assertFalse(res.loggedToday)
        assertFalse(res.isAtRisk)
        assertEquals(7, res.weekDays.size)
        assertEquals("Sen", res.weekDays.first().label)
        assertTrue(res.weekDays.first().isToday) // 2026-12-07 is Monday
        assertEquals(WeekDayState.TODAY_PENDING, res.weekDays.first().state)
    }

    @Test
    fun `consecutive days advance flame tiers accurately`() {
        val orange = StreakCalculator.calculate(
            listOf("2026-12-05", "2026-12-06", "2026-12-07"),
            today = "2026-12-07"
        )
        assertEquals(3, orange.currentStreak)
        assertEquals(FlameTier.ORANGE, orange.tier)
        assertTrue(orange.loggedToday)
        assertFalse(orange.isAtRisk)

        val berryDates = (0 until 12).map { StreakCalculator.epochDayToIso(StreakCalculator.isoToEpochDay("2026-12-07")!! - it) }
        val berry = StreakCalculator.calculate(berryDates, today = "2026-12-07")
        assertEquals(12, berry.currentStreak)
        assertEquals(12, berry.bestStreak)
        assertEquals(FlameTier.BERRY, berry.tier)
        assertEquals(1, berry.shieldsAvailable) // earned 1 shield at day 7

        val purpleDates = (0 until 35).map { StreakCalculator.epochDayToIso(StreakCalculator.isoToEpochDay("2026-12-07")!! - it) }
        val purple = StreakCalculator.calculate(purpleDates, today = "2026-12-07")
        assertEquals(35, purple.currentStreak)
        assertEquals(FlameTier.PURPLE, purple.tier)
        assertEquals(StreakCalculator.MAX_SHIELDS, purple.shieldsAvailable)
    }

    @Test
    fun `missed today keeps streak alive with isAtRisk true`() {
        val res = StreakCalculator.calculate(
            listOf("2026-12-04", "2026-12-05", "2026-12-06"),
            today = "2026-12-07"
        )
        assertEquals(3, res.currentStreak)
        assertFalse(res.loggedToday)
        assertTrue(res.isAtRisk)
    }

    @Test
    fun `freeze shield protects a single missed day after 7-day streak`() {
        // 7 days: Nov 29 .. Dec 5 -> earns 1 shield; skips Dec 6; logs Dec 7 -> streak becomes 8!
        val dates = listOf(
            "2026-11-29", "2026-11-30", "2026-12-01", "2026-12-02",
            "2026-12-03", "2026-12-04", "2026-12-05",
            "2026-12-07"
        )
        val res = StreakCalculator.calculate(dates, today = "2026-12-07")
        assertEquals(8, res.currentStreak)
        assertEquals(8, res.bestStreak)
        assertEquals(0, res.shieldsAvailable)
        assertTrue(res.loggedToday)
    }

    @Test
    fun `no-spend check-in counts as active day and unlocks Hari Hemat badge`() {
        val res = StreakCalculator.calculate(
            transactionDates = listOf("2026-12-05", "2026-12-06"),
            noSpendDates = listOf("2026-12-07"),
            today = "2026-12-07"
        )
        assertEquals(3, res.currentStreak)
        assertTrue(res.loggedToday)
        assertTrue(res.checkedInNoSpendToday)
        assertTrue(res.badges.first { it.id == "nospend" }.unlocked)
    }

    @Test
    fun `cloud streak sync DTOs serialize and deserialize with v6 backwards compatibility`() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val toggleReq = com.catalyst.ai.data.StreakNoSpendToggleRequest(
            secret = "secret1234",
            date = "2026-12-09",
            enabled = true
        )
        val encoded = json.encodeToString(com.catalyst.ai.data.StreakNoSpendToggleRequest.serializer(), toggleReq)
        assertTrue(encoded.contains("\"action\":\"streakNoSpendToggle\""))
        assertTrue(encoded.contains("\"date\":\"2026-12-09\""))

        val respV7 = json.decodeFromString(
            com.catalyst.ai.data.DashboardDataResponse.serializer(),
            """{"ok":true,"apiVersion":7,"noSpendCheckIns":["2026-12-07","2026-12-09"]}"""
        )
        assertEquals(7, respV7.apiVersion)
        assertEquals(listOf("2026-12-07", "2026-12-09"), respV7.noSpendCheckIns)

        val respV6 = json.decodeFromString(
            com.catalyst.ai.data.DashboardDataResponse.serializer(),
            """{"ok":true,"apiVersion":6}"""
        )
        assertEquals(6, respV6.apiVersion)
        assertEquals(null, respV6.noSpendCheckIns)
    }
}

package com.catalyst.ai.util

enum class FlameTier(
    val title: String,
    val level: Int,
    val minDays: Int,
    val nextMilestone: Int?
) {
    SPARK("Percikan Awal", 1, 0, 3),
    ORANGE("Api Oranye", 2, 3, 10),
    BERRY("Api Berry", 3, 10, 30),
    PURPLE("Api Ungu", 4, 30, 100),
    RAINBOW("Api Pelangi", 5, 100, null);

    companion object {
        fun forDays(days: Int): FlameTier = when {
            days >= 100 -> RAINBOW
            days >= 30 -> PURPLE
            days >= 10 -> BERRY
            days >= 3 -> ORANGE
            else -> SPARK
        }
    }
}

enum class WeekDayState {
    ACTIVE,
    FROZEN,
    TODAY_PENDING,
    MISSED,
    FUTURE
}

data class WeekDayProgress(
    val label: String,
    val isoDate: String,
    val state: WeekDayState,
    val isToday: Boolean
)

data class StreakBadge(
    val id: String,
    val label: String,
    val emoji: String,
    val unlocked: Boolean
)

data class StreakStats(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val tier: FlameTier = FlameTier.SPARK,
    val loggedToday: Boolean = false,
    val checkedInNoSpendToday: Boolean = false,
    val isAtRisk: Boolean = false,
    val shieldProtectingYesterday: Boolean = false,
    val shieldsAvailable: Int = 0,
    val totalActiveDays: Int = 0,
    val weekDays: List<WeekDayProgress> = emptyList(),
    val badges: List<StreakBadge> = emptyList()
)

object StreakCalculator {
    const val MAX_SHIELDS = 2
    private val DAY_LABELS = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

    internal fun isoToEpochDay(iso: String): Long? {
        val norm = normalizeIsoDate(iso)
        if (norm.length != 10) return null
        val y = norm.substring(0, 4).toIntOrNull() ?: return null
        val m = norm.substring(5, 7).toIntOrNull() ?: return null
        val d = norm.substring(8, 10).toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        val yr = if (m <= 2) y - 1 else y
        val era = if (yr >= 0) yr / 400 else (yr - 399) / 400
        val yoe = yr - era * 400
        val mp = m + (if (m > 2) -3 else 9)
        val doy = (153 * mp + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097L + doe - 719468L
    }

    internal fun epochDayToIso(epochDay: Long): String {
        val z = epochDay + 719468L
        val era = if (z >= 0) z / 146097L else (z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = mp + (if (mp < 10L) 3L else -9L)
        val yr = y + (if (m <= 2L) 1L else 0L)
        return "%04d-%02d-%02d".format(yr, m, d)
    }

    /** 0 = Senin .. 6 = Minggu */
    internal fun dayOfWeekMon0(epochDay: Long): Int =
        (((epochDay + 3L) % 7L) + 7L).toInt() % 7

    fun calculate(
        transactionDates: Collection<String>,
        noSpendDates: Collection<String> = emptyList(),
        today: String = todayIso()
    ): StreakStats {
        val todayEpoch = isoToEpochDay(today) ?: return StreakStats()
        val txDays = transactionDates.mapNotNull { isoToEpochDay(it) }.filter { it <= todayEpoch }.toSet()
        val noSpendDays = noSpendDates.mapNotNull { isoToEpochDay(it) }.filter { it <= todayEpoch }.toSet()
        val activeDays = (txDays + noSpendDays)
        val sortedDays = activeDays.sorted()

        var streak = 0
        var bestStreak = 0
        var shields = 0
        val frozenDays = mutableSetOf<Long>()
        var prevDay: Long? = null

        for (day in sortedDays) {
            if (prevDay == null) {
                streak = 1
            } else {
                val gap = day - prevDay
                when {
                    gap == 1L -> streak += 1
                    gap == 2L && shields > 0 -> {
                        shields -= 1
                        frozenDays.add(prevDay + 1L)
                        streak += 1
                    }
                    else -> {
                        streak = 1
                        shields = 0
                    }
                }
            }
            if (streak % 7 == 0 && shields < MAX_SHIELDS) {
                shields += 1
            }
            if (streak > bestStreak) {
                bestStreak = streak
            }
            prevDay = day
        }

        val loggedToday = todayEpoch in activeDays
        val checkedInNoSpendToday = todayEpoch in noSpendDays
        var currentStreak = 0
        var isAtRisk = false
        var shieldProtectingYesterday = false
        var shieldsAvailable = 0

        if (prevDay != null) {
            val gapToToday = todayEpoch - prevDay
            when {
                gapToToday == 0L -> {
                    currentStreak = streak
                    isAtRisk = false
                    shieldsAvailable = shields
                }
                gapToToday == 1L -> {
                    currentStreak = streak
                    isAtRisk = true
                    shieldsAvailable = shields
                }
                gapToToday == 2L && shields > 0 -> {
                    currentStreak = streak
                    isAtRisk = true
                    shieldProtectingYesterday = true
                    frozenDays.add(todayEpoch - 1L)
                    shieldsAvailable = shields
                }
                else -> {
                    currentStreak = 0
                    isAtRisk = false
                    shieldsAvailable = 0
                }
            }
        }

        val mondayEpoch = todayEpoch - dayOfWeekMon0(todayEpoch).toLong()
        val weekDays = (0..6).map { idx ->
            val d = mondayEpoch + idx
            val state = when {
                d in activeDays -> WeekDayState.ACTIVE
                d in frozenDays -> WeekDayState.FROZEN
                d == todayEpoch -> WeekDayState.TODAY_PENDING
                d < todayEpoch -> WeekDayState.MISSED
                else -> WeekDayState.FUTURE
            }
            WeekDayProgress(
                label = DAY_LABELS[idx],
                isoDate = epochDayToIso(d),
                state = state,
                isToday = d == todayEpoch
            )
        }

        val badges = listOf(
            StreakBadge("d3", "3 Hari", "🔥", bestStreak >= 3),
            StreakBadge("d7", "7 Hari", "⚡", bestStreak >= 7),
            StreakBadge("d14", "14 Hari", "🩷", bestStreak >= 14),
            StreakBadge("d30", "30 Hari", "💜", bestStreak >= 30),
            StreakBadge("d100", "100 Hari", "🌈", bestStreak >= 100),
            StreakBadge("nospend", "Hari Hemat", "💚", noSpendDays.isNotEmpty())
        )

        return StreakStats(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            tier = FlameTier.forDays(currentStreak),
            loggedToday = loggedToday,
            checkedInNoSpendToday = checkedInNoSpendToday,
            isAtRisk = isAtRisk,
            shieldProtectingYesterday = shieldProtectingYesterday,
            shieldsAvailable = shieldsAvailable,
            totalActiveDays = activeDays.size,
            weekDays = weekDays,
            badges = badges
        )
    }
}

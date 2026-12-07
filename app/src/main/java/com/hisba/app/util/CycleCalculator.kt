package com.hisba.app.util

import com.hisba.app.model.Expense
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.min

data class SalaryCycle(
    val startEpochDay: Long,
    val endEpochDay: Long,
    val totalDays: Int,
    val elapsedDays: Int,
    val remainingDays: Int,
    val startLabel: String,
    val endLabel: String
)

object CycleCalculator {

    fun todayEpochDay(): Long {
        return calendarToEpochDay(Calendar.getInstance())
    }

    fun calendarToEpochDay(cal: Calendar): Long {
        val normalized = Calendar.getInstance().apply {
            clear()
            set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
        }
        return TimeUnit.MILLISECONDS.toDays(normalized.timeInMillis)
    }

    fun epochDayToCalendar(epochDay: Long): Calendar {
        return Calendar.getInstance().apply {
            clear()
            timeInMillis = TimeUnit.DAYS.toMillis(epochDay)
        }
    }

    fun formatArabicDate(epochDay: Long): String {
        val cal = epochDayToCalendar(epochDay)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        return String.format(Locale("ar"), "%d/%d/%d", day, month, year)
    }

    fun formatShortDate(epochDay: Long): String {
        val cal = epochDayToCalendar(epochDay)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        return String.format(Locale("ar"), "%d/%d", day, month)
    }

    fun arabicWeekday(epochDay: Long): String {
        return when (epochDayToCalendar(epochDay).get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "السبت"
            Calendar.SUNDAY -> "الأحد"
            Calendar.MONDAY -> "الاثنين"
            Calendar.TUESDAY -> "الثلاثاء"
            Calendar.WEDNESDAY -> "الأربعاء"
            Calendar.THURSDAY -> "الخميس"
            Calendar.FRIDAY -> "الجمعة"
            else -> ""
        }
    }

    fun getCurrentCycle(payday: Int, referenceEpochDay: Long = todayEpochDay()): SalaryCycle {
        val ref = epochDayToCalendar(referenceEpochDay)
        val refYear = ref.get(Calendar.YEAR)
        val refMonth = ref.get(Calendar.MONTH)
        val refDay = ref.get(Calendar.DAY_OF_MONTH)

        val clampedThisMonth = clampDayToMonth(refYear, refMonth, payday)

        val startCal = Calendar.getInstance().apply { clear() }
        if (refDay >= clampedThisMonth) {
            startCal.set(refYear, refMonth, clampedThisMonth)
        } else {
            val prev = Calendar.getInstance().apply {
                clear()
                set(refYear, refMonth, 1)
                add(Calendar.MONTH, -1)
            }
            val pYear = prev.get(Calendar.YEAR)
            val pMonth = prev.get(Calendar.MONTH)
            startCal.set(pYear, pMonth, clampDayToMonth(pYear, pMonth, payday))
        }

        val nextStartCal = (startCal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 1)
        }
        val nYear = nextStartCal.get(Calendar.YEAR)
        val nMonth = nextStartCal.get(Calendar.MONTH)
        nextStartCal.set(nYear, nMonth, clampDayToMonth(nYear, nMonth, payday))

        val endCal = (nextStartCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -1)
        }

        val startDay = calendarToEpochDay(startCal)
        val endDay = calendarToEpochDay(endCal)
        val totalDays = (endDay - startDay + 1).toInt().coerceAtLeast(1)
        val elapsedDays = (referenceEpochDay - startDay + 1).toInt().coerceIn(1, totalDays)
        val remainingDays = (endDay - referenceEpochDay + 1).toInt().coerceAtLeast(1)

        return SalaryCycle(
            startEpochDay = startDay,
            endEpochDay = endDay,
            totalDays = totalDays,
            elapsedDays = elapsedDays,
            remainingDays = remainingDays,
            startLabel = formatShortDate(startDay),
            endLabel = formatShortDate(endDay)
        )
    }

    fun getPreviousCycle(payday: Int, currentCycle: SalaryCycle): SalaryCycle {
        return getCurrentCycle(payday, currentCycle.startEpochDay - 1)
    }

    /**
     * يحسب رقم اليوم جوا الدورة اللي فيه إجمالي المصاريف عدّى المرتب (لو حصل).
     */
    fun findDepletionDayNumber(
        salary: Double,
        cycle: SalaryCycle,
        expenses: List<Expense>
    ): Int? {
        if (salary <= 0.0) return null
        val sorted = expenses.sortedWith(compareBy<Expense> { it.dateEpochDay }.thenBy { it.id })
        var running = 0.0
        for (exp in sorted) {
            running += exp.amount
            if (running > salary) {
                return (exp.dateEpochDay - cycle.startEpochDay + 1).toInt().coerceIn(1, cycle.totalDays)
            }
        }
        return null
    }

    private fun clampDayToMonth(year: Int, month: Int, desiredDay: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return min(desiredDay.coerceIn(1, 31), maxDay)
    }
}

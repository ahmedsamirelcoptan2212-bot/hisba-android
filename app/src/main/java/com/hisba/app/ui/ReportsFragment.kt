package com.hisba.app.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.hisba.app.R
import com.hisba.app.data.HisbaDatabase
import com.hisba.app.data.PrefsManager
import com.hisba.app.model.ExpenseCategories
import com.hisba.app.util.CycleCalculator
import com.hisba.app.util.NumberFormatters
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

class ReportsFragment : Fragment() {

    private lateinit var db: HisbaDatabase
    private lateinit var prefs: PrefsManager

    private lateinit var tvTopCategory: TextView
    private lateinit var tvTopCategoryDetail: TextView
    private lateinit var llCategoryBreakdown: LinearLayout
    private lateinit var tvFirstFiveDays: TextView
    private lateinit var tvPeakWeekday: TextView
    private lateinit var tvMonthComparison: TextView
    private lateinit var tvMonthComparisonNote: TextView
    private lateinit var tvSalaryHistory: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_reports, container, false)
        db = HisbaDatabase(requireContext())
        prefs = PrefsManager(requireContext())

        tvTopCategory = view.findViewById(R.id.tvTopCategory)
        tvTopCategoryDetail = view.findViewById(R.id.tvTopCategoryDetail)
        llCategoryBreakdown = view.findViewById(R.id.llCategoryBreakdown)
        tvFirstFiveDays = view.findViewById(R.id.tvFirstFiveDays)
        tvPeakWeekday = view.findViewById(R.id.tvPeakWeekday)
        tvMonthComparison = view.findViewById(R.id.tvMonthComparison)
        tvMonthComparisonNote = view.findViewById(R.id.tvMonthComparisonNote)
        tvSalaryHistory = view.findViewById(R.id.tvSalaryHistory)

        return view
    }

    override fun onResume() {
        super.onResume()
        renderReports()
    }

    private fun renderReports() {
        val salary = prefs.salary
        val payday = prefs.payday
        val currentCycle = CycleCalculator.getCurrentCycle(payday)
        val prevCycle = CycleCalculator.getPreviousCycle(payday, currentCycle)

        val currentExpenses = db.getExpensesBetween(currentCycle.startEpochDay, currentCycle.endEpochDay)
        val prevExpenses = db.getExpensesBetween(prevCycle.startEpochDay, prevCycle.endEpochDay)

        val totalCurrent = currentExpenses.sumOf { it.amount }
        val totalPrev = prevExpenses.sumOf { it.amount }

        val byCategory = ExpenseCategories.ALL.associateWith { cat ->
            currentExpenses.filter { it.category == cat }.sumOf { it.amount }
        }

        // 1. أكبر بند
        val topEntry = byCategory.maxByOrNull { it.value }
        if (topEntry == null || totalCurrent <= 0.0 || topEntry.value <= 0.0) {
            tvTopCategory.text = "مفيش مصاريف لسه"
            tvTopCategoryDetail.text = "سجّل مصاريفك عشان تشوف توزيع البنود."
        } else {
            val pctOfSpent = ((topEntry.value / totalCurrent) * 100.0).roundToInt()
            val pctOfSalary = if (salary > 0.0) ((topEntry.value / salary) * 100.0).roundToInt() else 0
            tvTopCategory.text = "${topEntry.key} (${NumberFormatters.money(topEntry.value)})"
            tvTopCategoryDetail.text =
                "يمثّل $pctOfSpent% من مصاريفك • و$pctOfSalary% من المرتب"
        }

        // 2. توزيع الصرف على البنود
        llCategoryBreakdown.removeAllViews()
        val sortedCats = byCategory.entries.sortedByDescending { it.value }
        for ((cat, sum) in sortedCats) {
            val pctSpent = if (totalCurrent > 0.0) ((sum / totalCurrent) * 100.0).roundToInt() else 0
            val pctSalary = if (salary > 0.0) ((sum / salary) * 100.0).roundToInt() else 0

            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 10, 0, 14)
            }

            val labelRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            val nameTv = TextView(requireContext()).apply {
                text = cat
                textSize = 15f
                setTextColor(Color.parseColor("#1A1C1A"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val valTv = TextView(requireContext()).apply {
                text = "${NumberFormatters.money(sum)} ($pctSpent% صرف • $pctSalary% مرتب)"
                textSize = 13f
                setTextColor(Color.parseColor("#5A625A"))
            }

            labelRow.addView(nameTv)
            labelRow.addView(valTv)

            val bar = ProgressBar(
                requireContext(),
                null,
                android.R.attr.progressBarStyleHorizontal
            ).apply {
                max = 100
                progress = pctSpent
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    22
                ).apply {
                    topMargin = 6
                }
            }

            row.addView(labelRow)
            row.addView(bar)
            llCategoryBreakdown.addView(row)
        }

        // 3. تحليل أول 5 أيام بعد القبض + يوم الذروة في الأسبوع
        val first5End = currentCycle.startEpochDay + 4
        val first5Spent = currentExpenses.filter { it.dateEpochDay <= first5End }.sumOf { it.amount }
        val first5PctSalary = if (salary > 0.0) ((first5Spent / salary) * 100.0).roundToInt() else 0
        tvFirstFiveDays.text =
            "أول 5 أيام بعد القبض: صرفت ${NumberFormatters.money(first5Spent)} ($first5PctSalary% من المرتب)"

        val byWeekday = currentExpenses.groupBy { CycleCalculator.arabicWeekday(it.dateEpochDay) }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        val peakDay = byWeekday.maxByOrNull { it.value }
        if (peakDay == null || totalCurrent <= 0.0) {
            tvPeakWeekday.text = "أكتر يوم صرف في الأسبوع: مفيش بيانات كفاية لسه."
        } else {
            val dayPct = ((peakDay.value / totalCurrent) * 100.0).roundToInt()
            tvPeakWeekday.text =
                "أكتر يوم بيسحب فلوس: يوم ${peakDay.key} (${NumberFormatters.money(peakDay.value)} • $dayPct% من مصاريفك)"
        }

        // 4. مقارنة عادلة بنفس عدد الأيام بين الشهر ده والشهر اللي فات
        val comparableDays = min(currentCycle.elapsedDays, prevCycle.totalDays)
        val prevSamePeriodEnd = prevCycle.startEpochDay + comparableDays - 1
        val prevSamePeriodSpent = prevExpenses
            .filter { it.dateEpochDay <= prevSamePeriodEnd }
            .sumOf { it.amount }

        val samePeriodDiff = totalCurrent - prevSamePeriodSpent
        val samePeriodLine = when {
            prevExpenses.isEmpty() -> "مفيش مصاريف متسجلة في الشهر اللي فات للمقارنة."
            samePeriodDiff > 0 -> "في أول $comparableDays يوم: صرفت أكتر من الشهر اللي فات بـ ${NumberFormatters.money(samePeriodDiff)}"
            samePeriodDiff < 0 -> "في أول $comparableDays يوم: صرفت أقل من الشهر اللي فات بـ ${NumberFormatters.money(abs(samePeriodDiff))}"
            else -> "في أول $comparableDays يوم: نفس الصرف بالظبط زي الشهر اللي فات."
        }

        tvMonthComparison.text = buildString {
            append("الشهر ده (أول ${currentCycle.elapsedDays} يوم): ${NumberFormatters.money(totalCurrent)}\n")
            append("الشهر اللي فات (أول $comparableDays يوم): ${NumberFormatters.money(prevSamePeriodSpent)}\n")
            append("إجمالي الشهر اللي فات كله: ${NumberFormatters.money(totalPrev)}\n\n")
            append(samePeriodLine)
        }
        tvMonthComparisonNote.text = "المقارنة مبنية على المصاريف الفعلية المسجلة فقط بدون أي توقعات."

        // 5. سجل عمر المرتب عبر آخر 6 دورات سابقة
        val historyLines = mutableListOf<String>()
        var cursorCycle = prevCycle
        for (i in 0 until 6) {
            val cycExpenses = db.getExpensesBetween(cursorCycle.startEpochDay, cursorCycle.endEpochDay)
            if (cycExpenses.isNotEmpty()) {
                val spent = cycExpenses.sumOf { it.amount }
                val depDay = CycleCalculator.findDepletionDayNumber(salary, cursorCycle, cycExpenses)
                val statusText = if (depDay != null) {
                    "المرتب خلص في اليوم $depDay من ${cursorCycle.totalDays}"
                } else {
                    "المرتب كفّى الدورة كلها (اتبقى ${NumberFormatters.money(salary - spent)})"
                }
                historyLines.add("• ${cursorCycle.startLabel} ← ${cursorCycle.endLabel}: $statusText")
            }
            cursorCycle = CycleCalculator.getPreviousCycle(payday, cursorCycle)
        }

        tvSalaryHistory.text = if (historyLines.isEmpty()) {
            "لسه مفيش دورات سابقة متسجلة. مع مرور الشهور هيظهر هنا المرتب كفاك كام يوم في كل دورة."
        } else {
            historyLines.joinToString("\n")
        }
    }
}

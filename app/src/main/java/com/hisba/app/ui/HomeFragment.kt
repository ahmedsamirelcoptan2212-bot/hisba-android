package com.hisba.app.ui

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.hisba.app.MainActivity
import com.hisba.app.R
import com.hisba.app.data.HisbaDatabase
import com.hisba.app.data.PrefsManager
import com.hisba.app.model.Expense
import com.hisba.app.model.ExpenseCategories
import com.hisba.app.util.CycleCalculator
import com.hisba.app.util.NumberFormatters
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

class HomeFragment : Fragment() {

    private lateinit var db: HisbaDatabase
    private lateinit var prefs: PrefsManager

    private lateinit var progressCycle: ProgressBar
    private lateinit var tvCycleDaysText: TextView
    private lateinit var tvCycleFormula: TextView
    private lateinit var cardRemaining: LinearLayout
    private lateinit var tvRemainingLabel: TextView
    private lateinit var tvRemainingAmount: TextView
    private lateinit var tvRemainingFormula: TextView
    private lateinit var tvDepletionDay: TextView
    private lateinit var tvDailyAllowed: TextView
    private lateinit var tvDailyAllowedFormula: TextView
    private lateinit var tvDailyActualLabel: TextView
    private lateinit var tvDailyActual: TextView
    private lateinit var tvDailyActualFormula: TextView
    private lateinit var tvTodayStatus: TextView
    private lateinit var tvTodayFormula: TextView
    private lateinit var btnAddExpense: Button
    private lateinit var llExpensesList: LinearLayout
    private lateinit var tvNoExpenses: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_home, container, false)
        db = HisbaDatabase(requireContext())
        prefs = PrefsManager(requireContext())

        progressCycle = view.findViewById(R.id.progressCycle)
        tvCycleDaysText = view.findViewById(R.id.tvCycleDaysText)
        tvCycleFormula = view.findViewById(R.id.tvCycleFormula)
        cardRemaining = view.findViewById(R.id.cardRemaining)
        tvRemainingLabel = view.findViewById(R.id.tvRemainingLabel)
        tvRemainingAmount = view.findViewById(R.id.tvRemainingAmount)
        tvRemainingFormula = view.findViewById(R.id.tvRemainingFormula)
        tvDepletionDay = view.findViewById(R.id.tvDepletionDay)
        tvDailyAllowed = view.findViewById(R.id.tvDailyAllowed)
        tvDailyAllowedFormula = view.findViewById(R.id.tvDailyAllowedFormula)
        tvDailyActualLabel = view.findViewById(R.id.tvDailyActualLabel)
        tvDailyActual = view.findViewById(R.id.tvDailyActual)
        tvDailyActualFormula = view.findViewById(R.id.tvDailyActualFormula)
        tvTodayStatus = view.findViewById(R.id.tvTodayStatus)
        tvTodayFormula = view.findViewById(R.id.tvTodayFormula)
        btnAddExpense = view.findViewById(R.id.btnAddExpense)
        llExpensesList = view.findViewById(R.id.llExpensesList)
        tvNoExpenses = view.findViewById(R.id.tvNoExpenses)

        btnAddExpense.setOnClickListener { showAddExpenseDialog() }

        return view
    }

    override fun onResume() {
        super.onResume()
        refreshData()
    }

    private fun refreshData() {
        val salary = prefs.salary
        val payday = prefs.payday
        val today = CycleCalculator.todayEpochDay()
        val cycle = CycleCalculator.getCurrentCycle(payday, today)

        (activity as? MainActivity)?.updateHeaderCycle("${cycle.startLabel} ← ${cycle.endLabel}")

        val expenses = db.getExpensesBetween(cycle.startEpochDay, cycle.endEpochDay)
        val totalSpent = expenses.sumOf { it.amount }
        val remaining = salary - totalSpent
        val dailyAllowed = max(0.0, remaining) / cycle.remainingDays

        val billsSpent = expenses.filter { it.category == ExpenseCategories.BILLS }.sumOf { it.amount }
        val spentForDailyAvg = if (prefs.separateBillsInDailyAvg) totalSpent - billsSpent else totalSpent
        val dailyActual = spentForDailyAvg / cycle.elapsedDays

        // شريط التقدم
        val pct = ((cycle.elapsedDays.toFloat() / cycle.totalDays.toFloat()) * 100f).roundToInt()
        progressCycle.progress = pct.coerceIn(0, 100)
        tvCycleDaysText.text = "عدّى ${cycle.elapsedDays} يوم من ${cycle.totalDays} • فاضل ${cycle.remainingDays} يوم"
        tvCycleFormula.text = "الدورة من ${cycle.startLabel} لحد ${cycle.endLabel} (يوم القبض: $payday)"

        // المتبقي أو العجز الفعلي
        if (remaining < 0) {
            cardRemaining.setBackgroundResource(R.drawable.bg_card_danger)
            tvRemainingLabel.text = "عجز عن المرتب"
            tvRemainingAmount.text = NumberFormatters.money(abs(remaining))
            tvRemainingAmount.setTextColor(ContextCompat.getColor(requireContext(), R.color.danger))

            val depletionDay = CycleCalculator.findDepletionDayNumber(salary, cycle, expenses)
            if (depletionDay != null) {
                tvDepletionDay.visibility = View.VISIBLE
                tvDepletionDay.text = "المرتب خلص في اليوم $depletionDay من ${cycle.totalDays}"
            } else {
                tvDepletionDay.visibility = View.GONE
            }
        } else {
            cardRemaining.setBackgroundResource(R.drawable.bg_card)
            tvRemainingLabel.text = "فاضل من المرتب"
            tvRemainingAmount.text = NumberFormatters.money(remaining)
            tvRemainingAmount.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
            tvDepletionDay.visibility = View.GONE
        }
        tvRemainingFormula.text =
            "المرتب (${NumberFormatters.money(salary)}) − المصاريف (${NumberFormatters.money(totalSpent)})"

        // المسموح في اليوم
        tvDailyAllowed.text = NumberFormatters.money(dailyAllowed)
        tvDailyAllowedFormula.text =
            "${NumberFormatters.money(max(0.0, remaining))} ÷ ${cycle.remainingDays} يوم باقي"

        // المتوسط الفعلي في اليوم
        tvDailyActualLabel.text = if (prefs.separateBillsInDailyAvg) {
            "بتصرف في اليوم (بدون الفواتير)"
        } else {
            "بتصرف في اليوم"
        }
        tvDailyActual.text = NumberFormatters.money(dailyActual)
        tvDailyActualFormula.text =
            "${NumberFormatters.money(spentForDailyAvg)} ÷ ${cycle.elapsedDays} يوم عدّى"

        // صرف النهاردة الفعلي مقابل الحد اللي كان مسموح في بداية اليوم
        val todaySpent = expenses.filter { it.dateEpochDay == today }.sumOf { it.amount }
        val remainingBeforeToday = max(0.0, salary - (totalSpent - todaySpent))
        val limitStartOfToday = remainingBeforeToday / cycle.remainingDays
        if (todaySpent > limitStartOfToday && limitStartOfToday > 0.0) {
            tvTodayStatus.text = "صرفت النهاردة ${NumberFormatters.money(todaySpent)} (أكتر من حد اليوم بـ ${NumberFormatters.money(todaySpent - limitStartOfToday)})"
            tvTodayStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.danger))
        } else {
            tvTodayStatus.text = "صرفت النهاردة ${NumberFormatters.money(todaySpent)} من أصل ${NumberFormatters.money(limitStartOfToday)} مسموح للنهاردة"
            tvTodayStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
        }
        tvTodayFormula.text =
            "حد النهاردة اتحسب من المتبقي أول اليوم (${NumberFormatters.money(remainingBeforeToday)}) ÷ ${cycle.remainingDays} يوم"

        renderExpensesList(expenses)
    }

    private fun renderExpensesList(expenses: List<Expense>) {
        llExpensesList.removeAllViews()
        if (expenses.isEmpty()) {
            tvNoExpenses.visibility = View.VISIBLE
            return
        }
        tvNoExpenses.visibility = View.GONE

        for (exp in expenses) {
            val itemLayout = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundResource(R.drawable.bg_card)
                setPadding(36, 28, 36, 28)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = 16
                }
            }

            val leftCol = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val titleTv = TextView(requireContext()).apply {
                text = if (exp.note.isNotBlank()) "${exp.category} • ${exp.note}" else exp.category
                textSize = 16f
                setTextColor(Color.parseColor("#1A1C1A"))
            }

            val dateTv = TextView(requireContext()).apply {
                text = "${CycleCalculator.arabicWeekday(exp.dateEpochDay)} ${CycleCalculator.formatArabicDate(exp.dateEpochDay)}"
                textSize = 13f
                setTextColor(Color.parseColor("#5A625A"))
            }

            leftCol.addView(titleTv)
            leftCol.addView(dateTv)

            val amountTv = TextView(requireContext()).apply {
                text = NumberFormatters.money(exp.amount)
                textSize = 17f
                setTextColor(Color.parseColor("#C62828"))
                setPadding(16, 0, 16, 0)
            }

            val deleteBtn = TextView(requireContext()).apply {
                text = "حذف"
                textSize = 14f
                setTextColor(Color.parseColor("#5A625A"))
                setPadding(12, 8, 12, 8)
                setOnClickListener {
                    AlertDialog.Builder(requireContext())
                        .setTitle("حذف المصروف")
                        .setMessage("متأكد إنك عايز تحذف المصروف ده (${NumberFormatters.money(exp.amount)})؟")
                        .setPositiveButton("حذف") { _, _ ->
                            db.deleteExpense(exp.id)
                            refreshData()
                        }
                        .setNegativeButton("إلغاء", null)
                        .show()
                }
            }

            itemLayout.addView(leftCol)
            itemLayout.addView(amountTv)
            itemLayout.addView(deleteBtn)
            llExpensesList.addView(itemLayout)
        }
    }

    private fun showAddExpenseDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_expense, null)
        val etAmount = dialogView.findViewById<EditText>(R.id.etAmount)
        val spCategory = dialogView.findViewById<Spinner>(R.id.spCategory)
        val btnPickDate = dialogView.findViewById<Button>(R.id.btnPickDate)
        val etNote = dialogView.findViewById<EditText>(R.id.etNote)

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            ExpenseCategories.ALL
        )
        spCategory.adapter = adapter

        var selectedEpochDay = CycleCalculator.todayEpochDay()
        btnPickDate.text = CycleCalculator.formatArabicDate(selectedEpochDay)

        btnPickDate.setOnClickListener {
            val cal = CycleCalculator.epochDayToCalendar(selectedEpochDay)
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    val chosen = Calendar.getInstance().apply {
                        clear()
                        set(year, month, day)
                    }
                    selectedEpochDay = CycleCalculator.calendarToEpochDay(chosen)
                    btnPickDate.text = CycleCalculator.formatArabicDate(selectedEpochDay)
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        AlertDialog.Builder(requireContext())
            .setTitle("إضافة مصروف")
            .setView(dialogView)
            .setPositiveButton("حفظ") { _, _ ->
                val amount = etAmount.text.toString().trim().toDoubleOrNull()
                if (amount == null || amount <= 0.0) {
                    Toast.makeText(requireContext(), "من فضلك اكتب مبلغ صحيح", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val category = spCategory.selectedItem.toString()
                val note = etNote.text.toString().trim()
                db.insertExpense(
                    Expense(
                        amount = amount,
                        category = category,
                        dateEpochDay = selectedEpochDay,
                        note = note
                    )
                )
                refreshData()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }
}

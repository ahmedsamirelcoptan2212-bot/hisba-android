package com.hisba.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.hisba.app.MainActivity
import com.hisba.app.R
import com.hisba.app.data.PrefsManager
import com.hisba.app.util.CycleCalculator

class SettingsFragment : Fragment() {

    private lateinit var prefs: PrefsManager
    private lateinit var etSalary: EditText
    private lateinit var etPayday: EditText
    private lateinit var cbSeparateBills: CheckBox
    private lateinit var btnSaveSettings: Button
    private lateinit var tvSettingsCyclePreview: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_settings, container, false)
        prefs = PrefsManager(requireContext())

        etSalary = view.findViewById(R.id.etSalary)
        etPayday = view.findViewById(R.id.etPayday)
        cbSeparateBills = view.findViewById(R.id.cbSeparateBills)
        btnSaveSettings = view.findViewById(R.id.btnSaveSettings)
        tvSettingsCyclePreview = view.findViewById(R.id.tvSettingsCyclePreview)

        if (prefs.salary > 0.0) {
            etSalary.setText(prefs.salary.toLong().toString())
        }
        etPayday.setText(prefs.payday.toString())
        cbSeparateBills.isChecked = prefs.separateBillsInDailyAvg

        updatePreview()

        btnSaveSettings.setOnClickListener {
            val salaryVal = etSalary.text.toString().trim().toDoubleOrNull()
            val paydayVal = etPayday.text.toString().trim().toIntOrNull()

            if (salaryVal == null || salaryVal <= 0.0) {
                Toast.makeText(requireContext(), "اكتب قيمة المرتب بشكل صحيح", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (paydayVal == null || paydayVal !in 1..31) {
                Toast.makeText(requireContext(), "يوم القبض لازم يكون بين 1 و 31", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            prefs.salary = salaryVal
            prefs.payday = paydayVal
            prefs.separateBillsInDailyAvg = cbSeparateBills.isChecked
            updatePreview()
            Toast.makeText(requireContext(), "تم حفظ الإعدادات", Toast.LENGTH_SHORT).show()
            (activity as? MainActivity)?.openHomeTab()
        }

        return view
    }

    private fun updatePreview() {
        val cycle = CycleCalculator.getCurrentCycle(prefs.payday)
        tvSettingsCyclePreview.text =
            "الدورة الحالية: من ${cycle.startLabel} لحد ${cycle.endLabel}\n" +
            "طول الدورة: ${cycle.totalDays} يوم\n" +
            "إنت دلوقتي في اليوم رقم ${cycle.elapsedDays} • فاضل ${cycle.remainingDays} يوم"
    }
}

package com.hisba.app

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.hisba.app.data.PrefsManager
import com.hisba.app.ui.HomeFragment
import com.hisba.app.ui.ReportsFragment
import com.hisba.app.ui.SettingsFragment
import com.hisba.app.util.CycleCalculator

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView
    private lateinit var tvCycleRange: TextView
    private lateinit var prefs: PrefsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        setContentView(R.layout.activity_main)

        prefs = PrefsManager(this)
        bottomNav = findViewById(R.id.bottomNav)
        tvCycleRange = findViewById(R.id.tvCycleRange)

        val cycle = CycleCalculator.getCurrentCycle(prefs.payday)
        updateHeaderCycle("${cycle.startLabel} ← ${cycle.endLabel}")

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    loadFragment(HomeFragment())
                    true
                }
                R.id.nav_reports -> {
                    loadFragment(ReportsFragment())
                    true
                }
                R.id.nav_settings -> {
                    loadFragment(SettingsFragment())
                    true
                }
                else -> false
            }
        }

        if (savedInstanceState == null) {
            if (!prefs.isConfigured()) {
                bottomNav.selectedItemId = R.id.nav_settings
            } else {
                bottomNav.selectedItemId = R.id.nav_home
            }
        }
    }

    fun updateHeaderCycle(text: String) {
        tvCycleRange.text = text
    }

    fun openHomeTab() {
        bottomNav.selectedItemId = R.id.nav_home
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}

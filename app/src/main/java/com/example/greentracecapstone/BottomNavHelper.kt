package com.example.greentracecapstone

import android.app.Activity
import android.content.Intent
import com.google.android.material.bottomnavigation.BottomNavigationView

object BottomNavHelper {

    fun setup(activity: Activity, bottomNav: BottomNavigationView, selectedItemId: Int) {
        bottomNav.selectedItemId = selectedItemId
        bottomNav.setOnItemSelectedListener { item ->
            val target = when (item.itemId) {
                R.id.nav_home -> MainActivity::class.java
                R.id.nav_awareness -> AwarenessActivity::class.java
                R.id.nav_activities -> ActivitiesActivity::class.java
                R.id.nav_report -> ReportActivity::class.java
                R.id.nav_profile -> ProfileActivity::class.java
                else -> null
            }

            if (target != null && target != activity.javaClass) {
                activity.startActivity(Intent(activity, target).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                })
                // Bottom navigation represents peer destinations. Do not keep stacking
                // a new Activity for every tab selection; a large stack causes every
                // Activity to be recreated when DayNight mode changes.
                activity.finish()
                activity.overridePendingTransition(0, 0)
                true
            } else {
                true
            }
        }
    }
}

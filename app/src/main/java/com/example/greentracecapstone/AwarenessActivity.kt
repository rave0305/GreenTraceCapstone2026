package com.example.greentracecapstone

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton

class AwarenessActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_awareness)

        val backButton = findViewById<ImageButton>(R.id.btnBack)
        val detailsTreeSpecies = findViewById<MaterialButton>(R.id.btnDetailsTreeSpecies)

        backButton.setOnClickListener { finish() }

        detailsTreeSpecies.setOnClickListener {
            startActivity(Intent(this, TreeSpeciesActivity::class.java))
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        BottomNavHelper.setup(this, bottomNav, R.id.nav_awareness)
    }
}

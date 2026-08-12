package com.example.greentracecapstone

import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.bottomnavigation.BottomNavigationView

class TreeSpeciesDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tree_species_detail)

        val backButton = findViewById<ImageButton>(R.id.btnBack)
        val speciesImage = findViewById<ImageView>(R.id.ivSpeciesImage)
        val speciesName = findViewById<TextView>(R.id.tvSpeciesName)
        val scientificName = findViewById<TextView>(R.id.tvScientificName)
        val categoryBadge = findViewById<TextView>(R.id.tvCategoryBadge)
        val description = findViewById<TextView>(R.id.tvDescription)
        val importanceList = findViewById<TextView>(R.id.tvImportanceList)
        val funFact = findViewById<TextView>(R.id.tvFunFact)

        backButton.setOnClickListener { finish() }

        val species = intent.getSerializableExtra(EXTRA_SPECIES) as? TreeSpecies
        species?.let {
            // Load image from URL using Glide
            Glide.with(this)
                .load(it.imageUrl)
                .placeholder(R.drawable.ic_profile_placeholder)
                .error(R.drawable.ic_profile_placeholder)
                .centerCrop()
                .into(speciesImage)

            speciesName.text = it.name
            scientificName.text = it.scientificName
            categoryBadge.text = it.category
                .ifBlank { "Tree species" }
                .replaceFirstChar { category -> category.uppercase() }
            description.text = it.description
            importanceList.text = it.importance
            funFact.text = it.funFact
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        BottomNavHelper.setup(this, bottomNav, R.id.nav_awareness)
    }

    companion object {
        const val EXTRA_SPECIES = "extra_species"
    }
}

package com.example.greentracecapstone

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.launch

class TreeSpeciesActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var treeSpeciesAdapter: TreeSpeciesAdapter
    private lateinit var progressBar: ProgressBar
    private lateinit var errorText: TextView
    private val treeSpeciesList = mutableListOf<TreeSpecies>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tree_species)

        val backButton = findViewById<ImageButton>(R.id.btnBack)
        recyclerView = findViewById(R.id.rvTreeSpecies)
        progressBar = findViewById(R.id.progressBar)
        errorText = findViewById(R.id.tvError)

        backButton.setOnClickListener { finish() }

        setupRecyclerView()
        loadTreeSpecies()

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        BottomNavHelper.setup(this, bottomNav, R.id.nav_awareness)
    }

    private fun setupRecyclerView() {
        treeSpeciesAdapter = TreeSpeciesAdapter(treeSpeciesList) { species ->
            // Open species detail
            val intent = Intent(this, TreeSpeciesDetailActivity::class.java).apply {
                putExtra(TreeSpeciesDetailActivity.EXTRA_SPECIES, species)
            }
            startActivity(intent)
        }

        recyclerView.layoutManager = GridLayoutManager(this, 2)
        recyclerView.adapter = treeSpeciesAdapter
    }

    private fun loadTreeSpecies() {
        showLoading(true)
        hideError()

        lifecycleScope.launch {
            try {
                val species = SupabaseRepository.getTreeSpecies()
                treeSpeciesList.clear()
                treeSpeciesList.addAll(species)
                treeSpeciesAdapter.notifyDataSetChanged()
                showLoading(false)
            } catch (e: Exception) {
                showError("Failed to load tree species: ${e.message}")
            }
        }
    }

    private fun showLoading(show: Boolean) {
        progressBar.isVisible = show
        recyclerView.isVisible = !show && treeSpeciesList.isNotEmpty()
    }

    private fun showError(message: String) {
        showLoading(false)
        errorText.text = message
        errorText.isVisible = true
        recyclerView.isVisible = false
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun hideError() {
        errorText.isVisible = false
    }
}

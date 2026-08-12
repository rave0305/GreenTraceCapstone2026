package com.example.greentracecapstone

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class TreeSpeciesAdapter(
    private val speciesList: List<TreeSpecies>,
    private val onItemClick: (TreeSpecies) -> Unit
) : RecyclerView.Adapter<TreeSpeciesAdapter.SpeciesViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SpeciesViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_tree_species, parent, false)
        return SpeciesViewHolder(view)
    }

    override fun onBindViewHolder(holder: SpeciesViewHolder, position: Int) {
        holder.bind(speciesList[position])
    }

    override fun getItemCount(): Int = speciesList.size

    inner class SpeciesViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imageView: ImageView = itemView.findViewById(R.id.ivSpeciesImage)
        private val nameText: TextView = itemView.findViewById(R.id.tvSpeciesName)
        private val scientificText: TextView = itemView.findViewById(R.id.tvScientificName)
        private val categoryText: TextView = itemView.findViewById(R.id.tvCategory)

        init {
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemClick(speciesList[position])
                }
            }
        }

        fun bind(species: TreeSpecies) {
            // Load image from URL using Glide
            Glide.with(itemView.context)
                .load(species.imageUrl)
                .placeholder(R.drawable.ic_profile_placeholder)
                .error(R.drawable.ic_profile_placeholder)
                .into(imageView)

            nameText.text = species.name
            scientificText.text = species.scientificName
            categoryText.text = species.category
                .ifBlank { "Tree species" }
                .replaceFirstChar { it.uppercase() }
        }
    }
}

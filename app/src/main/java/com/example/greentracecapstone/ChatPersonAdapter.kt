package com.example.greentracecapstone

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.core.content.ContextCompat

class ChatPersonAdapter(private val onClick: (ChatPerson) -> Unit) :
    RecyclerView.Adapter<ChatPersonAdapter.Holder>() {
    private val items = mutableListOf<ChatPerson>()

    fun submitList(people: List<ChatPerson>) {
        items.clear(); items.addAll(people); notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val avatar: TextView = view.findViewById(R.id.tvPersonAvatar)
        val name: TextView = view.findViewById(R.id.tvPersonName)
        val details: TextView = view.findViewById(R.id.tvPersonDetails)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_chat_person, parent, false)
    )

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val person = items[position]
        val displayName = person.name?.takeIf { it.isNotBlank() } ?: "GreenTrace member"
        holder.avatar.text = displayName.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }.ifBlank { "?" }
        val isAdmin = person.role.equals("admin", true) || person.role.equals("super_admin", true)
        holder.avatar.backgroundTintList = ContextCompat.getColorStateList(
            holder.itemView.context,
            if (isAdmin) R.color.admin_avatar_dark else R.color.green_primary
        )
        holder.name.text = displayName
        holder.details.text = listOfNotNull(person.barangay, person.role.replace('_', ' ').replaceFirstChar { it.uppercase() })
            .joinToString(" • ")
        holder.itemView.setOnClickListener { onClick(person) }
    }

    override fun getItemCount() = items.size
}

package com.example.greentracecapstone

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

class ChatMessageAdapter : RecyclerView.Adapter<ChatMessageAdapter.Holder>() {
    private val items = mutableListOf<ChatMessageRecord>()
    private val currentUserId get() = SupabaseRepository.currentUserId()

    fun submitList(newItems: List<ChatMessageRecord>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val sender: TextView = view.findViewById(R.id.tvMessageSender)
        val body: TextView = view.findViewById(R.id.tvMessageBody)
        val time: TextView = view.findViewById(R.id.tvMessageTime)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(
            if (viewType == 1) R.layout.item_chat_message_outgoing else R.layout.item_chat_message_incoming,
            parent, false
        )
    )

    override fun getItemViewType(position: Int) = if (items[position].senderId == currentUserId) 1 else 0

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        holder.sender.text = if (item.senderId == currentUserId) "You" else item.senderName
        holder.body.text = item.content.orEmpty()
        holder.time.text = runCatching {
            OffsetDateTime.parse(item.createdAt).format(DateTimeFormatter.ofPattern("h:mm a"))
        }.getOrDefault("")
    }

    override fun getItemCount() = items.size
}

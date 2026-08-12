package com.example.greentracecapstone

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import androidx.core.content.ContextCompat

class ChatConversationAdapter(
    private val onClick: (ChatConversationSummary) -> Unit
) : RecyclerView.Adapter<ChatConversationAdapter.Holder>() {
    private val items = mutableListOf<ChatConversationSummary>()

    fun submitList(newItems: List<ChatConversationSummary>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val avatar: TextView = view.findViewById(R.id.tvChatAvatar)
        val avatarImage: ImageView = view.findViewById(R.id.ivChatAvatar)
        val title: TextView = view.findViewById(R.id.tvChatTitle)
        val preview: TextView = view.findViewById(R.id.tvChatPreview)
        val unread: TextView = view.findViewById(R.id.tvUnreadCount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_chat_conversation, parent, false)
    )

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        holder.avatar.text = if (item.type == "channel") "#" else initials(item.title)
        val isAdmin = item.participantRole.equals("admin", true) ||
            item.participantRole.equals("super_admin", true)
        holder.avatar.backgroundTintList = ContextCompat.getColorStateList(
            holder.itemView.context,
            if (item.type == "direct" && isAdmin) R.color.admin_avatar_dark else R.color.green_primary
        )
        val showPhoto = item.type == "direct" && !item.participantAvatarUrl.isNullOrBlank()
        holder.avatarImage.visibility = if (showPhoto) View.VISIBLE else View.GONE
        holder.avatar.visibility = if (showPhoto) View.GONE else View.VISIBLE
        if (showPhoto) Glide.with(holder.itemView).load(item.participantAvatarUrl).circleCrop().into(holder.avatarImage)
        holder.title.text = item.title
        holder.preview.text = item.lastMessage?.takeIf { it.isNotBlank() } ?: item.subtitle ?: "No messages yet"
        holder.unread.visibility = if (item.unreadCount > 0 && !item.isMuted) View.VISIBLE else View.GONE
        holder.unread.text = if (item.unreadCount > 99) "99+" else item.unreadCount.toString()
        holder.itemView.alpha = if (item.isMuted) .65f else 1f
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount() = items.size

    private fun initials(name: String) = name.split(" ").filter { it.isNotBlank() }
        .take(2).joinToString("") { it.first().uppercase() }.ifBlank { "?" }
}

package com.example.greentracecapstone

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

sealed class NotificationListItem {
    data class Header(val label: String) : NotificationListItem()
    data class Entry(val notification: NotificationRecord) : NotificationListItem()
}

class NotificationAdapter(
    private val onClick: (NotificationRecord) -> Unit,
    private val onArchive: (NotificationRecord) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val items = mutableListOf<NotificationListItem>()

    fun submitList(newItems: List<NotificationListItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    class HeaderHolder(view: View) : RecyclerView.ViewHolder(view) {
        val label: TextView = view.findViewById(R.id.tvNotificationGroup)
    }

    class EntryHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.ivNotificationIcon)
        val title: TextView = view.findViewById(R.id.tvNotificationTitle)
        val message: TextView = view.findViewById(R.id.tvNotificationMessage)
        val time: TextView = view.findViewById(R.id.tvNotificationTime)
        val dot: View = view.findViewById(R.id.notificationUnreadDot)
        val archive: View = view.findViewById(R.id.btnArchiveNotification)
    }

    override fun getItemViewType(position: Int) =
        if (items[position] is NotificationListItem.Header) 0 else 1

    override fun onCreateViewHolder(parent: ViewGroup, type: Int): RecyclerView.ViewHolder {
        val layout = if (type == 0) R.layout.item_notification_header else R.layout.item_notification
        val view = LayoutInflater.from(parent.context).inflate(layout, parent, false)
        return if (type == 0) HeaderHolder(view) else EntryHolder(view)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is NotificationListItem.Header -> (holder as HeaderHolder).label.text = item.label
            is NotificationListItem.Entry -> with(holder as EntryHolder) {
                val notification = item.notification
                val appearance = notificationAppearance(notification)
                icon.setImageResource(appearance.icon)
                icon.backgroundTintList = ContextCompat.getColorStateList(icon.context, appearance.backgroundColor)
                title.text = notification.title
                message.text = notification.message
                dot.visibility = if (notification.isRead) View.GONE else View.VISIBLE
                itemView.alpha = if (notification.isRead) .72f else 1f
                time.text = runCatching {
                    OffsetDateTime.parse(notification.createdAt)
                        .format(DateTimeFormatter.ofPattern("MMM d, h:mm a"))
                }.getOrDefault("")
                itemView.setOnClickListener { onClick(notification) }
                archive.setOnClickListener { onArchive(notification) }
            }
        }
    }

    private fun notificationAppearance(notification: NotificationRecord): NotificationAppearance {
        if (notification.type == "application") {
            val title = notification.title.lowercase()
            return when {
                "approved" in title || "accepted" in title -> NotificationAppearance(
                    R.drawable.ic_application_accepted, R.color.notification_approved
                )
                "rejected" in title || "declined" in title -> NotificationAppearance(
                    R.drawable.ic_application_rejected, R.color.notification_rejected
                )
                else -> NotificationAppearance(
                    R.drawable.ic_application_submitted, R.color.notification_submitted
                )
            }
        }
        return when (notification.type) {
            "report" -> NotificationAppearance(R.drawable.ic_report_submitted, R.color.notification_report)
            "activity" -> NotificationAppearance(R.drawable.ic_activities, R.color.green_primary)
            "message" -> NotificationAppearance(R.drawable.ic_chat_home, R.color.green_primary)
            else -> NotificationAppearance(R.drawable.ic_notification_bell, R.color.green_primary)
        }
    }

    private data class NotificationAppearance(val icon: Int, val backgroundColor: Int)

    override fun getItemCount() = items.size
}

package com.example.greentracecapstone

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class ChatMessageAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val items = mutableListOf<Row>()
    private val currentUserId get() = SupabaseRepository.currentUserId()
    var messageCount: Int = 0
        private set

    fun submitList(messages: List<ChatMessageRecord>) {
        items.clear()
        messageCount = messages.size
        var previousDate: LocalDate? = null
        messages.forEach { message ->
            val messageDate = message.manilaDate()
            if (messageDate != null && messageDate != previousDate) {
                items += Row.DateSeparator(messageDate)
                previousDate = messageDate
            }
            items += Row.Message(message)
        }
        notifyDataSetChanged()
    }

    private class MessageHolder(view: View) : RecyclerView.ViewHolder(view) {
        val sender: TextView = view.findViewById(R.id.tvMessageSender)
        val body: TextView = view.findViewById(R.id.tvMessageBody)
        val time: TextView = view.findViewById(R.id.tvMessageTime)
        val receipt: TextView? = view.findViewById(R.id.tvMessageReceipt)
    }

    private class DateHolder(view: View) : RecyclerView.ViewHolder(view) {
        val label: TextView = view.findViewById(R.id.tvMessageDateSeparator)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val layout = when (viewType) {
            VIEW_DATE -> R.layout.item_chat_date_separator
            VIEW_OUTGOING -> R.layout.item_chat_message_outgoing
            else -> R.layout.item_chat_message_incoming
        }
        val view = LayoutInflater.from(parent.context).inflate(layout, parent, false)
        return if (viewType == VIEW_DATE) DateHolder(view) else MessageHolder(view)
    }

    override fun getItemViewType(position: Int): Int = when (val row = items[position]) {
        is Row.DateSeparator -> VIEW_DATE
        is Row.Message -> if (row.value.senderId == currentUserId) VIEW_OUTGOING else VIEW_INCOMING
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = items[position]) {
            is Row.DateSeparator -> (holder as DateHolder).label.text = formatDateLabel(row.date)
            is Row.Message -> bindMessage(holder as MessageHolder, row.value, position == items.lastIndex)
        }
    }

    private fun bindMessage(holder: MessageHolder, item: ChatMessageRecord, isLatestRow: Boolean) {
        val outgoing = item.senderId == currentUserId
        holder.sender.text = if (outgoing) "You" else item.senderName
        holder.body.text = item.content.orEmpty()
        holder.time.text = runCatching {
            OffsetDateTime.parse(item.createdAt)
                .atZoneSameInstant(PHILIPPINE_TIME_ZONE)
                .format(MESSAGE_TIME_FORMAT)
        }.getOrDefault("")
        holder.receipt?.apply {
            visibility = if (outgoing && isLatestRow) View.VISIBLE else View.GONE
            text = if (item.receiptStatus.equals("read", ignoreCase = true)) {
                context.getString(R.string.message_read)
            } else {
                context.getString(R.string.message_sent)
            }
        }
    }

    private fun formatDateLabel(date: LocalDate): String = when (date) {
        LocalDate.now(PHILIPPINE_TIME_ZONE) -> "Today"
        LocalDate.now(PHILIPPINE_TIME_ZONE).minusDays(1) -> "Yesterday"
        else -> date.format(DATE_HEADER_FORMAT)
    }

    private fun ChatMessageRecord.manilaDate(): LocalDate? = runCatching {
        OffsetDateTime.parse(createdAt).atZoneSameInstant(PHILIPPINE_TIME_ZONE).toLocalDate()
    }.getOrNull()

    override fun getItemCount() = items.size

    private sealed interface Row {
        data class Message(val value: ChatMessageRecord) : Row
        data class DateSeparator(val date: LocalDate) : Row
    }

    private companion object {
        const val VIEW_INCOMING = 0
        const val VIEW_OUTGOING = 1
        const val VIEW_DATE = 2
        val PHILIPPINE_TIME_ZONE: ZoneId = ZoneId.of("Asia/Manila")
        val MESSAGE_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
        val DATE_HEADER_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)
    }
}

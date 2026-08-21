package com.example.greentracecapstone

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.LocalDate

class NotificationsActivity : AppCompatActivity() {
    private lateinit var adapter: NotificationAdapter
    private var notifications = emptyList<NotificationRecord>()
    private var filter = "all"
    private var refreshJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); setContentView(R.layout.activity_notifications)
        findViewById<MaterialToolbar>(R.id.notificationsToolbar).setNavigationOnClickListener { finish() }
        adapter = NotificationAdapter(::openNotification, ::archiveNotification)
        findViewById<RecyclerView>(R.id.rvNotifications).apply { layoutManager=LinearLayoutManager(this@NotificationsActivity); adapter=this@NotificationsActivity.adapter }
        findViewById<View>(R.id.btnMarkAllRead).setOnClickListener { markAllRead() }
        findViewById<EditText>(R.id.etNotificationSearch).addTextChangedListener(object:TextWatcher {
            override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int)=Unit
            override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int)=display()
            override fun afterTextChanged(s:Editable?)=Unit
        })
        findViewById<ChipGroup>(R.id.notificationFilters).setOnCheckedStateChangeListener { _, ids ->
            filter = when(ids.firstOrNull()) { R.id.filterApplications->"application"; R.id.filterActivities->"activity"; R.id.filterReports->"report"; R.id.filterMessages->"message"; else->"all" }; display()
        }
    }
    override fun onResume() { super.onResume(); load() }
    override fun onStart() {
        super.onStart()
        refreshJob = lifecycleScope.launch {
            while (isActive) { delay(3000); load(silent = true) }
        }
    }
    override fun onStop() { refreshJob?.cancel(); super.onStop() }
    private fun load(silent: Boolean = false)=lifecycleScope.launch {
        if (!silent) findViewById<View>(R.id.notificationProgress).visibility=View.VISIBLE
        runCatching { SupabaseRepository.getNotifications() }.onSuccess { notifications=it; display() }
            .onFailure { Toast.makeText(this@NotificationsActivity,it.message ?: "Unable to load notifications",Toast.LENGTH_LONG).show() }
        if (!silent) findViewById<View>(R.id.notificationProgress).visibility=View.GONE
    }
    private fun display() {
        val query=findViewById<EditText>(R.id.etNotificationSearch).text.toString()
        val shown=notifications.filter { (filter=="all"||it.type==filter) && (query.isBlank()||it.title.contains(query,true)||it.message.contains(query,true)) }
        val today=LocalDate.now(); val zone=ZoneId.systemDefault()
        val grouped=linkedMapOf("Today" to mutableListOf<NotificationRecord>(),"This Week" to mutableListOf(),"This Month" to mutableListOf(),"Older" to mutableListOf())
        shown.forEach { n -> val date=runCatching { OffsetDateTime.parse(n.createdAt).atZoneSameInstant(zone).toLocalDate() }.getOrDefault(today)
            val key=when { date==today->"Today"; !date.isBefore(today.minusDays(7))->"This Week"; date.month==today.month&&date.year==today.year->"This Month"; else->"Older" }; grouped.getValue(key).add(n) }
        adapter.submitList(grouped.flatMap { (label,values)->if(values.isEmpty()) emptyList() else listOf(NotificationListItem.Header(label))+values.map(NotificationListItem::Entry) })
        findViewById<TextView>(R.id.tvNotificationSummary).text="You have ${notifications.count{!it.isRead}} unread notification(s)."
        findViewById<View>(R.id.tvEmptyNotifications).visibility=if(shown.isEmpty()) View.VISIBLE else View.GONE
    }
    private fun openNotification(n:NotificationRecord)=lifecycleScope.launch {
        if(!n.isRead) runCatching { SupabaseRepository.markNotificationRead(n.id) }
        when(n.destination) {
            "activity"->startActivity(Intent(this@NotificationsActivity,ActivitiesActivity::class.java))
            "conversation"->openConversationFromNotification(n.entityId)
            "report"->startActivity(Intent(this@NotificationsActivity,ReportActivity::class.java))
            "applications"->Toast.makeText(this@NotificationsActivity,"Open the admin application manager on the web app.",Toast.LENGTH_LONG).show()
        }; load()
    }
    private suspend fun openConversationFromNotification(conversationId: Long?) {
        if (conversationId == null) {
            Toast.makeText(this, "Conversation information is missing.", Toast.LENGTH_LONG).show()
            return
        }
        val conversation = runCatching {
            SupabaseRepository.getChatConversations().firstOrNull { it.id == conversationId }
        }.getOrNull()
        if (conversation == null) {
            Toast.makeText(this, "This conversation is no longer available.", Toast.LENGTH_LONG).show()
            return
        }
        startActivity(Intent(this, ChatConversationActivity::class.java).apply {
            putExtra(ChatConversationActivity.EXTRA_ID, conversation.id)
            putExtra(ChatConversationActivity.EXTRA_TITLE, conversation.title)
            putExtra(ChatConversationActivity.EXTRA_SUBTITLE, conversation.subtitle)
            putExtra(ChatConversationActivity.EXTRA_TYPE, conversation.type)
            putExtra(ChatConversationActivity.EXTRA_AVATAR, conversation.participantAvatarUrl)
            putExtra(ChatConversationActivity.EXTRA_ROLE, conversation.participantRole)
        })
    }
    private fun archiveNotification(n:NotificationRecord)=lifecycleScope.launch { runCatching { SupabaseRepository.archiveNotification(n.id) }; load() }
    private fun markAllRead()=lifecycleScope.launch { runCatching { SupabaseRepository.markAllNotificationsRead() }; load() }
}

package com.example.greentracecapstone

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.bumptech.glide.Glide
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ChatConversationActivity : AppCompatActivity() {
    private val conversationId by lazy { intent.getLongExtra(EXTRA_ID, -1) }
    private lateinit var adapter: ChatMessageAdapter
    private lateinit var list: RecyclerView
    private lateinit var input: EditText
    private lateinit var progress: View
    private var refreshJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat_conversation)
        if (conversationId < 0) { finish(); return }

        findViewById<View>(R.id.btnConversationBack).setOnClickListener { finish() }
        bindConversationHeader()
        progress = findViewById(R.id.messageProgress)
        input = findViewById(R.id.etMessage)
        adapter = ChatMessageAdapter()
        list = findViewById<RecyclerView>(R.id.rvMessages).apply {
            layoutManager = LinearLayoutManager(this@ChatConversationActivity).apply { stackFromEnd = true }
            adapter = this@ChatConversationActivity.adapter
        }
        findViewById<MaterialButton>(R.id.btnSendMessage).setOnClickListener { send() }
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) { send(); true } else false
        }
        loadMessages(showProgress = true)
    }

    override fun onStart() {
        super.onStart()
        refreshJob = lifecycleScope.launch {
            while (isActive) { delay(3000); loadMessages(showProgress = false) }
        }
    }

    override fun onStop() {
        refreshJob?.cancel()
        super.onStop()
    }

    private fun loadMessages(showProgress: Boolean) = lifecycleScope.launch {
        if (showProgress) progress.visibility = View.VISIBLE
        runCatching { SupabaseRepository.getChatMessages(conversationId) }
            .onSuccess { messages ->
                val changed = adapter.messageCount != messages.size
                adapter.submitList(messages)
                findViewById<TextView>(R.id.tvEmptyMessages).visibility = if (messages.isEmpty()) View.VISIBLE else View.GONE
                if (changed && messages.isNotEmpty()) list.scrollToPosition(adapter.itemCount - 1)
                runCatching { SupabaseRepository.markConversationRead(conversationId) }
            }
            .onFailure { if (showProgress) Toast.makeText(this@ChatConversationActivity, it.message ?: "Unable to load conversation", Toast.LENGTH_LONG).show() }
        progress.visibility = View.GONE
    }

    private fun send() {
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        input.text.clear()
        lifecycleScope.launch {
            runCatching { SupabaseRepository.sendChatMessage(conversationId, text) }
                .onSuccess { loadMessages(showProgress = false) }
                .onFailure {
                    input.setText(text)
                    Toast.makeText(this@ChatConversationActivity, it.message ?: "Message not sent", Toast.LENGTH_LONG).show()
                }
        }
    }

    private fun bindConversationHeader() {
        val isDirect = intent.getStringExtra(EXTRA_TYPE) == "direct"
        val name = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank {
            if (isDirect) "Direct message" else "Channel"
        }
        val details = if (isDirect) {
            val barangay = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty().ifBlank { "Barangay not set" }
            val role = when (intent.getStringExtra(EXTRA_ROLE)?.lowercase()) {
                "admin", "super_admin" -> "Admin"
                else -> "Volunteer"
            }
            "$role • $barangay"
        } else {
            intent.getStringExtra(EXTRA_SUBTITLE).orEmpty().ifBlank { "Public channel" }
        }
        findViewById<TextView>(R.id.tvConversationName).text = name
        findViewById<TextView>(R.id.tvConversationDetails).text = details
        val initials = if (isDirect) name.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }.ifBlank { "?" } else "#"
        val initialsView = findViewById<TextView>(R.id.tvConversationInitials)
        val imageView = findViewById<ImageView>(R.id.ivConversationAvatar)
        initialsView.text = initials
        val isAdmin = intent.getStringExtra(EXTRA_ROLE).equals("admin", true) ||
            intent.getStringExtra(EXTRA_ROLE).equals("super_admin", true)
        initialsView.backgroundTintList = ContextCompat.getColorStateList(
            this,
            if (isDirect && isAdmin) R.color.admin_avatar_dark else R.color.green_primary
        )
        val avatar = intent.getStringExtra(EXTRA_AVATAR)
        if (isDirect && !avatar.isNullOrBlank()) {
            initialsView.visibility = View.GONE
            imageView.visibility = View.VISIBLE
            Glide.with(this).load(avatar).circleCrop().into(imageView)
        }
    }

    companion object {
        const val EXTRA_ID = "conversation_id"
        const val EXTRA_TITLE = "conversation_title"
        const val EXTRA_SUBTITLE = "conversation_subtitle"
        const val EXTRA_TYPE = "conversation_type"
        const val EXTRA_AVATAR = "conversation_avatar"
        const val EXTRA_ROLE = "conversation_role"
    }
}

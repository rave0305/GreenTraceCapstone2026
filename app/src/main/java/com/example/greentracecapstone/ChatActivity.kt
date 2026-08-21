package com.example.greentracecapstone

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import androidx.core.content.ContextCompat
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ChatActivity : AppCompatActivity() {
    private lateinit var channelsAdapter: ChatConversationAdapter
    private lateinit var directMessagesAdapter: ChatConversationAdapter
    private lateinit var empty: TextView
    private lateinit var progress: View
    private var allConversations = emptyList<ChatConversationSummary>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        findViewById<MaterialToolbar>(R.id.chatToolbar).setNavigationOnClickListener { finish() }
        empty = findViewById(R.id.tvEmptyChats)
        progress = findViewById(R.id.chatProgress)
        channelsAdapter = ChatConversationAdapter(::openConversation)
        directMessagesAdapter = ChatConversationAdapter(::openConversation)
        configureList(R.id.rvChannels, channelsAdapter)
        configureList(R.id.rvDirectMessages, directMessagesAdapter)
        findViewById<View>(R.id.btnNewMessage).setOnClickListener { showPeoplePicker() }
        findViewById<View>(R.id.btnAddChannel).setOnClickListener { showCreateChannelDialog() }
        findViewById<EditText>(R.id.etChatSearch).addTextChangedListener(simpleWatcher {
            displayConversations(it)
        })
        loadAdminControls()
    }

    override fun onResume() {
        super.onResume()
        loadConversations()
    }

    private fun configureList(id: Int, chatAdapter: ChatConversationAdapter) {
        findViewById<RecyclerView>(id).apply {
            layoutManager = LinearLayoutManager(this@ChatActivity)
            adapter = chatAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun loadConversations() = lifecycleScope.launch {
        progress.visibility = View.VISIBLE
        runCatching { SupabaseRepository.getChatConversations() }
            .onSuccess {
                allConversations = it
                displayConversations(findViewById<EditText>(R.id.etChatSearch).text.toString())
            }
            .onFailure { Toast.makeText(this@ChatActivity, it.message ?: "Unable to load messages", Toast.LENGTH_LONG).show() }
        progress.visibility = View.GONE
    }

    private fun displayConversations(query: String) {
        val search = query.trim()
        val filtered = if (search.isBlank()) allConversations else allConversations.filter {
            it.title.contains(search, ignoreCase = true) ||
                it.subtitle.orEmpty().contains(search, ignoreCase = true) ||
                it.lastMessage.orEmpty().contains(search, ignoreCase = true)
        }
        val channels = filtered.filter { it.type == "channel" }
        val directMessages = filtered.filter { it.type == "direct" }
        channelsAdapter.submitList(channels)
        directMessagesAdapter.submitList(directMessages)
        findViewById<View>(R.id.tvChannelsSection).visibility = if (channels.isEmpty()) View.GONE else View.VISIBLE
        findViewById<View>(R.id.tvDirectMessagesSection).visibility = if (directMessages.isEmpty()) View.GONE else View.VISIBLE
        empty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showPeoplePicker() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_new_message, null)
        val peopleAdapter = ChatPersonAdapter { person -> startDirectMessage(person) }
        view.findViewById<RecyclerView>(R.id.rvPeople).apply {
            layoutManager = LinearLayoutManager(this@ChatActivity)
            adapter = peopleAdapter
        }
        val dialog = MaterialAlertDialogBuilder(this).setView(view).setNegativeButton(android.R.string.cancel, null).create()
        activePeopleDialog = dialog
        var searchJob: Job? = null
        fun searchPeople(query: String) {
            searchJob?.cancel()
            searchJob = lifecycleScope.launch {
                delay(250)
                view.findViewById<View>(R.id.peopleProgress).visibility = View.VISIBLE
                runCatching { SupabaseRepository.getChatPeople(query.trim()) }
                    .onSuccess(peopleAdapter::submitList)
                    .onFailure { Toast.makeText(this@ChatActivity, it.message ?: "Unable to search users", Toast.LENGTH_LONG).show() }
                view.findViewById<View>(R.id.peopleProgress).visibility = View.GONE
            }
        }
        view.findViewById<EditText>(R.id.etPeopleSearch).addTextChangedListener(simpleWatcher(::searchPeople))
        dialog.setOnDismissListener { searchJob?.cancel(); activePeopleDialog = null }
        dialog.show()
        dialog.window?.setBackgroundDrawable(ColorDrawable(ContextCompat.getColor(this, R.color.app_surface)))
        searchPeople("")
    }

    private fun loadAdminControls() = lifecycleScope.launch {
        runCatching { SupabaseRepository.getCurrentProfile() }.onSuccess { profile ->
            findViewById<View>(R.id.btnAddChannel).visibility =
                if (profile.role == "admin" || profile.role == "super_admin") View.VISIBLE else View.GONE
        }
    }

    private fun showCreateChannelDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_create_channel, null)
        val spinner = view.findViewById<Spinner>(R.id.spChannelCategory)
        val labels = listOf("Others", "Activities", "Reporting")
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        val dialog = MaterialAlertDialogBuilder(this)
            .setView(view)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(ColorDrawable(ContextCompat.getColor(this, R.color.app_surface)))
            view.findViewById<View>(R.id.btnCancelChannel).setOnClickListener { dialog.dismiss() }
            view.findViewById<View>(R.id.btnCreateChannel).setOnClickListener {
                val name = view.findViewById<EditText>(R.id.etChannelName).text.toString().trim()
                if (name.isBlank()) {
                    view.findViewById<EditText>(R.id.etChannelName).error = getString(R.string.channel_name)
                    return@setOnClickListener
                }
                val description = view.findViewById<EditText>(R.id.etChannelDescription).text.toString()
                val category = labels[spinner.selectedItemPosition].lowercase()
                val visibility = if (view.findViewById<RadioButton>(R.id.rbPrivateChannel).isChecked) "private" else "public"
                lifecycleScope.launch {
                    runCatching { SupabaseRepository.createChatChannel(name, description, category, visibility) }
                        .onSuccess { id ->
                            dialog.dismiss()
                            loadConversations()
                            openConversation(ChatConversationSummary(
                                id = id, type = "channel", title = "# ${name.lowercase()}",
                                subtitle = description.ifBlank { "Public channel" }, category = category
                            ))
                        }
                        .onFailure { Toast.makeText(this@ChatActivity, it.message ?: "Unable to create channel", Toast.LENGTH_LONG).show() }
                }
            }
        }
        dialog.show()
    }

    private fun startDirectMessage(person: ChatPerson) = lifecycleScope.launch {
        progress.visibility = View.VISIBLE
        runCatching { SupabaseRepository.createDirectConversation(person.id) }
            .onSuccess { id ->
                activePeopleDialog?.dismiss()
                openConversation(ChatConversationSummary(
                    id = id, type = "direct",
                    title = person.name?.takeIf { it.isNotBlank() } ?: "Direct message",
                    subtitle = person.barangay,
                    participantAvatarUrl = person.avatarUrl,
                    participantRole = person.role
                ))
            }
            .onFailure { Toast.makeText(this@ChatActivity, it.message ?: "Unable to start conversation", Toast.LENGTH_LONG).show() }
        progress.visibility = View.GONE
    }

    private fun openConversation(conversation: ChatConversationSummary) {
        startActivity(Intent(this, ChatConversationActivity::class.java).apply {
            putExtra(ChatConversationActivity.EXTRA_ID, conversation.id)
            putExtra(ChatConversationActivity.EXTRA_TITLE, conversation.title)
            putExtra(ChatConversationActivity.EXTRA_SUBTITLE, conversation.subtitle)
            putExtra(ChatConversationActivity.EXTRA_TYPE, conversation.type)
            putExtra(ChatConversationActivity.EXTRA_AVATAR, conversation.participantAvatarUrl)
            putExtra(ChatConversationActivity.EXTRA_ROLE, conversation.participantRole)
        })
    }

    private fun simpleWatcher(onChanged: (String) -> Unit) = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = onChanged(s?.toString().orEmpty())
        override fun afterTextChanged(s: Editable?) = Unit
    }

    private var activePeopleDialog: androidx.appcompat.app.AlertDialog? = null
}

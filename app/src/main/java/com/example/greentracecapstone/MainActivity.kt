package com.example.greentracecapstone

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnReport = findViewById<MaterialButton>(R.id.btnReport)
        val btnActivities = findViewById<MaterialButton>(R.id.btnActivities)
        val btnArDistance = findViewById<MaterialButton>(R.id.btnArDistance)
        val btnMessages = findViewById<MaterialButton>(R.id.btnMessages)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        val tvVolunteerName = findViewById<TextView>(R.id.tvVolunteerName)

        // Set volunteer name dynamically
        val userName = UserSession.getFullName(this)
        if (userName.isNotBlank()) {
            tvVolunteerName.text = userName
        }

        btnReport.setOnClickListener { openReport() }
        btnActivities.setOnClickListener { openActivities() }
        btnArDistance.setOnClickListener { openArPlantingDistance() }
        btnMessages.setOnClickListener { startActivity(Intent(this, ChatActivity::class.java)) }
        findViewById<View>(R.id.btnNotifications).setOnClickListener { startActivity(Intent(this, NotificationsActivity::class.java)) }
        findViewById<TextView>(R.id.tvSeeAllActivities).setOnClickListener { openActivities() }

        BottomNavHelper.setup(this, bottomNav, R.id.nav_home)
    }

    override fun onResume() {
        super.onResume()
        loadHomeProfile()
        loadDashboardData()
        loadNotificationBadge()
        loadMessageBadge()
    }

    private fun loadNotificationBadge() = lifecycleScope.launch {
        val badge = findViewById<TextView>(R.id.tvNotificationBadge)
        runCatching { SupabaseRepository.getNotifications().count { !it.isRead } }.onSuccess { count ->
            badge.visibility = if (count > 0) View.VISIBLE else View.GONE
            badge.text = if (count > 99) "99+" else count.toString()
        }
    }

    private fun loadMessageBadge() = lifecycleScope.launch {
        val badge = findViewById<TextView>(R.id.tvMessageBadge)
        runCatching { SupabaseRepository.getChatConversations().sumOf { it.unreadCount } }
            .onSuccess { count ->
                badge.visibility = if (count > 0) View.VISIBLE else View.GONE
                badge.text = if (count > 99) "99+" else count.toString()
            }
    }

    private fun loadHomeProfile() {
        lifecycleScope.launch {
            try {
                val profile = SupabaseRepository.getCurrentProfile()
                findViewById<TextView>(R.id.tvVolunteerName).text =
                    listOf(profile.firstName, profile.lastName)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { UserSession.getFullName(this@MainActivity) }
                Glide.with(this@MainActivity)
                    .load(profile.avatarUrl)
                    .placeholder(R.drawable.ic_profile)
                    .error(R.drawable.ic_profile)
                    .circleCrop()
                    .into(findViewById<ImageView>(R.id.ivHomeProfileAvatar))
            } catch (_: Exception) {
                findViewById<ImageView>(R.id.ivHomeProfileAvatar)
                    .setImageResource(R.drawable.ic_profile)
            }
        }
    }

    private fun loadDashboardData() {
        val progress = findViewById<View>(R.id.progressUpcoming)
        val status = findViewById<TextView>(R.id.tvUpcomingStatus)
        val firstCard = findViewById<MaterialCardView>(R.id.cardUpcoming1)
        val secondCard = findViewById<MaterialCardView>(R.id.cardUpcoming2)
        progress.visibility = View.VISIBLE
        status.visibility = View.GONE
        firstCard.visibility = View.GONE
        secondCard.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val activitiesRequest = async { SupabaseRepository.getActiveActivities() }
                val areasRequest = async { SupabaseRepository.getActiveForestAreas() }
                val today = LocalDate.now()
                val activities = activitiesRequest.await()
                val upcoming = activities
                    .mapNotNull { activity ->
                        runCatching { LocalDate.parse(activity.activityDate) }
                            .getOrNull()
                            ?.takeIf { !it.isBefore(today) }
                            ?.let { date -> date to activity }
                    }
                    .sortedBy { it.first }

                findViewById<TextView>(R.id.tvUpcomingCount).text = upcoming.size.toString()
                findViewById<TextView>(R.id.tvParticipantsCount).text =
                    activities.sumOf { it.participantsCount }.toString()
                findViewById<TextView>(R.id.tvActiveAreasCount).text = areasRequest.await().size.toString()
                progress.visibility = View.GONE

                if (upcoming.isEmpty()) {
                    status.setText(R.string.no_upcoming_activities)
                    status.visibility = View.VISIBLE
                } else {
                    bindUpcomingCard(firstCard, upcoming[0].first, upcoming[0].second, 1)
                    upcoming.getOrNull(1)?.let { (date, activity) ->
                        bindUpcomingCard(secondCard, date, activity, 2)
                    }
                }
            } catch (_: Exception) {
                progress.visibility = View.GONE
                status.setText(R.string.unable_to_load_home_data)
                status.visibility = View.VISIBLE
            }
        }
    }

    private fun bindUpcomingCard(
        card: MaterialCardView,
        date: LocalDate,
        activity: ActivityRecord,
        position: Int
    ) {
        val dateId = if (position == 1) R.id.tvUpcomingDate1 else R.id.tvUpcomingDate2
        val titleId = if (position == 1) R.id.tvUpcomingTitle1 else R.id.tvUpcomingTitle2
        val locationId = if (position == 1) R.id.tvUpcomingLocation1 else R.id.tvUpcomingLocation2
        findViewById<TextView>(dateId).text = date.format(
            DateTimeFormatter.ofPattern("dd\nMMM", Locale.getDefault())
        ).uppercase(Locale.getDefault())
        findViewById<TextView>(titleId).text = activity.title
        findViewById<TextView>(locationId).text = activity.location
        card.visibility = View.VISIBLE
        card.setOnClickListener { openActivities() }
    }

    private fun openAwareness() {
        startActivity(Intent(this, AwarenessActivity::class.java))
    }

    private fun openReport() {
        startActivity(Intent(this, ReportActivity::class.java))
    }

    private fun openActivities() {
        startActivity(Intent(this, ActivitiesActivity::class.java))
    }

    private fun openArPlantingDistance() {
        startActivity(Intent(this, AugmentedRealityActivity::class.java))
    }
}

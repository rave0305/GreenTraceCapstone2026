package com.example.greentracecapstone

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButtonToggleGroup
import kotlinx.coroutines.launch
import java.time.LocalDate

class ActivitiesActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyView: TextView
    private var allActivities: List<ActivityItem> = emptyList()
    private var selectedFilter = ActivityFilter.UPCOMING

    private enum class ActivityFilter { UPCOMING, PAST }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!UserSession.isLoggedIn(this)) {
            Toast.makeText(this, "Please log in to view activities.", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
            return
        }

        setContentView(R.layout.activity_activities)

        val backButton = findViewById<ImageButton>(R.id.btnBack)
        backButton.setOnClickListener { finish() }

        recyclerView = findViewById(R.id.recyclerActivities)
        recyclerView.layoutManager = LinearLayoutManager(this)
        emptyView = findViewById(R.id.tvEmptyActivities)

        findViewById<MaterialButtonToggleGroup>(R.id.activityFilterGroup)
            .addOnButtonCheckedListener { _, checkedId, isChecked ->
                if (!isChecked) return@addOnButtonCheckedListener
                selectedFilter = if (checkedId == R.id.btnPastActivities) {
                    ActivityFilter.PAST
                } else {
                    ActivityFilter.UPCOMING
                }
                displayFilteredActivities()
            }

        loadActivities()

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        BottomNavHelper.setup(this, bottomNav, R.id.nav_activities)
    }

    private fun loadActivities() {
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        progressBar.visibility = android.view.View.VISIBLE
        recyclerView.visibility = android.view.View.GONE

        lifecycleScope.launch {
            val activities = mutableListOf<ActivityItem>()
            var errorMessage: String? = null

            try {
                val response = SupabaseRepository.getActiveActivities()
                response.forEach { item ->
                        activities.add(
                            ActivityItem(
                                id = item.id.toInt(),
                                name = item.title,
                                date = item.activityDate,
                                location = item.location,
                                details = item.description,
                                imageUrl = item.imageUrl.orEmpty(),
                                badgePrimary = item.badgePrimary.orEmpty(),
                                badgeSecondary = item.badgeSecondary.orEmpty(),
                                timeStart = item.timeStart.orEmpty(),
                                timeEnd = item.timeEnd.orEmpty(),
                                participantsCount = item.participantsCount,
                                capacity = item.capacity,
                                meetupPoint = item.meetupPoint.orEmpty()
                            )
                        )
                }
            } catch (ex: Exception) {
                errorMessage = ex.localizedMessage ?: "Unable to fetch activities."
            }

                progressBar.visibility = android.view.View.GONE
                allActivities = activities

                if (activities.isEmpty() && errorMessage != null) {
                    Toast.makeText(
                        this@ActivitiesActivity,
                        errorMessage,
                        Toast.LENGTH_LONG
                    ).show()
                }
                displayFilteredActivities()
        }
    }

    private fun displayFilteredActivities() {
        if (!::recyclerView.isInitialized || !::emptyView.isInitialized) return

        val today = LocalDate.now()
        val filtered = allActivities.mapNotNull { activity ->
            runCatching { LocalDate.parse(activity.date) }.getOrNull()?.let { it to activity }
        }.filter { (date, _) ->
            when (selectedFilter) {
                ActivityFilter.UPCOMING -> !date.isBefore(today)
                ActivityFilter.PAST -> date.isBefore(today)
            }
        }.sortedWith(
            if (selectedFilter == ActivityFilter.UPCOMING) compareBy { it.first }
            else compareByDescending { it.first }
        ).map { it.second }

        recyclerView.visibility = if (filtered.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
        emptyView.visibility = if (filtered.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        emptyView.setText(
            if (selectedFilter == ActivityFilter.UPCOMING) R.string.no_upcoming_activities
            else R.string.no_past_activities
        )
        recyclerView.adapter = ActivitiesAdapter(
            this,
            filtered,
            onJoinClick = ::joinActivity,
            onDetailsClick = ::openActivityDetails,
            showJoinButton = selectedFilter == ActivityFilter.UPCOMING
        )
    }

    private fun openActivityDetails(activity: ActivityItem) {
        val intent = Intent(this, ActivityDetailsActivity::class.java).apply {
            putExtra(ActivityDetailsActivity.EXTRA_ACTIVITY_ID, activity.id)
            putExtra(ActivityDetailsActivity.EXTRA_NAME, activity.name)
            putExtra(ActivityDetailsActivity.EXTRA_DATE, activity.date)
            putExtra(ActivityDetailsActivity.EXTRA_LOCATION, activity.location)
            putExtra(ActivityDetailsActivity.EXTRA_DETAILS, activity.details)
            putExtra(ActivityDetailsActivity.EXTRA_IMAGE_URL, activity.imageUrl)
            putExtra(ActivityDetailsActivity.EXTRA_BADGE_PRIMARY, activity.badgePrimary)
            putExtra(ActivityDetailsActivity.EXTRA_BADGE_SECONDARY, activity.badgeSecondary)
            putExtra(ActivityDetailsActivity.EXTRA_TIME_START, activity.timeStart)
            putExtra(ActivityDetailsActivity.EXTRA_TIME_END, activity.timeEnd)
            putExtra(ActivityDetailsActivity.EXTRA_PARTICIPANTS_COUNT, activity.participantsCount)
            putExtra(ActivityDetailsActivity.EXTRA_CAPACITY, activity.capacity)
            putExtra(ActivityDetailsActivity.EXTRA_MEETUP_POINT, activity.meetupPoint)
        }
        startActivity(intent)
    }

    private fun joinActivity(activity: ActivityItem) {
        val activityDate = runCatching { LocalDate.parse(activity.date) }.getOrNull()
        if (activityDate?.isBefore(LocalDate.now()) == true) {
            Toast.makeText(this, R.string.past_activity_cannot_be_joined, Toast.LENGTH_SHORT).show()
            return
        }

        if (activity.id <= 0) {
            Toast.makeText(this, "Activity information is missing.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                if (SupabaseRepository.isParticipating(activity.id.toLong())) {
                    Toast.makeText(
                        this@ActivitiesActivity,
                        "You already submitted an application for this activity.",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    startActivity(
                        Intent(this@ActivitiesActivity, VerifyProfileActivity::class.java)
                            .putExtra(VerifyProfileActivity.EXTRA_ACTIVITY_ID, activity.id)
                    )
                }
            } catch (ex: Exception) {
                Toast.makeText(this@ActivitiesActivity, "Error checking status: ${ex.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

}

package com.example.greentracecapstone

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.launch

class ActivitiesActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView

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
                recyclerView.visibility = android.view.View.VISIBLE

                if (activities.isEmpty()) {
                    Toast.makeText(
                        this@ActivitiesActivity,
                        errorMessage ?: "No activities are currently available.",
                        Toast.LENGTH_LONG
                    ).show()
                    recyclerView.adapter = ActivitiesAdapter(
                        this@ActivitiesActivity,
                        emptyList(),
                        onJoinClick = { activity ->
                            joinActivity(activity)
                        },
                        onDetailsClick = { activity ->
                            val intent = Intent(this@ActivitiesActivity, ActivityDetailsActivity::class.java).apply {
                                putExtra(ActivityDetailsActivity.EXTRA_ACTIVITY_ID, activity.id)
                                putExtra(ActivityDetailsActivity.EXTRA_NAME, activity.name)
                                putExtra(ActivityDetailsActivity.EXTRA_DATE, activity.date)
                                putExtra(ActivityDetailsActivity.EXTRA_LOCATION, activity.location)
                                putExtra(ActivityDetailsActivity.EXTRA_DETAILS, activity.details)
                                putExtra(ActivityDetailsActivity.EXTRA_IMAGE_URL, activity.imageUrl)
                            }
                            startActivity(intent)
                        }
                    )
                } else {
                    recyclerView.adapter = ActivitiesAdapter(
                        this@ActivitiesActivity,
                        activities,
                        onJoinClick = { activity ->
                            joinActivity(activity)
                        },
                        onDetailsClick = { activity ->
                            val intent = Intent(this@ActivitiesActivity, ActivityDetailsActivity::class.java).apply {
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
                    )
                }
        }
    }

    private fun joinActivity(activity: ActivityItem) {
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

package com.example.greentracecapstone

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

class ActivityDetailsActivity : AppCompatActivity() {

    private lateinit var joinButton: MaterialButton
    private lateinit var approvedIndicator: MaterialCardView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_activity_details)

        val backButton = findViewById<ImageButton>(R.id.btnBack)
        val titleText = findViewById<TextView>(R.id.tvDetailsTitle)
        val badgePrimary = findViewById<TextView>(R.id.tvBadgePrimary)
        val badgeSecondary = findViewById<TextView>(R.id.tvBadgeSecondary)
        val descriptionText = findViewById<TextView>(R.id.tvDetailsDescription)
        val activityImage = findViewById<ImageView>(R.id.activityDetailsImage)
        val dateText = findViewById<TextView>(R.id.tvDetailsDate)
        val timeText = findViewById<TextView>(R.id.tvDetailsTime)
        val timeContainer = findViewById<LinearLayout>(R.id.llTimeContainer)
        val locationText = findViewById<TextView>(R.id.tvDetailsLocation)
        val participantsText = findViewById<TextView>(R.id.tvParticipantsCount)
        val meetupPointText = findViewById<TextView>(R.id.tvMeetupPoint)
        val meetupPointContainer = findViewById<LinearLayout>(R.id.llMeetupPoint)
        joinButton = findViewById<MaterialButton>(R.id.btnJoinRegistration)
        approvedIndicator = findViewById(R.id.cardApplicationApproved)

        backButton.setOnClickListener { finish() }

        val activityId = intent.getIntExtra(EXTRA_ACTIVITY_ID, 0)
        val name = intent.getStringExtra(EXTRA_NAME).orEmpty()
        val date = intent.getStringExtra(EXTRA_DATE).orEmpty()
        val location = intent.getStringExtra(EXTRA_LOCATION).orEmpty()
        val details = intent.getStringExtra(EXTRA_DETAILS).orEmpty()
        val imageUrl = intent.getStringExtra(EXTRA_IMAGE_URL).orEmpty()
        val badgePrimaryText = intent.getStringExtra(EXTRA_BADGE_PRIMARY).orEmpty()
        val badgeSecondaryText = intent.getStringExtra(EXTRA_BADGE_SECONDARY).orEmpty()
        val timeStart = intent.getStringExtra(EXTRA_TIME_START).orEmpty()
        val timeEnd = intent.getStringExtra(EXTRA_TIME_END).orEmpty()
        val participantsCount = intent.getIntExtra(EXTRA_PARTICIPANTS_COUNT, 0)
        val capacity = intent.getIntExtra(EXTRA_CAPACITY, 0)
        val meetupPoint = intent.getStringExtra(EXTRA_MEETUP_POINT).orEmpty()

        // Set title
        titleText.text = name

        // Set badges
        if (badgePrimaryText.isNotEmpty()) {
            badgePrimary.text = badgePrimaryText
            badgePrimary.visibility = android.view.View.VISIBLE
        }

        if (badgeSecondaryText.isNotEmpty()) {
            badgeSecondary.text = badgeSecondaryText
            badgeSecondary.visibility = android.view.View.VISIBLE
        }

        // Set description
        descriptionText.text = details

        Glide.with(this)
            .load(imageUrl)
            .placeholder(R.drawable.ic_profile_placeholder)
            .error(R.drawable.ic_profile_placeholder)
            .centerCrop()
            .into(activityImage)

        // Format and set date
        try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outputFormat = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
            val parsedDate = inputFormat.parse(date)
            dateText.text = outputFormat.format(parsedDate ?: Date())
        } catch (e: Exception) {
            dateText.text = date
        }

        // Set time if available
        if (timeStart.isNotEmpty()) {
            var timeString = formatTime(timeStart)
            if (timeEnd.isNotEmpty()) {
                timeString += " – " + formatTime(timeEnd)
            }
            timeText.text = timeString
            timeContainer.visibility = android.view.View.VISIBLE
        }

        // Set location
        locationText.text = location

        // Set participants
        participantsText.text = "$participantsCount / $capacity registered"

        // Set meetup point if available
        if (meetupPoint.isNotEmpty()) {
            meetupPointText.text = meetupPoint
            meetupPointContainer.visibility = android.view.View.VISIBLE
        }

        joinButton.setOnClickListener {
            joinActivity(activityId, date)
        }

        val isPastActivity = runCatching { LocalDate.parse(date) }
            .getOrNull()
            ?.isBefore(LocalDate.now()) == true
        updateButtonState(activityId, isPastActivity)
    }

    private fun joinActivity(activityId: Int, activityDate: String) {
        val isPastActivity = runCatching { LocalDate.parse(activityDate) }
            .getOrNull()
            ?.isBefore(LocalDate.now()) == true
        if (isPastActivity) {
            joinButton.isEnabled = false
            joinButton.setText(R.string.activity_ended)
            Toast.makeText(this, R.string.past_activity_cannot_be_joined, Toast.LENGTH_SHORT).show()
            return
        }

        if (activityId <= 0) {
            Toast.makeText(this, "Activity information is missing.", Toast.LENGTH_SHORT).show()
            return
        }

        joinButton.isEnabled = false
        lifecycleScope.launch {
            try {
                if (SupabaseRepository.getVolunteerApplicationStatus(activityId.toLong()) != null) {
                    joinButton.isEnabled = true
                    Toast.makeText(
                        this@ActivityDetailsActivity,
                        "You already submitted an application for this activity.",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    joinButton.isEnabled = true
                    startActivity(
                        Intent(this@ActivityDetailsActivity, VerifyProfileActivity::class.java)
                            .putExtra(VerifyProfileActivity.EXTRA_ACTIVITY_ID, activityId)
                    )
                }
            } catch (ex: Exception) {
                joinButton.isEnabled = true
                Toast.makeText(this@ActivityDetailsActivity, "Error checking status: ${ex.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateButtonState(activityId: Int, isPastActivity: Boolean) {
        lifecycleScope.launch {
            try {
                val status = SupabaseRepository.getVolunteerApplicationStatus(activityId.toLong())
                if (status.equals("approved", ignoreCase = true)) {
                    approvedIndicator.visibility = android.view.View.VISIBLE
                    joinButton.visibility = android.view.View.GONE
                } else if (isPastActivity) {
                    approvedIndicator.visibility = android.view.View.GONE
                    joinButton.visibility = android.view.View.VISIBLE
                    joinButton.isEnabled = false
                    joinButton.setText(R.string.activity_ended)
                } else {
                    approvedIndicator.visibility = android.view.View.GONE
                    joinButton.visibility = android.view.View.VISIBLE
                    joinButton.text = if (status != null) "Applied" else "Join Activity"
                }
            } catch (ex: Exception) {
                if (isPastActivity) {
                    joinButton.isEnabled = false
                    joinButton.setText(R.string.activity_ended)
                }
            }
        }
    }

    private fun formatTime(timeString: String): String {
        return try {
            val inputFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val outputFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
            val parsedTime = inputFormat.parse(timeString)
            outputFormat.format(parsedTime ?: Date())
        } catch (e: Exception) {
            timeString
        }
    }

    companion object {
        const val EXTRA_ACTIVITY_ID = "extra_activity_id"
        const val EXTRA_NAME = "extra_name"
        const val EXTRA_DATE = "extra_date"
        const val EXTRA_LOCATION = "extra_location"
        const val EXTRA_DETAILS = "extra_details"
        const val EXTRA_IMAGE_URL = "extra_image_url"
        const val EXTRA_BADGE_PRIMARY = "extra_badge_primary"
        const val EXTRA_BADGE_SECONDARY = "extra_badge_secondary"
        const val EXTRA_TIME_START = "extra_time_start"
        const val EXTRA_TIME_END = "extra_time_end"
        const val EXTRA_PARTICIPANTS_COUNT = "extra_participants_count"
        const val EXTRA_CAPACITY = "extra_capacity"
        const val EXTRA_MEETUP_POINT = "extra_meetup_point"
    }
}

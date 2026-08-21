package com.example.greentracecapstone

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class ActivitiesAdapter(
    private val context: Context,
    private val activities: List<ActivityItem>,
    private val onJoinClick: (ActivityItem) -> Unit,
    private val onDetailsClick: (ActivityItem) -> Unit,
    private val showJoinButton: Boolean = true
) : RecyclerView.Adapter<ActivitiesAdapter.ActivityViewHolder>() {

    class ActivityViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val name: TextView = itemView.findViewById(R.id.tvActivityName)
        val date: TextView = itemView.findViewById(R.id.tvActivityDate)
        val location: TextView = itemView.findViewById(R.id.tvActivityLocation)
        val joinButton: MaterialButton = itemView.findViewById(R.id.btnJoin)
        val detailsButton: MaterialButton = itemView.findViewById(R.id.btnViewDetails)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActivityViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_activity, parent, false)
        return ActivityViewHolder(view)
    }

    override fun onBindViewHolder(holder: ActivityViewHolder, position: Int) {
        val activity = activities[position]
        holder.name.text = activity.name
        holder.date.text = activity.date
        holder.location.text = activity.location

        holder.joinButton.tag = activity.id
        if (showJoinButton) {
            // Avoid briefly showing the XML default ("Join") while status loads.
            holder.joinButton.visibility = View.INVISIBLE
            updateJoinButtonState(holder.joinButton, activity.id)
        } else {
            holder.joinButton.visibility = View.GONE
        }

        holder.joinButton.setOnClickListener {
            onJoinClick(activity)
        }

        holder.detailsButton.setOnClickListener {
            onDetailsClick(activity)
        }
    }

    override fun getItemCount(): Int = activities.size

    private fun updateJoinButtonState(button: MaterialButton, activityId: Int) {
        (context as? LifecycleOwner)?.lifecycleScope?.launch {
            try {
                val status = SupabaseRepository.getVolunteerApplicationStatus(activityId.toLong())
                if (button.tag != activityId) return@launch
                if (status.equals("approved", ignoreCase = true)) {
                    button.visibility = View.GONE
                } else {
                    button.visibility = View.VISIBLE
                    button.text = if (status != null) "Applied" else "Join Activity"
                }
            } catch (ex: Exception) {
                if (button.tag != activityId) return@launch
                button.visibility = View.VISIBLE
                button.text = "Join Activity"
            }
        }
    }
}

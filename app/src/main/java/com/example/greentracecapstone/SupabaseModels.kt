package com.example.greentracecapstone

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfileRecord(
    val id: String,
    @SerialName("first_name") val firstName: String = "",
    @SerialName("last_name") val lastName: String = "",
    @SerialName("phone_number") val phoneNumber: String? = null,
    @SerialName("barangay_id") val barangayId: Long? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("dark_mode") val darkMode: Boolean = false,
    val role: String = "user"
)

@Serializable
data class AvatarUpdate(
    @SerialName("avatar_url") val avatarUrl: String?
)

@Serializable
data class ThemePreferenceUpdate(
    @SerialName("dark_mode") val darkMode: Boolean
)

@Serializable
data class ProfileUpdate(
    @SerialName("first_name") val firstName: String,
    @SerialName("last_name") val lastName: String,
    @SerialName("phone_number") val phoneNumber: String?,
    @SerialName("barangay_id") val barangayId: Long
)

@Serializable
data class RegistrationProfileUpdate(
    @SerialName("phone_number") val phoneNumber: String,
    @SerialName("barangay_id") val barangayId: Long
)

@Serializable
data class BarangayRecord(
    val id: Long,
    val name: String
)

@Serializable
data class ForestAreaRecord(
    val id: Long
)

@Serializable
data class ActivityRecord(
    val id: Long,
    val title: String,
    @SerialName("activity_date") val activityDate: String,
    val location: String,
    val description: String,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("badge_primary") val badgePrimary: String? = null,
    @SerialName("badge_secondary") val badgeSecondary: String? = null,
    @SerialName("time_start") val timeStart: String? = null,
    @SerialName("time_end") val timeEnd: String? = null,
    @SerialName("participants_count") val participantsCount: Int = 0,
    val capacity: Int = 0,
    @SerialName("meetup_point") val meetupPoint: String? = null
)

@Serializable
data class ReportInsert(
    @SerialName("user_id") val userId: String?,
    @SerialName("issue_type") val issueType: String,
    val description: String,
    val location: String,
    val latitude: Double?,
    val longitude: Double?,
    @SerialName("contact_email") val contactEmail: String?,
    val anonymous: Boolean
)

@Serializable
data class ReportRecord(
    val id: Long
)

@Serializable
data class ReportPhotoInsert(
    @SerialName("report_id") val reportId: Long,
    @SerialName("storage_path") val storagePath: String,
    @SerialName("original_name") val originalName: String? = null
)

@Serializable
data class VolunteerApplicationRecord(
    @SerialName("activity_id") val activityId: Long,
    val status: String = "pending"
)

@Serializable
data class VolunteerApplicationInsert(
    @SerialName("user_id") val userId: String,
    @SerialName("activity_id") val activityId: Long,
    @SerialName("full_name") val fullName: String,
    @SerialName("date_of_birth") val dateOfBirth: String,
    val gender: String,
    @SerialName("mobile_number") val mobileNumber: String,
    val email: String,
    val barangay: String
)

@Serializable
data class VolunteerApplicationInsertResult(val id: Long)

@Serializable
data class ApplicationPhotoInsert(
    @SerialName("application_id") val applicationId: Long,
    @SerialName("storage_path") val storagePath: String,
    @SerialName("original_name") val originalName: String? = null
)

@Serializable
data class ChatConversationSummary(
    val id: Long,
    val type: String,
    val title: String,
    val subtitle: String? = null,
    val category: String? = null,
    @SerialName("last_message") val lastMessage: String? = null,
    @SerialName("last_message_at") val lastMessageAt: String? = null,
    @SerialName("unread_count") val unreadCount: Long = 0,
    @SerialName("is_muted") val isMuted: Boolean = false,
    @SerialName("is_pinned") val isPinned: Boolean = false,
    @SerialName("participant_avatar_url") val participantAvatarUrl: String? = null,
    @SerialName("participant_role") val participantRole: String? = null
)

@Serializable
data class ChatMessageRecord(
    val id: Long,
    @SerialName("conversation_id") val conversationId: Long,
    @SerialName("sender_id") val senderId: String? = null,
    @SerialName("sender_name") val senderName: String = "GreenTrace member",
    @SerialName("sender_avatar_url") val senderAvatarUrl: String? = null,
    @SerialName("message_type") val messageType: String = "text",
    val content: String? = null,
    @SerialName("reply_to_id") val replyToId: Long? = null,
    @SerialName("is_pinned") val isPinned: Boolean = false,
    @SerialName("edited_at") val editedAt: String? = null,
    @SerialName("receipt_status") val receiptStatus: String? = null,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class ChatMessageInsert(
    @SerialName("conversation_id") val conversationId: Long,
    @SerialName("sender_id") val senderId: String,
    val content: String,
    @SerialName("reply_to_id") val replyToId: Long? = null
)

@Serializable
data class ChatPerson(
    val id: String,
    val name: String? = null,
    val barangay: String? = null,
    val role: String = "user",
    @SerialName("avatar_url") val avatarUrl: String? = null
)

@Serializable
data class ChatConversationId(
    @SerialName("conversation_id") val conversationId: Long
)

@Serializable
data class NotificationRecord(
    val id: Long,
    val type: String,
    val title: String,
    val message: String,
    val destination: String? = null,
    @SerialName("entity_id") val entityId: Long? = null,
    @SerialName("is_read") val isRead: Boolean = false,
    val archived: Boolean = false,
    @SerialName("created_at") val createdAt: String
)

@Serializable data class NotificationReadUpdate(@SerialName("is_read") val isRead: Boolean)
@Serializable data class NotificationArchiveUpdate(val archived: Boolean)

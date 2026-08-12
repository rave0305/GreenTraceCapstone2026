package com.example.greentracecapstone

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

object SupabaseRepository {
    private const val PROFILE_PICTURES_BUCKET = "profile-pictures"
    private val supabase get() = SupabaseProvider.client

    suspend fun signUp(
        email: String,
        password: String,
        firstName: String,
        lastName: String,
        phoneNumber: String,
        barangayId: Long
    ) = supabase.auth.signUpWith(Email) {
        this.email = email
        this.password = password
        data = buildJsonObject {
            put("first_name", firstName)
            put("last_name", lastName)
            put("phone_number", phoneNumber)
            put("barangay_id", barangayId)
        }
    }

    suspend fun getBarangays(): List<BarangayRecord> =
        supabase.from("barangays").select().decodeList()

    suspend fun completeRegisteredProfile(phoneNumber: String, barangayId: Long) {
        val userId = currentUserId() ?: return
        supabase.from("profiles").update(
            RegistrationProfileUpdate(phoneNumber, barangayId)
        ) {
            filter { eq("id", userId) }
        }
    }

    suspend fun signIn(email: String, password: String) =
        supabase.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }

    suspend fun getCurrentProfile(): ProfileRecord {
        val userId = requireNotNull(supabase.auth.currentUserOrNull()).id
        return supabase.from("profiles")
            .select { filter { eq("id", userId) } }
            .decodeSingle()
    }

    suspend fun signOut() = supabase.auth.signOut()

    fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    fun currentUserEmail(): String? = supabase.auth.currentUserOrNull()?.email

    suspend fun updateProfile(firstName: String, lastName: String, phoneNumber: String, barangayId: Long) {
        val userId = requireNotNull(currentUserId())
        supabase.from("profiles").update(
            ProfileUpdate(firstName, lastName, phoneNumber.ifBlank { null }, barangayId)
        ) {
            filter { eq("id", userId) }
        }
    }

    suspend fun updateEmail(email: String) {
        supabase.auth.updateUser { this.email = email }
    }

    suspend fun uploadProfilePicture(imageBytes: ByteArray): String {
        val userId = requireNotNull(currentUserId())
        val path = "$userId/avatar.jpg"
        val bucket = supabase.storage.from(PROFILE_PICTURES_BUCKET)
        bucket.upload(path, imageBytes) { upsert = true }
        val avatarUrl = "${bucket.publicUrl(path)}?v=${System.currentTimeMillis()}"
        supabase.from("profiles").update(AvatarUpdate(avatarUrl)) {
            filter { eq("id", userId) }
        }
        return avatarUrl
    }

    suspend fun removeProfilePicture() {
        val userId = requireNotNull(currentUserId())
        val path = "$userId/avatar.jpg"
        runCatching { supabase.storage.from(PROFILE_PICTURES_BUCKET).delete(path) }
        supabase.from("profiles").update(AvatarUpdate(null)) {
            filter { eq("id", userId) }
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String) {
        val email = requireNotNull(currentUserEmail())
        signIn(email, currentPassword)
        supabase.auth.updateUser { password = newPassword }
    }

    suspend fun getActiveActivities(): List<ActivityRecord> =
        supabase.from("activities")
            .select { filter { eq("archived", false) } }
            .decodeList()

    suspend fun getActiveForestAreas(): List<ForestAreaRecord> =
        supabase.from("forest_areas")
            .select {
                filter {
                    eq("archived", false)
                    eq("status", "active")
                }
            }
            .decodeList()

    suspend fun getTreeSpecies(): List<TreeSpecies> =
        supabase.from("tree_species").select().decodeList()

    suspend fun isParticipating(activityId: Long): Boolean {
        val userId = requireNotNull(currentUserId())
        return supabase.from("volunteer_applications")
            .select {
                filter {
                    eq("user_id", userId)
                    eq("activity_id", activityId)
                    eq("archived", false)
                }
            }
            .decodeList<VolunteerApplicationRecord>()
            .isNotEmpty()
    }

    suspend fun submitVolunteerApplication(
        activityId: Long,
        fullName: String,
        dateOfBirth: String,
        gender: String,
        mobileNumber: String,
        email: String,
        municipality: String,
        barangay: String
    ) {
        supabase.from("volunteer_applications").insert(
            VolunteerApplicationInsert(
                requireNotNull(currentUserId()),
                activityId,
                fullName,
                dateOfBirth,
                gender,
                mobileNumber,
                email,
                listOf(barangay, municipality).filter { it.isNotBlank() }.joinToString(", ")
            )
        )
    }

    suspend fun createReport(
        issueType: String,
        description: String,
        location: String,
        latitude: Double?,
        longitude: Double?,
        anonymous: Boolean,
        contactEmail: String?
    ): Long {
        // Keep an authenticated owner for RLS/evidence access; `anonymous` controls
        // whether that identity is exposed by application-facing queries.
        val userId = currentUserId()
        val report = ReportInsert(
            userId,
            issueType,
            description,
            location,
            latitude,
            longitude,
            if (anonymous) null else contactEmail,
            anonymous
        )
        if (userId == null) {
            // Anonymous callers may insert but cannot select reports under RLS.
            supabase.from("reports").insert(report)
            return -1
        }
        return supabase.from("reports").insert(report) { select() }
            .decodeSingle<ReportRecord>().id
    }

    suspend fun uploadReportEvidence(
        reportId: Long,
        imageBytes: ByteArray,
        originalName: String? = null
    ): String {
        val userId = requireNotNull(supabase.auth.currentUserOrNull()).id
        val path = "$userId/${UUID.randomUUID()}.jpg"
        supabase.storage.from("report-evidence").upload(path, imageBytes)
        try {
            supabase.from("report_photos").insert(
                ReportPhotoInsert(reportId, path, originalName)
            )
        } catch (exception: Exception) {
            runCatching { supabase.storage.from("report-evidence").delete(path) }
            throw exception
        }
        return path
    }

    suspend fun getChatConversations(): List<ChatConversationSummary> =
        supabase.postgrest.rpc("list_chat_conversations", Unit).decodeList()

    suspend fun getChatMessages(conversationId: Long): List<ChatMessageRecord> =
        supabase.postgrest.rpc(
            "get_chat_messages",
            buildJsonObject {
                put("target_conversation_id", conversationId)
                put("page_size", 100)
            }
        ).decodeList<ChatMessageRecord>().reversed()

    suspend fun sendChatMessage(conversationId: Long, content: String) {
        val trimmed = content.trim()
        require(trimmed.isNotEmpty()) { "Message cannot be empty" }
        supabase.from("chat_messages").insert(
            ChatMessageInsert(conversationId, requireNotNull(currentUserId()), trimmed)
        )
    }

    suspend fun markConversationRead(conversationId: Long) {
        supabase.postgrest.rpc(
            "mark_conversation_read",
            buildJsonObject { put("target_conversation_id", conversationId) }
        )
    }

    suspend fun getChatPeople(searchText: String = ""): List<ChatPerson> =
        supabase.postgrest.rpc(
            "list_chat_people",
            buildJsonObject { put("search_text", searchText) }
        ).decodeList()

    suspend fun createDirectConversation(targetUserId: String): Long =
        supabase.postgrest.rpc(
            "create_direct_conversation",
            buildJsonObject { put("target_user_id", targetUserId) }
        ).decodeSingle<ChatConversationId>().conversationId

    suspend fun createChatChannel(name: String, description: String, category: String, visibility: String): Long =
        supabase.postgrest.rpc(
            "create_chat_channel",
            buildJsonObject {
                put("channel_name", name)
                put("channel_description", description)
                put("channel_category", category)
                put("channel_visibility", visibility)
            }
        ).decodeSingle<ChatConversationId>().conversationId
}

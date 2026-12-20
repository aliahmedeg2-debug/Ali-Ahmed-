package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class RosChatRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun newDocId(prefix: String): String =
        "${prefix}_${System.currentTimeMillis().toString(36)}_${UUID.randomUUID().toString().replace("-", "").take(8)}"

    private fun <T> Flow<T>.unwrapFirestoreErrors(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val toLog = fsError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, operation, path)
        }
        throw error
    }

    // ---- Observations ----

    fun observePrivateData(): Flow<UserPrivateData?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/private/prefs"
        emitAll(
            db.collection("users").document(uid).collection("private").document("prefs")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserPrivateData::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .unwrapFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeProfiles(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "profiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("listed", true)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeGroups(): Flow<List<ChatGroup>> = flow {
        val uid = requireUserId()
        val path = "groups"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMessages(groupId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "groups/$groupId/messages"
        emitAll(
            db.collection("groups").document(groupId).collection("messages")
                .whereEqualTo("visibility", "public")
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStatuses(): Flow<List<StatusStory>> = flow {
        val uid = requireUserId()
        val path = "statuses"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .limit(200)
                .snapshots()
                .map { snap ->
                    val now = System.currentTimeMillis()
                    snap.toObjects(StatusStory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.expiresAtMs > now }
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // ---- Bootstrap ----

    suspend fun ensureUserInitialized(defaultName: String, defaultEmail: String): Result<Unit> {
        var path = "profiles"
        return try {
            val uid = requireUserId()
            val safeName = defaultName.trim().ifEmpty { "User" }.take(24)
            val safeEmail = defaultEmail.trim().take(80)

            val profileRef = db.collection("profiles").document(uid)
            path = profileRef.path
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                profileRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to safeName,
                        "bio" to "",
                        "city" to "",
                        "job" to "",
                        "site" to "",
                        "bd" to "",
                        "emoji" to "",
                        "color" to (uid.hashCode().let { kotlin.math.abs(it) } % 6),
                        "banner" to 0,
                        "tags" to emptyList<String>(),
                        "mood" to "",
                        "sharedPhone" to "",
                        "sharedEmail" to "",
                        "listed" to true,
                        "activeGroupId" to "",
                        "typingGroupId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val privRef = db.collection("users").document(uid).collection("private").document("prefs")
            path = privRef.path
            val privSnap = privRef.get().await()
            if (!privSnap.exists()) {
                privRef.set(
                    mapOf(
                        "userId" to uid,
                        "phone" to "",
                        "email" to safeEmail,
                        "sharePhone" to false,
                        "shareEmail" to false,
                        "blockedUsers" to emptyMap<String, String>(),
                        "pinnedGroupIds" to emptyList<String>(),
                        "mutedGroupIds" to emptyList<String>(),
                        "lastReadMap" to emptyMap<String, Long>(),
                        "seenStatusMap" to emptyMap<String, Long>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val publicGroupRef = db.collection("groups").document(RosChatConstants.PUBLIC_GROUP_ID)
            path = publicGroupRef.path
            val publicSnap = publicGroupRef.get().await()
            if (!publicSnap.exists()) {
                publicGroupRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "name" to "General",
                        "emoji" to "💬",
                        "visibility" to "public",
                        "memberUids" to listOf(uid),
                        "adminUids" to emptyList<String>(),
                        "bannedUids" to emptyList<String>(),
                        "memberNames" to mapOf(uid to safeName),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Profile & Private Preferences ----

    suspend fun saveProfile(
        name: String,
        bio: String,
        city: String,
        job: String,
        site: String,
        bd: String,
        emoji: String,
        color: Int,
        banner: Int,
        tags: List<String>,
        mood: String,
        phone: String,
        email: String,
        sharePhone: Boolean,
        shareEmail: Boolean
    ): Result<Unit> {
        var path = "profiles"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(24)
            require(cleanName.isNotEmpty()) { "Name is required" }
            val cleanEmail = email.trim().take(80)
            if (cleanEmail.isNotEmpty()) {
                require(RosChatConstants.EMAIL_REGEX.matches(cleanEmail)) { "Check the email address" }
            }
            val cleanPhone = phone.trim().take(24)
            val cleanTags = tags.take(6).map { it.take(24) }
            val cleanBd = bd.trim().take(10).let { if (RosChatConstants.DATE_REGEX.matches(it)) it else "" }
            val cleanSite = RosChatConstants.normalizeUrl(site).take(80)

            val profileRef = db.collection("profiles").document(uid)
            path = profileRef.path
            val profilePayload = mapOf(
                "name" to cleanName,
                "bio" to bio.trim().take(120),
                "city" to city.trim().take(30),
                "job" to job.trim().take(40),
                "site" to cleanSite,
                "bd" to cleanBd,
                "emoji" to emoji.take(12),
                "color" to color.coerceIn(0, 5),
                "banner" to banner.coerceIn(0, 5),
                "tags" to cleanTags,
                "mood" to mood.take(28),
                "sharedPhone" to if (sharePhone) cleanPhone else "",
                "sharedEmail" to if (shareEmail) cleanEmail else "",
                "listed" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            profileRef.update(profilePayload).await()

            val privRef = db.collection("users").document(uid).collection("private").document("prefs")
            path = privRef.path
            privRef.update(
                mapOf(
                    "phone" to cleanPhone,
                    "email" to cleanEmail,
                    "sharePhone" to sharePhone,
                    "shareEmail" to shareEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(name: String): Result<Unit> {
        var path = "profiles"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(24)
            require(cleanName.isNotEmpty()) { "Name is required" }
            val ref = db.collection("profiles").document(uid)
            path = ref.path
            ref.update(
                mapOf("name" to cleanName, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePresence(activeGroupId: String, typingGroupId: String): Result<Unit> {
        var path = "profiles"
        return try {
            val uid = requireUserId()
            val ref = db.collection("profiles").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "activeGroupId" to activeGroupId.take(128),
                    "typingGroupId" to typingGroupId.take(128),
                    "typingAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePrivatePrefs(fields: Map<String, Any>): Result<Unit> {
        var path = "users/private/prefs"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("private").document("prefs")
            path = ref.path
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Groups ----

    suspend fun createGroup(name: String, emoji: String, ownerName: String): Result<String> {
        var path = "groups"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(32)
            require(cleanName.isNotEmpty()) { "Group name is required" }
            val cleanEmoji = emoji.ifBlank { "💬" }.take(12)
            val id = newDocId("g")
            val ref = db.collection("groups").document(id)
            path = ref.path
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "name" to cleanName,
                    "emoji" to cleanEmoji,
                    "visibility" to "public",
                    "memberUids" to listOf(uid),
                    "adminUids" to emptyList<String>(),
                    "bannedUids" to emptyList<String>(),
                    "memberNames" to mapOf(uid to ownerName.trim().ifEmpty { "User" }.take(24)),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinGroup(group: ChatGroup, displayName: String): Result<Unit> {
        val path = "groups/${group.id}"
        return try {
            val uid = requireUserId()
            if (group.id == RosChatConstants.PUBLIC_GROUP_ID) return Result.success(Unit)
            if (uid in group.bannedUids) {
                return Result.failure(IllegalStateException("You were removed from this group"))
            }
            if (uid in group.memberUids) return Result.success(Unit)
            val nextMembers = (group.memberUids + uid).distinct().take(100)
            val nextNames = group.memberNames.toMutableMap().apply {
                put(uid, displayName.trim().ifEmpty { "User" }.take(24))
            }
            db.collection("groups").document(group.id).update(
                mapOf(
                    "memberUids" to nextMembers,
                    "memberNames" to nextNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveGroup(group: ChatGroup): Result<Unit> {
        val path = "groups/${group.id}"
        return try {
            val uid = requireUserId()
            val nextMembers = group.memberUids.filter { it != uid }
            val nextAdmins = group.adminUids.filter { it != uid }
            val nextNames = group.memberNames.filterKeys { it != uid }
            db.collection("groups").document(group.id).update(
                mapOf(
                    "memberUids" to nextMembers,
                    "adminUids" to nextAdmins,
                    "memberNames" to nextNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAdmin(group: ChatGroup, targetUid: String): Result<Unit> {
        val path = "groups/${group.id}"
        return try {
            requireUserId()
            val nextAdmins = if (targetUid in group.adminUids) {
                group.adminUids.filter { it != targetUid }
            } else {
                (group.adminUids + targetUid).distinct().take(50)
            }
            db.collection("groups").document(group.id).update(
                mapOf("adminUids" to nextAdmins, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAndBanMember(group: ChatGroup, targetUid: String): Result<Unit> {
        val path = "groups/${group.id}"
        return try {
            requireUserId()
            val nextMembers = group.memberUids.filter { it != targetUid }
            val nextAdmins = group.adminUids.filter { it != targetUid }
            val nextBanned = (group.bannedUids + targetUid).distinct().take(100)
            val nextNames = group.memberNames.filterKeys { it != targetUid }
            db.collection("groups").document(group.id).update(
                mapOf(
                    "memberUids" to nextMembers,
                    "adminUids" to nextAdmins,
                    "bannedUids" to nextBanned,
                    "memberNames" to nextNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGroup(groupId: String): Result<Unit> {
        val path = "groups/$groupId"
        return try {
            requireUserId()
            require(groupId != RosChatConstants.PUBLIC_GROUP_ID) { "Cannot delete General group" }
            db.collection("groups").document(groupId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Messages & Reactions ----

    suspend fun sendMessage(
        groupId: String,
        senderName: String,
        text: String,
        replyTo: ReplyTarget? = null,
        botFriend: AiFriend? = null
    ): Result<String> {
        var path = "groups/$groupId/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val msgId = newDocId("m")
            val ref = db.collection("groups").document(groupId).collection("messages").document(msgId)
            path = ref.path
            val senderId = botFriend?.id ?: uid
            val actualName = (botFriend?.name ?: senderName.trim().ifEmpty { "User" }).take(32)
            val payload = mutableMapOf<String, Any>(
                "groupId" to groupId,
                "visibility" to "public",
                "senderId" to senderId,
                "authorOwnerId" to uid,
                "senderName" to actualName,
                "senderIsBot" to (botFriend != null),
                "text" to cleanText,
                "reactions" to emptyMap<String, String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (replyTo != null) {
                payload["replyId"] = replyTo.id.take(128)
                payload["replyName"] = replyTo.senderName.take(32)
                payload["replyText"] = replyTo.text.take(120)
            }
            ref.set(payload).await()

            // Update group last message preview (best-effort)
            try {
                db.collection("groups").document(groupId).update(
                    mapOf(
                        "lastMessageText" to cleanText.take(200),
                        "lastMessageSender" to actualName,
                        "lastMessageSenderId" to senderId,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, "groups/$groupId")
            }
            Result.success(msgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(groupId: String, message: ChatMessage, emoji: String): Result<Unit> {
        val path = "groups/$groupId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val current = message.reactions[uid]
            val updateValue: Any = if (current == emoji) FieldValue.delete() else emoji
            db.collection("groups").document(groupId).collection("messages").document(message.id)
                .update(
                    mapOf(
                        "reactions.$uid" to updateValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(groupId: String, messageId: String): Result<Unit> {
        val path = "groups/$groupId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("groups").document(groupId).collection("messages").document(messageId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Status Stories ----

    suspend fun createStatus(
        authorName: String,
        authorEmoji: String,
        authorColor: Int,
        text: String,
        colorIndex: Int
    ): Result<String> {
        var path = "statuses"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(160)
            require(cleanText.isNotEmpty()) { "Status text cannot be empty" }
            val id = newDocId("s")
            val ref = db.collection("statuses").document(id)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName.trim().ifEmpty { "User" }.take(24),
                    "authorEmoji" to authorEmoji.take(12),
                    "authorColor" to authorColor.coerceIn(0, 5),
                    "text" to cleanText,
                    "colorIndex" to colorIndex.coerceIn(0, 5),
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "expiresAtMs" to (System.currentTimeMillis() + RosChatConstants.STORY_TTL_MS)
                )
            ).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStatus(statusId: String): Result<Unit> {
        val path = "statuses/$statusId"
        return try {
            requireUserId()
            db.collection("statuses").document(statusId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

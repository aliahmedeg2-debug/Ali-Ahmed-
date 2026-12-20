package com.example.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiFriend
import com.example.data.AiFriendsRepository
import com.example.data.ChatGroup
import com.example.data.ChatMessage
import com.example.data.ChatSettings
import com.example.data.ReplyTarget
import com.example.data.RosChatConstants
import com.example.data.RosChatRepository
import com.example.data.SettingsStore
import com.example.data.StatusStory
import com.example.data.UiState
import com.example.data.UserPrivateData
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "ChatViewModel"

class ChatViewModel(
    val currentUserId: String,
    private val defaultDisplayName: String,
    private val defaultEmail: String,
    private val repository: RosChatRepository,
    private val aiRepository: AiFriendsRepository,
    private val settingsStore: SettingsStore
) : ViewModel() {

    val settings: StateFlow<ChatSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ChatSettings())

    val privateData: StateFlow<UserPrivateData?> = repository.observePrivateData()
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.e(TAG, "observePrivateData failed", fsError ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val profilesState: StateFlow<UiState<List<UserProfile>>> = repository.observeProfiles()
        .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load profiles"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val groupsState: StateFlow<UiState<List<ChatGroup>>> = repository.observeGroups()
        .map<List<ChatGroup>, UiState<List<ChatGroup>>> { list ->
            val hasPublic = list.any { it.id == RosChatConstants.PUBLIC_GROUP_ID }
            val combined = if (hasPublic) list else {
                listOf(
                    ChatGroup(
                        id = RosChatConstants.PUBLIC_GROUP_ID,
                        ownerId = currentUserId,
                        name = "General",
                        emoji = "💬",
                        visibility = "public"
                    )
                ) + list
            }
            UiState.Success(combined)
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load groups"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val statusesState: StateFlow<UiState<List<StatusStory>>> = repository.observeStatuses()
        .map<List<StatusStory>, UiState<List<StatusStory>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load statuses"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _activeGroupId = MutableStateFlow<String?>(null)
    val activeGroupId: StateFlow<String?> = _activeGroupId.asStateFlow()

    private val _messagesState = MutableStateFlow<UiState<List<ChatMessage>>>(UiState.Loading)
    val messagesState: StateFlow<UiState<List<ChatMessage>>> = _messagesState.asStateFlow()

    private val _replyTarget = MutableStateFlow<ReplyTarget?>(null)
    val replyTarget: StateFlow<ReplyTarget?> = _replyTarget.asStateFlow()

    private val _typingBot = MutableStateFlow<AiFriend?>(null)
    val typingBot: StateFlow<AiFriend?> = _typingBot.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var messagesJob: Job? = null
    private var typingOffJob: Job? = null
    private var toastJob: Job? = null
    private var isTypingLocal = false
    private var botBusy = false
    private val lastBotIds = ArrayDeque<String>()

    init {
        viewModelScope.launch {
            val result = repository.ensureUserInitialized(
                defaultName = defaultDisplayName.ifBlank { "Ros User" },
                defaultEmail = defaultEmail
            )
            result.onFailure { e ->
                showToast(e.localizedMessage ?: "Could not initialize account")
            }
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(2500L)
            _toastMessage.value = null
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun currentProfiles(): List<UserProfile> =
        (profilesState.value as? UiState.Success)?.data ?: emptyList()

    fun myProfile(): UserProfile? =
        currentProfiles().firstOrNull { it.userId == currentUserId }

    fun displayName(): String =
        myProfile()?.name?.takeIf { it.isNotBlank() } ?: defaultDisplayName.ifBlank { "You" }

    fun currentGroups(): List<ChatGroup> =
        (groupsState.value as? UiState.Success)?.data ?: emptyList()

    fun openGroup(group: ChatGroup) {
        viewModelScope.launch {
            if (group.id != RosChatConstants.PUBLIC_GROUP_ID && currentUserId !in group.memberUids) {
                val res = repository.joinGroup(group, displayName())
                if (res.isFailure) {
                    showToast(res.exceptionOrNull()?.message ?: "Could not join group")
                    return@launch
                }
            }
            _activeGroupId.value = group.id
            _replyTarget.value = null
            _messagesState.value = UiState.Loading
            messagesJob?.cancel()
            messagesJob = viewModelScope.launch {
                repository.observeMessages(group.id)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        emit(UiState.Error((fsError ?: error).message ?: "Could not load messages"))
                    }
                    .collect { state ->
                        _messagesState.value = state
                    }
            }
            repository.updatePresence(activeGroupId = group.id, typingGroupId = "")
            markGroupRead(group.id)
        }
    }

    fun closeGroup() {
        val prev = _activeGroupId.value
        messagesJob?.cancel()
        typingOffJob?.cancel()
        isTypingLocal = false
        _activeGroupId.value = null
        _replyTarget.value = null
        _typingBot.value = null
        if (prev != null) {
            markGroupRead(prev)
            viewModelScope.launch {
                repository.updatePresence(activeGroupId = "", typingGroupId = "")
            }
        }
    }

    fun markGroupRead(groupId: String) {
        val currentMap = privateData.value?.lastReadMap?.toMutableMap() ?: mutableMapOf()
        currentMap[groupId] = System.currentTimeMillis()
        viewModelScope.launch {
            repository.updatePrivatePrefs(mapOf("lastReadMap" to currentMap))
        }
    }

    fun setReplyTarget(target: ReplyTarget?) {
        _replyTarget.value = target
    }

    fun onComposerTyping(isNotEmpty: Boolean) {
        val gid = _activeGroupId.value ?: return
        if (!settings.value.typing) return
        if (isNotEmpty) {
            if (!isTypingLocal) {
                isTypingLocal = true
                viewModelScope.launch {
                    repository.updatePresence(activeGroupId = gid, typingGroupId = gid)
                }
            }
            typingOffJob?.cancel()
            typingOffJob = viewModelScope.launch {
                delay(2600L)
                isTypingLocal = false
                repository.updatePresence(activeGroupId = gid, typingGroupId = "")
            }
        } else {
            typingOffJob?.cancel()
            if (isTypingLocal) {
                isTypingLocal = false
                viewModelScope.launch {
                    repository.updatePresence(activeGroupId = gid, typingGroupId = "")
                }
            }
        }
    }

    fun sendMessage(rawText: String) {
        val gid = _activeGroupId.value ?: return
        val text = rawText.trim()
        if (text.isEmpty()) return
        val reply = _replyTarget.value
        _replyTarget.value = null
        onComposerTyping(false)
        playTone(620.0, 900.0)

        viewModelScope.launch {
            val res = repository.sendMessage(
                groupId = gid,
                senderName = displayName(),
                text = text,
                replyTo = reply
            )
            res.onSuccess {
                markGroupRead(gid)
                if (settings.value.ai && !botBusy) {
                    triggerAiFriends(gid)
                }
            }.onFailure { e ->
                showToast(e.localizedMessage ?: "Message failed to send")
            }
        }
    }

    private fun triggerAiFriends(groupId: String) {
        if (botBusy) return
        botBusy = true
        viewModelScope.launch {
            try {
                delay(500L)
                val recent = (messagesState.value as? UiState.Success)?.data ?: emptyList()
                val blocked = privateData.value?.blockedUsers?.keys ?: emptySet()
                val filtered = recent.filter { it.senderId !in blocked }
                val res = aiRepository.generateReplies(
                    userName = displayName(),
                    recentMessages = filtered,
                    recentlyRepliedIds = lastBotIds.toList()
                )
                res.onSuccess { replies ->
                    val speedFactor = when (settings.value.aispeed) {
                        "fast" -> 0.55
                        "slow" -> 1.5
                        else -> 1.0
                    }
                    for (reply in replies) {
                        if (_activeGroupId.value != groupId) break
                        _typingBot.value = reply.friend
                        val typingMs = ((450 + (reply.text.length * 30).coerceAtMost(2000)) * speedFactor).toLong()
                        delay(typingMs)
                        _typingBot.value = null
                        repository.sendMessage(
                            groupId = groupId,
                            senderName = reply.friend.name,
                            text = reply.text,
                            botFriend = reply.friend
                        )
                        lastBotIds.addLast(reply.friend.id)
                        while (lastBotIds.size > 3) lastBotIds.removeFirst()
                        delay((240 * speedFactor).toLong())
                    }
                }.onFailure { e ->
                    Log.e(TAG, "AI friends error", e)
                    showToast("AI friends unavailable: ${e.localizedMessage ?: "check connection"}")
                }
            } finally {
                _typingBot.value = null
                botBusy = false
            }
        }
    }

    fun toggleReaction(message: ChatMessage, emoji: String) {
        val gid = _activeGroupId.value ?: return
        viewModelScope.launch {
            repository.toggleReaction(gid, message, emoji)
                .onFailure { showToast("Could not update reaction") }
        }
    }

    fun deleteMessage(message: ChatMessage) {
        val gid = _activeGroupId.value ?: return
        viewModelScope.launch {
            repository.deleteMessage(gid, message.id)
                .onFailure { showToast("Could not delete message") }
        }
    }

    fun blockUser(targetUid: String, targetName: String) {
        if (targetUid == currentUserId) return
        val next = (privateData.value?.blockedUsers ?: emptyMap()).toMutableMap()
        next[targetUid] = targetName.ifBlank { "User" }
        viewModelScope.launch {
            repository.updatePrivatePrefs(mapOf("blockedUsers" to next))
                .onSuccess { showToast("Blocked $targetName") }
                .onFailure { showToast("Could not block user") }
        }
    }

    fun unblockUser(targetUid: String) {
        val next = (privateData.value?.blockedUsers ?: emptyMap()).filterKeys { it != targetUid }
        viewModelScope.launch {
            repository.updatePrivatePrefs(mapOf("blockedUsers" to next))
                .onSuccess { showToast("Unblocked user") }
        }
    }

    fun togglePin(groupId: String) {
        val current = privateData.value?.pinnedGroupIds ?: emptyList()
        val next = if (groupId in current) current - groupId else (current + groupId).take(50)
        viewModelScope.launch {
            repository.updatePrivatePrefs(mapOf("pinnedGroupIds" to next))
        }
    }

    fun toggleMute(groupId: String) {
        val current = privateData.value?.mutedGroupIds ?: emptyList()
        val next = if (groupId in current) current - groupId else (current + groupId).take(50)
        viewModelScope.launch {
            repository.updatePrivatePrefs(mapOf("mutedGroupIds" to next))
        }
    }

    fun createGroup(name: String, emoji: String, onCreated: (ChatGroup) -> Unit) {
        viewModelScope.launch {
            val res = repository.createGroup(name, emoji, displayName())
            res.onSuccess { id ->
                val newGroup = ChatGroup(
                    id = id,
                    ownerId = currentUserId,
                    name = name.trim().take(32),
                    emoji = emoji.ifBlank { "💬" },
                    visibility = "public",
                    memberUids = listOf(currentUserId),
                    memberNames = mapOf(currentUserId to displayName())
                )
                onCreated(newGroup)
                showToast("Group created")
            }.onFailure {
                showToast(it.localizedMessage ?: "Could not create group")
            }
        }
    }

    fun toggleAdmin(group: ChatGroup, targetUid: String) {
        viewModelScope.launch {
            repository.toggleAdmin(group, targetUid)
                .onFailure { showToast("Action failed") }
        }
    }

    fun removeMember(group: ChatGroup, targetUid: String) {
        viewModelScope.launch {
            repository.removeAndBanMember(group, targetUid)
                .onSuccess { showToast("Member removed") }
                .onFailure { showToast("Action failed") }
        }
    }

    fun leaveGroup(group: ChatGroup) {
        viewModelScope.launch {
            repository.leaveGroup(group)
                .onSuccess {
                    if (_activeGroupId.value == group.id) closeGroup()
                    showToast("Left ${group.name}")
                }
                .onFailure { showToast("Could not leave group") }
        }
    }

    fun deleteGroup(group: ChatGroup) {
        viewModelScope.launch {
            repository.deleteGroup(group.id)
                .onSuccess {
                    if (_activeGroupId.value == group.id) closeGroup()
                    showToast("Deleted ${group.name}")
                }
                .onFailure { showToast("Could not delete group") }
        }
    }

    fun createStatus(text: String, colorIndex: Int, onDone: () -> Unit) {
        val me = myProfile()
        viewModelScope.launch {
            repository.createStatus(
                authorName = displayName(),
                authorEmoji = me?.emoji ?: "",
                authorColor = me?.color ?: 0,
                text = text,
                colorIndex = colorIndex
            ).onSuccess {
                showToast("Status shared")
                onDone()
            }.onFailure {
                showToast(it.localizedMessage ?: "Could not share status")
            }
        }
    }

    fun deleteStatus(statusId: String) {
        viewModelScope.launch {
            repository.deleteStatus(statusId)
                .onFailure { showToast("Could not delete status") }
        }
    }

    fun markStatusSeen(authorUid: String, storyCreatedMs: Long) {
        val cur = privateData.value?.seenStatusMap ?: emptyMap()
        val prev = cur[authorUid] ?: 0L
        if (storyCreatedMs <= prev) return
        val next = cur.toMutableMap().apply { put(authorUid, storyCreatedMs) }
        viewModelScope.launch {
            repository.updatePrivatePrefs(mapOf("seenStatusMap" to next))
        }
    }

    fun forgetSeenStatuses() {
        viewModelScope.launch {
            repository.updatePrivatePrefs(mapOf("seenStatusMap" to emptyMap<String, Long>()))
                .onSuccess { showToast("Done") }
        }
    }

    fun clearChatPrefs() {
        viewModelScope.launch {
            repository.updatePrivatePrefs(
                mapOf("mutedGroupIds" to emptyList<String>(), "pinnedGroupIds" to emptyList<String>())
            ).onSuccess { showToast("Done") }
        }
    }

    fun saveProfile(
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
        shareEmail: Boolean,
        onSaved: () -> Unit
    ) {
        if (name.trim().isEmpty()) {
            showToast("Name is required")
            return
        }
        val cleanEmail = email.trim()
        if (cleanEmail.isNotEmpty() && !RosChatConstants.EMAIL_REGEX.matches(cleanEmail)) {
            showToast("Check the email address")
            return
        }
        viewModelScope.launch {
            repository.saveProfile(
                name, bio, city, job, site, bd, emoji, color, banner, tags, mood,
                phone, cleanEmail, sharePhone, shareEmail
            ).onSuccess {
                showToast("Profile saved ✨")
                onSaved()
            }.onFailure {
                showToast(it.localizedMessage ?: "Could not save profile")
            }
        }
    }

    fun updateDisplayName(name: String) {
        if (name.trim().isEmpty()) return
        viewModelScope.launch {
            repository.updateDisplayName(name)
                .onSuccess { showToast("Name updated") }
                .onFailure { showToast("Could not update name") }
        }
    }

    fun updateSettings(transform: (ChatSettings) -> ChatSettings) {
        val next = transform(settings.value)
        viewModelScope.launch {
            settingsStore.save(next)
            if (next.sound && !settings.value.sound) {
                playTone(620.0, 900.0)
            }
            if (!next.typing) {
                onComposerTyping(false)
            }
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            settingsStore.reset()
            showToast("Settings reset")
        }
    }

    private fun playTone(fStart: Double, fEnd: Double) {
        val s = settings.value
        if (!s.sound) return
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val sampleRate = 22050
                val durationMs = 150
                val samples = (sampleRate * durationMs) / 1000
                val buffer = ShortArray(samples)
                val vol = (s.volume / 100.0) * 0.28
                for (i in 0 until samples) {
                    val t = i.toDouble() / samples
                    val freq = fStart + (fEnd - fStart) * t
                    val env = if (t < 0.1) t / 0.1 else exp(-(t - 0.1) * 5.0)
                    buffer[i] = (sin(2.0 * PI * freq * i / sampleRate) * env * vol * Short.MAX_VALUE).toInt().toShort()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                delay(durationMs.toLong() + 40L)
                track.release()
            } catch (_: Exception) {
            }
        }
    }
}

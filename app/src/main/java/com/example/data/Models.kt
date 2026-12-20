package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserPrivateData(
    @DocumentId val id: String = "",
    val userId: String = "",
    val phone: String = "",
    val email: String = "",
    val sharePhone: Boolean = false,
    val shareEmail: Boolean = false,
    val blockedUsers: Map<String, String> = emptyMap(),
    val pinnedGroupIds: List<String> = emptyList(),
    val mutedGroupIds: List<String> = emptyList(),
    val lastReadMap: Map<String, Long> = emptyMap(),
    val seenStatusMap: Map<String, Long> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val bio: String = "",
    val city: String = "",
    val job: String = "",
    val site: String = "",
    val bd: String = "",
    val emoji: String = "",
    val color: Int = 0,
    val banner: Int = 0,
    val tags: List<String> = emptyList(),
    val mood: String = "",
    val sharedPhone: String = "",
    val sharedEmail: String = "",
    val listed: Boolean = true,
    val activeGroupId: String = "",
    val typingGroupId: String = "",
    @ServerTimestamp val typingAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatGroup(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val emoji: String = "💬",
    val visibility: String = "public",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val bannedUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val lastMessageText: String = "",
    val lastMessageSender: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val groupId: String = "public",
    val visibility: String = "public",
    val senderId: String = "",
    val authorOwnerId: String = "",
    val senderName: String = "",
    val senderIsBot: Boolean = false,
    val text: String = "",
    val replyId: String = "",
    val replyName: String = "",
    val replyText: String = "",
    val reactions: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StatusStory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorEmoji: String = "",
    val authorColor: Int = 0,
    val text: String = "",
    val colorIndex: Int = 0,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val expiresAtMs: Long = 0L
)

data class ReplyTarget(
    val id: String,
    val senderName: String,
    val text: String
)

data class AiFriend(
    val id: String,
    val name: String,
    val vibe: String,
    val hue: Float,
    val skinHex: Long,
    val hairHex: Long,
    val shirtHex: Long,
    val hairStyle: Int
)

data class ChatSettings(
    val theme: String = "auto", // auto | light | dark
    val accent: String = "mono", // mono | blue | violet | green | rose | amber | sky
    val bg: String = "plain", // plain | dots | grid
    val glass: String = "full", // full | simple | solid
    val labels: Boolean = true,
    val tabphys: String = "bouncy", // bouncy | soft | firm
    val radius: Int = 22,
    val density: String = "cozy", // cozy | compact
    val font: String = "soft", // soft | sys | serif
    val weight: Int = 600, // 400 | 600 | 700
    val fs: Int = 16, // 14..22
    val avatars: Boolean = true,
    val names: Boolean = true,
    val time: Boolean = true,
    val enter: Boolean = true,
    val typing: Boolean = true,
    val mw: Int = 84, // 60..96
    val clock: String = "auto", // auto | 12 | 24
    val grp: Boolean = true,
    val dsep: Boolean = true,
    val rxs: Boolean = true,
    val dbl: Boolean = true,
    val autoscroll: Boolean = true,
    val motion: String = "full", // full | lite | off
    val cosmic: Boolean = true,
    val sendfx: String = "burst", // burst | simple
    val ambient: Boolean = false,
    val perf: Boolean = false,
    val sound: Boolean = false,
    val haptics: Boolean = true,
    val touchfx: String = "normal", // normal | low | off
    val volume: Int = 60, // 10..100
    val ai: Boolean = true,
    val aispeed: String = "normal" // fast | normal | slow
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object RosChatConstants {
    const val PUBLIC_GROUP_ID = "public"
    const val STORY_TTL_MS = 86_400_000L

    val AI_FRIENDS = listOf(
        AiFriend("bot_nour", "Nour", "warm and bubbly, loves emojis, supportive", 335f, 0xFFF1C7A4, 0xFF3A2318, 0xFFFF8FB1, 0),
        AiFriend("bot_karim", "Karim", "sarcastic gamer, jokes a lot, very short messages", 210f, 0xFFD9A47E, 0xFF1F1712, 0xFF35425C, 1),
        AiFriend("bot_salma", "Salma", "calm and thoughtful, loves books, gives good advice", 150f, 0xFFE6B996, 0xFF5B6FA8, 0xFF2F8F6B, 3),
        AiFriend("bot_youssef", "Youssef", "energetic hype man, into sports and food", 30f, 0xFFC68B63, 0xFF120D0A, 0xFFE8772E, 1),
        AiFriend("bot_mariam", "Mariam", "dreamy and artistic, curious, asks questions", 270f, 0xFFF4D2B4, 0xFF7A3B1E, 0xFF8C6BE0, 2),
        AiFriend("bot_adam", "Adam", "tech nerd, explains simply, dry humour", 185f, 0xFFE0AD88, 0xFF2B1D14, 0xFF2A7FA6, 1),
    )

    val AI_BY_ID = AI_FRIENDS.associateBy { it.id }

    val QUICK_REACTIONS = listOf("❤️", "👍", "😂", "😮", "😢", "🔥")

    val TRAY_EMOJIS = listOf(
        "😀", "😂", "🥹", "😍", "😘", "😎", "🤔", "😮",
        "😢", "😡", "🥳", "🙏", "👍", "👎", "👏", "🙌",
        "💪", "🔥", "✨", "💯", "❤️", "💔", "🎉", "👀", "🤝"
    )

    val AVATAR_EMOJIS = listOf(
        "😀", "😎", "🥳", "🤩", "😺", "🦊", "🐼", "🦁",
        "🐸", "🦄", "🌙", "⚡", "🔥", "🌸", "🎮", "🎧"
    )

    val GROUP_EMOJIS = listOf("💬", "🎮", "🎵", "📚", "⚽", "🍕", "🌙", "🔥")

    val MOODS = listOf(
        "😊 Happy", "🎧 Vibing", "💻 Working", "📚 Studying",
        "😴 Sleepy", "🔥 Busy", "🌴 Away", "❤️ In love"
    )

    val TAGS = listOf(
        "Music", "Gaming", "Movies", "Books", "Travel", "Coding", "Sports", "Food",
        "Art", "Photos", "Anime", "Fitness", "Tech", "Cars", "Fashion", "Nature"
    )

    val EMAIL_REGEX = Regex("^[^\\s@<>\"']{1,64}@[^\\s@<>\"']{1,190}\\.[^\\s@<>\"']{2,24}$")
    val DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim().take(80)
        if (trimmed.isEmpty()) return ""
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) trimmed else "https://$trimmed"
        return try {
            val uri = java.net.URI(withScheme)
            if (uri.scheme == "http" || uri.scheme == "https") uri.toString() else ""
        } catch (_: Exception) {
            ""
        }
    }

    fun avatarInitial(name: String): String =
        name.trim().firstOrNull()?.uppercase() ?: "?"
}

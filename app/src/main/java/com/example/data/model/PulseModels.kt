package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ContentType(val label: String) {
    BLOG("Blog"),
    VIDEO("Fun Video");

    companion object {
        fun fromRaw(raw: String?): ContentType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BLOG
    }
}

enum class PostCategory(val label: String, val badgeHex: String, val description: String) {
    IDEA("Latest Idea", "#FFB800", "Share a fresh trend, insight, or creative spark"),
    HELP_OFFER("Offering Help", "#10B981", "Share tips, templates, or lend a hand to friends"),
    HELP_REQUEST("Seeking Help", "#00D2FF", "Ask the community for advice, feedback, or collab"),
    STORY("Story / Reel", "#FF4D3D", "Share a fun video, life update, or creative story");

    companion object {
        fun fromRaw(raw: String?): PostCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IDEA
    }
}

enum class SocialPlatform(
    val displayName: String,
    val badgeColorHex: String,
    val exportHint: String
) {
    INSTAGRAM(
        displayName = "Instagram",
        badgeColorHex = "#E1306C",
        exportHint = "Supports posts_1.json, reels.json, or JSON/CSV exports from Meta Account Center."
    ),
    TIKTOK(
        displayName = "TikTok",
        badgeColorHex = "#00D2FF",
        exportHint = "Supports user_data.json (Video List & Posts) or CSV metadata exports."
    ),
    X_TWITTER(
        displayName = "X / Twitter",
        badgeColorHex = "#38BDF8",
        exportHint = "Supports tweets.js, tweets.json, or thread CSV exports."
    ),
    YOUTUBE(
        displayName = "YouTube",
        badgeColorHex = "#FF3B30",
        exportHint = "Supports Google Takeout videos.csv, playlists.csv, or channel RSS feeds."
    ),
    MEDIUM_SUBSTACK(
        displayName = "Medium / Substack",
        badgeColorHex = "#FFB800",
        exportHint = "Supports exported HTML/Markdown articles or publication RSS/Atom URLs."
    ),
    RSS_WEB(
        displayName = "RSS / Mastodon / Web",
        badgeColorHex = "#10B981",
        exportHint = "Fetch live RSS 2.0, Atom, JSON Feed 1.1, or public JSON timelines by URL."
    ),
    CUSTOM_JSON_CSV(
        displayName = "JSON / CSV / Text",
        badgeColorHex = "#FF4D3D",
        exportHint = "Paste or open any JSON array, CSV spreadsheet, or Markdown text archive."
    );

    companion object {
        fun fromRaw(raw: String?): SocialPlatform =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUSTOM_JSON_CSV
    }
}

enum class VideoFilterStyle(val label: String, val overlayHex: String) {
    CLEAN("Studio Clean", "#000000"),
    VHS_RETRO("VHS Retro", "#FF6B35"),
    NEON_POP("Neon Pop", "#00D2FF"),
    CYBER_GLITCH("Cyber Pulse", "#FF2E93"),
    WARM_FILM("Golden Film", "#FFB800");

    companion object {
        fun fromRaw(raw: String?): VideoFilterStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CLEAN
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String? = null,
    val displayName: String = "",
    val handle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FollowingRef(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val creatorHandle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FriendRef(
    @DocumentId val id: String = "",
    val friendId: String = "",
    val friendName: String = "",
    val friendHandle: String = "",
    val accentHex: String = "#00D2FF",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CreatorProfile(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val specialty: String = "",
    val accentHex: String = "#FF4D3D",
    val publicProfile: Boolean = true,
    val followerCount: Long = 0L,
    val postCount: Long = 0L,
    val totalLikes: Long = 0L,
    val totalViews: Long = 0L,
    val helpfulScore: Long = 0L,
    val trendScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FollowerRecord(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val creatorId: String = "",
    val followerName: String = "",
    val followerHandle: String = "",
    val publicFollow: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAccentHex: String = "#FF4D3D",
    val contentType: String = ContentType.BLOG.name,
    val postCategory: String = PostCategory.IDEA.name,
    val visibility: String = "public",
    val title: String = "",
    val summary: String = "",
    val body: String = "",
    val tags: List<String> = emptyList(),
    val importedFrom: String? = null,
    val coverAccentHex: String = "#FF4D3D",
    val mediaLocalUri: String = "",
    val musicTrackId: String = "",
    val videoStyle: String = VideoFilterStyle.CLEAN.name,
    val videoMood: String = "Lo-Fi Chill",
    val videoSpeed: Double = 1.0,
    val videoDurationSec: Long = 0L,
    val kineticSlides: List<String> = emptyList(),
    val stickers: List<String> = emptyList(),
    val likeCount: Long = 0L,
    val helpfulCount: Long = 0L,
    val commentCount: Long = 0L,
    val viewCount: Long = 0L,
    val trendScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PostLike(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    val publicComment: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ImportJob(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sourcePlatform: String = SocialPlatform.CUSTOM_JSON_CSV.name,
    val importMethod: String = "PASTE",
    val summaryTitle: String = "",
    val itemCount: Long = 0L,
    val publishedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ImportedItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val jobId: String = "",
    val sourcePlatform: String = SocialPlatform.CUSTOM_JSON_CSV.name,
    val title: String = "",
    val body: String = "",
    val mediaType: String = ContentType.BLOG.name,
    val tags: List<String> = emptyList(),
    val originalLikes: Long = 0L,
    val originalDateLabel: String = "",
    val status: String = "STAGED",
    val publishedPostId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class ParsedImportDraft(
    val title: String,
    val body: String,
    val mediaType: ContentType,
    val tags: List<String>,
    val originalLikes: Long,
    val originalDateLabel: String,
    val sourcePlatform: SocialPlatform,
)

package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.importer.SocialDataImporter
import com.example.data.model.ContentType
import com.example.data.model.CreatorProfile
import com.example.data.model.FollowingRef
import com.example.data.model.FriendRef
import com.example.data.model.ImportJob
import com.example.data.model.ImportedItem
import com.example.data.model.ParsedImportDraft
import com.example.data.model.Post
import com.example.data.model.PostCategory
import com.example.data.model.SocialPlatform
import com.example.data.model.VideoFilterStyle
import com.example.data.remote.UiState
import com.example.data.remote.unwrapFirestoreMessage
import com.example.data.repository.PulseRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeFeedTab(val label: String) {
    TOP_TRENDS("Top Trends"),
    FRIENDS("Friends"),
    HELPING_HANDS("Helping")
}

enum class FeedFormatFilter(val label: String) {
    ALL("All"),
    IDEAS("Ideas"),
    HELP("Help & Tips"),
    BLOGS("Blogs"),
    VIDEOS("Fun Videos"),
    IMPORTED("Imported")
}

class PulseViewModel(
    private val repository: PulseRepository,
    private val importer: SocialDataImporter,
    val currentUserId: String
) : ViewModel() {

    val creatorProfiles: StateFlow<UiState<List<CreatorProfile>>> =
        repository.observePublicCreatorProfiles()
            .asUiState("Failed to load Top Trends creators")

    val publicPosts: StateFlow<UiState<List<Post>>> =
        repository.observePublicPosts()
            .asUiState("Failed to load Top Trends feed")

    val myPosts: StateFlow<UiState<List<Post>>> =
        repository.observeMyPosts(currentUserId)
            .asUiState("Failed to load your posts")

    val following: StateFlow<UiState<List<FollowingRef>>> =
        repository.observeFollowing(currentUserId)
            .asUiState("Failed to load following list")

    val friends: StateFlow<UiState<List<FriendRef>>> =
        repository.observeFriends(currentUserId)
            .asUiState("Failed to load friends circle")

    val importJobs: StateFlow<UiState<List<ImportJob>>> =
        repository.observeImportJobs(currentUserId)
            .asUiState("Failed to load import history")

    val importedItems: StateFlow<UiState<List<ImportedItem>>> =
        repository.observeImportedItems(currentUserId)
            .asUiState("Failed to load imported items")

    private val _homeFeedTab = MutableStateFlow(HomeFeedTab.TOP_TRENDS)
    val homeFeedTab: StateFlow<HomeFeedTab> = _homeFeedTab.asStateFlow()

    private val _formatFilter = MutableStateFlow(FeedFormatFilter.ALL)
    val formatFilter: StateFlow<FeedFormatFilter> = _formatFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _helpfulPostIds = MutableStateFlow<Set<String>>(emptySet())
    val helpfulPostIds: StateFlow<Set<String>> = _helpfulPostIds.asStateFlow()

    fun bootstrapUser(user: FirebaseUser) {
        viewModelScope.launch {
            repository.ensureUserBootstrap(user)
                .onFailure { err ->
                    _feedbackMessage.value = err.unwrapFirestoreMessage("Failed to initialize profile")
                }
        }
    }

    fun setHomeFeedTab(tab: HomeFeedTab) {
        _homeFeedTab.value = tab
    }

    fun setFormatFilter(filter: FeedFormatFilter) {
        _formatFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun currentCreatorProfile(): CreatorProfile {
        val list = (creatorProfiles.value as? UiState.Success)?.data.orEmpty()
        return list.firstOrNull { it.ownerId == currentUserId }
            ?: CreatorProfile(
                ownerId = currentUserId,
                displayName = "Creator",
                handle = "@creator",
                accentHex = "#FF4D3D"
            )
    }

    fun toggleFollow(targetCreator: CreatorProfile, currentlyFollowing: Boolean) {
        viewModelScope.launch {
            val me = currentCreatorProfile()
            repository.toggleFollow(me, targetCreator, currentlyFollowing)
                .onSuccess {
                    _feedbackMessage.value = if (currentlyFollowing) {
                        "Unfollowed ${targetCreator.displayName}"
                    } else {
                        "Following ${targetCreator.displayName}"
                    }
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.unwrapFirestoreMessage("Could not update follow status")
                }
        }
    }

    fun toggleFriend(targetCreator: CreatorProfile, currentlyFriend: Boolean) {
        viewModelScope.launch {
            repository.toggleFriend(targetCreator, currentlyFriend)
                .onSuccess {
                    _feedbackMessage.value = if (currentlyFriend) {
                        "Removed ${targetCreator.displayName} from Friends"
                    } else {
                        "Added ${targetCreator.displayName} to your Friends circle!"
                    }
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.unwrapFirestoreMessage("Could not update friend connection")
                }
        }
    }

    fun addFriendByHandle(handleQuery: String) {
        val clean = handleQuery.trim().lowercase().let { if (it.startsWith("@")) it else "@$it" }
        val creators = (creatorProfiles.value as? UiState.Success)?.data.orEmpty()
        val match = creators.firstOrNull {
            it.ownerId != currentUserId &&
                (it.handle.lowercase() == clean || it.displayName.lowercase() == handleQuery.trim().lowercase())
        }
        if (match == null) {
            _feedbackMessage.value = "No creator found matching $clean"
            return
        }
        val alreadyFriend = (friends.value as? UiState.Success)?.data
            ?.any { it.friendId == match.ownerId } == true
        if (alreadyFriend) {
            _feedbackMessage.value = "${match.displayName} is already in your Friends circle"
            return
        }
        toggleFriend(match, false)
    }

    fun toggleLike(post: Post) {
        viewModelScope.launch {
            val currentlyLiked = _likedPostIds.value.contains(post.id)
            val authorProfile = (creatorProfiles.value as? UiState.Success)?.data
                ?.firstOrNull { it.ownerId == post.authorId }
            _likedPostIds.value = if (currentlyLiked) {
                _likedPostIds.value - post.id
            } else {
                _likedPostIds.value + post.id
            }
            repository.toggleLikePost(post, authorProfile, currentlyLiked)
                .onFailure { err ->
                    _likedPostIds.value = if (currentlyLiked) {
                        _likedPostIds.value + post.id
                    } else {
                        _likedPostIds.value - post.id
                    }
                    _feedbackMessage.value = err.unwrapFirestoreMessage("Could not update reaction")
                }
        }
    }

    fun toggleHelpful(post: Post) {
        viewModelScope.launch {
            val currentlyMarked = _helpfulPostIds.value.contains(post.id)
            val authorProfile = (creatorProfiles.value as? UiState.Success)?.data
                ?.firstOrNull { it.ownerId == post.authorId }
            _helpfulPostIds.value = if (currentlyMarked) {
                _helpfulPostIds.value - post.id
            } else {
                _helpfulPostIds.value + post.id
            }
            repository.toggleHelpfulPost(post, authorProfile, currentlyMarked)
                .onSuccess {
                    if (!currentlyMarked) {
                        _feedbackMessage.value = "Boosted! Marked as helpful to the community"
                    }
                }
                .onFailure { err ->
                    _helpfulPostIds.value = if (currentlyMarked) {
                        _helpfulPostIds.value + post.id
                    } else {
                        _helpfulPostIds.value - post.id
                    }
                    _feedbackMessage.value = err.unwrapFirestoreMessage("Could not update helpfulness boost")
                }
        }
    }

    fun recordVideoView(post: Post) {
        viewModelScope.launch {
            val authorProfile = (creatorProfiles.value as? UiState.Success)?.data
                ?.firstOrNull { it.ownerId == post.authorId }
            repository.recordView(post, authorProfile)
        }
    }

    fun createPost(
        contentType: ContentType,
        postCategory: PostCategory,
        visibility: String,
        title: String,
        summary: String,
        body: String,
        tagsRaw: String,
        coverAccentHex: String,
        mediaLocalUri: String = "",
        musicTrackId: String = "",
        videoStyle: VideoFilterStyle = VideoFilterStyle.CLEAN,
        videoMood: String = "Lo-Fi Chill",
        videoSpeed: Double = 1.0,
        videoDurationSec: Long = 0L,
        kineticSlides: List<String> = emptyList(),
        stickers: List<String> = emptyList(),
        onCreated: (String) -> Unit = {}
    ) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) {
            _feedbackMessage.value = "Please enter a title first."
            return
        }
        val tags = tagsRaw.split(",", " ", "#")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(8)

        viewModelScope.launch {
            _isBusy.value = true
            val me = currentCreatorProfile()
            repository.createPost(
                authorProfile = me,
                contentType = contentType,
                postCategory = postCategory,
                visibility = visibility,
                title = trimmedTitle,
                summary = summary,
                body = body,
                tags = tags,
                coverAccentHex = coverAccentHex,
                mediaLocalUri = mediaLocalUri,
                musicTrackId = musicTrackId,
                videoStyle = videoStyle,
                videoMood = videoMood,
                videoSpeed = videoSpeed,
                videoDurationSec = videoDurationSec,
                kineticSlides = kineticSlides,
                stickers = stickers
            ).onSuccess { postId ->
                _isBusy.value = false
                _feedbackMessage.value = if (visibility == "private") {
                    "Saved to your private drafts"
                } else {
                    "Published to PulsePress!"
                }
                onCreated(postId)
            }.onFailure { err ->
                _isBusy.value = false
                _feedbackMessage.value = err.unwrapFirestoreMessage("Could not save post")
            }
        }
    }

    fun publishDraft(post: Post) {
        viewModelScope.launch {
            val me = currentCreatorProfile()
            repository.publishDraft(post, me)
                .onSuccess { _feedbackMessage.value = "Draft published to Top Trends!" }
                .onFailure { err ->
                    _feedbackMessage.value = err.unwrapFirestoreMessage("Failed to publish draft")
                }
        }
    }

    fun deletePost(post: Post) {
        viewModelScope.launch {
            val me = currentCreatorProfile()
            repository.deletePost(post, me)
                .onSuccess { _feedbackMessage.value = "Post deleted" }
                .onFailure { err ->
                    _feedbackMessage.value = err.unwrapFirestoreMessage("Failed to delete post")
                }
        }
    }

    fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        specialty: String,
        accentHex: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateCreatorProfile(displayName, handle, bio, specialty, accentHex)
                .onSuccess {
                    _isBusy.value = false
                    _feedbackMessage.value = "Creator profile updated"
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _feedbackMessage.value = err.unwrapFirestoreMessage("Failed to update profile")
                }
        }
    }

    fun importFromFile(context: Context, uri: Uri, platform: SocialPlatform) {
        viewModelScope.launch {
            _isBusy.value = true
            importer.readUriText(context, uri)
                .onSuccess { (fileName, text) ->
                    val drafts = importer.parseRawText(text, platform)
                    persistImportedDrafts(platform, "FILE", "${platform.displayName}: $fileName", drafts)
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _feedbackMessage.value = err.message ?: "Failed to read selected file"
                }
        }
    }

    fun importFromUrl(url: String, platform: SocialPlatform) {
        if (url.isBlank()) {
            _feedbackMessage.value = "Enter a valid feed or post URL."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            importer.fetchUrlAndParse(url, platform)
                .onSuccess { drafts ->
                    persistImportedDrafts(platform, "URL", url.trim().take(120), drafts)
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _feedbackMessage.value = err.message ?: "Could not fetch content from URL"
                }
        }
    }

    fun importFromRawText(rawText: String, platform: SocialPlatform, label: String) {
        if (rawText.isBlank()) {
            _feedbackMessage.value = "Paste your exported JSON, CSV, or text first."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val drafts = runCatching { importer.parseRawText(rawText, platform) }
                .getOrElse { emptyList() }
            persistImportedDrafts(
                platform = platform,
                method = "PASTE",
                summaryTitle = label.ifBlank { "${platform.displayName} Paste Import" },
                drafts = drafts
            )
        }
    }

    private suspend fun persistImportedDrafts(
        platform: SocialPlatform,
        method: String,
        summaryTitle: String,
        drafts: List<ParsedImportDraft>
    ) {
        if (drafts.isEmpty()) {
            _isBusy.value = false
            _feedbackMessage.value = "No recognizable posts or videos were found in that data."
            return
        }
        repository.saveImportBatch(platform, method, summaryTitle, drafts)
            .onSuccess { count ->
                _isBusy.value = false
                _feedbackMessage.value = "Imported $count items from ${platform.displayName} into your staging queue."
            }
            .onFailure { err ->
                _isBusy.value = false
                _feedbackMessage.value = err.unwrapFirestoreMessage("Failed to save imported items")
            }
    }

    fun publishImportedItem(item: ImportedItem) {
        viewModelScope.launch {
            _isBusy.value = true
            val me = currentCreatorProfile()
            repository.publishImportedItem(me, item)
                .onSuccess {
                    _isBusy.value = false
                    _feedbackMessage.value = "Published imported ${ContentType.fromRaw(item.mediaType).label} to PulsePress!"
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _feedbackMessage.value = err.unwrapFirestoreMessage("Failed to publish imported item")
                }
        }
    }

    fun publishAllStagedImports(items: List<ImportedItem>) {
        val staged = items.filter { it.status == "STAGED" }
        if (staged.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            val me = currentCreatorProfile()
            var published = 0
            for (item in staged.take(15)) {
                val res = repository.publishImportedItem(me, item)
                if (res.isSuccess) published++
            }
            _isBusy.value = false
            _feedbackMessage.value = "Published $published imported items to your feed!"
        }
    }

    fun deleteImportedItem(item: ImportedItem) {
        viewModelScope.launch {
            repository.deleteImportedItem(item.id)
                .onFailure { err ->
                    _feedbackMessage.value = err.unwrapFirestoreMessage("Failed to remove imported item")
                }
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("PulseVM", fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
}

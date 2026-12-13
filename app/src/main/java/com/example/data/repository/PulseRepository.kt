package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ContentType
import com.example.data.model.CreatorProfile
import com.example.data.model.FollowerRecord
import com.example.data.model.FollowingRef
import com.example.data.model.FriendRef
import com.example.data.model.ImportJob
import com.example.data.model.ImportedItem
import com.example.data.model.ParsedImportDraft
import com.example.data.model.Post
import com.example.data.model.PostCategory
import com.example.data.model.PostComment
import com.example.data.model.SocialPlatform
import com.example.data.model.VideoFilterStyle
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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

class PulseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    suspend fun ensureUserBootstrap(user: FirebaseUser): Result<Unit> =
        try {
            val uid = requireUserId()
            check(uid == user.uid) { "Signed-in user mismatch" }
            val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Creator")
                .take(60)
            val rawHandle = "@" + safeName.lowercase()
                .replace(Regex("[^a-z0-9_]"), "")
                .ifBlank { "creator_${uid.take(5)}" }
                .take(28)

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val userPayload = mapOf(
                    "userId" to uid,
                    "email" to user.email?.take(254),
                    "displayName" to safeName,
                    "handle" to rawHandle,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                userRef.set(userPayload).await()
            }

            val profileRef = db.collection("creator_profiles").document(uid)
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                val profilePayload = mapOf(
                    "ownerId" to uid,
                    "displayName" to safeName,
                    "handle" to rawHandle,
                    "bio" to "Sharing latest ideas, helping friends & posting fun videos with music on PulsePress.",
                    "specialty" to "Ideas & Helping",
                    "accentHex" to "#FF4D3D",
                    "publicProfile" to true,
                    "followerCount" to 0L,
                    "postCount" to 0L,
                    "totalLikes" to 0L,
                    "totalViews" to 0L,
                    "helpfulScore" to 0L,
                    "trendScore" to 10L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                profileRef.set(profilePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${user.uid}")
            Result.failure(e)
        }

    fun observePublicCreatorProfiles(): Flow<List<CreatorProfile>> = flow {
        val uid = requireUserId()
        val path = "creator_profiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("publicProfile", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CreatorProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.trendScore }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeCreatorProfile(creatorId: String): Flow<CreatorProfile?> = flow {
        val uid = requireUserId()
        val path = "creator_profiles/$creatorId"
        emitAll(
            db.collection("creator_profiles").document(creatorId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CreatorProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error -> logAndRethrow(error, OperationType.GET, path, uid) }
        )
    }

    fun observeCreatorFollowers(creatorId: String): Flow<List<FollowerRecord>> = flow {
        val uid = requireUserId()
        val path = "creator_profiles/$creatorId/followers"
        emitAll(
            db.collection("creator_profiles").document(creatorId)
                .collection("followers")
                .whereEqualTo("publicFollow", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FollowerRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeFollowing(userId: String): Flow<List<FollowingRef>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Cannot observe another user's following list" }
        val path = "users/$userId/following"
        emitAll(
            db.collection("users").document(userId)
                .collection("following")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FollowingRef::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeFriends(userId: String): Flow<List<FriendRef>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Cannot observe another user's friends list" }
        val path = "users/$userId/friends"
        emitAll(
            db.collection("users").document(userId)
                .collection("friends")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FriendRef::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observePublicPosts(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Post::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<Post> { it.trendScore }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeCreatorPublicPosts(creatorId: String): Flow<List<Post>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .whereEqualTo("authorId", creatorId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Post::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMyPosts(userId: String): Flow<List<Post>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Cannot observe another user's private posts" }
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("authorId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Post::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observePost(postId: String): Flow<Post?> = flow {
        val uid = requireUserId()
        val path = "posts/$postId"
        emitAll(
            db.collection("posts").document(postId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            Post::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error -> logAndRethrow(error, OperationType.GET, path, uid) }
        )
    }

    fun observePostComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId)
                .collection("comments")
                .whereEqualTo("publicComment", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PostComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeUserLike(postId: String, userId: String): Flow<Boolean> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Cannot observe another user's likes" }
        val path = "posts/$postId/likes/$userId"
        emitAll(
            db.collection("posts").document(postId)
                .collection("likes").document(userId)
                .snapshots()
                .map { it.exists() }
                .catch { error -> logAndRethrow(error, OperationType.GET, path, uid) }
        )
    }

    fun observeImportJobs(userId: String): Flow<List<ImportJob>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Cannot observe another user's import jobs" }
        val path = "users/$userId/import_jobs"
        emitAll(
            db.collection("users").document(userId)
                .collection("import_jobs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ImportJob::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeImportedItems(userId: String): Flow<List<ImportedItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Cannot observe another user's imported items" }
        val path = "users/$userId/imported_items"
        emitAll(
            db.collection("users").document(userId)
                .collection("imported_items")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ImportedItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun updateCreatorProfile(
        displayName: String,
        handle: String,
        bio: String,
        specialty: String,
        accentHex: String
    ): Result<Unit> {
        var path = "creator_profiles"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }
                .replace(" ", "")
                .take(32)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty" }
            require(cleanHandle.length >= 2) { "Handle must be at least 2 characters" }

            val profileRef = db.collection("creator_profiles").document(uid)
            path = profileRef.path
            profileRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to bio.trim().take(280),
                    "specialty" to specialty.trim().take(40),
                    "accentHex" to accentHex.take(9),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun toggleFriend(targetCreator: CreatorProfile, currentlyFriend: Boolean): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(targetCreator.ownerId.isNotBlank()) { "Friend creator ID is blank" }
            require(targetCreator.ownerId != uid) { "Cannot add yourself as a friend" }
            val friendRef = db.collection("users").document(uid)
                .collection("friends").document(targetCreator.ownerId)
            path = friendRef.path
            if (currentlyFriend) {
                friendRef.delete().await()
            } else {
                friendRef.set(
                    mapOf(
                        "friendId" to targetCreator.ownerId,
                        "friendName" to targetCreator.displayName.ifBlank { "Friend" }.take(60),
                        "friendHandle" to targetCreator.handle.ifBlank { "@friend" }.take(32),
                        "accentHex" to targetCreator.accentHex.ifBlank { "#00D2FF" }.take(9),
                        "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun toggleFollow(
        currentUserProfile: CreatorProfile,
        targetCreator: CreatorProfile,
        currentlyFollowing: Boolean
    ): Result<Unit> {
        var path = "creator_profiles/${targetCreator.ownerId}"
        return try {
            val uid = requireUserId()
            require(targetCreator.ownerId.isNotBlank()) { "Target creator ID is blank" }
            require(targetCreator.ownerId != uid) { "Cannot follow yourself" }

            val batch = db.batch()
            val followingRef = db.collection("users").document(uid)
                .collection("following").document(targetCreator.ownerId)
            val followerRef = db.collection("creator_profiles").document(targetCreator.ownerId)
                .collection("followers").document(uid)
            val targetProfileRef = db.collection("creator_profiles").document(targetCreator.ownerId)
            path = followerRef.path

            val newFollowers = if (currentlyFollowing) {
                (targetCreator.followerCount - 1L).coerceAtLeast(0L)
            } else {
                targetCreator.followerCount + 1L
            }
            val newTrendScore = (
                newFollowers * 10L +
                    targetCreator.totalLikes * 3L +
                    targetCreator.helpfulScore * 6L +
                    targetCreator.totalViews +
                    targetCreator.postCount * 5L
                ).coerceAtLeast(10L)

            if (currentlyFollowing) {
                batch.delete(followingRef)
                batch.delete(followerRef)
            } else {
                batch.set(
                    followingRef,
                    mapOf(
                        "creatorId" to targetCreator.ownerId,
                        "creatorName" to targetCreator.displayName.take(60),
                        "creatorHandle" to targetCreator.handle.take(32),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    followerRef,
                    mapOf(
                        "followerId" to uid,
                        "creatorId" to targetCreator.ownerId,
                        "followerName" to currentUserProfile.displayName.ifBlank { "Creator" }.take(60),
                        "followerHandle" to currentUserProfile.handle.ifBlank { "@creator" }.take(32),
                        "publicFollow" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.update(
                targetProfileRef,
                mapOf(
                    "followerCount" to newFollowers,
                    "trendScore" to newTrendScore,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createPost(
        authorProfile: CreatorProfile,
        contentType: ContentType,
        postCategory: PostCategory,
        visibility: String,
        title: String,
        summary: String,
        body: String,
        tags: List<String>,
        coverAccentHex: String,
        mediaLocalUri: String = "",
        musicTrackId: String = "",
        videoStyle: VideoFilterStyle = VideoFilterStyle.CLEAN,
        videoMood: String = "Lo-Fi Chill",
        videoSpeed: Double = 1.0,
        videoDurationSec: Long = 0L,
        kineticSlides: List<String> = emptyList(),
        stickers: List<String> = emptyList(),
        importedFrom: String? = null
    ): Result<String> {
        var path = "posts"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.isNotEmpty()) { "Title cannot be empty" }
            val cleanVisibility = if (visibility == "private") "private" else "public"
            val cleanTags = tags.map { it.removePrefix("#").trim().take(24) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(8)
            val cleanSlides = kineticSlides.map { it.trim().take(240) }
                .filter { it.isNotBlank() }
                .take(6)
            val cleanStickers = stickers.map { it.trim().take(12) }
                .filter { it.isNotBlank() }
                .take(8)

            val docRef = db.collection("posts").document()
            path = docRef.path

            val initialTrendScore = if (cleanVisibility == "public") 25L else 0L
            val payload = mutableMapOf<String, Any?>(
                "authorId" to uid,
                "authorName" to authorProfile.displayName.ifBlank { "Creator" }.take(60),
                "authorHandle" to authorProfile.handle.ifBlank { "@creator" }.take(32),
                "authorAccentHex" to authorProfile.accentHex.ifBlank { "#FF4D3D" }.take(9),
                "contentType" to contentType.name,
                "postCategory" to postCategory.name,
                "visibility" to cleanVisibility,
                "title" to cleanTitle,
                "summary" to summary.trim().take(300),
                "body" to body.trim().take(12000),
                "tags" to cleanTags,
                "importedFrom" to importedFrom?.take(40),
                "coverAccentHex" to coverAccentHex.ifBlank { "#FF4D3D" }.take(9),
                "mediaLocalUri" to mediaLocalUri.take(500),
                "musicTrackId" to musicTrackId.take(40),
                "videoStyle" to videoStyle.name,
                "videoMood" to videoMood.take(40),
                "videoSpeed" to videoSpeed.coerceIn(0.25, 4.0),
                "videoDurationSec" to videoDurationSec.coerceIn(0L, 600L),
                "kineticSlides" to cleanSlides,
                "stickers" to cleanStickers,
                "likeCount" to 0L,
                "helpfulCount" to 0L,
                "commentCount" to 0L,
                "viewCount" to 0L,
                "trendScore" to initialTrendScore,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(docRef, payload)
            if (cleanVisibility == "public") {
                val newPosts = authorProfile.postCount + 1L
                val newScore = authorProfile.trendScore + 15L
                batch.update(
                    db.collection("creator_profiles").document(uid),
                    mapOf(
                        "postCount" to newPosts,
                        "trendScore" to newScore,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishDraft(post: Post, authorProfile: CreatorProfile): Result<Unit> {
        var path = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            check(post.authorId == uid) { "Only the author can publish this draft" }
            val batch = db.batch()
            batch.update(
                db.collection("posts").document(post.id),
                mapOf(
                    "visibility" to "public",
                    "trendScore" to post.trendScore.coerceAtLeast(25L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (post.visibility != "public") {
                batch.update(
                    db.collection("creator_profiles").document(uid),
                    mapOf(
                        "postCount" to (authorProfile.postCount + 1L),
                        "trendScore" to (authorProfile.trendScore + 15L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(post: Post, authorProfile: CreatorProfile): Result<Unit> {
        var path = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            check(post.authorId == uid) { "Only the author can delete this post" }
            val batch = db.batch()
            batch.delete(db.collection("posts").document(post.id))
            if (post.visibility == "public") {
                batch.update(
                    db.collection("creator_profiles").document(uid),
                    mapOf(
                        "postCount" to (authorProfile.postCount - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLikePost(
        post: Post,
        authorProfile: CreatorProfile?,
        currentlyLiked: Boolean
    ): Result<Unit> {
        var path = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("posts").document(post.id)
            val likeRef = postRef.collection("likes").document(uid)
            path = likeRef.path

            val newLikeCount = if (currentlyLiked) {
                (post.likeCount - 1L).coerceAtLeast(0L)
            } else {
                post.likeCount + 1L
            }
            val newPostScore = (
                newLikeCount * 5L +
                    post.helpfulCount * 7L +
                    post.commentCount * 4L +
                    post.viewCount +
                    20L
                ).coerceAtLeast(0L)

            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.update(
                postRef,
                mapOf(
                    "likeCount" to newLikeCount,
                    "trendScore" to newPostScore,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (authorProfile != null) {
                val newAuthorLikes = if (currentlyLiked) {
                    (authorProfile.totalLikes - 1L).coerceAtLeast(0L)
                } else {
                    authorProfile.totalLikes + 1L
                }
                val newAuthorScore = (
                    authorProfile.followerCount * 10L +
                        newAuthorLikes * 3L +
                        authorProfile.helpfulScore * 6L +
                        authorProfile.totalViews +
                        authorProfile.postCount * 5L
                    ).coerceAtLeast(10L)
                batch.update(
                    db.collection("creator_profiles").document(post.authorId),
                    mapOf(
                        "totalLikes" to newAuthorLikes,
                        "trendScore" to newAuthorScore,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHelpfulPost(
        post: Post,
        authorProfile: CreatorProfile?,
        currentlyMarked: Boolean
    ): Result<Unit> {
        var path = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("posts").document(post.id)
            val helpfulRef = postRef.collection("helpful_marks").document(uid)
            path = helpfulRef.path

            val newHelpfulCount = if (currentlyMarked) {
                (post.helpfulCount - 1L).coerceAtLeast(0L)
            } else {
                post.helpfulCount + 1L
            }
            val newPostScore = (
                post.likeCount * 5L +
                    newHelpfulCount * 7L +
                    post.commentCount * 4L +
                    post.viewCount +
                    20L
                ).coerceAtLeast(0L)

            val batch = db.batch()
            if (currentlyMarked) {
                batch.delete(helpfulRef)
            } else {
                batch.set(
                    helpfulRef,
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.update(
                postRef,
                mapOf(
                    "helpfulCount" to newHelpfulCount,
                    "trendScore" to newPostScore,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (authorProfile != null) {
                val newHelpfulScore = if (currentlyMarked) {
                    (authorProfile.helpfulScore - 1L).coerceAtLeast(0L)
                } else {
                    authorProfile.helpfulScore + 1L
                }
                val newAuthorScore = (
                    authorProfile.followerCount * 10L +
                        authorProfile.totalLikes * 3L +
                        newHelpfulScore * 6L +
                        authorProfile.totalViews +
                        authorProfile.postCount * 5L
                    ).coerceAtLeast(10L)
                batch.update(
                    db.collection("creator_profiles").document(post.authorId),
                    mapOf(
                        "helpfulScore" to newHelpfulScore,
                        "trendScore" to newAuthorScore,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordView(post: Post, authorProfile: CreatorProfile?): Result<Unit> {
        val path = "posts/${post.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            val newViews = post.viewCount + 1L
            val newScore = post.likeCount * 5L + post.helpfulCount * 7L + post.commentCount * 4L + newViews + 20L
            batch.update(
                db.collection("posts").document(post.id),
                mapOf(
                    "viewCount" to newViews,
                    "trendScore" to newScore,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (authorProfile != null) {
                batch.update(
                    db.collection("creator_profiles").document(post.authorId),
                    mapOf(
                        "totalViews" to (authorProfile.totalViews + 1L),
                        "trendScore" to (authorProfile.trendScore + 1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        post: Post,
        authorProfile: CreatorProfile,
        text: String
    ): Result<Unit> {
        var path = "posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty" }

            val postRef = db.collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document()
            path = commentRef.path

            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to post.id,
                    "authorId" to uid,
                    "authorName" to authorProfile.displayName.ifBlank { "Creator" }.take(60),
                    "authorHandle" to authorProfile.handle.ifBlank { "@creator" }.take(32),
                    "text" to cleanText,
                    "publicComment" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentCount" to (post.commentCount + 1L),
                    "trendScore" to (post.trendScore + 4L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveImportBatch(
        platform: SocialPlatform,
        importMethod: String,
        summaryTitle: String,
        drafts: List<ParsedImportDraft>
    ): Result<Int> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(drafts.isNotEmpty()) { "No items to import" }
            val bounded = drafts.take(30)
            val jobRef = db.collection("users").document(uid)
                .collection("import_jobs").document()
            path = jobRef.path

            val batch = db.batch()
            batch.set(
                jobRef,
                mapOf(
                    "userId" to uid,
                    "sourcePlatform" to platform.name,
                    "importMethod" to importMethod,
                    "summaryTitle" to summaryTitle.trim().take(140),
                    "itemCount" to bounded.size.toLong(),
                    "publishedCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            val itemsCol = db.collection("users").document(uid).collection("imported_items")
            for (draft in bounded) {
                val itemRef = itemsCol.document()
                batch.set(
                    itemRef,
                    mapOf(
                        "userId" to uid,
                        "jobId" to jobRef.id,
                        "sourcePlatform" to draft.sourcePlatform.name,
                        "title" to draft.title.trim().take(140).ifBlank { "Imported Post" },
                        "body" to draft.body.trim().take(12000),
                        "mediaType" to draft.mediaType.name,
                        "tags" to draft.tags.map { it.take(24) }.take(8),
                        "originalLikes" to draft.originalLikes.coerceAtLeast(0L),
                        "originalDateLabel" to draft.originalDateLabel.take(64),
                        "status" to "STAGED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(bounded.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishImportedItem(
        authorProfile: CreatorProfile,
        item: ImportedItem
    ): Result<String> {
        var path = "users/${item.userId}/imported_items/${item.id}"
        return try {
            val uid = requireUserId()
            check(item.userId == uid) { "Cannot publish another user's imported item" }
            val platform = SocialPlatform.fromRaw(item.sourcePlatform)
            val contentType = ContentType.fromRaw(item.mediaType)
            val postRef = db.collection("posts").document()
            path = postRef.path

            val slides = if (contentType == ContentType.VIDEO) {
                listOf(
                    item.title.take(100),
                    item.body.take(180).ifBlank { "Imported from ${platform.displayName}" }
                )
            } else emptyList()

            val batch = db.batch()
            batch.set(
                postRef,
                mapOf(
                    "authorId" to uid,
                    "authorName" to authorProfile.displayName.ifBlank { "Creator" }.take(60),
                    "authorHandle" to authorProfile.handle.ifBlank { "@creator" }.take(32),
                    "authorAccentHex" to authorProfile.accentHex.ifBlank { "#FF4D3D" }.take(9),
                    "contentType" to contentType.name,
                    "postCategory" to if (contentType == ContentType.VIDEO) PostCategory.STORY.name else PostCategory.IDEA.name,
                    "visibility" to "public",
                    "title" to item.title.take(140),
                    "summary" to item.body.take(240),
                    "body" to item.body.take(12000),
                    "tags" to item.tags.take(8),
                    "importedFrom" to platform.displayName.take(40),
                    "coverAccentHex" to platform.badgeColorHex.take(9),
                    "mediaLocalUri" to "",
                    "musicTrackId" to "",
                    "videoStyle" to if (contentType == ContentType.VIDEO) VideoFilterStyle.NEON_POP.name else VideoFilterStyle.CLEAN.name,
                    "videoMood" to "Imported Reel",
                    "videoSpeed" to 1.0,
                    "videoDurationSec" to if (contentType == ContentType.VIDEO) 15L else 0L,
                    "kineticSlides" to slides,
                    "stickers" to if (contentType == ContentType.VIDEO) listOf("✨", "📲") else emptyList(),
                    "likeCount" to 0L,
                    "helpfulCount" to 0L,
                    "commentCount" to 0L,
                    "viewCount" to 0L,
                    "trendScore" to (25L + (item.originalLikes / 10L).coerceAtMost(50L)),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("users").document(uid).collection("imported_items").document(item.id),
                mapOf(
                    "status" to "PUBLISHED",
                    "publishedPostId" to postRef.id,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("creator_profiles").document(uid),
                mapOf(
                    "postCount" to (authorProfile.postCount + 1L),
                    "trendScore" to (authorProfile.trendScore + 15L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(postRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteImportedItem(itemId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("imported_items").document(itemId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logAndRethrow(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }
}

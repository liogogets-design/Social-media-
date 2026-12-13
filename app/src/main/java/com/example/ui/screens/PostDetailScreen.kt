package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.STUDIO_MUSIC_TRACKS
import com.example.data.model.ContentType
import com.example.data.model.PostCategory
import com.example.data.model.VideoFilterStyle
import com.example.data.remote.UiState
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.EmptyFeedView
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FunVideoPlayer
import com.example.ui.components.LoadingView
import com.example.ui.components.parseHexColor
import com.example.ui.viewmodel.PostDetailViewModel
import com.example.ui.viewmodel.PulseViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostDetailScreen(
    detailViewModel: PostDetailViewModel,
    pulseViewModel: PulseViewModel,
    onBack: () -> Unit,
    onOpenCreatorSpotlight: (String) -> Unit,
    onPlayMusicTrack: (String) -> Unit,
) {
    val postState by detailViewModel.postState.collectAsStateWithLifecycle()
    val commentsState by detailViewModel.commentsState.collectAsStateWithLifecycle()
    val isLikedState by detailViewModel.isLikedState.collectAsStateWithLifecycle()
    val helpfulIds by pulseViewModel.helpfulPostIds.collectAsStateWithLifecycle()
    val commentError by detailViewModel.commentError.collectAsStateWithLifecycle()
    val isSubmitting by detailViewModel.isSubmitting.collectAsStateWithLifecycle()

    var commentDraft by remember { mutableStateOf("") }
    var isVideoPlaying by remember { mutableStateOf(true) }

    val isLiked = (isLikedState as? UiState.Success)?.data ?: false

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PulsePress Reader") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            when (val pState = postState) {
                is UiState.Loading -> LoadingView("Loading post...")
                is UiState.Error -> ErrorBanner(pState.message, Modifier.padding(16.dp))
                is UiState.Success -> {
                    val post = pState.data
                    if (post == null) {
                        EmptyFeedView(
                            title = "Post not found",
                            subtitle = "This post may have been deleted or set to private.",
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        val contentType = ContentType.fromRaw(post.contentType)
                        val accent = parseHexColor(post.coverAccentHex, MaterialTheme.colorScheme.primary)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                                .align(Alignment.TopCenter)
                        ) {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onOpenCreatorSpotlight(post.authorId) },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CreatorAvatar(
                                            displayName = post.authorName,
                                            accentHex = post.authorAccentHex,
                                            size = 46.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = post.authorName,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = post.authorHandle,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { pulseViewModel.toggleLike(post) }) {
                                            Icon(
                                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = "Like post",
                                                tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${post.likeCount}",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        val isHelpful = helpfulIds.contains(post.id)
                                        IconButton(onClick = { pulseViewModel.toggleHelpful(post) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.VolunteerActivism,
                                                contentDescription = "Mark helpful",
                                                tint = if (isHelpful) {
                                                    parseHexColor("#10B981", MaterialTheme.colorScheme.tertiary)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                        Text(
                                            text = "${post.helpfulCount}",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }

                                item {
                                    val cat = PostCategory.fromRaw(post.postCategory)
                                    val catColor = parseHexColor(cat.badgeHex, MaterialTheme.colorScheme.secondary)
                                    val track = STUDIO_MUSIC_TRACKS.firstOrNull { it.id == post.musicTrackId }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = catColor.copy(alpha = 0.18f),
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = cat.label.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = catColor,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                        if (track != null) {
                                            val tColor = parseHexColor(track.accentHex, MaterialTheme.colorScheme.tertiary)
                                            Surface(
                                                color = tColor.copy(alpha = 0.18f),
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable { onPlayMusicTrack(track.id) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.MusicNote,
                                                        contentDescription = null,
                                                        tint = tColor,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "Play ${track.title}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = tColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    Text(
                                        text = post.title,
                                        style = MaterialTheme.typography.displayLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }

                                if (!post.importedFrom.isNullOrBlank()) {
                                    item {
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = "Imported from ${post.importedFrom}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                if (contentType == ContentType.VIDEO) {
                                    item {
                                        FunVideoPlayer(
                                            title = post.title,
                                            mediaLocalUri = post.mediaLocalUri,
                                            videoStyle = VideoFilterStyle.fromRaw(post.videoStyle),
                                            videoMood = post.videoMood,
                                            videoSpeed = post.videoSpeed,
                                            accentHex = post.coverAccentHex,
                                            kineticSlides = post.kineticSlides,
                                            stickers = post.stickers,
                                            isPlaying = isVideoPlaying,
                                            onTogglePlay = { isVideoPlaying = !isVideoPlaying },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(300.dp)
                                        )
                                    }
                                } else if (post.mediaLocalUri.isNotBlank() && File(post.mediaLocalUri).exists()) {
                                    item {
                                        AsyncImage(
                                            model = File(post.mediaLocalUri),
                                            contentDescription = post.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(220.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                        )
                                    }
                                } else {
                                    item {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                    }
                                }

                                if (post.summary.isNotBlank()) {
                                    item {
                                        Text(
                                            text = post.summary,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (post.body.isNotBlank()) {
                                    item {
                                        Text(
                                            text = post.body,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }

                                if (post.tags.isNotEmpty()) {
                                    item {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            post.tags.forEach { tag ->
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    shape = CircleShape
                                                ) {
                                                    Text(
                                                        text = "#$tag",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Comments (${post.commentCount})",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }

                                if (!commentError.isNullOrBlank()) {
                                    item { ErrorBanner(commentError.orEmpty()) }
                                }

                                when (val cState = commentsState) {
                                    is UiState.Loading -> item { LoadingView("Loading comments...") }
                                    is UiState.Error -> item { ErrorBanner(cState.message) }
                                    is UiState.Success -> {
                                        if (cState.data.isEmpty()) {
                                            item {
                                                Text(
                                                    text = "Be the first to react or share a thought.",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        } else {
                                            items(cState.data, key = { it.id }) { comment ->
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                    shape = RoundedCornerShape(16.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(14.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = comment.authorName,
                                                                style = MaterialTheme.typography.titleMedium
                                                            )
                                                            Text(
                                                                text = comment.authorHandle,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                        Text(
                                                            text = comment.text,
                                                            style = MaterialTheme.typography.bodyMedium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Comment Input Bar
                            Surface(
                                tonalElevation = 4.dp,
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = commentDraft,
                                        onValueChange = { commentDraft = it },
                                        placeholder = { Text("Add a comment...") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("comment_input")
                                    )
                                    IconButton(
                                        onClick = {
                                            val text = commentDraft
                                            if (text.isNotBlank()) {
                                                commentDraft = ""
                                                detailViewModel.submitComment(
                                                    post = post,
                                                    authorProfile = pulseViewModel.currentCreatorProfile(),
                                                    text = text
                                                )
                                            }
                                        },
                                        enabled = !isSubmitting && commentDraft.isNotBlank(),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("send_comment_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Send comment",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

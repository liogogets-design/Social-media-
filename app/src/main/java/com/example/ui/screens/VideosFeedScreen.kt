package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ContentType
import com.example.data.remote.UiState
import com.example.ui.components.EmptyFeedView
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingView
import com.example.ui.components.PostCard
import com.example.ui.viewmodel.PulseViewModel

@Composable
fun VideosFeedScreen(
    viewModel: PulseViewModel,
    onOpenPostDetail: (String) -> Unit,
    onOpenCreatorSpotlight: (String) -> Unit,
    onNavigateToCreateVideo: () -> Unit,
    onPlayMusicTrack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val postsState by viewModel.publicPosts.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val helpfulIds by viewModel.helpfulPostIds.collectAsStateWithLifecycle()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_video_studio_bg),
                        contentDescription = "Fun Video Studio banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xE60E1015), Color(0x880E1015))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "FUN VIDEOS & REELS",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "Watch, remix & drop kinetic clips",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                        Button(
                            onClick = onNavigateToCreateVideo,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            modifier = Modifier.testTag("make_video_cta")
                        ) {
                            Icon(Icons.Rounded.VideoCall, contentDescription = null)
                            Text(
                                text = " Make Video",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            when (val state = postsState) {
                is UiState.Loading -> item { LoadingView("Loading fun videos...") }
                is UiState.Error -> item { ErrorBanner(state.message) }
                is UiState.Success -> {
                    val videos = state.data.filter {
                        ContentType.fromRaw(it.contentType) == ContentType.VIDEO
                    }
                    if (videos.isEmpty()) {
                        item {
                            EmptyFeedView(
                                title = "No fun videos yet",
                                subtitle = "Record a clip, pick a video from your device, or craft an animated Kinetic Story Reel in the Fun Video Studio!",
                                actionLabel = "Open Fun Video Studio",
                                onAction = onNavigateToCreateVideo
                            )
                        }
                    } else {
                        items(videos, key = { it.id }) { videoPost ->
                            PostCard(
                                post = videoPost,
                                isLiked = likedIds.contains(videoPost.id),
                                isHelpful = helpfulIds.contains(videoPost.id),
                                onPostClick = { onOpenPostDetail(videoPost.id) },
                                onAuthorClick = { onOpenCreatorSpotlight(videoPost.authorId) },
                                onLikeClick = { viewModel.toggleLike(videoPost) },
                                onHelpfulClick = { viewModel.toggleHelpful(videoPost) },
                                onPlayMusicTrack = onPlayMusicTrack,
                                onVideoPlayed = { viewModel.recordVideoView(videoPost) }
                            )
                        }
                    }
                }
            }
        }
    }
}

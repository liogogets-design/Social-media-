package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ContentType
import com.example.data.remote.UiState
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.EmptyFeedView
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingView
import com.example.ui.components.PostCard
import com.example.ui.components.TrendRankBadge
import com.example.ui.components.parseHexColor
import com.example.ui.viewmodel.CreatorSpotlightViewModel
import com.example.ui.viewmodel.PulseViewModel

private enum class SpotlightTab(val label: String) {
    ALL_CONTENT("Content"),
    FUN_VIDEOS("Fun Videos"),
    FOLLOWERS("Followers")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorSpotlightScreen(
    spotlightViewModel: CreatorSpotlightViewModel,
    pulseViewModel: PulseViewModel,
    creatorId: String,
    onBack: () -> Unit,
    onOpenPostDetail: (String) -> Unit,
    onOpenCreatorSpotlight: (String) -> Unit,
    onPlayMusicTrack: (String) -> Unit,
) {
    val profileState by spotlightViewModel.creatorProfile.collectAsStateWithLifecycle()
    val postsState by spotlightViewModel.creatorPosts.collectAsStateWithLifecycle()
    val followersState by spotlightViewModel.creatorFollowers.collectAsStateWithLifecycle()
    val allCreatorsState by pulseViewModel.creatorProfiles.collectAsStateWithLifecycle()
    val followingState by pulseViewModel.following.collectAsStateWithLifecycle()
    val friendsState by pulseViewModel.friends.collectAsStateWithLifecycle()
    val likedIds by pulseViewModel.likedPostIds.collectAsStateWithLifecycle()
    val helpfulIds by pulseViewModel.helpfulPostIds.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(SpotlightTab.ALL_CONTENT) }

    val followingIds = (followingState as? UiState.Success)?.data
        ?.map { it.creatorId }?.toSet() ?: emptySet()
    val friendIds = (friendsState as? UiState.Success)?.data
        ?.map { it.friendId }?.toSet() ?: emptySet()
    val isFollowing = followingIds.contains(creatorId)
    val isFriend = friendIds.contains(creatorId)
    val isSelf = creatorId == pulseViewModel.currentUserId

    val rank = remember(allCreatorsState, creatorId) {
        val list = (allCreatorsState as? UiState.Success)?.data.orEmpty()
        val idx = list.indexOfFirst { it.ownerId == creatorId }
        if (idx >= 0) idx + 1 else 1
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Top Trend Channel") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("spotlight_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        val fallbackAccent = MaterialTheme.colorScheme.primary
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (val prof = profileState) {
                    is UiState.Loading -> item { LoadingView("Loading creator channel...") }
                    is UiState.Error -> item { ErrorBanner(prof.message) }
                    is UiState.Success -> {
                        val creator = prof.data
                        if (creator == null) {
                            item {
                                EmptyFeedView(
                                    title = "Creator channel unavailable",
                                    subtitle = "This creator profile could not be found."
                                )
                            }
                        } else {
                            val accent = parseHexColor(creator.accentHex, fallbackAccent)
                            item {
                                Surface(
                                    shape = RoundedCornerShape(26.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(92.dp)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(accent, accent.copy(alpha = 0.45f))
                                                    )
                                                )
                                                .padding(16.dp)
                                        ) {
                                            TrendRankBadge(
                                                rank = rank,
                                                modifier = Modifier.align(Alignment.TopEnd)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    CreatorAvatar(
                                                        displayName = creator.displayName,
                                                        accentHex = creator.accentHex,
                                                        size = 56.dp
                                                    )
                                                    Column {
                                                        Text(
                                                            text = creator.displayName,
                                                            style = MaterialTheme.typography.headlineMedium
                                                        )
                                                        Text(
                                                            text = "${creator.handle} • ${creator.specialty}",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                if (!isSelf) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        IconButton(
                                                            onClick = { pulseViewModel.toggleFriend(creator, isFriend) },
                                                            modifier = Modifier.testTag("spotlight_friend_button")
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isFriend) Icons.Rounded.Group else Icons.Rounded.PersonAdd,
                                                                contentDescription = if (isFriend) "Remove friend" else "Add friend",
                                                                tint = if (isFriend) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                        if (isFollowing) {
                                                            OutlinedButton(
                                                                onClick = { pulseViewModel.toggleFollow(creator, true) },
                                                                shape = RoundedCornerShape(14.dp),
                                                                modifier = Modifier.testTag("spotlight_follow_button")
                                                            ) {
                                                                Text("Following")
                                                            }
                                                        } else {
                                                            Button(
                                                                onClick = { pulseViewModel.toggleFollow(creator, false) },
                                                                shape = RoundedCornerShape(14.dp),
                                                                modifier = Modifier.testTag("spotlight_follow_button")
                                                            ) {
                                                                Text("Follow")
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            if (creator.bio.isNotBlank()) {
                                                Text(
                                                    text = creator.bio,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                MetricBox("Followers", "${creator.followerCount}", Modifier.weight(1f))
                                                MetricBox("Posts", "${creator.postCount}", Modifier.weight(1f))
                                                MetricBox("Helpful", "${creator.helpfulScore}", Modifier.weight(1f))
                                                MetricBox("Trend", "${creator.trendScore}", Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }

                            // Dedicated Tabs for Creator's Content & Followers
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SpotlightTab.entries.forEach { tab ->
                                        val selected = selectedTab == tab
                                        Surface(
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainer
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { selectedTab = tab }
                                                .testTag("spotlight_tab_${tab.name.lowercase()}")
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 11.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (selectedTab == SpotlightTab.FOLLOWERS) {
                                when (val fState = followersState) {
                                    is UiState.Loading -> item { LoadingView("Loading followers...") }
                                    is UiState.Error -> item { ErrorBanner(fState.message) }
                                    is UiState.Success -> {
                                        if (fState.data.isEmpty()) {
                                            item {
                                                EmptyFeedView(
                                                    title = "No followers yet",
                                                    subtitle = "Followers of ${creator.displayName} appear here in their dedicated followers feed."
                                                )
                                            }
                                        } else {
                                            items(fState.data, key = { it.followerId }) { follower ->
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                    shape = RoundedCornerShape(18.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(18.dp))
                                                        .clickable { onOpenCreatorSpotlight(follower.followerId) }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(14.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        CreatorAvatar(
                                                            displayName = follower.followerName,
                                                            accentHex = creator.accentHex,
                                                            size = 42.dp
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = follower.followerName,
                                                                style = MaterialTheme.typography.titleMedium
                                                            )
                                                            Text(
                                                                text = follower.followerHandle,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                        Text(
                                                            text = "FOLLOWER",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                when (val pState = postsState) {
                                    is UiState.Loading -> item { LoadingView("Loading creator posts...") }
                                    is UiState.Error -> item { ErrorBanner(pState.message) }
                                    is UiState.Success -> {
                                        val list = if (selectedTab == SpotlightTab.FUN_VIDEOS) {
                                            pState.data.filter {
                                                ContentType.fromRaw(it.contentType) == ContentType.VIDEO
                                            }
                                        } else {
                                            pState.data
                                        }
                                        if (list.isEmpty()) {
                                            item {
                                                EmptyFeedView(
                                                    title = "No posts in this feed yet",
                                                    subtitle = "${creator.displayName}'s published blogs and fun videos will appear here."
                                                )
                                            }
                                        } else {
                                            items(list, key = { it.id }) { post ->
                                                PostCard(
                                                    post = post,
                                                    isLiked = likedIds.contains(post.id),
                                                    isHelpful = helpfulIds.contains(post.id),
                                                    onPostClick = { onOpenPostDetail(post.id) },
                                                    onAuthorClick = {},
                                                    onLikeClick = { pulseViewModel.toggleLike(post) },
                                                    onHelpfulClick = { pulseViewModel.toggleHelpful(post) },
                                                    onPlayMusicTrack = onPlayMusicTrack,
                                                    onVideoPlayed = { pulseViewModel.recordVideoView(post) }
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
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

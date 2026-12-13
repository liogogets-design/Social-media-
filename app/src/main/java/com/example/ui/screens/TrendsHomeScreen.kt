package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ContentType
import com.example.data.model.CreatorProfile
import com.example.data.model.PostCategory
import com.example.data.remote.UiState
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.EmptyFeedView
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingView
import com.example.ui.components.PostCard
import com.example.ui.components.TrendRankBadge
import com.example.ui.components.parseHexColor
import com.example.ui.viewmodel.FeedFormatFilter
import com.example.ui.viewmodel.HomeFeedTab
import com.example.ui.viewmodel.PulseViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrendsHomeScreen(
    viewModel: PulseViewModel,
    onOpenCreatorSpotlight: (String) -> Unit,
    onOpenPostDetail: (String) -> Unit,
    onNavigateToCreate: () -> Unit,
    onNavigateToImport: () -> Unit,
    onOpenProfile: () -> Unit,
    onPlayMusicTrack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val creatorsState by viewModel.creatorProfiles.collectAsStateWithLifecycle()
    val postsState by viewModel.publicPosts.collectAsStateWithLifecycle()
    val followingState by viewModel.following.collectAsStateWithLifecycle()
    val friendsState by viewModel.friends.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val helpfulIds by viewModel.helpfulPostIds.collectAsStateWithLifecycle()
    val activeTab by viewModel.homeFeedTab.collectAsStateWithLifecycle()
    val formatFilter by viewModel.formatFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    var friendHandleInput by remember { mutableStateOf("") }

    val followingIds = (followingState as? UiState.Success)?.data
        ?.map { it.creatorId }?.toSet() ?: emptySet()
    val friendList = (friendsState as? UiState.Success)?.data.orEmpty()
    val friendIds = friendList.map { it.friendId }.toSet()
    val creators = (creatorsState as? UiState.Success)?.data.orEmpty()
    val me = creators.firstOrNull { it.ownerId == viewModel.currentUserId }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.tagline_editorial),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_profile_button")
                    ) {
                        CreatorAvatar(
                            displayName = me?.displayName ?: "You",
                            accentHex = me?.accentHex ?: "#FF4D3D",
                            size = 42.dp
                        )
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_trends),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xDA0A1512),
                                        Color(0x520A1512)
                                    )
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "LATEST IDEAS • PEOPLE HELPING PEOPLE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Scroll friends' updates, share helpful ideas & ride Top Trends",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onNavigateToCreate,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("hero_create_button")
                        ) {
                            Text("Share Idea", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Trending Voices & Helpers",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${creators.size} active",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    when (val state = creatorsState) {
                        is UiState.Loading -> LoadingView("Loading Top Trends...")
                        is UiState.Error -> ErrorBanner(state.message)
                        is UiState.Success -> {
                            if (state.data.isEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Share an idea, offer help, or post a fun video to claim #1 Top Trend!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            } else {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    itemsIndexed(
                                        items = state.data.take(12),
                                        key = { _, item -> item.ownerId }
                                    ) { index, creator ->
                                        val isSelf = creator.ownerId == viewModel.currentUserId
                                        val isFollowed = followingIds.contains(creator.ownerId)
                                        val isFriend = friendIds.contains(creator.ownerId)
                                        TopTrendCreatorCard(
                                            rank = index + 1,
                                            creator = creator,
                                            isSelf = isSelf,
                                            isFollowing = isFollowed,
                                            isFriend = isFriend,
                                            onOpenChannel = { onOpenCreatorSpotlight(creator.ownerId) },
                                            onToggleFollow = {
                                                viewModel.toggleFollow(creator, isFollowed)
                                            },
                                            onToggleFriend = {
                                                viewModel.toggleFriend(creator, isFriend)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        placeholder = { Text("Search trends, friends, help offers, #tags") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_feed_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HomeFeedTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Surface(
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { viewModel.setHomeFeedTab(tab) }
                                    .testTag("home_tab_${tab.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when (tab) {
                                            HomeFeedTab.FRIENDS -> "Friends (${friendIds.size})"
                                            else -> tab.label
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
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

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(FeedFormatFilter.entries) { filter ->
                            FilterChip(
                                selected = formatFilter == filter,
                                onClick = { viewModel.setFormatFilter(filter) },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (activeTab == HomeFeedTab.FRIENDS) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(22.dp),
                        tonalElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = "Your Friends Circle",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = friendHandleInput,
                                    onValueChange = { friendHandleInput = it },
                                    placeholder = { Text("Add friend by @handle or name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_friend_handle_input")
                                )
                                Button(
                                    onClick = {
                                        viewModel.addFriendByHandle(friendHandleInput)
                                        friendHandleInput = ""
                                    },
                                    enabled = friendHandleInput.isNotBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("add_friend_submit_button")
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                                    Text(" Add")
                                }
                            }

                            if (friendList.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    friendList.forEach { friend ->
                                        val friendColor = parseHexColor(friend.accentHex, MaterialTheme.colorScheme.tertiary)
                                        Surface(
                                            color = friendColor.copy(alpha = 0.16f),
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { onOpenCreatorSpotlight(friend.friendId) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = friend.friendName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = friendColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = friend.friendHandle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val suggested = creators.filter {
                                it.ownerId != viewModel.currentUserId && !friendIds.contains(it.ownerId)
                            }.take(4)
                            if (suggested.isNotEmpty()) {
                                Text(
                                    text = "Quick add active creators to Friends:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    suggested.forEach { candidate ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { viewModel.toggleFriend(candidate, false) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.PersonAdd,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(candidate.displayName) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (activeTab == HomeFeedTab.HELPING_HANDS) {
                item {
                    Surface(
                        color = parseHexColor("#10B981", MaterialTheme.colorScheme.tertiary).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolunteerActivism,
                                contentDescription = null,
                                tint = parseHexColor("#10B981", MaterialTheme.colorScheme.tertiary),
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "People Helping People Hub",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Fresh ideas, community tips, and open help requests. Tap the heart-hand icon on helpful posts to boost creators!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            when (val state = postsState) {
                is UiState.Loading -> {
                    item { LoadingView("Loading feed...") }
                }
                is UiState.Error -> {
                    item { ErrorBanner(state.message) }
                }
                is UiState.Success -> {
                    val query = searchQuery.trim().lowercase()
                    val filtered = state.data.filter { post ->
                        val cat = PostCategory.fromRaw(post.postCategory)
                        val matchesTab = when (activeTab) {
                            HomeFeedTab.TOP_TRENDS -> true
                            HomeFeedTab.FRIENDS ->
                                friendIds.contains(post.authorId) ||
                                    followingIds.contains(post.authorId) ||
                                    post.authorId == viewModel.currentUserId
                            HomeFeedTab.HELPING_HANDS ->
                                cat == PostCategory.HELP_OFFER ||
                                    cat == PostCategory.HELP_REQUEST ||
                                    cat == PostCategory.IDEA
                        }

                        val matchesFormat = when (formatFilter) {
                            FeedFormatFilter.ALL -> true
                            FeedFormatFilter.IDEAS -> cat == PostCategory.IDEA
                            FeedFormatFilter.HELP -> cat == PostCategory.HELP_OFFER || cat == PostCategory.HELP_REQUEST
                            FeedFormatFilter.BLOGS -> ContentType.fromRaw(post.contentType) == ContentType.BLOG
                            FeedFormatFilter.VIDEOS -> ContentType.fromRaw(post.contentType) == ContentType.VIDEO
                            FeedFormatFilter.IMPORTED -> !post.importedFrom.isNullOrBlank()
                        }

                        val matchesQuery = query.isEmpty() ||
                            post.title.lowercase().contains(query) ||
                            post.summary.lowercase().contains(query) ||
                            post.authorName.lowercase().contains(query) ||
                            post.tags.any { it.lowercase().contains(query) }

                        matchesTab && matchesFormat && matchesQuery
                    }

                    if (filtered.isEmpty()) {
                        item {
                            when (activeTab) {
                                HomeFeedTab.FRIENDS -> EmptyFeedView(
                                    title = "No friend posts yet",
                                    subtitle = "Add friends above by @handle or tap + Friend on any trending creator to see their blogs and fun videos here.",
                                    actionLabel = "Create Post",
                                    onAction = onNavigateToCreate
                                )
                                HomeFeedTab.HELPING_HANDS -> EmptyFeedView(
                                    title = "Start the helping wave",
                                    subtitle = "Post an Offering Help tip, ask the community a question, or share a fresh idea.",
                                    actionLabel = "Share Idea or Help",
                                    onAction = onNavigateToCreate
                                )
                                HomeFeedTab.TOP_TRENDS -> EmptyFeedView(
                                    title = "Ready for the first Top Trend",
                                    subtitle = "Write a blog, craft a fun video with music, or import your posts from Instagram, TikTok, X, YouTube, or Medium.",
                                    actionLabel = "Import Social Data",
                                    onAction = onNavigateToImport
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { post ->
                            PostCard(
                                post = post,
                                isLiked = likedIds.contains(post.id),
                                isHelpful = helpfulIds.contains(post.id),
                                onPostClick = { onOpenPostDetail(post.id) },
                                onAuthorClick = { onOpenCreatorSpotlight(post.authorId) },
                                onLikeClick = { viewModel.toggleLike(post) },
                                onHelpfulClick = { viewModel.toggleHelpful(post) },
                                onPlayMusicTrack = onPlayMusicTrack,
                                onVideoPlayed = { viewModel.recordVideoView(post) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopTrendCreatorCard(
    rank: Int,
    creator: CreatorProfile,
    isSelf: Boolean,
    isFollowing: Boolean,
    isFriend: Boolean,
    onOpenChannel: () -> Unit,
    onToggleFollow: () -> Unit,
    onToggleFriend: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 3.dp,
        modifier = Modifier
            .width(230.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable { onOpenChannel() }
            .testTag("trend_creator_card_${creator.ownerId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrendRankBadge(rank = rank)
                Text(
                    text = "${creator.trendScore} pts • ${creator.helpfulScore} help",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CreatorAvatar(
                    displayName = creator.displayName,
                    accentHex = creator.accentHex,
                    size = 44.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = creator.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = creator.handle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = "${creator.followerCount} followers • ${creator.postCount} posts",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isSelf) {
                    if (isFollowing) {
                        OutlinedButton(
                            onClick = onToggleFollow,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Following", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    } else {
                        Button(
                            onClick = onToggleFollow,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Follow", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }

                    IconButton(
                        onClick = onToggleFriend,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isFriend) MaterialTheme.colorScheme.tertiaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .testTag("toggle_friend_${creator.ownerId}")
                    ) {
                        Icon(
                            imageVector = if (isFriend) Icons.Rounded.Group else Icons.Rounded.PersonAdd,
                            contentDescription = if (isFriend) "Remove friend" else "Add friend",
                            tint = if (isFriend) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onOpenChannel,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("My Channel", style = MaterialTheme.typography.labelLarge)
                    }
                }

                IconButton(
                    onClick = onOpenChannel,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open ${creator.displayName} dedicated feed",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

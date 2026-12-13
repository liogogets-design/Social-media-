package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ContentType
import com.example.data.remote.UiState
import com.example.ui.auth.signOutUser
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.EmptyFeedView
import com.example.ui.components.LoadingView
import com.example.ui.components.parseHexColor
import com.example.ui.viewmodel.PulseViewModel

private val PROFILE_COLORS = listOf("#FF4D3D", "#FFB800", "#00D2FF", "#10B981", "#E1306C")

private enum class ProfileTab(val label: String) {
    PUBLISHED("Published"),
    DRAFTS("Drafts"),
    FRIENDS("Friends"),
    FOLLOWING("Following")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: PulseViewModel,
    onBack: () -> Unit,
    onOpenPostDetail: (String) -> Unit,
    onOpenCreatorSpotlight: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val creatorsState by viewModel.creatorProfiles.collectAsStateWithLifecycle()
    val myPostsState by viewModel.myPosts.collectAsStateWithLifecycle()
    val followingState by viewModel.following.collectAsStateWithLifecycle()
    val friendsState by viewModel.friends.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val myProfile = (creatorsState as? UiState.Success)?.data
        ?.firstOrNull { it.ownerId == viewModel.currentUserId }

    var displayName by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("") }
    var accentHex by remember { mutableStateOf("#FF4D3D") }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(myProfile) {
        if (myProfile != null && !initialized) {
            displayName = myProfile.displayName
            handle = myProfile.handle
            bio = myProfile.bio
            specialty = myProfile.specialty
            accentHex = myProfile.accentHex
            initialized = true
        }
    }

    var selectedTab by remember { mutableStateOf(ProfileTab.PUBLISHED) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Creator Profile & Drafts") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { signOutUser(credentialManager, scope) },
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign out"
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
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CreatorAvatar(
                                    displayName = displayName.ifBlank { "You" },
                                    accentHex = accentHex,
                                    size = 54.dp
                                )
                                Column {
                                    Text(
                                        text = displayName.ifBlank { "Creator" },
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = "${myProfile?.followerCount ?: 0} followers • ${myProfile?.helpfulScore ?: 0} helpful • ${myProfile?.trendScore ?: 10} trend pts",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("Display Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = handle,
                                onValueChange = { handle = it },
                                label = { Text("Handle") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = specialty,
                                onValueChange = { specialty = it },
                                label = { Text("Channel Niche (e.g. Tech & Comedy Reels)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it },
                                label = { Text("Creator Bio") },
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Theme:", style = MaterialTheme.typography.labelLarge)
                                PROFILE_COLORS.forEach { hex ->
                                    val selected = accentHex == hex
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(hex, Color.Red))
                                            .then(
                                                if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                                else Modifier
                                            )
                                            .clickable { accentHex = hex }
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    viewModel.updateProfile(displayName, handle, bio, specialty, accentHex)
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("save_profile_button")
                            ) {
                                Text("Save Profile Changes")
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedTab = tab }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedTab == ProfileTab.FRIENDS) {
                    when (val frState = friendsState) {
                        is UiState.Loading -> item { LoadingView("Loading friends...") }
                        is UiState.Error -> {}
                        is UiState.Success -> {
                            if (frState.data.isEmpty()) {
                                item {
                                    EmptyFeedView(
                                        title = "No friends added yet",
                                        subtitle = "Open the Friends tab on the Home feed to add friends by @handle or from trending creators."
                                    )
                                }
                            } else {
                                items(frState.data, key = { it.friendId }) { ref ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onOpenCreatorSpotlight(ref.friendId) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            CreatorAvatar(
                                                displayName = ref.friendName,
                                                accentHex = ref.accentHex,
                                                size = 40.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(ref.friendName, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    ref.friendHandle,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "FRIEND",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (selectedTab == ProfileTab.FOLLOWING) {
                    when (val fState = followingState) {
                        is UiState.Loading -> item { LoadingView("Loading following...") }
                        is UiState.Error -> {}
                        is UiState.Success -> {
                            if (fState.data.isEmpty()) {
                                item {
                                    EmptyFeedView(
                                        title = "Not following anyone yet",
                                        subtitle = "Explore Top Trends on the Home page to follow creators."
                                    )
                                }
                            } else {
                                items(fState.data, key = { it.creatorId }) { ref ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onOpenCreatorSpotlight(ref.creatorId) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            CreatorAvatar(
                                                displayName = ref.creatorName,
                                                accentHex = "#FF4D3D",
                                                size = 40.dp
                                            )
                                            Column {
                                                Text(ref.creatorName, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    ref.creatorHandle,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    when (val mState = myPostsState) {
                        is UiState.Loading -> item { LoadingView("Loading your posts...") }
                        is UiState.Error -> {}
                        is UiState.Success -> {
                            val filtered = mState.data.filter {
                                if (selectedTab == ProfileTab.PUBLISHED) it.visibility == "public"
                                else it.visibility == "private"
                            }
                            if (filtered.isEmpty()) {
                                item {
                                    EmptyFeedView(
                                        title = if (selectedTab == ProfileTab.PUBLISHED) "No published posts yet" else "No private drafts",
                                        subtitle = "Create a blog or fun video from the Studio tab."
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { post ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable { onOpenPostDetail(post.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = ContentType.fromRaw(post.contentType).label.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = post.title,
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                Text(
                                                    text = "${post.likeCount} likes • ${post.commentCount} comments",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row {
                                                if (post.visibility == "private" && myProfile != null) {
                                                    OutlinedButton(
                                                        onClick = { viewModel.publishDraft(post) },
                                                        shape = RoundedCornerShape(12.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Publish, null, Modifier.size(16.dp))
                                                        Text(" Publish")
                                                    }
                                                }
                                                if (myProfile != null) {
                                                    IconButton(onClick = { viewModel.deletePost(post) }) {
                                                        Icon(
                                                            Icons.Rounded.DeleteOutline,
                                                            contentDescription = "Delete post"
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
    }
}

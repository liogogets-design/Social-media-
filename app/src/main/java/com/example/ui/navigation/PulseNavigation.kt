package com.example.ui.navigation

import android.app.Application
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.audio.PulseMusicPlayer
import com.example.data.importer.SocialDataImporter
import com.example.data.repository.PulseRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.components.MiniMusicPlayerBar
import com.example.ui.components.MusicLibraryBottomSheet
import com.example.ui.screens.CreateStudioScreen
import com.example.ui.screens.CreatorSpotlightScreen
import com.example.ui.screens.ImportHubScreen
import com.example.ui.screens.PostDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TrendsHomeScreen
import com.example.ui.screens.VideosFeedScreen
import com.example.ui.viewmodel.CreatorSpotlightViewModel
import com.example.ui.viewmodel.PostDetailViewModel
import com.example.ui.viewmodel.PulseViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.Serializable

@Serializable
data object TrendsRoute

@Serializable
data object VideosRoute

@Serializable
data class CreateRoute(val initialVideo: Boolean = false)

@Serializable
data object ImportRoute

@Serializable
data object ProfileRoute

@Serializable
data class CreatorSpotlightRoute(val creatorId: String)

@Serializable
data class PostDetailRoute(val postId: String)

private data class TopLevelNavItem(
    val route: Any,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
)

private val TOP_LEVEL_ITEMS = listOf(
    TopLevelNavItem(TrendsRoute, R.string.nav_top_trends, Icons.Rounded.LocalFireDepartment, "nav_trends"),
    TopLevelNavItem(VideosRoute, R.string.nav_videos, Icons.Rounded.PlayCircle, "nav_videos"),
    TopLevelNavItem(CreateRoute(false), R.string.nav_create, Icons.Rounded.AddCircle, "nav_create"),
    TopLevelNavItem(ImportRoute, R.string.nav_import, Icons.Rounded.CloudDownload, "nav_import"),
)

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedPulseShell(user = user)
        }
    }
}

@Composable
private fun AuthenticatedPulseShell(user: FirebaseUser) {
    val context = LocalContext.current
    val musicPlayer = remember(user.uid) { PulseMusicPlayer(context) }
    DisposableEffect(musicPlayer) {
        onDispose { musicPlayer.release() }
    }

    var showMusicLibrary by remember { mutableStateOf(false) }

    val pulseViewModel: PulseViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) as Application
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                PulseViewModel(
                    repository = PulseRepository(db),
                    importer = SocialDataImporter(),
                    currentUserId = user.uid
                )
            }
        }
    )

    LaunchedEffect(user.uid) {
        pulseViewModel.bootstrapUser(user)
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val feedback by pulseViewModel.feedbackMessage.collectAsStateWithLifecycle()

    LaunchedEffect(feedback) {
        val msg = feedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            pulseViewModel.clearFeedback()
        }
    }

    val showTopLevelNav = currentDestination?.let { dest ->
        dest.hasRoute<TrendsRoute>() ||
            dest.hasRoute<VideosRoute>() ||
            dest.hasRoute<CreateRoute>() ||
            dest.hasRoute<ImportRoute>()
    } ?: true

    val onPlayMusicTrack: (String) -> Unit = { trackId ->
        musicPlayer.selectAndPlayTrack(trackId)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    Column {
                        MiniMusicPlayerBar(
                            musicPlayer = musicPlayer,
                            onOpenLibrary = { showMusicLibrary = true }
                        )
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            TOP_LEVEL_ITEMS.forEach { item ->
                                val selected = when (item.route) {
                                    is TrendsRoute -> currentDestination?.hasRoute<TrendsRoute>() == true
                                    is VideosRoute -> currentDestination?.hasRoute<VideosRoute>() == true
                                    is CreateRoute -> currentDestination?.hasRoute<CreateRoute>() == true
                                    is ImportRoute -> currentDestination?.hasRoute<ImportRoute>() == true
                                    else -> false
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(item.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TOP_LEVEL_ITEMS.forEach { item ->
                            val selected = when (item.route) {
                                is TrendsRoute -> currentDestination?.hasRoute<TrendsRoute>() == true
                                is VideosRoute -> currentDestination?.hasRoute<VideosRoute>() == true
                                is CreateRoute -> currentDestination?.hasRoute<CreateRoute>() == true
                                is ImportRoute -> currentDestination?.hasRoute<ImportRoute>() == true
                                else -> false
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = TrendsRoute,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable<TrendsRoute> {
                            TrendsHomeScreen(
                                viewModel = pulseViewModel,
                                onOpenCreatorSpotlight = { creatorId ->
                                    navController.navigate(CreatorSpotlightRoute(creatorId))
                                },
                                onOpenPostDetail = { postId ->
                                    navController.navigate(PostDetailRoute(postId))
                                },
                                onNavigateToCreate = {
                                    navController.navigate(CreateRoute(initialVideo = false))
                                },
                                onNavigateToImport = {
                                    navController.navigate(ImportRoute)
                                },
                                onOpenProfile = {
                                    navController.navigate(ProfileRoute)
                                },
                                onPlayMusicTrack = onPlayMusicTrack
                            )
                        }

                        composable<VideosRoute> {
                            VideosFeedScreen(
                                viewModel = pulseViewModel,
                                onOpenPostDetail = { postId ->
                                    navController.navigate(PostDetailRoute(postId))
                                },
                                onOpenCreatorSpotlight = { creatorId ->
                                    navController.navigate(CreatorSpotlightRoute(creatorId))
                                },
                                onNavigateToCreateVideo = {
                                    navController.navigate(CreateRoute(initialVideo = true))
                                },
                                onPlayMusicTrack = onPlayMusicTrack
                            )
                        }

                        composable<CreateRoute> { entry ->
                            val args = entry.toRoute<CreateRoute>()
                            CreateStudioScreen(
                                viewModel = pulseViewModel,
                                initialVideoMode = args.initialVideo,
                                onPublished = {
                                    navController.navigate(TrendsRoute) {
                                        popUpTo(TrendsRoute) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                },
                                onPreviewMusicTrack = onPlayMusicTrack
                            )
                        }

                        composable<ImportRoute> {
                            ImportHubScreen(
                                viewModel = pulseViewModel,
                                onOpenPostDetail = { postId ->
                                    navController.navigate(PostDetailRoute(postId))
                                }
                            )
                        }

                        composable<ProfileRoute> {
                            ProfileScreen(
                                viewModel = pulseViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenPostDetail = { postId ->
                                    navController.navigate(PostDetailRoute(postId))
                                },
                                onOpenCreatorSpotlight = { creatorId ->
                                    navController.navigate(CreatorSpotlightRoute(creatorId))
                                }
                            )
                        }

                        composable<CreatorSpotlightRoute> { entry ->
                            val args = entry.toRoute<CreatorSpotlightRoute>()
                            val spotlightVm: CreatorSpotlightViewModel = viewModel(
                                key = "${user.uid}_${args.creatorId}",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY]) as Application
                                        val dbId = app.getString(R.string.firestore_database_id)
                                        val db = FirebaseFirestore.getInstance(dbId)
                                        CreatorSpotlightViewModel(
                                            repository = PulseRepository(db),
                                            creatorId = args.creatorId
                                        )
                                    }
                                }
                            )
                            CreatorSpotlightScreen(
                                spotlightViewModel = spotlightVm,
                                pulseViewModel = pulseViewModel,
                                creatorId = args.creatorId,
                                onBack = { navController.popBackStack() },
                                onOpenPostDetail = { postId ->
                                    navController.navigate(PostDetailRoute(postId))
                                },
                                onOpenCreatorSpotlight = { nextCreatorId ->
                                    if (nextCreatorId != args.creatorId) {
                                        navController.navigate(CreatorSpotlightRoute(nextCreatorId))
                                    }
                                },
                                onPlayMusicTrack = onPlayMusicTrack
                            )
                        }

                        composable<PostDetailRoute> { entry ->
                            val args = entry.toRoute<PostDetailRoute>()
                            val detailVm: PostDetailViewModel = viewModel(
                                key = "${user.uid}_${args.postId}",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY]) as Application
                                        val dbId = app.getString(R.string.firestore_database_id)
                                        val db = FirebaseFirestore.getInstance(dbId)
                                        PostDetailViewModel(
                                            repository = PulseRepository(db),
                                            postId = args.postId,
                                            currentUserId = user.uid
                                        )
                                    }
                                }
                            )
                            PostDetailScreen(
                                detailViewModel = detailVm,
                                pulseViewModel = pulseViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenCreatorSpotlight = { creatorId ->
                                    navController.navigate(CreatorSpotlightRoute(creatorId))
                                },
                                onPlayMusicTrack = onPlayMusicTrack
                            )
                        }
                    }

                    if (useRail || !showTopLevelNav) {
                        MiniMusicPlayerBar(
                            musicPlayer = musicPlayer,
                            onOpenLibrary = { showMusicLibrary = true }
                        )
                    }
                }
            }
        }
    }

    if (showMusicLibrary) {
        MusicLibraryBottomSheet(
            musicPlayer = musicPlayer,
            onDismiss = { showMusicLibrary = false }
        )
    }
}

package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.audio.STUDIO_MUSIC_TRACKS
import com.example.data.model.ContentType
import com.example.data.model.PostCategory
import com.example.data.model.VideoFilterStyle
import com.example.ui.components.FunVideoPlayer
import com.example.ui.components.parseHexColor
import com.example.ui.viewmodel.PulseViewModel
import com.example.util.MediaFileHelper
import java.io.File

private val ACCENT_SWATCHES = listOf("#FF4D3D", "#FFB800", "#00D2FF", "#10B981", "#E1306C")
private val VIDEO_MOODS = listOf("Lo-Fi Chill", "Synth Pop", "Comedy Beat", "Hype Trap")
private val VIDEO_SPEEDS = listOf(0.5, 1.0, 1.5, 2.0)
private val STICKER_OPTIONS = listOf("🔥", "😂", "✨", "🎬", "🚀", "💥", "⚡", "🎉")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateStudioScreen(
    viewModel: PulseViewModel,
    initialVideoMode: Boolean = false,
    onPublished: () -> Unit,
    onPreviewMusicTrack: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var mode by remember(initialVideoMode) {
        mutableStateOf(if (initialVideoMode) ContentType.VIDEO else ContentType.BLOG)
    }
    var postCategory by remember(initialVideoMode) {
        mutableStateOf(if (initialVideoMode) PostCategory.STORY else PostCategory.IDEA)
    }
    var selectedMusicTrackId by remember { mutableStateOf(STUDIO_MUSIC_TRACKS.first().id) }

    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var tagsRaw by remember { mutableStateOf("Ideas, HelpingPeople, Trends") }
    var accentHex by remember { mutableStateOf("#FF4D3D") }

    var pickedImagePath by remember { mutableStateOf("") }
    var pickedVideoPath by remember { mutableStateOf("") }
    var pendingCapturePath by remember { mutableStateOf("") }
    var videoStyle by remember { mutableStateOf(VideoFilterStyle.NEON_POP) }
    var videoMood by remember { mutableStateOf(VIDEO_MOODS.first()) }
    var videoSpeed by remember { mutableDoubleStateOf(1.0) }
    var slide1 by remember { mutableStateOf("Wait for the twist...") }
    var slide2 by remember { mutableStateOf("Here is how we built it in 30s!") }
    var slide3 by remember { mutableStateOf("Follow for Part 2") }
    var selectedStickers by remember { mutableStateOf(setOf("🔥", "✨")) }
    var isPreviewPlaying by remember { mutableStateOf(true) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = MediaFileHelper.copyPickedMediaToAppStorage(context, uri, "jpg")
            if (saved != null) {
                pickedImagePath = saved
                viewModel.showFeedback("Cover image attached")
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = MediaFileHelper.copyPickedMediaToAppStorage(context, uri, "mp4")
            if (saved != null) {
                pickedVideoPath = saved
                isPreviewPlaying = true
                viewModel.showFeedback("Video clip loaded into studio")
            }
        }
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CaptureVideo()
    ) { success ->
        if (success && pendingCapturePath.isNotBlank() && File(pendingCapturePath).exists()) {
            pickedVideoPath = pendingCapturePath
            isPreviewPlaying = true
            viewModel.showFeedback("Recorded video loaded into studio!")
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Creator Studio",
                        style = MaterialTheme.typography.displayLarge
                    )
                    Text(
                        text = "Share the latest trend, help friends, or drop a fun video with music",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ContentType.entries.forEach { option ->
                        val selected = mode == option
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { mode = option }
                                .testTag("studio_mode_${option.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (option == ContentType.BLOG) {
                                        Icons.AutoMirrored.Rounded.Article
                                    } else {
                                        Icons.Rounded.Movie
                                    },
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "  ${option.label}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Post Purpose (Trend & Helping Model)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = postCategory.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PostCategory.entries.forEach { category ->
                                val badgeColor = parseHexColor(category.badgeHex, MaterialTheme.colorScheme.primary)
                                FilterChip(
                                    selected = postCategory == category,
                                    onClick = { postCategory = category },
                                    label = { Text(category.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = badgeColor.copy(alpha = 0.22f),
                                        selectedLabelColor = badgeColor
                                    ),
                                    modifier = Modifier.testTag("studio_category_${category.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = "Attach Scroll Soundtrack (tap to preview)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedMusicTrackId.isBlank(),
                                onClick = { selectedMusicTrackId = "" },
                                label = { Text("No Music") }
                            )
                            STUDIO_MUSIC_TRACKS.forEach { track ->
                                FilterChip(
                                    selected = selectedMusicTrackId == track.id,
                                    onClick = {
                                        selectedMusicTrackId = track.id
                                        onPreviewMusicTrack(track.id)
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.MusicNote, null, Modifier.size(15.dp))
                                    },
                                    label = { Text(track.title) },
                                    modifier = Modifier.testTag("studio_music_${track.id}")
                                )
                            }
                        }
                    }
                }
            }

            if (mode == ContentType.VIDEO) {
                item {
                    val slides = listOf(slide1, slide2, slide3).filter { it.isNotBlank() }
                    FunVideoPlayer(
                        title = title.ifBlank { "Fun Video Preview" },
                        mediaLocalUri = pickedVideoPath,
                        videoStyle = videoStyle,
                        videoMood = videoMood,
                        videoSpeed = videoSpeed,
                        accentHex = accentHex,
                        kineticSlides = slides,
                        stickers = selectedStickers.toList(),
                        isPlaying = isPreviewPlaying,
                        onTogglePlay = { isPreviewPlaying = !isPreviewPlaying },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                    )
                }

                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Video Source & Templates",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val (uri, path) = MediaFileHelper.createTempVideoCaptureUri(context)
                                        pendingCapturePath = path
                                        captureVideoLauncher.launch(uri)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("record_video_button")
                                ) {
                                    Icon(Icons.Rounded.Videocam, contentDescription = null)
                                    Text(" Record")
                                }
                                OutlinedButton(
                                    onClick = {
                                        videoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pick_video_button")
                                ) {
                                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
                                    Text(" Pick Clip")
                                }
                            }

                            if (pickedVideoPath.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Custom clip attached",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Text(
                                        text = "Switch to Kinetic Slides",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.clickable { pickedVideoPath = "" }
                                    )
                                }
                            }

                            Text(
                                text = "Quick Fun Templates",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        title = "1-Minute Helpful Creator Tip"
                                        postCategory = PostCategory.HELP_OFFER
                                        slide1 = "Struggling with morning focus?"
                                        slide2 = "Try the 10-minute reset before checking feeds."
                                        slide3 = "Share this to help a friend!"
                                        videoStyle = VideoFilterStyle.NEON_POP
                                        videoMood = "Hype Trap"
                                        selectedStickers = setOf("🔥", "⚡")
                                    },
                                    label = { Text("Helping Tip") },
                                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp)) }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        title = "60-Second Studio Comedy"
                                        postCategory = PostCategory.STORY
                                        slide1 = "Me: I'll edit this in 5 mins"
                                        slide2 = "3 hours later: tweaking one transition"
                                        slide3 = "Tag a friend who does this!"
                                        videoStyle = VideoFilterStyle.VHS_RETRO
                                        videoMood = "Comedy Beat"
                                        selectedStickers = setOf("😂", "🎬")
                                    },
                                    label = { Text("Comedy Skit") }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        title = "Latest Trend Breakdown"
                                        postCategory = PostCategory.IDEA
                                        slide1 = "Here is the new creator workflow"
                                        slide2 = "Zero gatekeeping—copy this setup"
                                        slide3 = "Ask questions below if you need help!"
                                        videoStyle = VideoFilterStyle.WARM_FILM
                                        videoMood = "Lo-Fi Chill"
                                        selectedStickers = setOf("✨", "🚀")
                                    },
                                    label = { Text("Latest Trend") }
                                )
                            }
                        }
                    }
                }

                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Visual Filter & FX", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VideoFilterStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = videoStyle == style,
                                        onClick = { videoStyle = style },
                                        label = { Text(style.label) }
                                    )
                                }
                            }

                            Text("Playback Speed", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VIDEO_SPEEDS.forEach { spd ->
                                    FilterChip(
                                        selected = videoSpeed == spd,
                                        onClick = { videoSpeed = spd },
                                        label = { Text("${spd}x") }
                                    )
                                }
                            }

                            Text("Video Mood Tag", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VIDEO_MOODS.forEach { mood ->
                                    FilterChip(
                                        selected = videoMood == mood,
                                        onClick = { videoMood = mood },
                                        label = { Text(mood) }
                                    )
                                }
                            }

                            Text("Floating Stickers", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                STICKER_OPTIONS.forEach { sticker ->
                                    val chosen = selectedStickers.contains(sticker)
                                    FilterChip(
                                        selected = chosen,
                                        onClick = {
                                            selectedStickers = if (chosen) {
                                                selectedStickers - sticker
                                            } else if (selectedStickers.size < 6) {
                                                selectedStickers + sticker
                                            } else selectedStickers
                                        },
                                        label = { Text(sticker) }
                                    )
                                }
                            }

                            if (pickedVideoPath.isBlank()) {
                                Text("Kinetic Reel Slides", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(
                                    value = slide1,
                                    onValueChange = { slide1 = it },
                                    label = { Text("Scene 1 Caption") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = slide2,
                                    onValueChange = { slide2 = it },
                                    label = { Text("Scene 2 Caption") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = slide3,
                                    onValueChange = { slide3 = it },
                                    label = { Text("Scene 3 Outro") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Blog Cover Artwork", style = MaterialTheme.typography.titleMedium)
                                OutlinedButton(
                                    onClick = {
                                        imagePicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("pick_blog_cover_button")
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null)
                                    Text(" Add Photo")
                                }
                            }
                            if (pickedImagePath.isNotBlank() && File(pickedImagePath).exists()) {
                                AsyncImage(
                                    model = File(pickedImagePath),
                                    contentDescription = "Selected blog cover",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (mode == ContentType.BLOG) "Blog Headline" else "Video Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_title_input")
                    )

                    OutlinedTextField(
                        value = summary,
                        onValueChange = { summary = it },
                        label = { Text("Hook / Short Summary") },
                        maxLines = 2,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (mode == ContentType.BLOG) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = false,
                                onClick = { body = if (body.isBlank()) "## Key Takeaway\n" else "$body\n\n## Key Takeaway\n" },
                                label = { Text("+ Heading") },
                                leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)) }
                            )
                            FilterChip(
                                selected = false,
                                onClick = { body = if (body.isBlank()) "> " else "$body\n\n> " },
                                label = { Text("+ Quote") }
                            )
                            FilterChip(
                                selected = false,
                                onClick = { body = if (body.isBlank()) "• " else "$body\n• " },
                                label = { Text("+ Bullet") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = {
                            Text(
                                if (mode == ContentType.BLOG) "Share your idea, guide, or story..."
                                else "Video caption & how this helps friends"
                            )
                        },
                        minLines = if (mode == ContentType.BLOG) 6 else 3,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_body_input")
                    )

                    OutlinedTextField(
                        value = tagsRaw,
                        onValueChange = { tagsRaw = it },
                        label = { Text("Tags (comma separated)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Accent:", style = MaterialTheme.typography.labelLarge)
                        ACCENT_SWATCHES.forEach { hex ->
                            val selected = accentHex == hex
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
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
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.createPost(
                                contentType = mode,
                                postCategory = postCategory,
                                visibility = "private",
                                title = title,
                                summary = summary,
                                body = body,
                                tagsRaw = tagsRaw,
                                coverAccentHex = accentHex,
                                mediaLocalUri = if (mode == ContentType.VIDEO) pickedVideoPath else pickedImagePath,
                                musicTrackId = selectedMusicTrackId,
                                videoStyle = videoStyle,
                                videoMood = videoMood,
                                videoSpeed = videoSpeed,
                                videoDurationSec = if (mode == ContentType.VIDEO) 18L else 0L,
                                kineticSlides = if (mode == ContentType.VIDEO) listOf(slide1, slide2, slide3) else emptyList(),
                                stickers = if (mode == ContentType.VIDEO) selectedStickers.toList() else emptyList(),
                                onCreated = {
                                    title = ""
                                    summary = ""
                                    body = ""
                                    onPublished()
                                }
                            )
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("save_draft_button")
                    ) {
                        Text("Save Draft")
                    }

                    Button(
                        onClick = {
                            viewModel.createPost(
                                contentType = mode,
                                postCategory = postCategory,
                                visibility = "public",
                                title = title,
                                summary = summary,
                                body = body,
                                tagsRaw = tagsRaw,
                                coverAccentHex = accentHex,
                                mediaLocalUri = if (mode == ContentType.VIDEO) pickedVideoPath else pickedImagePath,
                                musicTrackId = selectedMusicTrackId,
                                videoStyle = videoStyle,
                                videoMood = videoMood,
                                videoSpeed = videoSpeed,
                                videoDurationSec = if (mode == ContentType.VIDEO) 18L else 0L,
                                kineticSlides = if (mode == ContentType.VIDEO) listOf(slide1, slide2, slide3) else emptyList(),
                                stickers = if (mode == ContentType.VIDEO) selectedStickers.toList() else emptyList(),
                                onCreated = {
                                    title = ""
                                    summary = ""
                                    body = ""
                                    onPublished()
                                }
                            )
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                            .testTag("publish_post_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (mode == ContentType.BLOG) "Publish Blog" else "Publish Video",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

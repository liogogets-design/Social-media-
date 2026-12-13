package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ContentType
import com.example.data.model.ImportedItem
import com.example.data.model.SocialPlatform
import com.example.data.remote.UiState
import com.example.ui.components.EmptyFeedView
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingView
import com.example.ui.components.parseHexColor
import com.example.ui.viewmodel.PulseViewModel

private enum class ImportMethodTab(val label: String) {
    FILE("Archive File"),
    URL("Live Feed URL"),
    PASTE("Paste Data")
}

@Composable
fun ImportHubScreen(
    viewModel: PulseViewModel,
    onOpenPostDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val jobsState by viewModel.importJobs.collectAsStateWithLifecycle()
    val itemsState by viewModel.importedItems.collectAsStateWithLifecycle()

    var selectedPlatform by remember { mutableStateOf(SocialPlatform.INSTAGRAM) }
    var selectedMethod by remember { mutableStateOf(ImportMethodTab.FILE) }
    var feedUrlInput by remember { mutableStateOf("") }
    var rawPasteInput by remember { mutableStateOf("") }
    var pasteLabelInput by remember { mutableStateOf("") }

    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importFromFile(context, uri, selectedPlatform)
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
                        text = "Social Data Import",
                        style = MaterialTheme.typography.displayLarge
                    )
                    Text(
                        text = "Import posts, blogs, captions & video logs from your other social media platforms",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Platform Picker
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. Choose Source Platform", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(SocialPlatform.entries) { platform ->
                            val selected = selectedPlatform == platform
                            val badgeColor = parseHexColor(platform.badgeColorHex, MaterialTheme.colorScheme.primary)
                            Surface(
                                color = if (selected) badgeColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { selectedPlatform = platform }
                                    .testTag("platform_chip_${platform.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor)
                                    )
                                    Text(
                                        text = platform.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = selectedPlatform.exportHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Import Method Selector & Active Form
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("2. Select Import Method", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ImportMethodTab.entries.forEach { method ->
                                val selected = selectedMethod == method
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedMethod = method }
                                        .testTag("import_method_${method.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = method.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        when (selectedMethod) {
                            ImportMethodTab.FILE -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Pick your exported .json, .js, .csv, .html, .md, or .txt archive file directly from device storage.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {
                                            documentPicker.launch(
                                                arrayOf(
                                                    "application/json",
                                                    "text/csv",
                                                    "text/plain",
                                                    "text/html",
                                                    "text/*",
                                                    "*/*"
                                                )
                                            )
                                        },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("open_export_file_button")
                                    ) {
                                        Icon(Icons.Rounded.FileOpen, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Choose Export File")
                                    }
                                }
                            }

                            ImportMethodTab.URL -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = feedUrlInput,
                                        onValueChange = { feedUrlInput = it },
                                        label = { Text("RSS, Atom, JSON Feed, or Public Page URL") },
                                        placeholder = { Text("https://example.substack.com/feed") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("import_url_input")
                                    )
                                    Button(
                                        onClick = {
                                            viewModel.importFromUrl(feedUrlInput, selectedPlatform)
                                        },
                                        enabled = !isBusy && feedUrlInput.isNotBlank(),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("fetch_url_button")
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Link, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Fetch & Parse URL")
                                        }
                                    }
                                }
                            }

                            ImportMethodTab.PASTE -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = pasteLabelInput,
                                        onValueChange = { pasteLabelInput = it },
                                        label = { Text("Batch Name (optional)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = rawPasteInput,
                                        onValueChange = { rawPasteInput = it },
                                        label = { Text("Paste JSON, CSV, RSS, or Markdown export") },
                                        minLines = 5,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("import_paste_input")
                                    )
                                    Button(
                                        onClick = {
                                            val raw = rawPasteInput
                                            rawPasteInput = ""
                                            viewModel.importFromRawText(raw, selectedPlatform, pasteLabelInput)
                                        },
                                        enabled = !isBusy && rawPasteInput.isNotBlank(),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("parse_paste_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentPaste, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Parse & Stage Data")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Staged Imported Items Queue
            item {
                val itemsList = (itemsState as? UiState.Success)?.data.orEmpty()
                val stagedCount = itemsList.count { it.status == "STAGED" }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Imported Content Queue (${itemsList.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (stagedCount > 0) {
                        OutlinedButton(
                            onClick = { viewModel.publishAllStagedImports(itemsList) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("publish_all_imports_button")
                        ) {
                            Icon(Icons.Rounded.CloudUpload, null, Modifier.size(16.dp))
                            Text(" Publish All ($stagedCount)")
                        }
                    }
                }
            }

            when (val state = itemsState) {
                is UiState.Loading -> item { LoadingView("Loading imported items...") }
                is UiState.Error -> item { ErrorBanner(state.message) }
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        item {
                            EmptyFeedView(
                                title = "No imported items yet",
                                subtitle = "Upload an export file, fetch a live RSS/JSON feed URL, or paste raw social data above to migrate your digital library into PulsePress."
                            )
                        }
                    } else {
                        items(state.data, key = { it.id }) { item ->
                            ImportedItemCard(
                                item = item,
                                isBusy = isBusy,
                                onPublish = { viewModel.publishImportedItem(item) },
                                onDelete = { viewModel.deleteImportedItem(item) },
                                onOpenPublished = { postId -> onOpenPostDetail(postId) }
                            )
                        }
                    }
                }
            }

            // Import Job History
            val jobs = (jobsState as? UiState.Success)?.data.orEmpty()
            if (jobs.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent Import Sessions",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(jobs.take(5), key = { it.id }) { job ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = job.summaryTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${SocialPlatform.fromRaw(job.sourcePlatform).displayName} • ${job.importMethod}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${job.itemCount} items",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportedItemCard(
    item: ImportedItem,
    isBusy: Boolean,
    onPublish: () -> Unit,
    onDelete: () -> Unit,
    onOpenPublished: (String) -> Unit
) {
    val platform = SocialPlatform.fromRaw(item.sourcePlatform)
    val badgeColor = parseHexColor(platform.badgeColorHex, MaterialTheme.colorScheme.primary)
    val isPublished = item.status == "PUBLISHED" && !item.publishedPostId.isNullOrBlank()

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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = badgeColor.copy(alpha = 0.18f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = platform.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = CircleShape
                    ) {
                        Text(
                            text = ContentType.fromRaw(item.mediaType).label,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove imported item",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (item.body.isNotBlank()) {
                Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        if (item.originalLikes > 0) append("${item.originalLikes} likes")
                        if (item.originalDateLabel.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(item.originalDateLabel)
                        }
                    }.ifBlank { "Ready to publish" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isPublished) {
                    OutlinedButton(
                        onClick = { onOpenPublished(item.publishedPostId!!) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(" View Live")
                    }
                } else {
                    Button(
                        onClick = onPublish,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("publish_imported_${item.id}")
                    ) {
                        Icon(Icons.Rounded.Publish, null, Modifier.size(16.dp))
                        Text(" Publish")
                    }
                }
            }
        }
    }
}

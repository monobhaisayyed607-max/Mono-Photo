package com.monobhai.monophoto.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.monobhai.monophoto.R
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.data.MediaRepository
import com.monobhai.monophoto.data.SearchFilter
import com.monobhai.monophoto.ui.components.EmptyGlassStateCard
import com.monobhai.monophoto.ui.components.MediaGridTile
import com.monobhai.monophoto.ui.theme.GlassCard
import com.monobhai.monophoto.ui.theme.GlassIconButton
import com.monobhai.monophoto.ui.theme.GlassSecondaryButton
import com.monobhai.monophoto.ui.theme.LiquidGlassBackdrop
import com.monobhai.monophoto.ui.theme.LocalGlassSettings
import com.monobhai.monophoto.ui.theme.MonoAccentButton
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.glassOnSurfacePrimary
import com.monobhai.monophoto.ui.theme.glassOnSurfaceSecondary
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import com.monobhai.monophoto.ui.theme.monoGlassSurface
import com.monobhai.monophoto.ui.theme.originScroll3DParallax
import com.monobhai.monophoto.ui.theme.originVerticalRubberBand

private const val MONO_AI_CHAT_DOWNLOAD_URL =
    "https://github.com/monobhaisayyed607-max/Mono-AI-Chat/releases/tag/v1.0.0.0"

private val MONO_AI_CHAT_PACKAGE_CANDIDATES = listOf(
    "com.monobhai.monoaichat",
    "com.monobhai.monoai",
    "com.monobhai.aichat",
    "com.monosayyed.monoaichat",
    "com.monosayyed.aichat",
    "com.monosayyed.monoai",
)

@Composable
fun SearchScreen(
    query: String,
    activeFilter: SearchFilter,
    recentSearches: List<String>,
    results: List<MediaItem>,
    mediaRepository: MediaRepository,
    bottomPadding: Dp,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onClearRecent: () -> Unit,
    onFilterSelected: (SearchFilter) -> Unit,
    onOpenSettings: () -> Unit,
    onItemClick: (List<MediaItem>, Int) -> Unit,
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    selectedUriKeys: Set<String> = emptySet(),
    onEnterSelection: (List<MediaItem>, MediaItem?) -> Unit = { _, _ -> },
    onToggleSelection: (MediaItem, List<MediaItem>) -> Unit = { _, _ -> },
) {
    SearchSurfaceBody(
        query = query,
        activeFilter = activeFilter,
        recentSearches = recentSearches,
        results = results,
        mediaRepository = mediaRepository,
        bottomPadding = bottomPadding,
        onQueryChange = onQueryChange,
        onSubmitSearch = onSubmitSearch,
        onClearRecent = onClearRecent,
        onFilterSelected = onFilterSelected,
        onOpenSettings = onOpenSettings,
        onItemClick = onItemClick,
        isSelectionMode = isSelectionMode,
        selectedUriKeys = selectedUriKeys,
        onEnterSelection = onEnterSelection,
        onToggleSelection = onToggleSelection,
        modifier = modifier,
    )
}

@Composable
fun FrostedSearchSheetOverlay(
    query: String,
    activeFilter: SearchFilter,
    recentSearches: List<String>,
    results: List<MediaItem>,
    mediaRepository: MediaRepository,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onClearRecent: () -> Unit,
    onFilterSelected: (SearchFilter) -> Unit,
    onOpenSettings: () -> Unit,
    onItemClick: (List<MediaItem>, Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val onPrimary = glassOnSurfacePrimary()
    LiquidGlassBackdrop(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Search or Ask",
                    style = MaterialTheme.typography.headlineSmall,
                    color = onPrimary,
                    modifier = Modifier.weight(1f),
                )
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close),
                    onClick = onClose,
                    modifier = Modifier.testTag("search_sheet_close"),
                )
            }
            SearchSurfaceBody(
                query = query,
                activeFilter = activeFilter,
                recentSearches = recentSearches,
                results = results,
                mediaRepository = mediaRepository,
                bottomPadding = 24.dp,
                onQueryChange = onQueryChange,
                onSubmitSearch = onSubmitSearch,
                onClearRecent = onClearRecent,
                onFilterSelected = onFilterSelected,
                onOpenSettings = onOpenSettings,
                onItemClick = onItemClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SearchSurfaceBody(
    query: String,
    activeFilter: SearchFilter,
    recentSearches: List<String>,
    results: List<MediaItem>,
    mediaRepository: MediaRepository,
    bottomPadding: Dp,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onClearRecent: () -> Unit,
    onFilterSelected: (SearchFilter) -> Unit,
    onOpenSettings: () -> Unit,
    onItemClick: (List<MediaItem>, Int) -> Unit,
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    selectedUriKeys: Set<String> = emptySet(),
    onEnterSelection: (List<MediaItem>, MediaItem?) -> Unit = { _, _ -> },
    onToggleSelection: (MediaItem, List<MediaItem>) -> Unit = { _, _ -> },
) {
    val settings = LocalGlassSettings.current
    val context = LocalContext.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    val columns = settings.gridColumns.coerceIn(3, 5)
    var pendingInstallPrompt by remember { mutableStateOf<String?>(null) }
    var showInstallDialog by remember { mutableStateOf(false) }

    val handleAskMonoAi: () -> Unit = {
        val trimmed = query.trim()
        val launched = launchMonoAiChat(context = context, query = trimmed)
        if (!launched) {
            pendingInstallPrompt = trimmed.ifEmpty { null }
            showInstallDialog = true
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Pure neutral frosted "Search or Ask" pill bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .defaultMinSize(minHeight = 56.dp)
                .monoGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    strong = true,
                    pill = true,
                    elevation = 10.dp,
                )
                .padding(start = 4.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .liquidGlassClickable(
                        pressedScale = 0.86f,
                        shape = CircleShape,
                        onClick = handleAskMonoAi,
                    )
                    .testTag("search_ask_ai_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = stringResource(R.string.search_ask_mono_ai),
                    tint = onPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(2.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_or_ask_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                        color = onSecondary.copy(alpha = 0.85f),
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = onPrimary),
                    cursorBrush = SolidColor(onPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(query) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("search_clear_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_clear_search),
                        tint = onSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                IconButton(onClick = { onSubmitSearch(query) }) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.tab_search),
                        tint = onSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Contextual "Ask Mono AI: '{query}'" frosted glass pill right below the search bar
        AnimatedVisibility(
            visible = query.isNotBlank(),
            enter = expandVertically(animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.65f, stiffness = 320f)) +
                fadeIn(animationSpec = OriginSpringFloat) +
                scaleIn(initialScale = 0.94f, animationSpec = OriginSpringFloat),
            exit = shrinkVertically() +
                fadeOut() +
                scaleOut(targetScale = 0.96f),
        ) {
            val trimmedQuery = query.trim()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .defaultMinSize(minHeight = 48.dp)
                    .monoGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        strong = true,
                        active = true,
                        elevation = 8.dp,
                    )
                    .liquidGlassClickable(
                        pressedScale = 0.96f,
                        shape = RoundedCornerShape(24.dp),
                        onClick = handleAskMonoAi,
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("search_ask_ai_query_chip"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = onPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.search_ask_mono_ai_query, trimmedQuery),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = onPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = onSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // Pure neutral frosted quick filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchActionChip(
                label = stringResource(R.string.search_ask_mono_ai),
                icon = Icons.Rounded.AutoAwesome,
                selected = false,
                onClick = handleAskMonoAi,
                modifier = Modifier.testTag("search_chip_ask_ai"),
            )
            SearchActionChip(
                label = stringResource(R.string.search_chip_all),
                icon = Icons.Rounded.PhotoLibrary,
                selected = activeFilter == SearchFilter.ALL,
                onClick = { onFilterSelected(SearchFilter.ALL) },
                modifier = Modifier.testTag("search_chip_all"),
            )
            SearchActionChip(
                label = stringResource(R.string.search_chip_favorites),
                icon = Icons.Rounded.Favorite,
                selected = activeFilter == SearchFilter.FAVORITES,
                onClick = { onFilterSelected(SearchFilter.FAVORITES) },
                modifier = Modifier.testTag("search_chip_favorites"),
            )
            SearchActionChip(
                label = stringResource(R.string.search_chip_videos),
                icon = Icons.Rounded.Videocam,
                selected = activeFilter == SearchFilter.VIDEOS,
                onClick = { onFilterSelected(SearchFilter.VIDEOS) },
                modifier = Modifier.testTag("search_chip_videos"),
            )
            SearchActionChip(
                label = stringResource(R.string.search_chip_screenshots),
                icon = Icons.Rounded.Screenshot,
                selected = activeFilter == SearchFilter.SCREENSHOTS,
                onClick = { onFilterSelected(SearchFilter.SCREENSHOTS) },
                modifier = Modifier.testTag("search_chip_screenshots"),
            )
            SearchActionChip(
                label = stringResource(R.string.search_chip_settings),
                icon = Icons.Rounded.Settings,
                selected = false,
                onClick = onOpenSettings,
                modifier = Modifier.testTag("search_chip_settings"),
            )
        }

        if (recentSearches.isNotEmpty() && query.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = onSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.search_recent_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = onSecondary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClearRecent) {
                    Text(
                        text = stringResource(R.string.action_clear_recent),
                        style = MaterialTheme.typography.labelSmall,
                        color = onPrimary,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                recentSearches.forEach { term ->
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .monoGlassSurface(shape = RoundedCornerShape(20.dp), elevation = 4.dp)
                            .liquidGlassClickable(
                                shape = RoundedCornerShape(20.dp),
                                onClick = { onQueryChange(term) },
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = term,
                            style = MaterialTheme.typography.labelMedium,
                            color = onPrimary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        if (results.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyGlassStateCard(
                    title = stringResource(R.string.empty_search_title),
                    body = stringResource(R.string.empty_search_body),
                    showArtwork = false,
                )
            }
        } else {
            val gridState = rememberLazyGridState()
            val scrollScale by animateFloatAsState(
                targetValue = if (gridState.isScrollInProgress) 0.988f else 1f,
                animationSpec = OriginSpringFloat,
                label = "search_scroll_bounce",
            )
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columns),
                modifier = Modifier
                    .fillMaxSize()
                    .originVerticalRubberBand()
                    .graphicsLayer { clip = false },
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 6.dp,
                    bottom = bottomPadding,
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(
                    items = results,
                    key = { _, item -> item.id },
                ) { index, item ->
                    MediaGridTile(
                        item = item,
                        mediaRepository = mediaRepository,
                        isSelectionMode = isSelectionMode,
                        isSelected = item.uriKey in selectedUriKeys,
                        onClick = {
                            if (isSelectionMode) {
                                onToggleSelection(item, results)
                            } else {
                                if (query.isNotBlank()) onSubmitSearch(query)
                                onItemClick(results, index)
                            }
                        },
                        onLongClick = { onEnterSelection(results, item) },
                        modifier = Modifier
                            .originScroll3DParallax(index = index)
                            .graphicsLayer {
                                scaleX = scrollScale
                                scaleY = scrollScale
                            },
                    )
                }
            }
        }
    }

    if (showInstallDialog) {
        MonoAiInstallDialog(
            promptPreview = pendingInstallPrompt,
            onDownload = {
                showInstallDialog = false
                openMonoAiDownloadPage(context)
            },
            onDismiss = { showInstallDialog = false },
        )
    }
}

@Composable
private fun SearchActionChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .monoGlassSurface(
                shape = RoundedCornerShape(24.dp),
                active = selected,
                elevation = if (selected) 8.dp else 4.dp,
            )
            .liquidGlassClickable(
                pressedScale = 0.93f,
                shape = RoundedCornerShape(24.dp),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) onPrimary else onSecondary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) onPrimary else onSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun MonoAiInstallDialog(
    promptPreview: String?,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    val dialogScale = remember { Animatable(0.84f) }
    val dialogAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        dialogAlpha.snapTo(1f)
        dialogScale.animateTo(1f, OriginSpringFloat)
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            modifier = Modifier.graphicsLayer {
                scaleX = dialogScale.value
                scaleY = dialogScale.value
                alpha = dialogAlpha.value
            },
            shape = RoundedCornerShape(28.dp),
            strong = true,
            elevation = 20.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .monoGlassSurface(shape = CircleShape, active = true, elevation = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = onPrimary,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.mono_ai_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = onPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.mono_ai_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = onSecondary,
                    textAlign = TextAlign.Center,
                )
                if (!promptPreview.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .monoGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                strong = false,
                                elevation = 2.dp,
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.mono_ai_dialog_prompt_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = onSecondary,
                            )
                            Text(
                                text = promptPreview,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = onPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                MonoAccentButton(
                    label = stringResource(R.string.mono_ai_dialog_download),
                    icon = Icons.Rounded.Download,
                    onClick = onDownload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mono_ai_download_button"),
                )
                Spacer(Modifier.height(10.dp))
                GlassSecondaryButton(
                    label = stringResource(R.string.action_cancel),
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mono_ai_dialog_cancel"),
                )
            }
        }
    }
}

private fun launchMonoAiChat(context: Context, query: String): Boolean {
    val pm = context.packageManager
    val resolvedPackage = findMonoAiChatPackage(pm) ?: return false

    if (query.isNotBlank()) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, query)
            setPackage(resolvedPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val canHandleSend = sendIntent.resolveActivity(pm) != null
        if (canHandleSend) {
            return tryStartActivity(context, sendIntent)
        }
    }

    val launchIntent = pm.getLaunchIntentForPackage(resolvedPackage)?.apply {
        if (query.isNotBlank()) {
            putExtra(Intent.EXTRA_TEXT, query)
        }
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } ?: return false

    return tryStartActivity(context, launchIntent)
}

private fun findMonoAiChatPackage(pm: PackageManager): String? {
    for (candidate in MONO_AI_CHAT_PACKAGE_CANDIDATES) {
        if (pm.getLaunchIntentForPackage(candidate) != null) {
            return candidate
        }
    }

    val probe = Intent(Intent.ACTION_SEND).apply { type = "text/plain" }
    val handlers = try {
        pm.queryIntentActivities(probe, 0)
    } catch (_: SecurityException) {
        emptyList()
    }
    val match = handlers.firstOrNull { info ->
        val pkg = info.activityInfo.packageName
        if (pkg == "com.monobhai.monophoto") return@firstOrNull false
        val pkgLower = pkg.lowercase()
        val labelLower = info.loadLabel(pm).toString().lowercase()
        val isMonoPackage = pkgLower.contains("mono") || labelLower.contains("mono")
        val isAiOrChat = pkgLower.contains("chat") || pkgLower.contains("ai") ||
            labelLower.contains("chat") || labelLower.contains("ai")
        isMonoPackage && isAiOrChat
    }
    return match?.activityInfo?.packageName
}

private fun tryStartActivity(context: Context, intent: Intent): Boolean {
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

private fun openMonoAiDownloadPage(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(MONO_AI_CHAT_DOWNLOAD_URL)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (!tryStartActivity(context, intent)) {
        Toast.makeText(context, R.string.about_link_error, Toast.LENGTH_SHORT).show()
    }
}

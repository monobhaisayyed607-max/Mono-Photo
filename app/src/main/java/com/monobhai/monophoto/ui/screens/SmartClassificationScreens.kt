package com.monobhai.monophoto.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.monobhai.monophoto.data.ClassificationSummary
import com.monobhai.monophoto.data.LocationGroup
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.data.MediaRepository
import com.monobhai.monophoto.data.PersonGroup
import com.monobhai.monophoto.data.SmartCategory
import com.monobhai.monophoto.ui.components.EmptyGlassStateCard
import com.monobhai.monophoto.ui.components.MediaGridTile
import com.monobhai.monophoto.ui.components.MediaThumbnailImage
import com.monobhai.monophoto.ui.theme.GlassIconButton
import com.monobhai.monophoto.ui.theme.LocalGlassSettings
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import com.monobhai.monophoto.ui.theme.glassOnSurfacePrimary
import com.monobhai.monophoto.ui.theme.glassOnSurfaceSecondary
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import com.monobhai.monophoto.ui.theme.monoGlassSurface
import com.monobhai.monophoto.ui.theme.originScroll3DParallax
import com.monobhai.monophoto.ui.theme.originVerticalRubberBand

@Composable
fun IntelligentClassificationScreen(
    classifications: List<ClassificationSummary>,
    selectedCategory: SmartCategory?,
    mediaRepository: MediaRepository,
    bottomPadding: Dp,
    isSelectionMode: Boolean,
    selectedUriKeys: Set<String>,
    onBack: () -> Unit,
    onSelectCategory: (SmartCategory) -> Unit,
    onItemClick: (List<MediaItem>, Int) -> Unit,
    onEnterSelection: (List<MediaItem>, MediaItem?) -> Unit,
    onToggleSelection: (MediaItem, List<MediaItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val settings = LocalGlassSettings.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()

    if (selectedCategory != null) {
        val items = classifications.firstOrNull { it.category == selectedCategory }?.items.orEmpty()
        OverlayMediaGridScreen(
            title = selectedCategory.title,
            subtitle = "${items.size} items",
            items = items,
            mediaRepository = mediaRepository,
            bottomPadding = bottomPadding,
            gridColumns = settings.gridColumns.coerceIn(3, 5),
            isSelectionMode = isSelectionMode,
            selectedUriKeys = selectedUriKeys,
            onBack = onBack,
            onItemClick = onItemClick,
            onEnterSelection = onEnterSelection,
            onToggleSelection = onToggleSelection,
            modifier = modifier,
        )
        return
    }

    val fallbackPool = classifications.flatMap { it.items }.distinctBy { it.uriKey }
    Column(modifier = modifier.fillMaxSize()) {
        OverlayHeaderBar(
            title = "Intelligent classification",
            subtitle = "Offline smart groups",
            onBack = onBack,
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize().originVerticalRubberBand(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(
                items = classifications,
                key = { _, it -> it.category.name },
            ) { idx, summary ->
                val isCollage = summary.category == SmartCategory.PEOPLE || summary.category == SmartCategory.LOCATION
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .originScroll3DParallax(index = idx, depth = 0.85f)
                        .liquidGlassClickable(
                            pressedScale = 0.95f,
                            shape = RoundedCornerShape(20.dp),
                            onClick = { onSelectCategory(summary.category) },
                        )
                        .testTag("classification_card_${summary.category.name.lowercase()}"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .monoGlassSurface(shape = RoundedCornerShape(20.dp), strong = true, elevation = 8.dp, showSheen = false),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isCollage) {
                            MiniPhotoCollage(
                                previews = fillFourPreviews(summary.items, fallbackPool),
                                fallbackIcon = smartCategoryIcon(summary.category),
                                mediaRepository = mediaRepository,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp)
                                    .clip(RoundedCornerShape(17.dp)),
                            )
                        } else if (summary.items.isNotEmpty()) {
                            val cover = summary.items.first()
                            MediaThumbnailImage(
                                uri = cover.uri,
                                isVideo = cover.isVideo,
                                contentDescription = summary.category.title,
                                mediaRepository = mediaRepository,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp)
                                    .clip(RoundedCornerShape(17.dp)),
                            )
                        } else {
                            Icon(
                                imageVector = smartCategoryIcon(summary.category),
                                contentDescription = summary.category.title,
                                tint = onSecondary.copy(alpha = 0.7f),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = summary.category.title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${summary.items.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = onSecondary,
                    )
                }
            }
        }
    }
}

@Composable
fun PeopleScreen(
    people: List<PersonGroup>,
    allMedia: List<MediaItem>,
    selectedPersonId: String?,
    showAddPersonDialog: Boolean,
    mediaRepository: MediaRepository,
    bottomPadding: Dp,
    isSelectionMode: Boolean,
    selectedUriKeys: Set<String>,
    onBack: () -> Unit,
    onSelectPerson: (String) -> Unit,
    onShowAddPerson: () -> Unit,
    onDismissAddPerson: () -> Unit,
    onAddPerson: (String, List<String>) -> Unit,
    onDeletePeople: (List<String>) -> Unit,
    onItemClick: (List<MediaItem>, Int) -> Unit,
    onEnterSelection: (List<MediaItem>, MediaItem?) -> Unit,
    onToggleSelection: (MediaItem, List<MediaItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val glass = LocalMonoGlass.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    val settings = LocalGlassSettings.current
    var selectPeopleMode by remember { mutableStateOf(false) }
    var selectedPersonIds by remember { mutableStateOf(setOf<String>()) }

    if (selectedPersonId != null) {
        val person = people.firstOrNull { it.personId == selectedPersonId }
        val items = person?.items.orEmpty()
        OverlayMediaGridScreen(
            title = person?.name ?: "Person",
            subtitle = "${items.size} photos",
            items = items,
            mediaRepository = mediaRepository,
            bottomPadding = bottomPadding,
            gridColumns = settings.gridColumns.coerceIn(3, 5),
            isSelectionMode = isSelectionMode,
            selectedUriKeys = selectedUriKeys,
            onBack = onBack,
            onItemClick = onItemClick,
            onEnterSelection = onEnterSelection,
            onToggleSelection = onToggleSelection,
            modifier = modifier,
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        OverlayHeaderBar(
            title = "People",
            subtitle = "${people.size} saved",
            onBack = onBack,
            trailing = {
                if (selectPeopleMode && selectedPersonIds.isNotEmpty()) {
                    GlassIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove selected",
                        onClick = {
                            onDeletePeople(selectedPersonIds.toList())
                            selectedPersonIds = emptySet()
                            selectPeopleMode = false
                        },
                    )
                } else {
                    GlassIconButton(
                        icon = Icons.Outlined.CheckCircle,
                        contentDescription = "Select people",
                        onClick = {
                            selectPeopleMode = !selectPeopleMode
                            if (!selectPeopleMode) selectedPersonIds = emptySet()
                        },
                    )
                }
                Spacer(Modifier.width(6.dp))
                GlassIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Add person",
                    onClick = onShowAddPerson,
                    modifier = Modifier.testTag("add_person_button"),
                )
            },
        )

        if (people.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyGlassStateCard(
                    title = "No people yet",
                    body = "Tap + to group photos of family and friends offline.",
                    showArtwork = false,
                    primaryLabel = "Add person",
                    primaryIcon = Icons.Rounded.Add,
                    onPrimaryClick = onShowAddPerson,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize().originVerticalRubberBand(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                itemsIndexed(items = people, key = { _, it -> it.personId }) { idx, person ->
                    val checked = person.personId in selectedPersonIds
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .originScroll3DParallax(index = idx, depth = 0.85f)
                            .liquidGlassClickable(
                                pressedScale = 0.94f,
                                shape = RoundedCornerShape(20.dp),
                                onClick = {
                                    if (selectPeopleMode) {
                                        selectedPersonIds = if (checked) selectedPersonIds - person.personId
                                        else selectedPersonIds + person.personId
                                    } else {
                                        onSelectPerson(person.personId)
                                    }
                                },
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .border(
                                    width = if (checked) 2.5.dp else 1.5.dp,
                                    brush = Brush.linearGradient(
                                        if (checked) listOf(Color.White, Color.White)
                                        else listOf(glass.rimBright, glass.rimSubtle),
                                    ),
                                    shape = CircleShape,
                                )
                                .background(glass.tilePlaceholder),
                            contentAlignment = Alignment.Center,
                        ) {
                            val coverUri = person.coverUriKey?.let { Uri.parse(it) } ?: person.items.firstOrNull()?.uri
                            if (coverUri != null) {
                                MediaThumbnailImage(
                                    uri = coverUri,
                                    isVideo = false,
                                    contentDescription = person.name,
                                    mediaRepository = mediaRepository,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(Icons.Rounded.Face, contentDescription = null, tint = onSecondary, modifier = Modifier.size(34.dp))
                            }
                            if (selectPeopleMode) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(if (checked) Color.White else Color.Black.copy(alpha = 0.45f))
                                        .border(1.4.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (checked) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF0A0E14), modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = person.name,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "${person.items.size} photos",
                            style = MaterialTheme.typography.labelSmall,
                            color = onSecondary,
                        )
                    }
                }
            }
        }
    }

    if (showAddPersonDialog) {
        AddPersonGlassDialog(
            mediaPool = allMedia,
            mediaRepository = mediaRepository,
            onSave = onAddPerson,
            onDismiss = onDismissAddPerson,
        )
    }
}

@Composable
fun LocationScreen(
    locations: List<LocationGroup>,
    selectedCity: String?,
    mediaRepository: MediaRepository,
    bottomPadding: Dp,
    isSelectionMode: Boolean,
    selectedUriKeys: Set<String>,
    onBack: () -> Unit,
    onSelectCity: (String) -> Unit,
    onItemClick: (List<MediaItem>, Int) -> Unit,
    onEnterSelection: (List<MediaItem>, MediaItem?) -> Unit,
    onToggleSelection: (MediaItem, List<MediaItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val settings = LocalGlassSettings.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()

    if (selectedCity != null) {
        val items = locations.firstOrNull { it.city == selectedCity }?.items.orEmpty()
        OverlayMediaGridScreen(
            title = selectedCity,
            subtitle = "${items.size} photos",
            items = items,
            mediaRepository = mediaRepository,
            bottomPadding = bottomPadding,
            gridColumns = settings.gridColumns.coerceIn(3, 5),
            isSelectionMode = isSelectionMode,
            selectedUriKeys = selectedUriKeys,
            onBack = onBack,
            onItemClick = onItemClick,
            onEnterSelection = onEnterSelection,
            onToggleSelection = onToggleSelection,
            modifier = modifier,
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        OverlayHeaderBar(
            title = "Location",
            subtitle = "Offline city albums",
            onBack = onBack,
        )
        if (locations.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyGlassStateCard(
                    title = "No locations found",
                    body = "Photos with GPS EXIF data will automatically group by city here.",
                    showArtwork = false,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize().originVerticalRubberBand(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = bottomPadding),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(items = locations, key = { _, it -> it.city }) { idx, group ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .originScroll3DParallax(index = idx, depth = 0.85f)
                            .liquidGlassClickable(
                                pressedScale = 0.95f,
                                shape = RoundedCornerShape(20.dp),
                                onClick = { onSelectCity(group.city) },
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .monoGlassSurface(shape = RoundedCornerShape(20.dp), strong = true, elevation = 8.dp, showSheen = false),
                        ) {
                            MiniPhotoCollage(
                                previews = fillFourPreviews(group.items, group.items),
                                fallbackIcon = Icons.Rounded.LocationOn,
                                mediaRepository = mediaRepository,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp)
                                    .clip(RoundedCornerShape(17.dp)),
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = group.city,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${group.items.size} items",
                            style = MaterialTheme.typography.labelSmall,
                            color = onSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun OverlayHeaderBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
            modifier = Modifier.testTag("overlay_back_button"),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = onSecondary,
            )
        }
        trailing()
    }
}

@Composable
internal fun OverlayMediaGridScreen(
    title: String,
    subtitle: String,
    items: List<MediaItem>,
    mediaRepository: MediaRepository,
    bottomPadding: Dp,
    gridColumns: Int,
    isSelectionMode: Boolean,
    selectedUriKeys: Set<String>,
    onBack: () -> Unit,
    onItemClick: (List<MediaItem>, Int) -> Unit,
    onEnterSelection: (List<MediaItem>, MediaItem?) -> Unit,
    onToggleSelection: (MediaItem, List<MediaItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        OverlayHeaderBar(
            title = title,
            subtitle = subtitle,
            onBack = onBack,
            trailing = {
                if (items.isNotEmpty() && !isSelectionMode) {
                    GlassIconButton(
                        icon = Icons.Outlined.CheckCircle,
                        contentDescription = "Select items",
                        onClick = { onEnterSelection(items, null) },
                    )
                }
            },
        )
        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyGlassStateCard(
                    title = "No items here yet",
                    body = "Matching photos and videos will show up here automatically.",
                    showArtwork = false,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                modifier = Modifier.fillMaxSize().originVerticalRubberBand(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = bottomPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(items = items, key = { _, item -> item.id }) { index, item ->
                    MediaGridTile(
                        item = item,
                        mediaRepository = mediaRepository,
                        isSelectionMode = isSelectionMode,
                        isSelected = item.uriKey in selectedUriKeys,
                        onClick = {
                            if (isSelectionMode) onToggleSelection(item, items)
                            else onItemClick(items, index)
                        },
                        onLongClick = { onEnterSelection(items, item) },
                        modifier = Modifier.originScroll3DParallax(index = index),
                    )
                }
            }
        }
    }
}

@Composable
private fun AddPersonGlassDialog(
    mediaPool: List<MediaItem>,
    mediaRepository: MediaRepository,
    onSave: (String, List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val glass = LocalMonoGlass.current
    val primary = if (glass.isDark) Color(0xFFF8FAFC) else Color(0xFF0A0E14)
    val secondary = if (glass.isDark) Color(0xFFB5BECE) else Color(0xFF3E4858)
    var name by remember { mutableStateOf("") }
    var chosenUris by remember { mutableStateOf(setOf<String>()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val shape = RoundedCornerShape(30.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 420.dp)
                .shadow(24.dp, shape)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        if (glass.isDark) {
                            listOf(Color(0xFF1B212C).copy(alpha = 0.72f), Color(0xFF10141C).copy(alpha = 0.64f))
                        } else {
                            listOf(Color.White.copy(alpha = 0.62f), Color(0xFFE6ECF5).copy(alpha = 0.48f))
                        },
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = if (glass.isDark) 0.48f else 0.92f), shape)
                .padding(20.dp),
        ) {
            Text(
                text = "Add person",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = primary,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text("Enter name", color = secondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = primary,
                    unfocusedTextColor = primary,
                    focusedBorderColor = primary,
                    unfocusedBorderColor = secondary.copy(alpha = 0.45f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Tap photos to include (${chosenUris.size} selected)",
                style = MaterialTheme.typography.labelMedium,
                color = secondary,
            )
            Spacer(Modifier.height(8.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxWidth().height(180.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(mediaPool.take(24), key = { it.id }) { item ->
                    MediaGridTile(
                        item = item,
                        mediaRepository = mediaRepository,
                        isSelectionMode = true,
                        isSelected = item.uriKey in chosenUris,
                        onClick = {
                            chosenUris = if (item.uriKey in chosenUris) chosenUris - item.uriKey
                            else chosenUris + item.uriKey
                        },
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (glass.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f))
                        .liquidGlassClickable(pressedScale = 0.96f, shape = RoundedCornerShape(24.dp), onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge, color = primary)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (glass.isDark) Color.White.copy(alpha = 0.28f) else Color.White)
                        .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                        .liquidGlassClickable(
                            pressedScale = 0.96f,
                            shape = RoundedCornerShape(24.dp),
                            onClick = {
                                if (name.isNotBlank()) onSave(name, chosenUris.toList())
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Save", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = primary)
                }
            }
        }
    }
}

private fun smartCategoryIcon(category: SmartCategory): ImageVector = when (category) {
    SmartCategory.PEOPLE -> Icons.Rounded.People
    SmartCategory.LOCATION -> Icons.Rounded.LocationOn
    SmartCategory.DOCUMENTS -> Icons.Rounded.Description
    SmartCategory.QR_CODE -> Icons.Rounded.QrCode2
    SmartCategory.GROUP_PHOTO -> Icons.Rounded.Groups
    SmartCategory.SELFIE -> Icons.Rounded.Face
    SmartCategory.PLANTS -> Icons.Rounded.LocalFlorist
    SmartCategory.FOOD -> Icons.Rounded.Restaurant
    SmartCategory.BUILDING -> Icons.Rounded.Apartment
    SmartCategory.ACCESSORIES -> Icons.Rounded.Watch
    SmartCategory.CARS -> Icons.Rounded.DirectionsCar
}

package com.monobhai.monophoto.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.monobhai.monophoto.R
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import com.monobhai.monophoto.ui.theme.monoGlassSurface
import java.util.Calendar
import java.util.TimeZone

/**
 * Pure neutral 3D Liquid Glass metadata editor shown inside the Photo Details sheet.
 * Allows editing photo title, capture date/time (via native Material 3 pickers), and location tag.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoMetadataEditorForm(
    item: MediaItem,
    onCancel: () -> Unit,
    onSave: (title: String, dateTakenMillis: Long, locationTag: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    var titleText by remember(item.uriKey) { mutableStateOf(item.displayName) }
    var dateMillis by remember(item.uriKey) {
        mutableLongStateOf(if (item.dateTakenMillis > 0L) item.dateTakenMillis else System.currentTimeMillis())
    }
    var locationText by remember(item.uriKey) { mutableStateOf(item.locationName.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val fieldShape = RoundedCornerShape(18.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = glass.textPrimary,
        unfocusedTextColor = glass.textPrimary,
        focusedContainerColor = if (glass.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.56f),
        unfocusedContainerColor = if (glass.isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.38f),
        focusedBorderColor = glass.rimHighlight.copy(alpha = if (glass.isDark) 0.72f else 0.96f),
        unfocusedBorderColor = glass.rimHighlight.copy(alpha = if (glass.isDark) 0.24f else 0.58f),
        cursorColor = glass.textPrimary,
        focusedLabelColor = glass.textPrimary,
        unfocusedLabelColor = glass.textSecondary,
        focusedPlaceholderColor = glass.textTertiary,
        unfocusedPlaceholderColor = glass.textTertiary,
        focusedLeadingIconColor = glass.textPrimary,
        unfocusedLeadingIconColor = glass.textSecondary,
        focusedTrailingIconColor = glass.textSecondary,
        unfocusedTrailingIconColor = glass.textSecondary,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Title field
        OutlinedTextField(
            value = titleText,
            onValueChange = { titleText = it },
            label = { Text(stringResource(R.string.metadata_title_label)) },
            singleLine = true,
            shape = fieldShape,
            colors = fieldColors,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            trailingIcon = {
                if (titleText.isNotEmpty()) {
                    IconButton(onClick = { titleText = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear title",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("metadata_title_input"),
        )

        // Capture Date & Time selector card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    if (glass.isDark) Color.White.copy(alpha = 0.06f)
                    else Color.White.copy(alpha = 0.44f),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            glass.rimHighlight.copy(alpha = if (glass.isDark) 0.36f else 0.80f),
                            glass.rimSubtle,
                        ),
                    ),
                    shape = RoundedCornerShape(20.dp),
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.metadata_date_label),
                style = MaterialTheme.typography.labelMedium,
                color = glass.textSecondary,
            )
            Text(
                text = FormatUtils.formatFullDate(dateMillis),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = glass.textPrimary,
                modifier = Modifier.testTag("metadata_date_display"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetadataPickerPill(
                    icon = Icons.Rounded.CalendarToday,
                    label = stringResource(R.string.metadata_pick_date),
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f).testTag("metadata_pick_date_button"),
                )
                MetadataPickerPill(
                    icon = Icons.Rounded.Schedule,
                    label = stringResource(R.string.metadata_pick_time),
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f).testTag("metadata_pick_time_button"),
                )
            }
        }

        // Location tag field
        OutlinedTextField(
            value = locationText,
            onValueChange = { locationText = it },
            label = { Text(stringResource(R.string.metadata_location_label)) },
            placeholder = { Text(stringResource(R.string.metadata_location_hint)) },
            singleLine = true,
            shape = fieldShape,
            colors = fieldColors,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingIcon = {
                if (locationText.isNotEmpty()) {
                    IconButton(onClick = { locationText = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear location",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("metadata_location_input"),
        )

        Spacer(Modifier.height(4.dp))

        // Cancel & Save action row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .monoGlassSurface(shape = RoundedCornerShape(24.dp), elevation = 4.dp)
                    .liquidGlassClickable(
                        pressedScale = 0.96f,
                        shape = RoundedCornerShape(24.dp),
                        onClick = onCancel,
                    )
                    .testTag("metadata_cancel_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.metadata_cancel),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = glass.textPrimary,
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (glass.isDark) glass.rimHighlight else Color(0xFF141A24))
                    .border(
                        width = 1.dp,
                        color = glass.rimHighlight.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(24.dp),
                    )
                    .liquidGlassClickable(
                        pressedScale = 0.96f,
                        shape = RoundedCornerShape(24.dp),
                        onClick = { onSave(titleText, dateMillis, locationText) },
                    )
                    .testTag("metadata_save_button"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (glass.isDark) Color(0xFF0E131B) else Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.metadata_save),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (glass.isDark) Color(0xFF0E131B) else Color.White,
                )
            }
        }
    }

    if (showDatePicker) {
        val initialUtcMillis = remember(dateMillis) { localToUtcMidnight(dateMillis) }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(
                containerColor = if (glass.isDark) Color(0xFF1A202B) else Color(0xFFF1F4FA),
            ),
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcSelected ->
                            dateMillis = mergeUtcDateIntoLocal(utcSelected, dateMillis)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(R.string.metadata_save), color = glass.textPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.metadata_cancel), color = glass.textSecondary)
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val localCal = remember(dateMillis) {
            Calendar.getInstance().apply { timeInMillis = dateMillis }
        }
        val timeState = rememberTimePickerState(
            initialHour = localCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = localCal.get(Calendar.MINUTE),
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = if (glass.isDark) Color(0xFF1A202B) else Color(0xFFF1F4FA),
            title = {
                Text(
                    text = stringResource(R.string.metadata_pick_time),
                    color = glass.textPrimary,
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TimePicker(
                        state = timeState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = if (glass.isDark) Color(0xFF262F3F) else Color(0xFFE0E6F0),
                            selectorColor = if (glass.isDark) glass.rimHighlight else Color(0xFF141A24),
                        ),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = Calendar.getInstance().apply {
                            timeInMillis = dateMillis
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        dateMillis = updated.timeInMillis
                        showTimePicker = false
                    },
                ) {
                    Text(stringResource(R.string.metadata_save), color = glass.textPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.metadata_cancel), color = glass.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun MetadataPickerPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(
                if (glass.isDark) Color.White.copy(alpha = 0.12f)
                else Color.White.copy(alpha = 0.72f),
            )
            .border(
                width = 1.dp,
                color = glass.rimHighlight.copy(alpha = if (glass.isDark) 0.34f else 0.85f),
                shape = shape,
            )
            .liquidGlassClickable(
                pressedScale = 0.95f,
                shape = shape,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = glass.textPrimary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = glass.textPrimary,
            maxLines = 1,
        )
    }
}

private fun localToUtcMidnight(localMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH),
        )
    }
    return utc.timeInMillis
}

private fun mergeUtcDateIntoLocal(utcMillis: Long, currentLocalMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    val local = Calendar.getInstance().apply {
        timeInMillis = currentLocalMillis
        set(Calendar.YEAR, utc.get(Calendar.YEAR))
        set(Calendar.MONTH, utc.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
    }
    return local.timeInMillis
}

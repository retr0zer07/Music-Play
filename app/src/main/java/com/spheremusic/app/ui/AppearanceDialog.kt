package com.spheremusic.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spheremusic.app.R

@Composable
fun AppearanceDialog(
    settings: VisualSettings,
    onChange: (VisualSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.appearance), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.appearance_color), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        AccentStyle.entries.forEach { accent ->
                            val selected = settings.accent == accent
                            Box(
                                Modifier.size(44.dp).clip(CircleShape)
                                    .background(accent.primary)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.2f),
                                        shape = CircleShape,
                                    )
                                    .clickable { onChange(settings.copy(accent = accent)) },
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.appearance_player), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoverStyle.entries.forEach { style ->
                            OptionChip(
                                label = stringResource(
                                    when (style) {
                                        CoverStyle.VINYL -> R.string.appearance_vinyl
                                        CoverStyle.SQUARE -> R.string.appearance_square
                                        CoverStyle.FLOATING -> R.string.appearance_floating
                                    },
                                ),
                                selected = settings.coverStyle == style,
                                modifier = Modifier.weight(1f),
                            ) { onChange(settings.copy(coverStyle = style)) }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.appearance_atmosphere), style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = settings.atmosphere,
                        onValueChange = { onChange(settings.copy(atmosphere = it)) },
                        valueRange = 0.15f..1f,
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(stringResource(R.string.appearance_motion), style = MaterialTheme.typography.labelLarge)
                        Text(
                            stringResource(R.string.appearance_motion_help),
                            color = SphereMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(stringResource(R.string.online_metadata), style = MaterialTheme.typography.labelLarge)
                            Text(
                                stringResource(R.string.online_metadata_help),
                                color = SphereMuted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Switch(
                            checked = settings.onlineMetadata,
                            onCheckedChange = { onChange(settings.copy(onlineMetadata = it)) },
                        )
                    }
                    Switch(
                        checked = settings.motion,
                        onCheckedChange = { onChange(settings.copy(motion = it)) },
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(stringResource(R.string.lrclib_lyrics), style = MaterialTheme.typography.labelLarge)
                        Text(
                            stringResource(R.string.lrclib_lyrics_help),
                            color = SphereMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(
                        checked = settings.lrclibLyrics,
                        onCheckedChange = { onChange(settings.copy(lrclibLyrics = it)) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onDismiss) { Text(stringResource(R.string.done)) }
        },
    )
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier.height(40.dp).clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else SphereElevated)
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else SphereMuted,
            maxLines = 1,
        )
    }
}

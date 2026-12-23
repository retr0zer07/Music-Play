package com.spheremusic.app.ui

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spheremusic.app.R

@Composable
internal fun NeonProfile(
    settings: VisualSettings,
    songCount: Int,
    favoriteCount: Int,
    playlistCount: Int,
    onChange: (VisualSettings) -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 20.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item("profile") {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(settings.accent.background, Color.White.copy(alpha = 0.055f))))
                    .padding(23.dp),
            ) {
                Box(
                    Modifier.size(82.dp).clip(RoundedCornerShape(27.dp))
                        .background(Brush.linearGradient(listOf(settings.accent.primary, settings.accent.secondary))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("S", color = settings.accent.background, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineLarge)
                }
                Text(stringResource(R.string.profile_space), Modifier.padding(top = 18.dp), color = settings.accent.primary, style = MaterialTheme.typography.labelLarge)
                Text(stringResource(R.string.profile_title), Modifier.padding(top = 5.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Text(stringResource(R.string.profile_body), Modifier.padding(top = 6.dp), color = SphereMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
        item("stats") {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                NeonStat(Modifier.weight(1f), songCount, R.string.songs)
                NeonStat(Modifier.weight(1f), favoriteCount, R.string.favorites)
                NeonStat(Modifier.weight(1f), playlistCount, R.string.playlists)
            }
        }
        item("palette") {
            ProfileTitle(R.string.appearance_color)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(AccentStyle.entries) { accent ->
                    Box(
                        Modifier.size(if (settings.accent == accent) 52.dp else 46.dp).clip(RoundedCornerShape(17.dp))
                            .background(Brush.linearGradient(listOf(accent.primary, accent.secondary, accent.background)))
                            .border(if (settings.accent == accent) 3.dp else 1.dp, Color.White.copy(alpha = if (settings.accent == accent) 1f else 0.15f), RoundedCornerShape(17.dp))
                            .clickable { onChange(settings.copy(accent = accent)) },
                    )
                }
            }
        }
        item("cover") {
            ProfileTitle(R.string.appearance_player)
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                CoverStyle.entries.forEach { style ->
                    NeonChoice(
                        text = stringResource(
                            when (style) {
                                CoverStyle.VINYL -> R.string.appearance_vinyl
                                CoverStyle.SQUARE -> R.string.appearance_square
                                CoverStyle.FLOATING -> R.string.appearance_floating
                            },
                        ),
                        selected = settings.coverStyle == style,
                    ) { onChange(settings.copy(coverStyle = style)) }
                }
            }
        }
        item("density") {
            ProfileTitle(R.string.density)
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                NeonChoice(stringResource(R.string.density_comfortable), settings.density == DensityStyle.COMFORTABLE) {
                    onChange(settings.copy(density = DensityStyle.COMFORTABLE))
                }
                NeonChoice(stringResource(R.string.density_compact), settings.density == DensityStyle.COMPACT) {
                    onChange(settings.copy(density = DensityStyle.COMPACT))
                }
            }
        }
        item("motion") {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.045f)).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.appearance_motion), fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.appearance_motion_help), color = SphereMuted, style = MaterialTheme.typography.bodySmall)
                }
                Switch(settings.motion, onCheckedChange = { onChange(settings.copy(motion = it)) })
            }
        }
    }
}

@Composable
private fun NeonStat(modifier: Modifier, count: Int, label: Int) {
    Column(
        modifier.height(74.dp).clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(18.dp))
            .padding(13.dp),
    ) {
        Text(count.toString(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge)
        Text(stringResource(label), color = SphereMuted, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ProfileTitle(title: Int) {
    Text(stringResource(title), Modifier.padding(bottom = 9.dp), fontWeight = FontWeight.Bold)
}

@Composable
private fun NeonChoice(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text,
        Modifier.clip(RoundedCornerShape(15.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.045f))
            .border(1.dp, if (selected) Color.Transparent else Color.White.copy(alpha = 0.08f), RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 11.dp),
        color = if (selected) MaterialTheme.colorScheme.background else SphereMuted,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
    )
}

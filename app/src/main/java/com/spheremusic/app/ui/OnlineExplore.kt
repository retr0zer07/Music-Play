package com.spheremusic.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.spheremusic.app.R
import com.spheremusic.app.data.ExtensionMusicClient
import com.spheremusic.app.data.ExtensionRegistryStore
import com.spheremusic.app.data.OnlineCatalogClient
import com.spheremusic.app.data.OnlineTrack
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun OnlineExplore(
    onPreview: (OnlineTrack) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extensionStore = remember(context) { ExtensionRegistryStore(context.applicationContext) }
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    fun search() {
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(350)
            loading = true
            failed = false
            results = try {
                val extensions = extensionStore.saved()?.extensions.orEmpty()
                    .filter { it.enabled && it.compatible }
                buildList {
                    addAll(runCatching { OnlineCatalogClient.search(query) }.getOrElse { emptyList() })
                    extensions.forEach { extension ->
                        addAll(runCatching { ExtensionMusicClient.search(extension, query) }.getOrElse { emptyList() })
                    }
                }
            } catch (error: IOException) {
                failed = true
                emptyList()
            } catch (error: IllegalStateException) {
                failed = true
                emptyList()
            }
            loading = false
        }
    }
    LaunchedEffect(query) { if (query.trim().length >= 2) search() else results = emptyList() }

    Column(modifier) {
        TextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.online_search_hint)) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.White.copy(alpha = 0.055f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            failed -> EmptyState(R.string.online_error, R.string.online_error_body, Modifier.weight(1f))
            query.length < 2 -> EmptyState(R.string.online_explore, R.string.online_explore_body, Modifier.weight(1f))
            results.isEmpty() -> EmptyState(R.string.no_results, R.string.online_no_results_body, Modifier.weight(1f))
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 18.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(results, key = { it.id }) { track ->
                    OnlineTrackRow(track) { onPreview(track) }
                }
            }
        }
    }
}

@Composable
private fun OnlineTrackRow(track: OnlineTrack, onPreview: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .clickable(onClick = onPreview)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = track.artworkUrl,
            contentDescription = null,
            Modifier.size(62.dp).clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Crop,
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(track.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = SphereMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${track.provider} · ${if (track.fullTrack) stringResource(R.string.full_track) else track.album}",
                color = SphereMuted.copy(alpha = 0.7f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onPreview) {
            Icon(
                Icons.Rounded.PlayArrow,
                stringResource(if (track.fullTrack) R.string.play else R.string.play_preview),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

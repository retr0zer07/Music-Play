package com.spheremusic.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spheremusic.app.R
import com.spheremusic.app.data.ExtensionRegistryStore
import java.io.IOException
import kotlinx.coroutines.launch

@Composable
internal fun ExtensionSettingsSection(settings: VisualSettings) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { ExtensionRegistryStore(context.applicationContext) }
    var registry by remember { mutableStateOf(store.saved()) }
    var dialogOpen by remember { mutableStateOf(false) }
    var registryUrl by remember { mutableStateOf(registry?.url.orEmpty()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }

    Column(
        Modifier.fillMaxWidth().clip(settings.surfaceShape(20))
            .background(Color.White.copy(alpha = 0.045f)).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Extension, null, tint = settings.accent.primary)
            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                Text(stringResource(R.string.extensions_title), fontWeight = FontWeight.Bold)
                Text(
                    stringResource(
                        if (registry == null) R.string.extensions_empty else R.string.extensions_count,
                        registry?.extensions?.size ?: 0,
                    ),
                    color = SphereMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(onClick = {
                registryUrl = registry?.url.orEmpty()
                error = null
                dialogOpen = true
            }) {
                Text(stringResource(if (registry == null) R.string.extensions_add else R.string.extensions_manage))
            }
        }
        registry?.extensions?.forEach { extension ->
            Row(
                Modifier.fillMaxWidth().padding(top = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(extension.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        stringResource(
                            if (extension.compatible) R.string.extension_compatible else R.string.extension_needs_adapter,
                            extension.sourceType.uppercase(),
                        ),
                        color = if (extension.compatible) settings.accent.primary else SphereMuted,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Switch(
                    checked = extension.enabled,
                    onCheckedChange = { enabled ->
                        store.setEnabled(extension.id, enabled)
                        registry = store.saved()
                    },
                    enabled = extension.compatible,
                )
            }
        }
    }

    if (dialogOpen) {
        AlertDialog(
            onDismissRequest = { if (!loading) dialogOpen = false },
            title = { Text(stringResource(R.string.extensions_registry_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.extensions_registry_help), style = MaterialTheme.typography.bodySmall)
                    TextField(
                        value = registryUrl,
                        onValueChange = { registryUrl = it },
                        Modifier.fillMaxWidth().padding(top = 12.dp),
                        singleLine = true,
                        label = { Text(stringResource(R.string.extensions_registry_url)) },
                        enabled = !loading,
                    )
                    error?.let {
                        Text(
                            stringResource(it),
                            Modifier.padding(top = 10.dp),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    if (loading) {
                        CircularProgressIndicator(Modifier.padding(top = 14.dp).size(28.dp), strokeWidth = 2.dp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = registryUrl.trim().isNotEmpty() && !loading,
                    onClick = {
                        loading = true
                        error = null
                        scope.launch {
                            try {
                                registry = store.add(registryUrl)
                                dialogOpen = false
                            } catch (exception: IllegalArgumentException) {
                                error = R.string.extensions_registry_invalid
                            } catch (exception: org.json.JSONException) {
                                error = R.string.extensions_registry_invalid
                            } catch (exception: SecurityException) {
                                error = R.string.extensions_registry_error
                            } catch (exception: IOException) {
                                error = R.string.extensions_registry_error
                            } finally {
                                loading = false
                            }
                        }
                    },
                ) { Text(stringResource(R.string.extensions_import)) }
            },
            dismissButton = {
                TextButton(enabled = !loading, onClick = {
                    if (registry != null) {
                        store.remove()
                        registry = null
                        dialogOpen = false
                    } else dialogOpen = false
                }) {
                    if (registry != null) Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp))
                    Text(
                        stringResource(if (registry == null) R.string.cancel else R.string.extensions_remove),
                        Modifier.padding(start = 6.dp),
                    )
                }
            },
        )
    }
}

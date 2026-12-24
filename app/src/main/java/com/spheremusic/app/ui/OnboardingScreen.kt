package com.spheremusic.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.spheremusic.app.R
import com.spheremusic.app.data.ProfileStore
import android.net.Uri

@Composable
internal fun OnboardingScreen(
    onPickPhoto: () -> Unit,
    selectedPhoto: Uri?,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    val store = remember(context) { ProfileStore(context.applicationContext) }
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(store.snapshot().name) }
    val accent = MaterialTheme.colorScheme.primary
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface)))
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.onboarding_step, step + 1),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            if (step < 2) {
                TextButton(onClick = { step = 2 }) {
                    Text(stringResource(R.string.onboarding_skip))
                }
            }
        }
        when (step) {
            0 -> OnboardingIntro(accent)
            1 -> ProfileStep(
                name = name,
                onName = { name = it.take(30) },
                photo = selectedPhoto,
                onPickPhoto = onPickPhoto,
            )
            else -> PermissionStep()
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(3) { index ->
                    Box(
                        Modifier.padding(horizontal = 4.dp)
                            .size(if (index == step) 20.dp else 7.dp, 7.dp)
                            .clip(CircleShape)
                            .background(if (index == step) accent else accent.copy(alpha = 0.24f)),
                    )
                }
            }
            Button(
                onClick = {
                    if (step < 2) step++ else {
                        if (name.trim().isNotEmpty()) store.saveName(name)
                        store.completeOnboarding()
                        onFinish()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                enabled = step != 1 || name.trim().isNotEmpty(),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text(
                    stringResource(
                        when (step) {
                            0 -> R.string.onboarding_continue
                            1 -> R.string.onboarding_create_profile
                            else -> R.string.onboarding_allow_music
                        },
                    ),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun OnboardingIntro(accent: androidx.compose.ui.graphics.Color) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Image(
            painterResource(R.drawable.sphere_launcher_brand),
            contentDescription = null,
            Modifier.size(190.dp),
            contentScale = ContentScale.Fit,
        )
        Text(
            stringResource(R.string.onboarding_welcome),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            stringResource(R.string.onboarding_welcome_body),
            color = SphereMuted,
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OnboardingPill(Icons.Rounded.LibraryMusic, R.string.onboarding_local)
            OnboardingPill(Icons.Rounded.AutoAwesome, R.string.onboarding_personal)
        }
    }
}

@Composable
private fun ProfileStep(
    name: String,
    onName: (String) -> Unit,
    photo: Uri?,
    onPickPhoto: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(stringResource(R.string.onboarding_profile_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        Box(
            Modifier.size(126.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                .clickable(onClick = onPickPhoto),
            contentAlignment = Alignment.Center,
        ) {
            if (photo != null) {
                Image(
                    rememberAsyncImagePainter(photo),
                    contentDescription = stringResource(R.string.profile_photo),
                    Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(Icons.Rounded.Person, null, Modifier.size(54.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
        TextButton(onClick = onPickPhoto) { Text(stringResource(R.string.onboarding_choose_photo)) }
        OutlinedTextField(
            value = name,
            onValueChange = onName,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.profile_name)) },
        )
    }
}

@Composable
private fun PermissionStep() {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            Modifier.size(150.dp).clip(RoundedCornerShape(42.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.LibraryMusic, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text(stringResource(R.string.onboarding_permission_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        Text(stringResource(R.string.onboarding_permission_body), color = SphereMuted, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun OnboardingPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: Int,
) {
    Row(
        Modifier.clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(label), Modifier.padding(start = 7.dp), style = MaterialTheme.typography.labelMedium)
    }
}

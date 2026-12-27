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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.ReelPulseViewModel
import com.example.ui.components.PulseGradientButton
import com.example.ui.components.ReelMediaImage
import com.example.ui.components.SelectablePill
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseMint

@Composable
fun UploadReelScreen(
    viewModel: ReelPulseViewModel,
    onPublishedNavigateToFeed: () -> Unit
) {
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var caption by remember { mutableStateOf("") }
    var audioTrack by remember { mutableStateOf("Pulse Drift • Original") }
    var hashtags by remember { mutableStateOf("#reels #creator #viral") }
    var coverKey by remember { mutableStateOf("neon_city") }
    var selectedMediaUri by remember { mutableStateOf("") }
    var monetized by remember { mutableStateOf(true) }
    var subscriberOnly by remember { mutableStateOf(false) }
    var addPoll by remember { mutableStateOf(true) }
    var pollQuestion by remember { mutableStateOf("Should I drop Part 2?") }
    var pollOptionA by remember { mutableStateOf("Yes, ASAP!") }
    var pollOptionB by remember { mutableStateOf("Behind the scenes") }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedMediaUri = uri.toString()
        }
    }

    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoCall,
                    contentDescription = null,
                    tint = PulseCoral,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.upload_reel_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Upload, monetize, and attach a live audience poll",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // 9:16 Preview + Studio Cover Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    ReelMediaImage(
                        coverKey = coverKey,
                        mediaUri = selectedMediaUri,
                        contentDescription = "Reel preview cover",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xCC000000))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        if (monetized) {
                            Surface(
                                color = PulseMint.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "MONETIZED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            text = caption.ifBlank { "Your reel preview…" },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 2
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            mediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pick_media_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PermMedia,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (selectedMediaUri.isNotBlank()) "Change Media" else "Pick Video / Cover")
                    }

                    Text(
                        text = "Studio Backdrop Presets",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val presets = listOf(
                        "neon_city" to "Neon",
                        "sunset_dance" to "Sunset",
                        "studio_desk" to "Studio"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { (key, title) ->
                            val selected = coverKey == key && selectedMediaUri.isBlank()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (selected) 2.dp else 0.dp,
                                        color = if (selected) PulseCoral else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        coverKey = key
                                        selectedMediaUri = ""
                                    }
                            ) {
                                ReelMediaImage(
                                    coverKey = key,
                                    contentDescription = title,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    if (selectedMediaUri.isNotBlank()) {
                        Text(
                            text = "Custom media selected from device",
                            style = MaterialTheme.typography.labelSmall,
                            color = PulseMint
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            OutlinedTextField(
                value = caption,
                onValueChange = {
                    if (it.length <= 300) {
                        caption = it
                        validationError = null
                    }
                },
                label = { Text("Caption") },
                placeholder = { Text("Write a hook that boosts watch time…") },
                minLines = 3,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reel_caption_input")
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = hashtags,
                onValueChange = { hashtags = it },
                label = { Text("Hashtags (up to 10)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Trending Audio",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("Pulse Drift • Original", "Night Bass • 128 BPM", "Golden Lo-Fi").forEach { track ->
                    SelectablePill(
                        label = track.substringBefore(" •"),
                        selected = audioTrack == track,
                        onClick = { audioTrack = track },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Monetization & Subscriber-only controls
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = PulseMint
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Monetize this Reel", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Earn ad RPM & Creator Fund bonus",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = monetized,
                            onCheckedChange = { monetized = it },
                            modifier = Modifier.testTag("monetize_switch")
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = PulseAmber
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("VIP Subscribers Only", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Gate full reel behind your paid tier",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = subscriberOnly,
                            onCheckedChange = { subscriberOnly = it },
                            modifier = Modifier.testTag("vip_only_switch")
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Interactive Poll Composer
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Poll,
                                contentDescription = null,
                                tint = PulseCoral
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Live Poll Overlay", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Boost comments & real-time votes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = addPoll,
                            onCheckedChange = { addPoll = it }
                        )
                    }

                    if (addPoll) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = pollQuestion,
                            onValueChange = { if (it.length <= 120) pollQuestion = it },
                            label = { Text("Poll Question") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = pollOptionA,
                                onValueChange = { if (it.length <= 40) pollOptionA = it },
                                label = { Text("Option A") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = pollOptionB,
                                onValueChange = { if (it.length <= 40) pollOptionB = it },
                                label = { Text("Option B") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (!validationError.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(20.dp))

            if (isBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PulseCoral)
                }
            } else {
                PulseGradientButton(
                    text = "Publish Reel Now",
                    icon = Icons.Rounded.CloudUpload,
                    onClick = {
                        if (caption.trim().isEmpty()) {
                            validationError = "Add a short caption before publishing."
                            return@PulseGradientButton
                        }
                        viewModel.publishReel(
                            caption = caption,
                            audioTrack = audioTrack,
                            coverKey = coverKey,
                            mediaUri = selectedMediaUri,
                            hashtagsRaw = hashtags,
                            monetized = monetized,
                            subscriberOnly = subscriberOnly,
                            pollQuestion = if (addPoll) pollQuestion else "",
                            pollOptionA = if (addPoll) pollOptionA else "",
                            pollOptionB = if (addPoll) pollOptionB else "",
                            onPublished = {
                                caption = ""
                                selectedMediaUri = ""
                                onPublishedNavigateToFeed()
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_reel_button")
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

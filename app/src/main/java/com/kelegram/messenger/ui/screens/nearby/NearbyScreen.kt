package com.kelegram.messenger.ui.screens.nearby

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kelegram.messenger.R
import com.kelegram.messenger.p2p.NearbyPeer
import com.kelegram.messenger.p2p.NearbyPermissions
import com.kelegram.messenger.p2p.PeerState
import com.kelegram.messenger.ui.components.Avatar
import com.kelegram.messenger.ui.theme.kelegramColors

/** Discovery screen for nearby Kelegram devices over Bluetooth and Wi-Fi Direct. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyScreen(
    onBack: () -> Unit,
    onOpenChat: (Long) -> Unit,
    viewModel: NearbyViewModel = viewModel(factory = NearbyViewModel.Factory),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val openedChat by viewModel.openedChat.collectAsStateWithLifecycle()
    val colors = kelegramColors
    var granted by remember { mutableStateOf(NearbyPermissions.allGranted(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        granted = result.values.all { it } || NearbyPermissions.allGranted(context)
    }

    LaunchedEffect(granted) {
        if (granted && !state.isRunning) viewModel.start("Kelegram")
    }
    LaunchedEffect(openedChat) {
        openedChat?.let {
            viewModel.consumeOpenedChat()
            onOpenChat(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nearby_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Radar(active = state.isRunning && granted)

            Text(
                text = when {
                    !granted -> stringResource(R.string.nearby_permission_body)
                    state.peers.isEmpty() -> stringResource(R.string.nearby_scanning)
                    else -> stringResource(R.string.nearby_found, state.peers.size)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.bubbleMetaIncoming,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            Spacer(Modifier.height(16.dp))

            if (!granted) {
                Button(
                    onClick = { permissionLauncher.launch(NearbyPermissions.required()) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.bubbleTail),
                ) {
                    Text(stringResource(R.string.nearby_grant))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.nearby_permission_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.bubbleMetaIncoming,
                    textAlign = TextAlign.Center,
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Chip(Icons.Filled.Bluetooth, stringResource(R.string.nearby_bluetooth))
                    Chip(Icons.Filled.WifiTethering, stringResource(R.string.nearby_wifi))
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.peers, key = { it.endpointId }) { peer ->
                        PeerRow(
                            peer = peer,
                            onConnect = { viewModel.connect(peer.endpointId) },
                            onOpen = { viewModel.openChat(peer.endpointId, peer.name) },
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun Radar(active: Boolean) {
    val colors = kelegramColors
    val transition = rememberInfiniteTransition(label = "radar")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radarPulse",
    )
    Box(
        modifier = Modifier
            .size(220.dp)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        repeat(3) { ring ->
            val progress = ((pulse + ring / 3f) % 1f)
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .graphicsLayer {
                        scaleX = 0.4f + progress * 0.6f
                        scaleY = 0.4f + progress * 0.6f
                        alpha = if (active) (1f - progress) * 0.5f else 0.08f
                    }
                    .clip(CircleShape)
                    .background(colors.bubbleTail),
            )
        }
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(colors.bubbleTail),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.WifiTethering,
                contentDescription = null,
                tint = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.size(38.dp),
            )
        }
    }
}

@Composable
private fun Chip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = kelegramColors.selectedRow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = kelegramColors.bubbleTail,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(text = label, fontSize = 12.sp)
        }
    }
}

@Composable
private fun PeerRow(peer: NearbyPeer, onConnect: () -> Unit, onOpen: () -> Unit) {
    val colors = kelegramColors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(
                name = peer.name,
                colorSeed = (peer.name.hashCode() and 0x7fffffff) % 7,
                size = 44.dp,
                online = peer.state == PeerState.CONNECTED,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = peer.name,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(
                        when (peer.state) {
                            PeerState.DISCOVERED -> R.string.peer_found
                            PeerState.CONNECTING -> R.string.peer_connecting
                            PeerState.CONNECTED -> R.string.peer_connected
                            PeerState.FAILED -> R.string.peer_failed
                        },
                    ),
                    fontSize = 12.sp,
                    color = colors.bubbleMetaIncoming,
                )
            }
            when (peer.state) {
                PeerState.CONNECTED -> Button(
                    onClick = onOpen,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.bubbleTail),
                ) { Text(stringResource(R.string.peer_open_chat)) }

                PeerState.CONNECTING -> CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = colors.bubbleTail,
                    strokeWidth = 2.dp,
                )

                else -> Button(
                    onClick = onConnect,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.bubbleTail),
                ) { Text(stringResource(R.string.peer_connect)) }
            }
        }
    }
}

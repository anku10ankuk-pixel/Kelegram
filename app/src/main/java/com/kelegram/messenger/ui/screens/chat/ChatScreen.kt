package com.kelegram.messenger.ui.screens.chat

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kelegram.messenger.R
import com.kelegram.messenger.data.local.ChatType
import com.kelegram.messenger.data.local.MessageEntity
import com.kelegram.messenger.data.local.MessageType
import com.kelegram.messenger.media.MediaTypes
import com.kelegram.messenger.ui.LocalAppSettings
import com.kelegram.messenger.ui.components.Avatar
import com.kelegram.messenger.ui.components.AvatarShape
import com.kelegram.messenger.ui.components.ChatBackground
import com.kelegram.messenger.ui.components.MessageComposer
import com.kelegram.messenger.ui.components.MessageRow
import com.kelegram.messenger.ui.components.RoundelDialog
import com.kelegram.messenger.ui.components.TypingDots
import com.kelegram.messenger.ui.theme.kelegramColors
import com.kelegram.messenger.util.TimeFormats
import java.util.Locale

/** Conversation screen: media, replies, voice notes, roundels and peer typing state. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    chatId: Long,
    onBack: () -> Unit,
    onOpenRoundelRecorder: () -> Unit,
    viewModel: ChatViewModel = viewModel(factory = ChatViewModel.factory(chatId)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()
    val settings = LocalAppSettings.current
    val colors = kelegramColors
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var menuOpen by remember { mutableStateOf(false) }
    var attachmentsOpen by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var roundelToPlay by remember { mutableStateOf<MessageEntity?>(null) }

    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) viewModel.sendPickedMedia(uri)
    }
    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) viewModel.sendPickedMedia(uri)
    }
    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) viewModel.startRecording() }

    LaunchedEffect(deleted) { if (deleted) onBack() }
    LaunchedEffect(Unit) {
        com.kelegram.messenger.core.ServiceLocator.pendingRoundel.collect { pending ->
            if (pending != null && pending.chatId == chatId) {
                viewModel.sendRoundel(pending.path, pending.durationMs)
                com.kelegram.messenger.core.ServiceLocator.pendingRoundel.value = null
            }
        }
    }
    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) listState.animateScrollToItem(state.messages.lastIndex)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ChatBackground(wallpaper = settings.wallpaper, theme = settings.theme) {
            Column(modifier = Modifier.fillMaxSize()) {
                ChatHeader(
                    state = state,
                    onBack = onBack,
                    menuOpen = menuOpen,
                    onMenuOpenChange = { menuOpen = it },
                    onClearHistory = { confirmClear = true },
                    onDelete = viewModel::deleteChat,
                    onSelectSender = viewModel::selectSender,
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
                ) {
                    items(
                        count = state.messages.size,
                        key = { index -> state.messages[index].id },
                    ) { index ->
                        val message = state.messages[index]
                        val previous = state.messages.getOrNull(index - 1)
                        val showDay = previous == null ||
                            !TimeFormats.isSameDay(previous.timestamp, message.timestamp)
                        if (showDay) {
                            DayHeader(message.timestamp)
                        }
                        val grouped = previous != null &&
                            previous.authorPersonaId == message.authorPersonaId &&
                            !showDay &&
                            message.timestamp - previous.timestamp < 5 * 60_000
                        MessageRow(
                            message = message,
                            grouped = grouped,
                            showAuthor = state.chat?.type != ChatType.CHAT && !message.isOutgoing,
                            progress = message.remoteId?.let { state.transfers[it] },
                            voicePlayback = com.kelegram.messenger.core.ServiceLocator.voicePlayback,
                            onReply = viewModel::setReply,
                            onOpenRoundel = { roundelToPlay = it },
                        )
                    }
                }

                PeerTypingIndicator(state.peerTypingAt)

                MessageComposer(
                    draft = state.draft,
                    replyTo = state.replyTo,
                    recording = state.recording,
                    recordingMillis = state.recordingMillis,
                    attachmentsOpen = attachmentsOpen,
                    onDraftChange = viewModel::onDraftChange,
                    onSend = viewModel::send,
                    onAttachClick = { attachmentsOpen = true },
                    onStartRecording = {
                        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (granted) viewModel.startRecording() else micPermission.launch(
                            Manifest.permission.RECORD_AUDIO,
                        )
                    },
                    onStopRecording = viewModel::stopRecording,
                    onCancelRecording = viewModel::cancelRecording,
                    onCancelReply = viewModel::cancelReply,
                )
            }
        }
    }

    if (attachmentsOpen) {
        ModalBottomSheet(
            onDismissRequest = { attachmentsOpen = false },
            sheetState = rememberModalBottomSheetState(),
        ) {
            AttachmentSheet(
                onGallery = {
                    attachmentsOpen = false
                    mediaPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                    )
                },
                onFile = {
                    attachmentsOpen = false
                    documentPicker.launch(arrayOf("*/*"))
                },
                onRoundel = {
                    attachmentsOpen = false
                    onOpenRoundelRecorder()
                },
            )
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.chat_clear_history)) },
            text = { Text(stringResource(R.string.chat_clear_history_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clearHistory()
                }) { Text(stringResource(R.string.action_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    roundelToPlay?.let { message ->
        RoundelDialog(path = message.mediaUri, onDismiss = { roundelToPlay = null })
    }
}

@Composable
private fun ChatHeader(
    state: ChatUiState,
    onBack: () -> Unit,
    menuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onDelete: () -> Unit,
    onSelectSender: (Long) -> Unit,
) {
    val colors = kelegramColors
    val chat = state.chat
    var senderMenuOpen by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(1_000)
        }
    }
    val typing = state.peerTypingAt?.let { now - it < 4_000 } == true

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.chatBar)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Avatar(
            name = chat?.title ?: "",
            colorSeed = chat?.colorSeed ?: 0,
            photoUri = chat?.photoUri,
            size = 40.dp,
            shape = if (chat?.type == ChatType.CHANNEL) AvatarShape.ROUNDED else AvatarShape.CIRCLE,
            online = state.online,
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = chat?.title.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (typing) {
                    Text(
                        text = stringResource(R.string.status_typing),
                        color = colors.bubbleTail,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.width(4.dp))
                    TypingDots(color = colors.bubbleTail, dotSize = 3)
                } else {
                    Text(
                        text = headerStatus(chat?.type, chat?.isP2P == true, state),
                        color = colors.bubbleTail,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        if (state.members.size > 1) Box {
            TextButton(onClick = { senderMenuOpen = true }) {
                Text(
                    text = state.sender?.displayName?.split(" ")?.firstOrNull() ?: "",
                    fontSize = 12.sp,
                    color = colors.bubbleTail,
                )
            }
            DropdownMenu(
                expanded = senderMenuOpen,
                onDismissRequest = { senderMenuOpen = false },
            ) {
                state.members.forEach { persona ->
                    DropdownMenuItem(
                        text = { Text(persona.displayName) },
                        onClick = {
                            senderMenuOpen = false
                            onSelectSender(persona.id)
                        },
                    )
                }
            }
        }

        Box {
            IconButton(onClick = { onMenuOpenChange(true) }) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.action_more),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { onMenuOpenChange(false) },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.chat_clear_history)) },
                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                    onClick = {
                        onMenuOpenChange(false)
                        onClearHistory()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.chat_delete)) },
                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                    onClick = {
                        onMenuOpenChange(false)
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun headerStatus(type: ChatType?, isP2P: Boolean, state: ChatUiState): String = when {
    isP2P && state.online -> stringResource(R.string.status_online)
    isP2P -> stringResource(R.string.status_offline)
    type == ChatType.CHANNEL -> stringResource(R.string.status_subscribers, state.members.size)
    type == ChatType.CHAT && state.members.size > 2 ->
        stringResource(R.string.status_members, state.members.size)

    else -> stringResource(R.string.status_last_seen)
}

@Composable
private fun DayHeader(timestamp: Long) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            text = TimeFormats.dayHeader(
                timestamp = timestamp,
                locale = Locale.getDefault(),
                todayLabel = stringResource(R.string.time_today),
                yesterdayLabel = stringResource(R.string.time_yesterday),
            ),
            color = Color.White,
            fontSize = 12.sp,
            modifier = Modifier
                .padding(vertical = 6.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.22f))
                .padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun PeerTypingIndicator(peerTypingAt: Long?) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(700)
        }
    }
    AnimatedVisibility(
        visible = peerTypingAt != null && now - peerTypingAt < 4_000,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        Row(
            modifier = Modifier
                .padding(start = 16.dp, bottom = 6.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(kelegramColors.bubbleIncoming)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            TypingDots(color = kelegramColors.bubbleMetaIncoming)
        }
    }
}

@Composable
private fun AttachmentSheet(onGallery: () -> Unit, onFile: () -> Unit, onRoundel: () -> Unit) {
    val colors = kelegramColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        AttachmentAction(stringResource(R.string.attach_gallery), Icons.Filled.Image, colors.bubbleTail, onGallery)
        AttachmentAction(stringResource(R.string.attach_file), Icons.Filled.InsertDriveFile, colors.online, onFile)
        AttachmentAction(stringResource(R.string.attach_roundel), Icons.Filled.Videocam, colors.unreadBadge, onRoundel)
    }
}

@Composable
private fun AttachmentAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(tint)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(text = label, fontSize = 12.sp)
    }
}

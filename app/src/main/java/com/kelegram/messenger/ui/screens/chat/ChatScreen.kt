package com.kelegram.messenger.ui.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kelegram.messenger.R
import com.kelegram.messenger.data.local.ChatEntity
import com.kelegram.messenger.data.local.ChatType
import com.kelegram.messenger.data.local.PersonaEntity
import com.kelegram.messenger.ui.components.ChatWallpaper
import com.kelegram.messenger.ui.components.ConfirmDialog
import com.kelegram.messenger.ui.components.EmptyState
import com.kelegram.messenger.ui.components.InitialsAvatar
import com.kelegram.messenger.ui.components.MessageBubble
import com.kelegram.messenger.ui.components.MessageComposer
import com.kelegram.messenger.ui.components.SimulationBadge
import com.kelegram.messenger.ui.components.appLocale
import com.kelegram.messenger.ui.theme.LocalKelegramColors
import com.kelegram.messenger.util.TimeFormats

/** Conversation screen with the permanent simulation banner and the sender switcher. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    chatId: Long,
    onBack: () -> Unit,
    viewModel: ChatViewModel = viewModel(
        key = "chat_$chatId",
        factory = ChatViewModel.factory(chatId),
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()
    val colors = LocalKelegramColors.current
    val locale = appLocale()
    val listState = rememberLazyListState()

    var showSenderSheet by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    val chat = state.chat
    val isChannel = chat?.type == ChatType.CHANNEL
    val isGroup = isChannel || state.members.size > 2

    LaunchedEffect(deleted) {
        if (deleted) onBack()
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            ChatTopBar(
                chat = chat,
                memberCount = state.members.size,
                onBack = onBack,
                onClearHistory = { confirmClear = true },
                onDelete = { confirmDelete = true },
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            ) {
                SimulationBanner(
                    text = stringResource(
                        if (isChannel) {
                            R.string.simulation_banner_channel
                        } else {
                            R.string.simulation_banner_chat
                        },
                    ),
                )
                SenderSelectorRow(sender = state.sender, onChoose = { showSenderSheet = true })
                HorizontalDivider(color = colors.divider)
                MessageComposer(
                    value = state.draft,
                    onValueChange = viewModel::onDraftChange,
                    onSend = viewModel::send,
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            ChatWallpaper()
            when {
                state.loading -> Unit

                chat == null -> EmptyState(
                    title = stringResource(R.string.chat_not_found),
                    text = stringResource(R.string.home_empty_text),
                    modifier = Modifier.align(Alignment.Center),
                )

                state.messages.isEmpty() -> EmptyState(
                    title = stringResource(R.string.chat_empty_title),
                    text = stringResource(R.string.chat_empty_text),
                    icon = Icons.Outlined.ChatBubbleOutline,
                    modifier = Modifier.align(Alignment.Center),
                )

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    itemsIndexed(state.messages, key = { _, message -> message.id }) { index, message ->
                        val previous = state.messages.getOrNull(index - 1)
                        val newDay = previous == null ||
                            !TimeFormats.isSameDay(previous.timestamp, message.timestamp)
                        if (newDay) {
                            DaySeparator(
                                text = TimeFormats.dayHeader(
                                    timestamp = message.timestamp,
                                    locale = locale,
                                    todayLabel = stringResource(R.string.chat_today),
                                    yesterdayLabel = stringResource(R.string.chat_yesterday),
                                ),
                            )
                        }
                        MessageBubble(
                            message = message,
                            showAuthor = isGroup,
                            showAvatar = isGroup,
                        )
                    }
                }
            }
        }
    }

    if (showSenderSheet) {
        SenderPickerSheet(
            members = state.members,
            selectedId = state.sender?.id,
            onSelect = viewModel::selectSender,
            onDismiss = { showSenderSheet = false },
        )
    }

    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.chat_clear_title),
            text = stringResource(R.string.chat_clear_text),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                confirmClear = false
                viewModel.clearHistory()
            },
            onDismiss = { confirmClear = false },
            destructive = true,
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.chat_delete_title),
            text = stringResource(R.string.chat_delete_text),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                confirmDelete = false
                viewModel.deleteChat()
            },
            onDismiss = { confirmDelete = false },
            destructive = true,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatTopBar(
    chat: ChatEntity?,
    memberCount: Int,
    onBack: () -> Unit,
    onClearHistory: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val isChannel = chat?.type == ChatType.CHANNEL
    val subtitle = pluralStringResource(
        if (isChannel) R.plurals.subscribers_count else R.plurals.members_count,
        memberCount,
        memberCount,
    )

    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                )
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(
                    name = chat?.title.orEmpty(),
                    colorSeed = chat?.colorSeed ?: 0,
                    size = 38.dp,
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = chat?.title.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (chat?.simulation == true) {
                            Spacer(Modifier.width(6.dp))
                            SimulationBadge(compact = true)
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        },
        actions = {
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = null,
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.chat_menu_clear_history)) },
                        onClick = {
                            menuOpen = false
                            onClearHistory()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.chat_menu_delete),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    )
}

@Composable
private fun SimulationBanner(text: String) {
    val colors = LocalKelegramColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.badgeContainer)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.SmartToy,
            contentDescription = null,
            tint = colors.badgeContent,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = colors.badgeContent,
        )
    }
}

@Composable
private fun SenderSelectorRow(
    sender: PersonaEntity?,
    onChoose: () -> Unit,
) {
    if (sender == null) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onChoose)
            .padding(horizontal = 14.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InitialsAvatar(
            name = sender.displayName,
            colorSeed = sender.colorSeed,
            size = 26.dp,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.chat_sending_as),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = sender.displayName,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.action_change),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SenderPickerSheet(
    members: List<PersonaEntity>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.chat_sender_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            members.forEach { persona ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelect(persona.id)
                            onDismiss()
                        }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    InitialsAvatar(
                        name = persona.displayName,
                        colorSeed = persona.colorSeed,
                        size = 40.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = persona.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        if (persona.phoneNumber.isNotBlank()) {
                            Text(
                                text = persona.phoneNumber,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (persona.id == selectedId) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DaySeparator(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

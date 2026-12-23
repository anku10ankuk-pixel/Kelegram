package com.kelegram.messenger.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kelegram.messenger.R
import com.kelegram.messenger.data.local.ProfileEntity
import com.kelegram.messenger.ui.components.Avatar
import com.kelegram.messenger.ui.components.ChatListItem
import com.kelegram.messenger.ui.components.TypingDots
import com.kelegram.messenger.ui.theme.kelegramColors
import kotlinx.coroutines.launch

/** Chat list with Telegram folders, drawer, search and an expanding action button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenChat: (Long) -> Unit,
    onNewChat: (Boolean) -> Unit,
    onOpenPersonas: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenNearby: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = kelegramColors
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var searching by remember { mutableStateOf(false) }
    var fabExpanded by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                DrawerContent(
                    profile = state.profile,
                    onNewChat = {
                        scope.launch { drawerState.close() }
                        onNewChat(false)
                    },
                    onNewChannel = {
                        scope.launch { drawerState.close() }
                        onNewChat(true)
                    },
                    onOpenPersonas = {
                        scope.launch { drawerState.close() }
                        onOpenPersonas()
                    },
                    onOpenNearby = {
                        scope.launch { drawerState.close() }
                        onOpenNearby()
                    },
                    onOpenSettings = {
                        scope.launch { drawerState.close() }
                        onOpenSettings()
                    },
                    onOpenAbout = {
                        scope.launch { drawerState.close() }
                        onOpenAbout()
                    },
                )
            }
        },
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            AnimatedContent(
                                targetState = searching,
                                transitionSpec = {
                                    (fadeIn(tween(160)) + slideInVertically { it / 2 })
                                        .togetherWith(fadeOut(tween(120)))
                                },
                                label = "searchBar",
                            ) { isSearching ->
                                if (isSearching) {
                                    TextField(
                                        value = state.query,
                                        onValueChange = viewModel::onQueryChange,
                                        placeholder = {
                                            Text(stringResource(R.string.home_search_hint))
                                        },
                                        singleLine = true,
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedIndicatorColor = Color.Transparent,
                                            unfocusedIndicatorColor = Color.Transparent,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                            ) {
                                Icon(Icons.Filled.Menu, contentDescription = null)
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    searching = !searching
                                    if (!searching) viewModel.onQueryChange("")
                                },
                            ) {
                                Icon(
                                    imageVector = if (searching) Icons.Filled.Close else Icons.Filled.Search,
                                    contentDescription = stringResource(R.string.action_search),
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                    FolderTabs(
                        selected = state.folder,
                        p2pRunning = state.p2pRunning,
                        onSelect = viewModel::selectFolder,
                    )
                    HorizontalDivider(color = colors.divider)
                }
            },
            floatingActionButton = {
                Column(horizontalAlignment = Alignment.End) {
                    AnimatedVisibility(
                        visible = fabExpanded,
                        enter = fadeIn() + slideInVertically { it / 3 } + scaleIn(initialScale = 0.8f),
                        exit = fadeOut() + slideOutVertically { it / 3 } + scaleOut(targetScale = 0.8f),
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            MiniAction(
                                label = stringResource(R.string.action_new_channel),
                                icon = { Icon(Icons.Filled.Group, contentDescription = null) },
                            ) {
                                fabExpanded = false
                                onNewChat(true)
                            }
                            Spacer(Modifier.height(10.dp))
                            MiniAction(
                                label = stringResource(R.string.action_nearby),
                                icon = { Icon(Icons.Filled.WifiTethering, contentDescription = null) },
                            ) {
                                fabExpanded = false
                                onOpenNearby()
                            }
                            Spacer(Modifier.height(10.dp))
                            MiniAction(
                                label = stringResource(R.string.action_new_chat),
                                icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            ) {
                                fabExpanded = false
                                onNewChat(false)
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                    FloatingActionButton(
                        onClick = { fabExpanded = !fabExpanded },
                        containerColor = colors.bubbleTail,
                        contentColor = Color.White,
                    ) {
                        Icon(
                            imageVector = if (fabExpanded) Icons.Filled.Close else Icons.Filled.Add,
                            contentDescription = stringResource(R.string.action_new_chat),
                        )
                    }
                }
            },
        ) { padding ->
            AnimatedContent(
                targetState = state.folder,
                transitionSpec = {
                    val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (slideInHorizontally(tween(220)) { it * direction / 3 } + fadeIn(tween(200)))
                        .togetherWith(
                            slideOutHorizontally(tween(220)) { -it * direction / 4 } + fadeOut(tween(160)),
                        )
                },
                label = "folderContent",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) { folder ->
                if (state.chats.isEmpty()) {
                    EmptyFolder(folder = folder, p2pRunning = state.p2pRunning, onOpenNearby = onOpenNearby)
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(state.chats, key = { it.id }) { chat ->
                            ChatListItem(
                                summary = chat,
                                isOnline = chat.peerId != null &&
                                    state.onlinePeers.contains(chat.peerId),
                                onClick = { onOpenChat(chat.id) },
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 79.dp),
                                color = kelegramColors.divider,
                                thickness = 0.6.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderTabs(
    selected: ChatFolder,
    p2pRunning: Boolean,
    onSelect: (ChatFolder) -> Unit,
) {
    val colors = kelegramColors
    val folders = listOf(
        ChatFolder.ALL to stringResource(R.string.folder_all),
        ChatFolder.PERSONAL to stringResource(R.string.folder_personal),
        ChatFolder.CHANNELS to stringResource(R.string.folder_channels),
        ChatFolder.NEARBY to stringResource(R.string.folder_nearby),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 6.dp),
    ) {
        folders.forEach { (folder, label) ->
            val active = folder == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(folder) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = label,
                        color = if (active) colors.bubbleTail else colors.bubbleMetaIncoming,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 13.sp,
                        maxLines = 1,
                    )
                    if (folder == ChatFolder.NEARBY && p2pRunning) {
                        Spacer(Modifier.width(4.dp))
                        TypingDots(color = colors.online, dotSize = 3)
                    }
                }
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .height(3.dp)
                        .width(if (active) 26.dp else 0.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.bubbleTail),
                )
            }
        }
    }
}

@Composable
private fun MiniAction(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
        ) {
            Text(
                text = label,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = CircleShape,
            color = kelegramColors.bubbleTail,
            contentColor = Color.White,
            shadowElevation = 3.dp,
            modifier = Modifier
                .size(44.dp)
                .clickable(onClick = onClick),
        ) {
            Box(contentAlignment = Alignment.Center) { icon() }
        }
    }
}

@Composable
private fun DrawerContent(
    profile: ProfileEntity?,
    onNewChat: () -> Unit,
    onNewChannel: () -> Unit,
    onOpenPersonas: () -> Unit,
    onOpenNearby: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val colors = kelegramColors
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(colors.drawerHeaderStart, colors.drawerHeaderEnd),
                    ),
                )
                .padding(horizontal = 18.dp, vertical = 26.dp),
        ) {
            Avatar(
                name = profile?.displayName ?: "Kelegram",
                colorSeed = profile?.colorSeed ?: 0,
                photoUri = profile?.photoUri,
                size = 64.dp,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = profile?.displayName ?: stringResource(R.string.app_name),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = profile?.phoneNumber ?: "",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        DrawerItem(stringResource(R.string.action_new_chat), Icons.Filled.Edit, onNewChat)
        DrawerItem(stringResource(R.string.action_new_channel), Icons.Filled.Group, onNewChannel)
        DrawerItem(stringResource(R.string.personas_title), Icons.Filled.Person, onOpenPersonas)
        DrawerItem(stringResource(R.string.action_nearby), Icons.Filled.WifiTethering, onOpenNearby)
        DrawerItem(stringResource(R.string.settings_title), Icons.Filled.Settings, onOpenSettings)
        DrawerItem(stringResource(R.string.about_title), Icons.Filled.Info, onOpenAbout)
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = null,
                tint = colors.bubbleMetaIncoming,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.drawer_version),
                color = colors.bubbleMetaIncoming,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun DrawerItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = kelegramColors.bubbleMetaIncoming,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun EmptyFolder(folder: ChatFolder, p2pRunning: Boolean, onOpenNearby: () -> Unit) {
    val colors = kelegramColors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.selectedRow),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when (folder) {
                    ChatFolder.NEARBY -> Icons.Filled.WifiTethering
                    ChatFolder.CHANNELS -> Icons.Filled.Group
                    else -> Icons.Filled.Edit
                },
                contentDescription = null,
                tint = colors.bubbleTail,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(
                when (folder) {
                    ChatFolder.NEARBY -> R.string.empty_nearby_title
                    ChatFolder.CHANNELS -> R.string.empty_channels_title
                    else -> R.string.empty_chats_title
                },
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(
                when (folder) {
                    ChatFolder.NEARBY -> R.string.empty_nearby_body
                    ChatFolder.CHANNELS -> R.string.empty_channels_body
                    else -> R.string.empty_chats_body
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.bubbleMetaIncoming,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (folder == ChatFolder.NEARBY) {
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.bubbleTail,
                contentColor = Color.White,
                modifier = Modifier.clickable(onClick = onOpenNearby),
            ) {
                Text(
                    text = if (p2pRunning) {
                        stringResource(R.string.nearby_title)
                    } else {
                        stringResource(R.string.nearby_start)
                    },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

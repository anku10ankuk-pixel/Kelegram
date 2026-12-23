package com.kelegram.messenger.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kelegram.messenger.R
import com.kelegram.messenger.data.local.ProfileEntity
import com.kelegram.messenger.ui.components.ChatListItem
import com.kelegram.messenger.ui.components.EmptyState
import com.kelegram.messenger.ui.components.InitialsAvatar
import com.kelegram.messenger.ui.theme.LocalKelegramColors
import kotlinx.coroutines.launch

/** Chat list with the navigation drawer, search and the floating "new chat" button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenChat: (Long) -> Unit,
    onNewChat: (Boolean) -> Unit,
    onOpenPersonas: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalKelegramColors.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var searchActive by rememberSaveable { mutableStateOf(false) }

    fun navigate(action: () -> Unit) {
        scope.launch { drawerState.close() }
        action()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DrawerContent(
                profile = state.profile,
                onNewChat = { navigate { onNewChat(false) } },
                onNewChannel = { navigate { onNewChat(true) } },
                onPersonas = { navigate(onOpenPersonas) },
                onSettings = { navigate(onOpenSettings) },
                onAbout = { navigate(onOpenAbout) },
            )
        },
    ) {
        Scaffold(
            topBar = {
                HomeTopBar(
                    searchActive = searchActive,
                    query = state.query,
                    onQueryChange = viewModel::onQueryChange,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onSearchClick = { searchActive = true },
                    onCloseSearch = {
                        searchActive = false
                        viewModel.onQueryChange("")
                    },
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { onNewChat(false) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.cd_new_chat),
                    )
                }
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                when {
                    state.chats.isNotEmpty() -> LazyColumn(
                        contentPadding = PaddingValues(bottom = 88.dp),
                    ) {
                        items(state.chats, key = { it.id }) { chat ->
                            ChatListItem(summary = chat, onClick = { onOpenChat(chat.id) })
                        }
                    }

                    state.loading -> Unit

                    state.query.isNotBlank() -> EmptyState(
                        title = stringResource(R.string.home_no_results),
                        text = stringResource(R.string.home_search_hint),
                        icon = Icons.Outlined.ChatBubbleOutline,
                        modifier = Modifier.align(Alignment.Center),
                    )

                    else -> EmptyState(
                        title = stringResource(R.string.home_empty_title),
                        text = stringResource(R.string.home_empty_text),
                        icon = Icons.Outlined.ChatBubbleOutline,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(
    searchActive: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    onSearchClick: () -> Unit,
    onCloseSearch: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(searchActive) {
        if (searchActive) focusRequester.requestFocus()
    }
    Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        TopAppBar(
            navigationIcon = {
                IconButton(onClick = onOpenDrawer) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = stringResource(R.string.cd_open_menu),
                    )
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.home_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            actions = {
                if (searchActive) {
                    IconButton(onClick = onCloseSearch) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = stringResource(R.string.action_close))
                    }
                } else {
                    IconButton(onClick = onSearchClick) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.cd_search),
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )
        if (searchActive) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.home_search_hint)) },
                leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 8.dp)
                    .focusRequester(focusRequester),
            )
        }
        HorizontalDivider(color = LocalKelegramColors.current.divider)
    }
}

@Composable
private fun DrawerContent(
    profile: ProfileEntity?,
    onNewChat: () -> Unit,
    onNewChannel: () -> Unit,
    onPersonas: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    val colors = LocalKelegramColors.current
    ModalDrawerSheet(
        modifier = Modifier.width(304.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(colors.drawerHeaderStart, colors.drawerHeaderEnd),
                        ),
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
            ) {
                InitialsAvatar(
                    name = profile?.displayName.orEmpty(),
                    colorSeed = profile?.colorSeed ?: 0,
                    size = 64.dp,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = profile?.displayName.orEmpty(),
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = profile?.phoneNumber.orEmpty(),
                    color = Color.White.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SmartToy,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.badge_simulation),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            DrawerItem(
                icon = Icons.Filled.Edit,
                label = stringResource(R.string.drawer_new_chat),
                onClick = onNewChat,
            )
            DrawerItem(
                icon = Icons.Outlined.Campaign,
                label = stringResource(R.string.drawer_new_channel),
                onClick = onNewChannel,
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                color = colors.divider,
            )
            DrawerItem(
                icon = Icons.Outlined.Group,
                label = stringResource(R.string.drawer_personas),
                onClick = onPersonas,
            )
            DrawerItem(
                icon = Icons.Filled.Settings,
                label = stringResource(R.string.drawer_settings),
                onClick = onSettings,
            )
            DrawerItem(
                icon = Icons.Outlined.Info,
                label = stringResource(R.string.drawer_about),
                onClick = onAbout,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.drawer_simulation_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp),
            )
        }
    }
}

@Composable
private fun DrawerItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

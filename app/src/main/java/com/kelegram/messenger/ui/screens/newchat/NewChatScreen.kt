package com.kelegram.messenger.ui.screens.newchat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kelegram.messenger.R
import com.kelegram.messenger.ui.components.InitialsAvatar
import com.kelegram.messenger.ui.components.PersonaEditorDialog
import com.kelegram.messenger.ui.components.SimulationBadge
import com.kelegram.messenger.ui.theme.LocalKelegramColors

/** Creates a chat or channel with a title, description and member personas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewChatScreen(
    initialChannel: Boolean,
    onBack: () -> Unit,
    onCreated: (Long) -> Unit,
    viewModel: NewChatViewModel = viewModel(
        key = "new_chat_$initialChannel",
        factory = NewChatViewModel.factory(initialChannel),
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalKelegramColors.current
    var showPersonaDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.createdChatId) {
        state.createdChatId?.let(onCreated)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        topBar = {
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
                    Text(
                        text = stringResource(
                            if (state.isChannel) R.string.new_channel_title else R.string.new_chat_title,
                        ),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    TextButton(onClick = viewModel::create, enabled = !state.saving) {
                        Text(stringResource(R.string.action_create))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !state.isChannel,
                    onClick = { viewModel.setChannel(false) },
                    label = { Text(stringResource(R.string.new_chat_type_chat)) },
                )
                FilterChip(
                    selected = state.isChannel,
                    onClick = { viewModel.setChannel(true) },
                    label = { Text(stringResource(R.string.new_chat_type_channel)) },
                )
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                label = {
                    Text(
                        stringResource(
                            if (state.isChannel) {
                                R.string.new_chat_name_label_channel
                            } else {
                                R.string.new_chat_name_label
                            },
                        ),
                    )
                },
                singleLine = true,
                isError = state.titleError,
                supportingText = if (state.titleError) {
                    { Text(stringResource(R.string.new_chat_error_name)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = state.about,
                onValueChange = viewModel::onAboutChange,
                label = { Text(stringResource(R.string.new_chat_about_label)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.new_chat_members_label),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { showPersonaDialog = true }) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.new_chat_add_persona))
                }
            }
            if (state.membersError) {
                Text(
                    text = stringResource(R.string.new_chat_error_members),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            state.personas.forEach { persona ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.toggleMember(persona.id) }
                        .padding(vertical = 6.dp),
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
                    Checkbox(
                        checked = state.selectedIds.contains(persona.id),
                        onCheckedChange = { viewModel.toggleMember(persona.id) },
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.SmartToy,
                            contentDescription = null,
                            tint = colors.badgeContent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        SimulationBadge()
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.new_chat_simulation_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.new_chat_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = viewModel::create,
                enabled = !state.saving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(stringResource(R.string.action_create))
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showPersonaDialog) {
        PersonaEditorDialog(
            persona = null,
            onDismiss = { showPersonaDialog = false },
            onSave = { name, phone, bio ->
                viewModel.addPersona(name, phone, bio)
                showPersonaDialog = false
            },
        )
    }
}

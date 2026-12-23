package com.kelegram.messenger.ui.screens.personas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kelegram.messenger.R
import com.kelegram.messenger.data.local.PersonaEntity
import com.kelegram.messenger.ui.components.ConfirmDialog
import com.kelegram.messenger.ui.components.EmptyState
import com.kelegram.messenger.ui.components.InitialsAvatar
import com.kelegram.messenger.ui.components.PersonaEditorDialog

/** Manage the local identities that can author messages. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonasScreen(
    onBack: () -> Unit,
    viewModel: PersonasViewModel = viewModel(factory = PersonasViewModel.Factory),
) {
    val personas by viewModel.personas.collectAsStateWithLifecycle()
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<PersonaEntity?>(null) }
    var deleting by remember { mutableStateOf<PersonaEntity?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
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
                        text = stringResource(R.string.personas_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editing = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = stringResource(R.string.persona_new_title))
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (personas.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.personas_empty_title),
                    text = stringResource(R.string.personas_empty_text),
                    icon = Icons.Outlined.Group,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item {
                        Text(
                            text = stringResource(R.string.personas_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        )
                    }
                    items(personas, key = { it.id }) { persona ->
                        PersonaListRow(
                            persona = persona,
                            onClick = {
                                editing = persona
                                showEditor = true
                            },
                            onDelete = { deleting = persona },
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        PersonaEditorDialog(
            persona = editing,
            onDismiss = { showEditor = false },
            onSave = { name, phone, bio ->
                val current = editing
                if (current == null) {
                    viewModel.add(name, phone, bio)
                } else {
                    viewModel.update(current.copy(displayName = name, phoneNumber = phone, bio = bio))
                }
                showEditor = false
            },
        )
    }

    deleting?.let { persona ->
        ConfirmDialog(
            title = stringResource(R.string.persona_delete_title),
            text = stringResource(R.string.persona_delete_text),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                if (persona.isOwner) {
                    deleting = null
                } else {
                    viewModel.delete(persona.id)
                    deleting = null
                }
            },
            onDismiss = { deleting = null },
            destructive = true,
        )
    }
}

@Composable
private fun PersonaListRow(
    persona: PersonaEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InitialsAvatar(
            name = persona.displayName,
            colorSeed = persona.colorSeed,
            size = 46.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = persona.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (persona.isOwner) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.persona_owner_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            if (persona.phoneNumber.isNotBlank()) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = persona.phoneNumber,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (persona.bio.isNotBlank()) {
                Text(
                    text = persona.bio,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        if (!persona.isOwner) {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

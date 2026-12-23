package com.kelegram.messenger.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kelegram.messenger.BuildConfig
import com.kelegram.messenger.R
import com.kelegram.messenger.data.settings.AppLanguage
import com.kelegram.messenger.data.settings.ThemeMode
import com.kelegram.messenger.ui.components.ConfirmDialog
import com.kelegram.messenger.ui.components.InitialsAvatar
import com.kelegram.messenger.ui.components.SettingsRow
import com.kelegram.messenger.ui.components.SettingsSection
import com.kelegram.messenger.ui.components.SettingsSelectableRow
import com.kelegram.messenger.ui.components.SimulationBadge
import com.kelegram.messenger.ui.components.VirtualNumberDialog
import com.kelegram.messenger.ui.theme.LocalKelegramColors
import com.kelegram.messenger.util.PhoneRegion
import kotlinx.coroutines.launch

/** Settings: profile, instant language switcher, theme, virtual number and local data. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenPersonas: () -> Unit,
    onOpenAbout: () -> Unit,
    onDataCleared: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val dataCleared by viewModel.dataCleared.collectAsStateWithLifecycle()
    val colors = LocalKelegramColors.current

    var showNumberDialog by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val numberAppliedMessage = stringResource(R.string.virtual_number_applied)

    LaunchedEffect(dataCleared) {
        if (dataCleared) onDataCleared()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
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
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEditProfile)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InitialsAvatar(
                    name = profile?.displayName.orEmpty(),
                    colorSeed = profile?.colorSeed ?: 0,
                    size = 64.dp,
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile?.displayName.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = profile?.phoneNumber.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!profile?.username.isNullOrBlank()) {
                        Text(
                            text = "@${profile?.username.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.action_edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            HorizontalDivider(color = colors.divider)

            SettingsSection(title = stringResource(R.string.settings_language)) {
                Text(
                    text = stringResource(R.string.settings_language_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp),
                )
                AppLanguage.entries.forEach { language ->
                    SettingsSelectableRow(
                        title = stringResource(language.labelRes),
                        selected = settings.language == language,
                        onClick = { viewModel.setLanguage(language) },
                    )
                }
            }

            SettingsSection(title = stringResource(R.string.settings_appearance)) {
                ThemeMode.entries.forEach { theme ->
                    SettingsSelectableRow(
                        title = stringResource(theme.labelRes),
                        selected = settings.theme == theme,
                        onClick = { viewModel.setTheme(theme) },
                    )
                }
            }

            SettingsSection(title = stringResource(R.string.settings_virtual_number)) {
                SettingsRow(
                    icon = Icons.Outlined.Phone,
                    title = stringResource(R.string.settings_virtual_number),
                    subtitle = stringResource(R.string.settings_virtual_number_desc),
                    onClick = { showNumberDialog = true },
                )
            }

            SettingsSection(title = stringResource(R.string.settings_personas)) {
                SettingsRow(
                    icon = Icons.Outlined.Group,
                    title = stringResource(R.string.settings_personas),
                    subtitle = stringResource(R.string.settings_personas_desc),
                    onClick = onOpenPersonas,
                )
            }

            SettingsSection(title = stringResource(R.string.settings_data)) {
                SettingsRow(
                    icon = Icons.Filled.Delete,
                    title = stringResource(R.string.settings_clear_data),
                    subtitle = stringResource(R.string.settings_clear_data_desc),
                    titleColor = MaterialTheme.colorScheme.error,
                    iconTint = MaterialTheme.colorScheme.error,
                    iconContainer = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    onClick = { confirmClear = true },
                )
            }

            SettingsSection(title = stringResource(R.string.settings_about)) {
                SettingsRow(
                    icon = Icons.Outlined.Info,
                    title = stringResource(R.string.settings_about),
                    subtitle = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    onClick = onOpenAbout,
                )
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    SimulationBadge()
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.about_simulation_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.settings_offline_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showNumberDialog) {
        VirtualNumberDialog(
            initialRegion = PhoneRegion.UKRAINE,
            onDismiss = { showNumberDialog = false },
            onApply = { number ->
                viewModel.applyNumber(number)
                showNumberDialog = false
                scope.launch { snackbarHostState.showSnackbar(numberAppliedMessage) }
            },
        )
    }

    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.settings_clear_data_confirm_title),
            text = stringResource(R.string.settings_clear_data_confirm_text),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                confirmClear = false
                viewModel.clearAllData()
            },
            onDismiss = { confirmClear = false },
            destructive = true,
        )
    }
}

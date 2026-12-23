package com.kelegram.messenger.ui.screens.settings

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kelegram.messenger.R
import com.kelegram.messenger.data.settings.AppLanguage
import com.kelegram.messenger.data.settings.ThemeMode
import com.kelegram.messenger.data.settings.Wallpaper
import com.kelegram.messenger.ui.components.Avatar
import com.kelegram.messenger.ui.components.SettingsRow
import com.kelegram.messenger.ui.components.SettingsSection
import com.kelegram.messenger.ui.components.SettingsSelectableRow
import com.kelegram.messenger.ui.theme.kelegramColors
import com.kelegram.messenger.util.PhoneNumberGenerator
import com.kelegram.messenger.util.PhoneRegion
import kotlin.random.Random

/** Settings: profile, themes, wallpapers, language, virtual number, nearby and storage. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenPersonas: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenNearby: () -> Unit,
    onDataCleared: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val dataCleared by viewModel.dataCleared.collectAsStateWithLifecycle()
    val colors = kelegramColors
    var confirmClear by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? -> if (uri != null) viewModel.updateAvatar(uri) }

    if (dataCleared) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onDataCleared() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onEditProfile)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        Avatar(
                            name = profile?.displayName ?: "",
                            colorSeed = profile?.colorSeed ?: 0,
                            photoUri = profile?.photoUri,
                            size = 64.dp,
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(colors.bubbleTail)
                                .clickable {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                                        ),
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("+", color = Color.White, fontSize = 14.sp)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = profile?.phoneNumber.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.bubbleMetaIncoming,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.bubbleMetaIncoming,
                    )
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_theme)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ThemeMode.entries.forEach { theme ->
                            Box(modifier = Modifier.weight(1f)) {
                                ThemePreview(
                                    theme = theme,
                                    selected = settings.theme == theme,
                                    onClick = { viewModel.setTheme(theme) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_wallpaper)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Wallpaper.entries.forEach { wallpaper ->
                            ChoiceChip(
                                label = stringResource(wallpaper.labelRes),
                                selected = settings.wallpaper == wallpaper,
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.setWallpaper(wallpaper) },
                            )
                        }
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_language)) {
                    AppLanguage.entries.forEach { language ->
                        SettingsSelectableRow(
                            title = stringResource(language.labelRes),
                            selected = settings.language == language,
                            onClick = { viewModel.setLanguage(language) },
                        )
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_number)) {
                    SettingsRow(
                        icon = Icons.Filled.Phone,
                        title = profile?.phoneNumber.orEmpty(),
                        subtitle = stringResource(R.string.settings_number_hint),
                        trailing = {
                            TextButton(
                                onClick = {
                                    viewModel.applyNumber(
                                        PhoneNumberGenerator.generate(
                                            PhoneRegion.entries[Random.nextInt(PhoneRegion.entries.size)],
                                        ),
                                    )
                                },
                            ) { Text(stringResource(R.string.settings_number_generate)) }
                        },
                    )
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_chats)) {
                    SettingsRow(
                        icon = Icons.Filled.Group,
                        title = stringResource(R.string.personas_title),
                        onClick = onOpenPersonas,
                    )
                    SettingsRow(
                        icon = Icons.Filled.WifiTethering,
                        title = stringResource(R.string.nearby_title),
                        subtitle = stringResource(R.string.nearby_settings_hint),
                        onClick = onOpenNearby,
                    )
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_data)) {
                    SettingsRow(
                        icon = Icons.Filled.DeleteSweep,
                        title = stringResource(R.string.settings_clear_data),
                        titleColor = MaterialTheme.colorScheme.error,
                        onClick = { confirmClear = true },
                    )
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.about_title)) {
                    SettingsRow(
                        icon = Icons.Filled.Info,
                        title = stringResource(R.string.about_title),
                        onClick = onOpenAbout,
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.settings_clear_data)) },
            text = { Text(stringResource(R.string.settings_clear_data_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clearAllData()
                }) { Text(stringResource(R.string.action_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ThemePreview(
    theme: ThemeMode,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val preview = when (theme) {
        ThemeMode.LIGHT -> Triple(Color(0xFFE9EEF3), Color.White, Color(0xFFEFFDDE))
        ThemeMode.DARK -> Triple(Color(0xFF0F0F0F), Color(0xFF212121), Color(0xFF8774E1))
        ThemeMode.NIGHT_BLUE -> Triple(Color(0xFF0E1621), Color(0xFF182533), Color(0xFF2B5278))
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = modifier
                .height(72.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(preview.first)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) kelegramColors.bubbleTail else kelegramColors.divider,
                    shape = RoundedCornerShape(12.dp),
                )
                .clickable(onClick = onClick)
                .padding(6.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(preview.second),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .fillMaxWidth(0.55f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(preview.third),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(theme.labelRes),
            fontSize = 11.sp,
            color = if (selected) kelegramColors.bubbleTail else kelegramColors.bubbleMetaIncoming,
        )
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) kelegramColors.selectedRow else MaterialTheme.colorScheme.surfaceVariant,
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (selected) kelegramColors.bubbleTail else kelegramColors.bubbleMetaIncoming,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

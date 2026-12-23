package com.kelegram.messenger.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelegram.messenger.R
import com.kelegram.messenger.data.local.ChatSummary
import com.kelegram.messenger.data.local.ChatType
import com.kelegram.messenger.util.TimeFormats

/** Row of the chat list: avatar, title with the simulation badge, preview and timestamp. */
@Composable
fun ChatListItem(
    summary: ChatSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = appLocale()
    val todayLabel = stringResource(R.string.chat_today)
    val yesterdayLabel = stringResource(R.string.chat_yesterday)
    val emptyLabel = stringResource(R.string.chat_no_messages)

    val timestamp = summary.lastMessageAt ?: summary.createdAt
    val preview = when {
        summary.lastMessageText == null -> emptyLabel
        summary.type == ChatType.CHAT && summary.memberCount > 2 ->
            "${summary.lastMessageAuthor}: ${summary.lastMessageText}"
        else -> summary.lastMessageText
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InitialsAvatar(name = summary.title, colorSeed = summary.colorSeed, size = 56.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (summary.simulation) {
                    Spacer(Modifier.width(6.dp))
                    SimulationBadge(compact = true)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = TimeFormats.chatTimestamp(
                        timestamp = timestamp,
                        locale = locale,
                        todayLabel = todayLabel,
                        yesterdayLabel = yesterdayLabel,
                    ),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (summary.isPinned) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                }
                if (summary.unreadCount > 0) {
                    Spacer(Modifier.width(6.dp))
                    UnreadBadge(count = summary.unreadCount)
                }
            }
        }
    }
}

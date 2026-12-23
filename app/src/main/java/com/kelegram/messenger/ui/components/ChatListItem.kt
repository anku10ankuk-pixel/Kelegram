package com.kelegram.messenger.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelegram.messenger.R
import com.kelegram.messenger.data.local.ChatSummary
import com.kelegram.messenger.data.local.ChatType
import com.kelegram.messenger.data.local.MessageType
import com.kelegram.messenger.ui.theme.kelegramColors
import com.kelegram.messenger.util.TimeFormats
import java.util.Locale
import androidx.compose.ui.res.stringResource

/** Row of the chat list: avatar, title, preview with delivery ticks and unread badge. */
@Composable
fun ChatListItem(
    summary: ChatSummary,
    isOnline: Boolean,
    onClick: () -> Unit,
) {
    val colors = kelegramColors
    val preview = previewText(summary)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            name = summary.title,
            colorSeed = summary.colorSeed,
            photoUri = summary.photoUri,
            size = 56.dp,
            shape = if (summary.type == ChatType.CHANNEL) AvatarShape.ROUNDED else AvatarShape.CIRCLE,
            online = isOnline,
        )

        Spacer(Modifier.width(11.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(6.dp))
                if (summary.isPinned) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = null,
                        tint = colors.bubbleMetaIncoming,
                        modifier = Modifier.size(13.dp),
                    )
                }
                if (summary.isMuted) {
                    Icon(
                        imageVector = Icons.Filled.VolumeOff,
                        contentDescription = null,
                        tint = colors.bubbleMetaIncoming,
                        modifier = Modifier.size(13.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                summary.lastMessageAt?.let { timestamp ->
                    Text(
                        text = TimeFormats.chatTimestamp(
                            timestamp = timestamp,
                            locale = Locale.getDefault(),
                            todayLabel = stringResource(R.string.time_today),
                            yesterdayLabel = stringResource(R.string.time_yesterday),
                        ),
                        color = colors.bubbleMetaIncoming,
                        fontSize = 12.sp,
                    )
                }
            }

            Spacer(Modifier.size(3.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (summary.lastMessageOutgoing == true) {
                    Icon(
                        imageVector = if (summary.isP2P) Icons.Filled.DoneAll else Icons.Filled.Done,
                        contentDescription = null,
                        tint = if (summary.isP2P) colors.tickRead else colors.bubbleMetaIncoming,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                }
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.bubbleMetaIncoming,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (summary.unreadCount > 0) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (summary.isMuted) colors.bubbleMetaIncoming else colors.unreadBadge)
                            .padding(horizontal = if (summary.isMuted) 6.dp else 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (summary.isMuted) "" else summary.unreadCount.toString(),
                            color = colors.unreadBadgeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun previewText(summary: ChatSummary): String {
    val lastType = summary.lastMessageType
    val text = summary.lastMessageText.orEmpty()
    return when (lastType) {
        MessageType.PHOTO -> stringResource(R.string.message_photo)
        MessageType.VIDEO -> stringResource(R.string.message_video)
        MessageType.VOICE -> stringResource(R.string.message_voice)
        MessageType.ROUNDEL -> stringResource(R.string.message_roundel)
        MessageType.FILE -> text.ifBlank { stringResource(R.string.message_file) }
        MessageType.TEXT, null -> text
    }
}

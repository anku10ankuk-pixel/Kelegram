package com.kelegram.messenger.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelegram.messenger.data.local.MessageEntity
import com.kelegram.messenger.ui.theme.LocalKelegramColors
import com.kelegram.messenger.util.AvatarPalette
import com.kelegram.messenger.util.TimeFormats

/**
 * A message bubble with the author line for groups and a permanent compact
 * simulation badge in the meta row.
 */
@Composable
fun MessageBubble(
    message: MessageEntity,
    showAuthor: Boolean,
    showAvatar: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKelegramColors.current
    val isOutgoing = message.isOutgoing
    val bubbleColor = if (isOutgoing) colors.bubbleOutgoing else colors.bubbleIncoming
    val textColor = if (isOutgoing) colors.bubbleOutgoingText else colors.bubbleIncomingText
    val metaColor = if (isOutgoing) colors.bubbleMetaOutgoing else colors.bubbleMetaIncoming
    val shape = if (isOutgoing) {
        RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp)
    } else {
        RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp),
        horizontalArrangement = if (isOutgoing) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (showAvatar && !isOutgoing) {
            InitialsAvatar(
                name = message.authorName,
                colorSeed = message.authorColorSeed,
                size = 30.dp,
            )
            Spacer(Modifier.width(6.dp))
        }
        Column(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(shape)
                .background(bubbleColor)
                .padding(horizontal = 11.dp, vertical = 7.dp),
        ) {
            if (showAuthor && !isOutgoing) {
                Text(
                    text = message.authorName,
                    color = AvatarPalette.colorFor(message.authorColorSeed),
                    fontSize = 13.sp,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = message.text,
                color = textColor,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(3.dp))
            Row(
                modifier = Modifier.align(Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.simulation) {
                    SimulationBadge(compact = true)
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = TimeFormats.time(message.timestamp),
                    color = metaColor,
                    fontSize = 11.sp,
                )
                if (isOutgoing) {
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Filled.DoneAll,
                        contentDescription = null,
                        tint = metaColor,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

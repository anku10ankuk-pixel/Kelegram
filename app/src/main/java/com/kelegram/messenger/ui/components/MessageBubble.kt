package com.kelegram.messenger.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kelegram.messenger.data.local.MessageEntity
import com.kelegram.messenger.data.local.MessageStatus
import com.kelegram.messenger.data.local.MessageType
import com.kelegram.messenger.media.MediaTypes
import com.kelegram.messenger.media.VoicePlayback
import com.kelegram.messenger.p2p.TransferProgress
import com.kelegram.messenger.ui.theme.kelegramColors
import com.kelegram.messenger.util.TimeFormats
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val MaxBubbleWidth = 268.dp

/**
 * One message row: swipe-to-reply, spring appearance, reply quote, media
 * payloads and Telegram-style delivery ticks.
 */
@Composable
fun MessageRow(
    message: MessageEntity,
    grouped: Boolean,
    showAuthor: Boolean,
    progress: TransferProgress?,
    voicePlayback: VoicePlayback,
    onReply: (MessageEntity) -> Unit,
    onOpenRoundel: (MessageEntity) -> Unit,
) {
    val colors = kelegramColors
    val outgoing = message.isOutgoing
    val side = if (outgoing) BubbleSide.OUTGOING else BubbleSide.INCOMING
    val swipe = remember { Animatable(0f) }
    val scale = remember { Animatable(0.86f) }
    val scope = rememberCoroutineScope()
    val maxSwipe = with(LocalDensity.current) { 64.dp.toPx() }

    LaunchedEffect(message.id) {
        scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = if (grouped) 1.dp else 3.dp),
        horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start,
    ) {
        Box(contentAlignment = if (outgoing) Alignment.CenterEnd else Alignment.CenterStart) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Reply,
                contentDescription = null,
                tint = colors.bubbleTail,
                modifier = Modifier
                    .padding(horizontal = 14.dp)
                    .size(22.dp)
                    .graphicsLayer {
                        val fraction = (swipe.value / maxSwipe).coerceIn(0f, 1f)
                        alpha = fraction
                        scaleX = 0.6f + fraction * 0.4f
                        scaleY = 0.6f + fraction * 0.4f
                    },
            )

            val shape = if (message.type == MessageType.PHOTO || message.type == MessageType.VIDEO) {
                MediaBubbleShape(side, !grouped)
            } else {
                BubbleShape(side, !grouped)
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(swipe.value.roundToInt(), 0) }
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        alpha = ((scale.value - 0.86f) / 0.14f).coerceIn(0f, 1f)
                    }
                    .pointerInput(message.id) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val shouldReply = swipe.value > maxSwipe * 0.55f
                                scope.launch {
                                    swipe.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                }
                                if (shouldReply) onReply(message)
                            },
                            onDragCancel = {
                                scope.launch {
                                    swipe.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    swipe.snapTo((swipe.value + dragAmount).coerceIn(0f, maxSwipe * 1.2f))
                                }
                            },
                        )
                    }
                    .clip(shape)
                    .background(if (outgoing) colors.bubbleOutgoing else colors.bubbleIncoming)
                    .widthIn(min = 84.dp, max = MaxBubbleWidth)
                    .padding(start = 10.dp, end = 10.dp, top = 7.dp, bottom = 6.dp),
            ) {
                BubbleContent(
                    message = message,
                    showAuthor = showAuthor,
                    progress = progress,
                    voicePlayback = voicePlayback,
                    onOpenRoundel = onOpenRoundel,
                )
            }
        }
    }
}

@Composable
private fun BubbleContent(
    message: MessageEntity,
    showAuthor: Boolean,
    progress: TransferProgress?,
    voicePlayback: VoicePlayback,
    onOpenRoundel: (MessageEntity) -> Unit,
) {
    val colors = kelegramColors
    val textColor = if (message.isOutgoing) colors.bubbleOutgoingText else colors.bubbleIncomingText
    val metaColor = if (message.isOutgoing) colors.bubbleMetaOutgoing else colors.bubbleMetaIncoming

    Column {
        if (showAuthor && !message.isOutgoing) {
            Text(
                text = message.authorName,
                color = com.kelegram.messenger.util.AvatarPalette.colorFor(message.authorColorSeed),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
        }

        if (!message.replyToText.isNullOrBlank()) {
            ReplyQuote(
                author = message.replyToAuthor ?: "",
                text = message.replyToText,
                accent = colors.bubbleTail,
                textColor = textColor,
                metaColor = metaColor,
            )
            Spacer(Modifier.height(4.dp))
        }

        when (message.type) {
            MessageType.TEXT -> Text(
                text = message.text,
                color = textColor,
                style = MaterialTheme.typography.bodyLarge,
            )

            MessageType.PHOTO -> PhotoContent(message)
            MessageType.VIDEO -> VideoContent(message)
            MessageType.VOICE -> VoiceWaveform(
                path = message.mediaUri,
                waveform = message.waveform,
                durationMs = message.durationMs,
                outgoing = message.isOutgoing,
                playback = voicePlayback,
            )

            MessageType.ROUNDEL -> RoundelThumbnail(message) { onOpenRoundel(message) }
            MessageType.FILE -> FileContent(message, textColor, metaColor)
        }

        if (progress != null && progress.percent < 100) {
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress.percent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = colors.bubbleTail,
                trackColor = metaColor.copy(alpha = 0.2f),
            )
            Text(
                text = "${progress.percent}%",
                color = metaColor,
                fontSize = 10.sp,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = TimeFormats.time(message.timestamp),
                color = metaColor,
                fontSize = 11.sp,
            )
            if (message.isOutgoing) {
                Spacer(Modifier.width(3.dp))
                StatusTicks(message.status, colors.tickRead, colors.tickDefault)
            }
        }
    }
}

@Composable
private fun StatusTicks(status: MessageStatus, readColor: androidx.compose.ui.graphics.Color, defaultColor: androidx.compose.ui.graphics.Color) {
    val icon = when (status) {
        MessageStatus.SENDING -> Icons.Filled.Schedule
        MessageStatus.SENT -> Icons.Filled.Done
        MessageStatus.DELIVERED -> Icons.Filled.DoneAll
        MessageStatus.READ -> Icons.Filled.DoneAll
    }
    val tint = if (status == MessageStatus.READ) readColor else defaultColor
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(15.dp),
    )
}

@Composable
private fun ReplyQuote(
    author: String,
    text: String,
    accent: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color,
    metaColor: androidx.compose.ui.graphics.Color,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent),
        )
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.padding(vertical = 1.dp)) {
            Text(
                text = author,
                color = accent,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = text,
                color = metaColor,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PhotoContent(message: MessageEntity) {
    val aspect = if (message.width > 0 && message.height > 0) {
        message.width.toFloat() / message.height.toFloat()
    } else {
        1.333f
    }
    Column {
        AsyncImage(
            model = message.mediaUri?.let { File(it) },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (aspect > 1f) 170.dp else 220.dp)
                .clip(RoundedCornerShape(10.dp)),
        )
        if (message.text.isNotBlank()) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = message.text,
                color = if (message.isOutgoing) kelegramColors.bubbleOutgoingText else kelegramColors.bubbleIncomingText,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun VideoContent(message: MessageEntity) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = message.mediaUri?.let { File(it) },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(180.dp),
        )
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun RoundelThumbnail(message: MessageEntity, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(150.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.25f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = message.mediaUri?.let { File(it) },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(150.dp),
        )
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Videocam,
                contentDescription = null,
                tint = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun FileContent(
    message: MessageEntity,
    textColor: androidx.compose.ui.graphics.Color,
    metaColor: androidx.compose.ui.graphics.Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(kelegramColors.bubbleTail),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.InsertDriveFile,
                contentDescription = null,
                tint = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = message.mediaName ?: message.text.ifBlank { "File" },
                color = textColor,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = MediaTypes.formatSize(message.mediaSize),
                color = metaColor,
                fontSize = 11.sp,
            )
        }
    }
}

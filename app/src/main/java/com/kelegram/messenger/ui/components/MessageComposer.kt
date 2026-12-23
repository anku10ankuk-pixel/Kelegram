package com.kelegram.messenger.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelegram.messenger.R
import com.kelegram.messenger.data.local.MessageEntity
import com.kelegram.messenger.data.local.MessageType
import com.kelegram.messenger.media.MediaTypes
import com.kelegram.messenger.ui.theme.kelegramColors

/** Telegram-style input bar with attachments, pulsing voice recording and reply preview. */
@Composable
fun MessageComposer(
    draft: TextFieldValue,
    replyTo: MessageEntity?,
    recording: Boolean,
    recordingMillis: Long,
    attachmentsOpen: Boolean,
    onDraftChange: (TextFieldValue) -> Unit,
    onSend: () -> Unit,
    onAttachClick: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onCancelReply: () -> Unit,
) {
    val colors = kelegramColors

    Column(modifier = Modifier.imePadding()) {
        AnimatedVisibility(
            visible = replyTo != null,
            enter = expandVertically(spring()) + fadeIn(),
            exit = shrinkVertically(spring()) + fadeOut(),
        ) {
            if (replyTo != null) {
                ReplyBar(
                    message = replyTo,
                    onCancel = onCancelReply,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.chatBar)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onAttachClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.AttachFile,
                    contentDescription = stringResource(R.string.composer_attach),
                    tint = colors.bubbleMetaIncoming,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(if (attachmentsOpen) 45f else 0f),
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.composerField)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                if (draft.text.isEmpty() && !recording) {
                    Text(
                        text = stringResource(R.string.composer_hint),
                        color = colors.bubbleMetaIncoming,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = if (recording) colors.bubbleMetaIncoming else MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(colors.bubbleTail),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .padding(top = 1.dp),
                )
            }

            AnimatedContent(
                targetState = when {
                    recording -> ComposerAction.RECORDING
                    draft.text.isBlank() -> ComposerAction.MIC
                    else -> ComposerAction.SEND
                },
                transitionSpec = {
                    (scaleIn(spring()) + fadeIn()) togetherWith (scaleOut() + fadeOut())
                },
                label = "composerAction",
            ) { action ->
                when (action) {
                    ComposerAction.SEND -> ActionButton(
                        onClick = onSend,
                        background = colors.bubbleTail,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.composer_send),
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    ComposerAction.MIC -> MicButton(onStart = onStartRecording)

                    ComposerAction.RECORDING -> RecordingControls(
                        millis = recordingMillis,
                        onStop = onStopRecording,
                        onCancel = onCancelRecording,
                    )
                }
            }
        }
    }
}

private enum class ComposerAction { MIC, SEND, RECORDING }

@Composable
private fun ActionButton(
    onClick: () -> Unit,
    background: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** Mic with two pulsing rings, exactly like Telegram's hold-to-record button. */
@Composable
private fun MicButton(onStart: () -> Unit) {
    val colors = kelegramColors
    val transition = rememberInfiniteTransition(label = "mic")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(42.dp)) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .graphicsLayer {
                    scaleX = 1f + pulse * 0.35f
                    scaleY = 1f + pulse * 0.35f
                    alpha = (1f - pulse) * 0.35f
                }
                .clip(CircleShape)
                .background(colors.bubbleTail),
        )
        ActionButton(onClick = onStart, background = androidx.compose.ui.graphics.Color.Transparent) {
            Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = stringResource(R.string.composer_record),
                tint = colors.bubbleMetaIncoming,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** Live timer plus stop and cancel while a voice message is being recorded. */
@Composable
private fun RecordingControls(millis: Long, onStop: () -> Unit, onCancel: () -> Unit) {
    val colors = kelegramColors
    val transition = rememberInfiniteTransition(label = "recording")
    val dotAlpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "recordingDot",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.widthIn(min = 120.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .graphicsLayer { alpha = dotAlpha }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error),
        )
        Text(
            text = MediaTypes.formatDuration(millis),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.width(42.dp),
        )
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.composer_cancel_recording),
                tint = colors.bubbleMetaIncoming,
                modifier = Modifier.size(20.dp),
            )
        }
        ActionButton(onClick = onStop, background = colors.bubbleTail) {
            Icon(
                imageVector = Icons.Filled.Stop,
                contentDescription = stringResource(R.string.composer_stop_recording),
                tint = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ReplyBar(message: MessageEntity, onCancel: () -> Unit) {
    val colors = kelegramColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.chatBar)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.bubbleTail),
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = message.authorName,
                color = colors.bubbleTail,
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = when (message.type) {
                    MessageType.TEXT -> message.text
                    MessageType.PHOTO -> stringResource(R.string.message_photo)
                    MessageType.VIDEO -> stringResource(R.string.message_video)
                    MessageType.VOICE -> stringResource(R.string.message_voice)
                    MessageType.ROUNDEL -> stringResource(R.string.message_roundel)
                    MessageType.FILE -> message.mediaName ?: stringResource(R.string.message_file)
                },
                color = colors.bubbleMetaIncoming,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.action_cancel),
                tint = colors.bubbleMetaIncoming,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

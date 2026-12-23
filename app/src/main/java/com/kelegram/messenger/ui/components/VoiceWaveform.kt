package com.kelegram.messenger.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kelegram.messenger.media.MediaTypes
import com.kelegram.messenger.media.VoicePlayback
import com.kelegram.messenger.ui.theme.kelegramColors

/**
 * Voice message bubble: play button, live waveform that fills as the audio
 * plays and the duration of the clip.
 */
@Composable
fun VoiceWaveform(
    path: String?,
    waveform: String?,
    durationMs: Long,
    outgoing: Boolean,
    playback: VoicePlayback,
) {
    val colors = kelegramColors
    val playingPath by playback.playingPath.collectAsStateWithLifecycle()
    val progress by playback.progress.collectAsStateWithLifecycle()
    val playing = playingPath != null && playingPath == path
    val accent = if (outgoing) colors.bubbleMetaOutgoing else colors.bubbleTail
    val idle = if (outgoing) colors.bubbleMetaOutgoing.copy(alpha = 0.45f) else colors.bubbleMetaIncoming.copy(alpha = 0.45f)

    val bars = remember(waveform, durationMs) {
        val parsed = waveform?.split(',')?.mapNotNull { it.toIntOrNull() }?.filter { it >= 0 }
        if (!parsed.isNullOrEmpty()) {
            parsed
        } else {
            val seed = durationMs.toInt().coerceAtLeast(1)
            List(28) { index -> 18 + ((seed shr (index % 7)) % 60) }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.bubbleTail)
                .then(
                    Modifier.clickable(enabled = path != null) {
                        path?.let { playback.toggle(it) }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.size(20.dp),
            )
        }

        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .height(26.dp)
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val playedUpTo = (progress * bars.size).toInt()
            bars.take(36).forEachIndexed { index, amplitude ->
                val height = (4 + amplitude * 0.24f).dp
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(height)
                        .clip(CircleShape)
                        .background(if (index <= playedUpTo) accent else idle),
                )
            }
        }

        Text(
            text = MediaTypes.formatDuration(durationMs),
            color = if (outgoing) colors.bubbleMetaOutgoing else colors.bubbleMetaIncoming,
            fontSize = 11.sp,
            style = MaterialTheme.typography.labelSmall,
        )
        Spacer(Modifier.width(2.dp))
    }
}

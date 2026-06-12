package com.agenda.ui.dayview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@Composable
fun PullToRevealHeader(
    heightPx: Float,
    progress: Float,
    isArmed: Boolean,
    visible: Boolean = true
) {
    val density = LocalDensity.current
    val heightDp = with(density) { heightPx.toDp() }

    val color by animateColorAsState(
        targetValue = if (isArmed)
            MaterialTheme.colorScheme.primary
        else
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        animationSpec = spring(),
        label = "pullRevealColor"
    )

    val iconScale by animateFloatAsState(
        targetValue = if (isArmed) 1.15f else 1f,
        animationSpec = spring(),
        label = "pullRevealIconScale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(80)),
            exit = fadeOut(snap())
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.size(40.dp),
                    color = color,
                    strokeWidth = 2.5.dp,
                    strokeCap = StrokeCap.Round,
                    trackColor = color.copy(alpha = 0.15f)
                )
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    modifier = Modifier
                        .size(20.dp)
                        .scale(iconScale),
                    tint = color
                )
            }
        }
    }
}

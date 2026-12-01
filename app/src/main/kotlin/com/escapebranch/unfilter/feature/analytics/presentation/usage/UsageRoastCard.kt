package com.escapebranch.unfilter.feature.analytics.presentation.usage

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.escapebranch.unfilter.core.ui.softShadow

@Composable
fun UsageRoastCard(
    totalUsageMillis: Long,
    roastMessage: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(32.dp)
    val surface = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .softShadow(
                color = primary.copy(alpha = 0.05f),
                blurRadius = 20.dp,
                offsetY = 8.dp,
                cornerRadius = 32.dp,
            )
            .softShadow(
                color = surface.copy(alpha = 0.50f),
                blurRadius = 20.dp,
                offsetX = (-5).dp,
                offsetY = (-5).dp,
                spread = (-5).dp,
                cornerRadius = 32.dp,
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        surface,
                        primary.copy(alpha = 0.02f),
                        primary.copy(alpha = 0.05f),
                    ),
                ),
            )
            .border(
                width = 1.5.dp,
                color = primary.copy(alpha = 0.08f),
                shape = shape,
            )
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = formatHoursMinutes(totalUsageMillis),
            style = MaterialTheme.typography.displayMedium.copy(
                fontWeight = FontWeight.Black,
                lineHeight = 1.em,
                letterSpacing = (-2).sp,
                color = MaterialTheme.colorScheme.onSurface,
            ),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "LIFESPAN CONSUMED",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                color = MaterialTheme.colorScheme.error,
            ),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.10f))
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = roastMessage,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                fontStyle = FontStyle.Italic,
                lineHeight = 1.4.em,
            ),
        )
    }
}

package com.escapebranch.unfilter.feature.analytics.presentation.storage

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.ui.softShadow
import com.escapebranch.unfilter.feature.analytics.presentation.usage.formatStorageSize

private object StoragePalette {
    val AppCode = Color(0xFF2196F3)
    val UserData = Color(0xFF4CAF50)
    val Cache = Color(0xFFFF9800)
}

@Composable
fun StorageStatsCard(
    totalSize: Long,
    appCodeSize: Long,
    dataSize: Long,
    cacheSize: Long,
    isFiltered: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(32.dp)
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
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, primary.copy(alpha = 0.08f), shape)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = formatStorageSize(totalSize),
            style = MaterialTheme.typography.displayMedium.copy(
                fontWeight = FontWeight.Black,
                lineHeight = 1.em,
                letterSpacing = (-2).sp,
            ),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(
                if (isFiltered) R.string.filtered_size_label else R.string.total_consumed_label,
            ),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                color = primary,
            ),
        )
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            StorageStatPill(
                label = stringResource(R.string.app_code_label),
                bytes = appCodeSize,
                dotColor = StoragePalette.AppCode,
            )
            StorageStatPill(
                label = stringResource(R.string.user_data_label),
                bytes = dataSize,
                dotColor = StoragePalette.UserData,
            )
            StorageStatPill(
                label = stringResource(R.string.cache_label),
                bytes = cacheSize,
                dotColor = StoragePalette.Cache,
            )
        }
    }
}

@Composable
private fun StorageStatPill(
    label: String,
    bytes: Long,
    dotColor: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(dotColor.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = formatStorageSize(bytes),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
            ),
        )
    }
}

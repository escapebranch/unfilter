package com.escapebranch.unfilter.feature.info

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.ExternalLinkTile
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.PremiumAppBar
import com.escapebranch.unfilter.core.ui.TopShadowGradient
import com.escapebranch.unfilter.core.ui.softShadow
import com.escapebranch.unfilter.engine.AppActionsManager

@Composable
fun HowItWorksScreen(
    onBack: () -> Unit,
    externalActionsViewModel: ExternalActionsViewModel = hiltViewModel(),
) {
    val actionsManager: AppActionsManager = externalActionsViewModel.actionsManager
    val listState = rememberLazyListState()
    val isScrolling by remember { derivedStateOf { listState.isScrollInProgress } }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBarClearance = statusTop + 62.dp
    val hazeState = rememberHazeState()

    CompositionLocalProvider(LocalHazeState provides hazeState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().hazeSource(state = hazeState),
            contentPadding = PaddingValues(
                top = topBarClearance + 12.dp,
                bottom = navBottom + 60.dp,
                start = 24.dp,
                end = 24.dp,
            ),
        ) {
            item(key = "header") {
                Text(
                    text = stringResource(R.string.how_it_works_header),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1).sp,
                        lineHeight = 32.sp,
                    ),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.how_it_works_intro),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        lineHeight = 24.sp,
                    ),
                )
                Spacer(modifier = Modifier.height(20.dp))
                ExternalLinkTile(
                    label = stringResource(R.string.how_it_works_open_source_label),
                    value = stringResource(R.string.common_view_label),
                    url = "https://github.com/r4khul/unfilter",
                    actionsManager = actionsManager,
                )
                Spacer(modifier = Modifier.height(30.dp))
            }

            item(key = "step1") {
                TimelineStepCard(
                    step = "01",
                    title = stringResource(R.string.how_it_works_step_1_title),
                    description = stringResource(R.string.how_it_works_step_1_description),
                    icon = Icons.Rounded.Radar,
                    isLast = false,
                )
            }
            item(key = "step2") {
                TimelineStepCard(
                    step = "02",
                    title = stringResource(R.string.how_it_works_step_2_title),
                    description = stringResource(R.string.how_it_works_step_2_description),
                    icon = Icons.Rounded.Fingerprint,
                    isLast = false,
                )
            }
            item(key = "step3") {
                TimelineStepCard(
                    step = "03",
                    title = stringResource(R.string.how_it_works_step_3_title),
                    description = stringResource(R.string.how_it_works_step_3_description),
                    icon = Icons.Rounded.CloudOff,
                    isLast = true,
                )
            }
        }

        TopShadowGradient()

        PremiumAppBar(
            title = stringResource(R.string.how_it_works_title),
            onBack = onBack,
            isScrolling = isScrolling,
        )
    }
    }
}

@Composable
private fun TimelineStepCard(
    step: String,
    title: String,
    description: String,
    icon: ImageVector,
    isLast: Boolean,
) {
    val isDark = LocalIsDarkTheme.current
    val cardShape = RoundedCornerShape(20.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxHeight(),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = step,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 10.sp,
                    ),
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)),
                )
            }
        }
        Spacer(modifier = Modifier.width(20.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 32.dp)
                .softShadow(
                    color = Color.Black.copy(alpha = if (isDark) 0.20f else 0.03f),
                    blurRadius = 10.dp,
                    offsetY = 4.dp,
                    cornerRadius = 20.dp,
                )
                .clip(cardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), cardShape)
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 1.5.em,
                ),
            )
        }
    }
}

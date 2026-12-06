package com.escapebranch.unfilter.feature.info

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.ui.ExternalLinkTile
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.PremiumAppBar
import com.escapebranch.unfilter.core.ui.TopShadowGradient

@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    externalActionsViewModel: ExternalActionsViewModel = hiltViewModel(),
) {
    val actionsManager = externalActionsViewModel.actionsManager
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
                bottom = navBottom + 44.dp,
                start = 24.dp,
                end = 24.dp,
            ),
        ) {
            item(key = "header") {
                Text(
                    text = stringResource(R.string.privacy_header),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1).sp,
                        lineHeight = androidx.compose.ui.unit.TextUnit(1.1f, androidx.compose.ui.unit.TextUnitType.Em),
                    ),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.privacy_intro),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        fontSize = 16.sp,
                        lineHeight = androidx.compose.ui.unit.TextUnit(1.6f, androidx.compose.ui.unit.TextUnitType.Em),
                    ),
                )
                Spacer(modifier = Modifier.height(24.dp))
                ExternalLinkTile(
                    label = stringResource(R.string.privacy_policy_title),
                    value = stringResource(R.string.common_open_label),
                    url = "https://unfilter-web.vercel.app/privacy",
                    actionsManager = actionsManager,
                )
                ExternalLinkTile(
                    label = stringResource(R.string.privacy_terms_and_conditions_title),
                    value = stringResource(R.string.common_open_label),
                    url = "https://unfilter-web.vercel.app/terms",
                    actionsManager = actionsManager,
                )
                Spacer(modifier = Modifier.height(48.dp))
            }

            item(key = "local") {
                PolicySectionRow(
                    title = stringResource(R.string.privacy_section_local_processing_title),
                    content = stringResource(R.string.privacy_section_local_processing_content),
                    icon = Icons.Rounded.PhonelinkLock,
                )
            }
            item(key = "permissions") {
                PolicySectionRow(
                    title = stringResource(R.string.privacy_section_minimal_permissions_title),
                    content = stringResource(R.string.privacy_section_minimal_permissions_content),
                    icon = Icons.Rounded.VerifiedUser,
                )
            }
            item(key = "no_tracking") {
                PolicySectionRow(
                    title = stringResource(R.string.privacy_section_no_tracking_title),
                    content = stringResource(R.string.privacy_section_no_tracking_content),
                    icon = Icons.Rounded.DoNotDisturbOn,
                )
            }
            item(key = "networking") {
                PolicySectionRow(
                    title = stringResource(R.string.privacy_section_limited_networking_title),
                    content = stringResource(R.string.privacy_section_limited_networking_content),
                    icon = Icons.Rounded.Wifi,
                )
            }

            item(key = "cta") {
                Spacer(modifier = Modifier.height(20.dp))
                GithubCtaCard(actionsManager = actionsManager)
            }
        }

        TopShadowGradient()

        PremiumAppBar(
            title = stringResource(R.string.privacy_policy_title),
            onBack = onBack,
            isScrolling = isScrolling,
        )
    }
    }
}

@Composable
private fun PolicySectionRow(
    title: String,
    content: String,
    icon: ImageVector,
) {
    val iconShape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier.padding(bottom = 32.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .clip(iconShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.3f))
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                    iconShape,
                )
                .padding(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                ),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 1.5.em,
                ),
            )
        }
    }
}

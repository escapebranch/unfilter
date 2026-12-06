package com.escapebranch.unfilter.feature.home.presentation.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PublishedWithChanges
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.AppMotion
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.StackVectorIcon
import com.escapebranch.unfilter.core.ui.glassEffect
import com.escapebranch.unfilter.core.ui.softShadow
import com.escapebranch.unfilter.engine.InAppUpdateAvailability
import com.escapebranch.unfilter.engine.InAppUpdateInfo
import com.escapebranch.unfilter.engine.InAppUpdateInstallState
import com.escapebranch.unfilter.engine.InAppUpdateInstallStatus

@Composable
fun DialogHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            ),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 19.6.sp,
            ),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun ScanOptionsDialog(
    visible: Boolean,
    onFullScan: () -> Unit,
    onRevalidate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val hazeState = LocalHazeState.current
    if (visible) {
        BackHandler(onBack = onDismiss)
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(200)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .glassEffect(
                    hazeState = hazeState,
                    tintColor = Color.Black.copy(alpha = 0.50f),
                    blurRadius = 5.dp,
                    backgroundColor = Color.Black.copy(alpha = 0.50f),
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .animateEnterExit(
                        enter = scaleIn(initialScale = 0.95f, animationSpec = tween(200, easing = AppMotion.EaseOutCubic)),
                        exit = scaleOut(targetScale = 0.95f, animationSpec = tween(200)),
                    )
                    .padding(horizontal = 24.dp, vertical = 48.dp),
            ) {
                Column(
                    modifier = Modifier
                        .width(340.dp)
                        .softShadow(
                            color = Color.Black.copy(alpha = 0.25f),
                            blurRadius = 32.dp,
                            offsetY = 16.dp,
                            cornerRadius = 28.dp,
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .background(if (isDark) Color(0xFF1E1E1E) else Color.White)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(28.dp),
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(24.dp),
                ) {
                    DialogHeader(
                        icon = Icons.Rounded.Radar,
                        title = stringResource(R.string.scan_options),
                        subtitle = stringResource(R.string.scan_options_subtitle),
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    ModalOptionTile(
                        title = stringResource(R.string.full_system_scan),
                        description = stringResource(R.string.full_system_scan_subtitle),
                        icon = Icons.Rounded.TravelExplore,
                        accentColor = if (isDark) Color(0xFF64B5F6) else Color(0xFF1976D2),
                        onClick = onFullScan,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ModalOptionTile(
                        title = stringResource(R.string.smart_revalidate),
                        description = stringResource(R.string.smart_revalidate_subtitle),
                        icon = Icons.Rounded.PublishedWithChanges,
                        accentColor = if (isDark) Color(0xFF81C784) else Color(0xFF388E3C),
                        onClick = onRevalidate,
                    )
                }
            }
        }
    }
}

@Composable
fun RevalidateLoadingDialog(visible: Boolean) {
    val isDark = LocalIsDarkTheme.current
    if (visible) {
        BackHandler {}
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(250)),
        exit = fadeOut(tween(200)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .animateEnterExit(
                        enter = scaleIn(initialScale = 0.90f, animationSpec = tween(250, easing = AppMotion.EaseOutBack)),
                        exit = scaleOut(targetScale = 0.95f, animationSpec = tween(200)),
                    )
                    .padding(horizontal = 32.dp, vertical = 40.dp),
            ) {
                Column(
                    modifier = Modifier
                        .softShadow(
                            color = Color.Black.copy(alpha = 0.15f),
                            blurRadius = 30.dp,
                            offsetY = 10.dp,
                            cornerRadius = 18.dp,
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isDark) Color(0xFA1E1E1E) else Color(0xFAFFFFFF))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(18.dp),
                        )
                        .padding(horizontal = 32.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.checking_updates),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                            letterSpacing = 0.2.sp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun ReportIssueDialog(
    visible: Boolean,
    onReportBug: () -> Unit,
    onViewLogs: () -> Unit,
    onExportLogs: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val hazeState = LocalHazeState.current
    if (visible) {
        BackHandler(onBack = onDismiss)
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(200)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .glassEffect(
                    hazeState = hazeState,
                    tintColor = Color.Black.copy(alpha = 0.50f),
                    blurRadius = 5.dp,
                    backgroundColor = Color.Black.copy(alpha = 0.50f),
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .animateEnterExit(
                        enter = scaleIn(initialScale = 0.95f, animationSpec = tween(200, easing = AppMotion.EaseOutCubic)),
                        exit = scaleOut(targetScale = 0.95f, animationSpec = tween(200)),
                    )
                    .padding(horizontal = 24.dp, vertical = 48.dp),
            ) {
                Column(
                    modifier = Modifier
                        .width(340.dp)
                        .softShadow(
                            color = Color.Black.copy(alpha = 0.25f),
                            blurRadius = 32.dp,
                            offsetY = 16.dp,
                            cornerRadius = 28.dp,
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .background(if (isDark) Color(0xFF1E1E1E) else Color.White)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(28.dp),
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(24.dp),
                ) {
                    DialogHeader(
                        icon = Icons.Outlined.BugReport,
                        title = stringResource(R.string.report_issue),
                        subtitle = stringResource(R.string.report_issue_subtitle),
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    val bugColor = if (isDark) Color(0xFF64B5F6) else Color(0xFF1976D2)
                    ModalOptionTile(
                        title = stringResource(R.string.report_bug),
                        description = stringResource(R.string.report_bug_subtitle),
                        accentColor = bugColor,
                        iconContent = {
                            StackVectorIcon(
                                assetPath = "file:///android_asset/vectors/icon_github.svg",
                                contentDescription = null,
                                tint = bugColor,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                        onClick = onReportBug,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ModalOptionTile(
                        title = stringResource(R.string.view_logs),
                        description = stringResource(R.string.view_logs_subtitle),
                        icon = Icons.AutoMirrored.Outlined.Article,
                        accentColor = if (isDark) Color(0xFF81C784) else Color(0xFF388E3C),
                        onClick = onViewLogs,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ModalOptionTile(
                        title = stringResource(R.string.export_logs),
                        description = stringResource(R.string.export_logs_subtitle),
                        icon = Icons.Outlined.FolderZip,
                        accentColor = if (isDark) Color(0xFFFFB74D) else Color(0xFFF57C00),
                        onClick = onExportLogs,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModalOptionTile(
    title: String,
    description: String,
    accentColor: Color,
    icon: ImageVector? = null,
    iconContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (isDark) Color.White.copy(alpha = 0.05f) else Color(0xFF9E9E9E).copy(alpha = 0.05f),
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.05f),
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(accentColor.copy(alpha = 0.15f))
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (iconContent != null) {
                iconContent()
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                ),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.8.sp,
                ),
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        )
    }
}

@Composable
fun VersionGateOverlay(
    updateInfo: InAppUpdateInfo,
    installState: InAppUpdateInstallState,
    dismissed: Boolean,
    onStartUpdate: () -> Unit,
    onCompleteUpdate: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (installState.status == InAppUpdateInstallStatus.DOWNLOADED) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp)
                .softShadow(
                    color = Color.Black.copy(alpha = 0.3f),
                    blurRadius = 20.dp,
                    offsetY = 10.dp,
                    cornerRadius = 16.dp,
                )
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color(0x4D69F0AE), RoundedCornerShape(16.dp))
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF69F0AE),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Update Ready",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "The update has been downloaded. Restart the app to apply it.",
                color = Color(0xFF9E9E9E),
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onCompleteUpdate,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF69F0AE),
                    contentColor = Color.Black,
                ),
            ) {
                Text("Restart & Update", fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    if (installState.status == InAppUpdateInstallStatus.DOWNLOADING) {
        val progress = if (installState.totalBytesToDownload > 0) {
            (installState.bytesDownloaded.toFloat() / installState.totalBytesToDownload.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = Color(0xFF448AFF),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text("Downloading update...", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.weight(1f))
                Text("${(progress * 100).toInt()}%", color = Color(0xFF9E9E9E), fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                color = Color(0xFF448AFF),
                trackColor = Color.White.copy(alpha = 0.05f),
            )
        }
        return
    }

    if (updateInfo.availability == InAppUpdateAvailability.AVAILABLE && !dismissed) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp)
                .softShadow(
                    color = Color.Black.copy(alpha = 0.3f),
                    blurRadius = 20.dp,
                    offsetY = 10.dp,
                    cornerRadius = 16.dp,
                )
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = Color(0xFF448AFF), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.new_update_available),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    tint = Color(0xFF9E9E9E),
                    modifier = Modifier.size(20.dp).clickable(onClick = onDismiss),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.new_native_version_available, updateInfo.availableVersionCode.toString()),
                color = Color(0xFFBDBDBD),
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onStartUpdate,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF448AFF), contentColor = Color.White),
            ) {
                Text(stringResource(R.string.update_now_action))
            }
        }
    }
}

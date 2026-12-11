package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.KairoHotPink
import com.example.ui.theme.KairoNeonGreen
import com.example.ui.theme.KairoPureWhite
import com.example.ui.theme.KairoVibrantBlue
import com.example.ui.theme.KairoVibrantPurple
import com.example.ui.theme.LocalKairoColors
import com.example.updates.GitHubReleasesUpdater
import com.example.updates.ReleaseItem
import com.example.updates.UpdaterUiState
import com.example.updates.WhatsNewEntry
import java.util.Locale

fun formatTimecode(ms: Long, fps: Int = 30): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSec = safeMs / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val frames = (((safeMs % 1000L) * fps) / 1000L).toInt().coerceIn(0, fps - 1)
    return String.format(Locale.US, "%02d:%02d:%02d", mins, secs, frames)
}

@Composable
fun KairoSectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, kairoColors.borderSubtle),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (title != null || trailing != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (title != null) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (subtitle != null) {
                            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    trailing?.invoke()
                }
            }
            content()
        }
    }
}

@Composable
fun KairoCollapsibleCard(
    title: String,
    subtitle: String? = null,
    initiallyExpanded: Boolean = true,
    onReset: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    var expanded by remember(title) { mutableStateOf(initiallyExpanded) }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, kairoColors.borderSubtle),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    if (subtitle != null) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (onReset != null && expanded) {
                        androidx.compose.material3.TextButton(onClick = onReset) {
                            Text("Reset", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
            }
        }
    }
}

@Composable
fun KairoMetricBadge(
    label: String,
    accent: Color = MaterialTheme.colorScheme.secondary,
    icon: ImageVector? = null,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = accent)
    }
}

@Composable
fun GoogleSignInGateCard(
    featureTitle: String,
    featureDescription: String,
    onSignInClick: (onDone: () -> Unit, onErr: (String) -> Unit) -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, kairoColors.borderSubtle),
        ) {
            Column(
                modifier = Modifier
                    .background(kairoColors.heroGradient)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    }
                    Column {
                        Text(featureTitle, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Google Account Required for Cloud Sync",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                Text(
                    featureDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Local Studio editing, AMV tools, OpenGL effects, and MP4 exports always remain available offline without signing in.",
                    style = MaterialTheme.typography.bodySmall,
                    color = kairoColors.textMuted,
                )
                errorMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = kairoColors.error)
                }
                Button(
                    onClick = {
                        isLoading = true
                        errorMessage = null
                        onSignInClick(
                            { isLoading = false },
                            { err ->
                                isLoading = false
                                errorMessage = err
                            },
                        )
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("google_sign_in_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Connecting Google Account...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign in with Google", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun KairoAuthWelcomeScreen(
    onSignInClick: (onDone: () -> Unit, onErr: (String) -> Unit) -> Unit,
    onSkipClick: () -> Unit,
) {
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF090B12),
                        Color(0xFF131026),
                        Color(0xFF0A1420),
                        Color(0xFF080A0F),
                    ),
                ),
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(listOf(KairoVibrantBlue, KairoVibrantPurple, KairoHotPink)),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = KairoPureWhite, modifier = Modifier.size(22.dp))
                        }
                        Text(
                            text = "KAIRO",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = KairoPureWhite,
                        )
                    }
                    TextButton(
                        onClick = onSkipClick,
                        enabled = !isLoading,
                        modifier = Modifier.testTag("welcome_skip_top_button"),
                    ) {
                        Text("Skip", color = Color(0xFFB7C0D1), fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(6.dp))
                KairoMetricBadge("WELCOME TO KAIRO STUDIO", accent = KairoNeonGreen, icon = Icons.Rounded.AutoAwesome)

                Text(
                    text = "Sign in to sync your edits & creator profile",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = KairoPureWhite,
                )
                Text(
                    text = "Use your Google account for real cloud project backups, creator followers, comments, and templates — or skip to start editing offline right away.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFC4CCD9),
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF121622),
                    border = BorderStroke(1.dp, Color(0xFF252D42)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        WelcomeFeatureRow(
                            icon = Icons.Rounded.CloudSync,
                            accent = KairoVibrantBlue,
                            title = "Cloud Backups & Cross-Device Sync",
                            subtitle = "Save timeline JSON, templates & teams with your Google account",
                        )
                        WelcomeFeatureRow(
                            icon = Icons.Rounded.SmartDisplay,
                            accent = KairoHotPink,
                            title = "For You Feed, Followers & Links",
                            subtitle = "Publish clips, share kairo:// video links & embed YouTube/MP4",
                        )
                        WelcomeFeatureRow(
                            icon = Icons.Rounded.ContentCut,
                            accent = KairoNeonGreen,
                            title = "Full Editor Works Offline Too",
                            subtitle = "Skip anytime — 50+ shaders, beat markers & exports stay unlocked",
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                errorMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = KairoHotPink.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, KairoHotPink.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = KairoPureWhite,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                Button(
                    onClick = {
                        isLoading = true
                        errorMessage = null
                        onSignInClick(
                            { isLoading = false },
                            { err ->
                                isLoading = false
                                errorMessage = err
                            },
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KairoPureWhite,
                        contentColor = Color(0xFF0A0C12),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("welcome_google_sign_in_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color(0xFF0A0C12),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Connecting Google Account...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp), tint = KairoVibrantPurple)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign in with Google", fontWeight = FontWeight.ExtraBold)
                    }
                }

                OutlinedButton(
                    onClick = onSkipClick,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF2E384F)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("welcome_skip_sign_in_button"),
                ) {
                    Text("Skip for now — Edit Offline", color = KairoPureWhite, fontWeight = FontWeight.SemiBold)
                }

                Text(
                    text = "You can always sign in or switch accounts anytime from the Me tab.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF8C97AB),
                )
            }
        }
    }
}

@Composable
private fun WelcomeFeatureRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = KairoPureWhite, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFFA9B3C5))
        }
    }
}

data class PaletteCommand(
    val id: String,
    val title: String,
    val category: String,
    val shortcut: String,
    val onExecute: () -> Unit,
)

@Composable
fun CommandPaletteDialog(
    commands: List<PaletteCommand>,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, commands) {
        if (query.isBlank()) commands
        else commands.filter {
            it.title.contains(query, ignoreCase = true) || it.category.contains(query, ignoreCase = true)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, LocalKairoColors.current.borderSubtle, MaterialTheme.shapes.large),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("KAIRO Command Palette", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_command_palette_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close command palette")
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search actions, workspaces, effects...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("command_palette_search_input"),
                )
                LazyColumn(
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filtered, key = { it.id }) { cmd ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    cmd.onExecute()
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("cmd_${cmd.id}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cmd.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(cmd.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (cmd.shortcut.isNotBlank()) {
                                KairoMetricBadge(cmd.shortcut, accent = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KairoUpdateAvailableDialog(
    release: ReleaseItem,
    updaterState: UpdaterUiState,
    whatsNewCatalog: List<WhatsNewEntry>,
    onDownloadClick: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallClick: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    val parsed = remember(release.tag, release.notes, whatsNewCatalog) {
        GitHubReleasesUpdater.parseReleaseChanges(release, whatsNewCatalog)
    }
    val sizeLabel = remember(release.apkSizeBytes) {
        if (release.apkSizeBytes > 0L) {
            String.format(Locale.US, "%.1f MB", release.apkSizeBytes / (1024.0 * 1024.0))
        } else {
            "APK Ready"
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, KairoNeonGreen.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                .testTag("startup_update_popup_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF0E121B),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(KairoNeonGreen, KairoVibrantBlue)),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.NewReleases,
                                contentDescription = null,
                                tint = Color(0xFF061018),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Update Available!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = KairoPureWhite,
                            )
                            Text(
                                text = "${release.tag} (${release.channel.label}) • Current v${updaterState.installedVersion}",
                                style = MaterialTheme.typography.labelSmall,
                                color = KairoNeonGreen,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dismiss_update_popup_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close update popup", tint = KairoPureWhite)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (parsed.newFeatures.isNotEmpty()) {
                        UpdateCategoryCard(
                            title = "New Features",
                            icon = Icons.Rounded.AutoAwesome,
                            accent = KairoNeonGreen,
                            items = parsed.newFeatures,
                        )
                    }
                    if (parsed.updates.isNotEmpty()) {
                        UpdateCategoryCard(
                            title = "Updates & Improvements",
                            icon = Icons.Rounded.Bolt,
                            accent = KairoVibrantBlue,
                            items = parsed.updates,
                        )
                    }
                    if (parsed.patches.isNotEmpty()) {
                        UpdateCategoryCard(
                            title = "Patches & Fixes",
                            icon = Icons.Rounded.Build,
                            accent = KairoHotPink,
                            items = parsed.patches,
                        )
                    }
                }

                updaterState.errorMessage?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = KairoHotPink)
                }

                updaterState.verificationStatus?.let { status ->
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (updaterState.certificateMatches) KairoNeonGreen else Color(0xFFFACC15),
                    )
                }

                updaterState.downloadProgress?.takeIf { it < 100 }?.let { pct ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LinearProgressIndicator(
                            progress = { (pct / 100f).coerceIn(0f, 1f) },
                            color = KairoNeonGreen,
                            trackColor = Color(0xFF1F2738),
                            modifier = Modifier.weight(1f),
                        )
                        Text("$pct%", style = MaterialTheme.typography.labelSmall, color = KairoPureWhite)
                        TextButton(onClick = onCancelDownload) {
                            Text("Cancel", color = KairoHotPink)
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF1E2638))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (updaterState.verifiedApkFile != null) {
                        Button(
                            onClick = onInstallClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KairoNeonGreen,
                                contentColor = Color(0xFF061018),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("update_popup_install_button"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (updaterState.certificateMatches) "Install Update Now" else "Install APK (Backup Auto-Saved)",
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    } else if (release.apkAssetUrl != null) {
                        Button(
                            onClick = onDownloadClick,
                            enabled = updaterState.downloadProgress == null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KairoVibrantBlue,
                                contentColor = KairoPureWhite,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("update_popup_download_button"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Download & Update ($sizeLabel)", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onOpenWhatsNew,
                            border = BorderStroke(1.dp, KairoVibrantPurple.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("What's New", color = KairoPureWhite)
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Later", color = Color(0xFF9CA3AF))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateCategoryCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    items: List<String>,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                )
            }
            items.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE5EAF2),
                )
            }
        }
    }
}

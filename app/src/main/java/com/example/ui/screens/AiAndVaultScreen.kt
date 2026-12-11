package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.security.AppIntegritySnapshot
import com.example.security.KairoEncryptedVault
import com.example.security.VaultEnvSummary
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.KairoSectionCard
import com.example.ui.theme.KairoHotPink
import com.example.ui.theme.KairoNeonGreen
import com.example.ui.theme.KairoPureWhite
import com.example.ui.theme.KairoVibrantBlue
import com.example.ui.theme.KairoVibrantPurple
import com.example.updates.BackupFileSummary

@Composable
fun AiAndVaultScreen(
    vaultSummary: VaultEnvSummary,
    appIntegrity: AppIntegritySnapshot,
    backups: List<BackupFileSummary>,
    maskedEnvPreview: (String) -> String,
    onOpenAiProviderConfig: () -> Unit,
    onSaveEnvSecret: (String, String) -> Unit,
    onImportEnvBlock: (String) -> Int,
    onRemoveEnvSecret: (String) -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: (String) -> Unit,
    onRestoreBackupFromText: (String) -> Unit,
    onShareBackup: (BackupFileSummary) -> Unit,
    onRefreshAppIntegrity: () -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0=AI Models, 1=.env Vault, 2=Backups & Safety
    var envKeyInput by remember { mutableStateOf(KairoEncryptedVault.KEY_GOOGLE_WEB_CLIENT_ID) }
    var envValInput by remember { mutableStateOf("") }
    var showBulkEnvDialog by remember { mutableStateOf(false) }
    var bulkEnvText by remember { mutableStateOf("") }
    var showPasteBackupDialog by remember { mutableStateOf(false) }
    var pasteBackupJson by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B10)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF131622),
                border = BorderStroke(1.5.dp, KairoVibrantPurple.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1B1035), Color(0xFF10253A), Color(0xFF0E291D)),
                            ),
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KairoMetricBadge("AI & TOKENS", accent = KairoVibrantPurple, icon = Icons.Rounded.AutoAwesome)
                        KairoMetricBadge("AES-256 VAULT", accent = KairoNeonGreen, icon = Icons.Rounded.Shield)
                    }
                    Text(
                        text = "AI Models, Vault & Backups",
                        style = MaterialTheme.typography.titleLarge,
                        color = KairoPureWhite,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Manage Puter.js, OpenAI/Claude/Ollama tokens, runtime .env variables & .kairobackup snapshots directly — no digging in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1D5DB),
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text("AI & Puter") },
                    modifier = Modifier.testTag("ai_vault_tab_ai"),
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text("Runtime .env (${vaultSummary.customEnvKeys.size})") },
                    modifier = Modifier.testTag("ai_vault_tab_env"),
                )
                FilterChip(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    label = { Text("Backups & Shield (${backups.size})") },
                    modifier = Modifier.testTag("ai_vault_tab_backups"),
                )
            }
        }

        when (activeTab) {
            0 -> {
                item {
                    KairoSectionCard(
                        title = "Encrypted AI Providers & Puter.js",
                        subtitle = "${vaultSummary.aiProviderMode.label} • AndroidKeyStore AES-256-GCM",
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KairoMetricBadge(
                                if (vaultSummary.hasPuterToken) "Puter Connected (${vaultSummary.puterUsername.ifBlank { "Token" }})" else "Puter Ready",
                                accent = KairoVibrantPurple,
                                icon = Icons.Rounded.AutoAwesome,
                            )
                            KairoMetricBadge(
                                if (vaultSummary.hasCustomAiKey) "Custom AI Token Set" else "No Custom Token",
                                accent = KairoVibrantBlue,
                                icon = Icons.Rounded.Key,
                            )
                        }
                        Text(
                            "Sign in with Puter.js (GPT / Claude / DeepSeek / Gemini) or connect any OpenAI, OpenRouter, Groq, Anthropic, or Ollama endpoint using your encrypted auth token.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onOpenAiProviderConfig,
                            colors = ButtonDefaults.buttonColors(containerColor = KairoVibrantPurple, contentColor = KairoPureWhite),
                            modifier = Modifier.fillMaxWidth().testTag("ai_vault_configure_button"),
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Configure Puter.js / Any AI Token", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            1 -> {
                item {
                    KairoSectionCard(
                        title = "Runtime Environment Variables Vault (.env)",
                        subtitle = "Configure Google Sign-In & Firebase keys at runtime without recompiling",
                    ) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                KairoEncryptedVault.KEY_GOOGLE_WEB_CLIENT_ID,
                                KairoEncryptedVault.KEY_FIREBASE_API_KEY,
                                KairoEncryptedVault.KEY_FIREBASE_APP_ID,
                                KairoEncryptedVault.KEY_FIREBASE_PROJECT_ID,
                            ).forEach { presetKey ->
                                FilterChip(
                                    selected = envKeyInput == presetKey,
                                    onClick = { envKeyInput = presetKey },
                                    label = { Text(presetKey) },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = envKeyInput,
                            onValueChange = { envKeyInput = it },
                            label = { Text("Variable Name (e.g. GOOGLE_WEB_CLIENT_ID)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("env_key_input"),
                        )
                        OutlinedTextField(
                            value = envValInput,
                            onValueChange = { envValInput = it },
                            label = { Text("Secret Value (Encrypted immediately)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("env_value_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (envKeyInput.isNotBlank() && envValInput.isNotBlank()) {
                                        onSaveEnvSecret(envKeyInput.trim(), envValInput.trim())
                                        envValInput = ""
                                    }
                                },
                                enabled = envKeyInput.isNotBlank() && envValInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = KairoNeonGreen, contentColor = Color(0xFF061018)),
                                modifier = Modifier.weight(1f).testTag("save_env_secret_button"),
                            ) {
                                Text("Encrypt & Save", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showBulkEnvDialog = true },
                                modifier = Modifier.weight(1f).testTag("bulk_import_env_button"),
                            ) {
                                Text("Paste .env Block")
                            }
                        }

                        if (vaultSummary.customEnvKeys.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Stored Variables (${vaultSummary.customEnvKeys.size})", style = MaterialTheme.typography.labelLarge)
                            vaultSummary.customEnvKeys.forEach { key ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(key, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        Text(maskedEnvPreview(key), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    IconButton(onClick = { onRemoveEnvSecret(key) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete $key")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    KairoSectionCard(
                        title = "Zero-Loss .kairobackup Vault",
                        subtitle = "Export & restore all timelines, presets, tracks & configs anytime",
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onCreateBackup,
                                colors = ButtonDefaults.buttonColors(containerColor = KairoVibrantBlue, contentColor = KairoPureWhite),
                                modifier = Modifier.weight(1f).testTag("create_kairo_backup_button"),
                            ) {
                                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Create Backup", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showPasteBackupDialog = true },
                                modifier = Modifier.weight(1f).testTag("import_backup_json_button"),
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Paste JSON")
                            }
                        }
                        backups.take(6).forEach { b ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(b.fileName, style = MaterialTheme.typography.labelLarge)
                                    Text("${b.projectCount} projects • ${b.sizeKb} KB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { onRestoreBackup(b.absolutePath) }) { Text("Restore") }
                                IconButton(onClick = { onShareBackup(b) }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share ${b.fileName}")
                                }
                            }
                        }
                    }
                }

                item {
                    KairoSectionCard(
                        title = "Anti-Virus & App Integrity Shield",
                        subtitle = appIntegrity.lastScanStatus,
                    ) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            KairoMetricBadge("Zero-DCL Active", icon = Icons.Rounded.Shield, accent = KairoNeonGreen)
                            KairoMetricBadge(if (appIntegrity.hardwareKeystoreReady) "KeyStore AES-256" else "KeyStore Ready", accent = KairoVibrantBlue)
                            KairoMetricBadge("ABIs: ${appIntegrity.supportedAbis}", accent = KairoHotPink)
                        }
                        Text(
                            "Pkg: ${appIntegrity.packageName} • v${appIntegrity.versionName} (${appIntegrity.versionCode})\nCert SHA-256: ${appIntegrity.signingCertSha256.take(24)}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onRefreshAppIntegrity,
                            modifier = Modifier.fillMaxWidth().testTag("run_integrity_scan_button"),
                        ) {
                            Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Run Anti-Virus & Certificate Integrity Scan")
                        }
                    }
                }
            }
        }
    }

    if (showBulkEnvDialog) {
        AlertDialog(
            onDismissRequest = { showBulkEnvDialog = false },
            title = { Text("Import .env Block (Encrypted)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste KEY=VALUE lines (e.g. GOOGLE_WEB_CLIENT_ID=..., FIREBASE_API_KEY=..., PUTER_AUTH_TOKEN=...). Encrypted immediately via AndroidKeyStore.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = bulkEnvText,
                        onValueChange = { bulkEnvText = it },
                        label = { Text(".env contents") },
                        minLines = 5,
                        maxLines = 9,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onImportEnvBlock(bulkEnvText)
                    bulkEnvText = ""
                    showBulkEnvDialog = false
                }) { Text("Encrypt & Import") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkEnvDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showPasteBackupDialog) {
        AlertDialog(
            onDismissRequest = { showPasteBackupDialog = false },
            title = { Text("Restore .kairobackup JSON") },
            text = {
                OutlinedTextField(
                    value = pasteBackupJson,
                    onValueChange = { pasteBackupJson = it },
                    label = { Text("Paste .kairobackup JSON payload") },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (pasteBackupJson.isNotBlank()) {
                        onRestoreBackupFromText(pasteBackupJson)
                        pasteBackupJson = ""
                        showPasteBackupDialog = false
                    }
                }) { Text("Scan & Restore") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteBackupDialog = false }) { Text("Cancel") }
            },
        )
    }
}

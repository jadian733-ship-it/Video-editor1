package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ProjectEntity
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.KairoSectionCard
import com.example.ui.theme.LocalKairoColors

const val KAIRO_LEGAL_CONTACT_EMAIL = "kaydankotze17@gmail.com"

@Composable
fun KairoLegalScreen(
    onStatusToast: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    var activeSection by remember { mutableStateOf("All") }
    val sections = listOf("All", "Terms", "Privacy", "Artist Music", "AI & Plugins", "DMCA")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF10131B),
                border = BorderStroke(1.dp, kairoColors.kairoCyan.copy(alpha = 0.45f)),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Gavel, contentDescription = null, tint = kairoColors.kairoCyan)
                        Text("KAIRO Legal Center", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Text(
                        "Permanent Free Forever Studio — No Trials, No Subscriptions, No Paywalls.",
                        style = MaterialTheme.typography.labelLarge,
                        color = kairoColors.kairoCyan,
                    )
                    Text(
                        "Official Legal, Privacy, Artist Licensing & Copyright Contact: $KAIRO_LEGAL_CONTACT_EMAIL",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1D5DB),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:$KAIRO_LEGAL_CONTACT_EMAIL")
                                    putExtra(Intent.EXTRA_SUBJECT, "KAIRO Studio Legal / Copyright Inquiry")
                                }
                                runCatching { context.startActivity(mailIntent) }
                                    .onFailure { onStatusToast("Email: $KAIRO_LEGAL_CONTACT_EMAIL") }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                            modifier = Modifier.testTag("legal_email_contact_button"),
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Contact Legal", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("KAIRO Legal Email", KAIRO_LEGAL_CONTACT_EMAIL))
                            onStatusToast("Copied $KAIRO_LEGAL_CONTACT_EMAIL")
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Email", color = Color.White)
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                sections.forEach { sec ->
                    FilterChip(
                        selected = activeSection == sec,
                        onClick = { activeSection = sec },
                        label = { Text(sec) },
                        modifier = Modifier.testTag("legal_filter_$sec"),
                    )
                }
            }
        }

        if (activeSection == "All" || activeSection == "Terms") {
            item {
                KairoSectionCard(
                    title = "1. Terms of Service (Free Forever License)",
                    subtitle = "No limited-time evaluation or hidden billing",
                    trailing = { KairoMetricBadge("FREE FOREVER", accent = kairoColors.success) },
                ) {
                    Text(
                        "• KAIRO is provided free of charge for personal and creative video editing without expiring evaluations, watermarks locks, or subscription gates.\n" +
                            "• You retain 100% ownership and full commercial or non-commercial rights to every video, image, timeline, and MP4 you render on your device.\n" +
                            "• Community posts, Discord-style channels, and plugin submissions must remain free of malware, illegal material, hate speech, harassment, or stolen copyrighted works.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        if (activeSection == "All" || activeSection == "Privacy") {
            item {
                KairoSectionCard(
                    title = "2. Privacy Policy & Encrypted Secret Storage",
                    subtitle = "On-device media + Hardware AES-256-GCM KeyStore",
                    trailing = { KairoMetricBadge("AES-256-GCM", icon = Icons.Rounded.Lock) },
                ) {
                    Text(
                        "• Media Editing Privacy: Your videos, photos, waveforms, and exports stay locally on your device unless you explicitly publish a community template or message.\n" +
                            "• Encrypted Tokens & Environment Variables: Puter.js sessions, AI API keys, and Firebase/OAuth overrides entered inside KAIRO are encrypted locally with AndroidKeyStore AES-256-GCM. KAIRO never transmits your private tokens to any third-party analytics server.\n" +
                            "• Account Deletion: Signed-in users may permanently delete their cloud profile and synced posts anytime in Profile -> Delete Account, or request removal via $KAIRO_LEGAL_CONTACT_EMAIL.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        if (activeSection == "All" || activeSection == "Artist Music") {
            item {
                KairoSectionCard(
                    title = "3. Artists Music Directory Distribution License",
                    subtitle = "Permanent Creator Sync Agreement",
                    trailing = { KairoMetricBadge("ARTIST RIGHTS", icon = Icons.Rounded.MusicNote) },
                ) {
                    Text(
                        "By submitting an audio track into the KAIRO Artists Music Directory, the submitting artist legally represents and warrants that:\n" +
                            "• They are the sole owner or authorized rights-holder of both the sound recording and musical composition, free of uncleared samples.\n" +
                            "• They grant KAIRO users a permanent, non-exclusive, royalty-free synchronization license to include the track inside KAIRO video edits and exported videos.\n" +
                            "• Artists retain full ownership of their master and publishing rights, receive in-app artist attribution (name & handle), and may request catalog removal anytime at $KAIRO_LEGAL_CONTACT_EMAIL.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        if (activeSection == "All" || activeSection == "AI & Plugins") {
            item {
                KairoSectionCard(
                    title = "4. AI Providers & Zero-DCL Plugin Policy",
                    subtitle = "Puter.js, Bring-Your-Own-Token & Declarative Sandbox",
                    trailing = { KairoMetricBadge("ZERO-DCL", icon = Icons.Rounded.Security) },
                ) {
                    Text(
                        "• Bring Your Own AI: Connecting Puter.js or any OpenAI-compatible AI endpoint transmits only your editing prompt and selected frame thumbnail directly over HTTPS to your selected AI provider using your encrypted token.\n" +
                            "• Declarative Plugins Only: Developer plugins (.kairoplugin.json) run inside KAIRO's declarative GLSL & DSP parameter sandbox. Native code execution (.dex, .jar, .so, .apk, shell scripts) is strictly blocked by KAIRO's Anti-Virus & Integrity Shield.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        if (activeSection == "All" || activeSection == "DMCA") {
            item {
                KairoSectionCard(
                    title = "5. Copyright, DMCA & Takedown Notice",
                    subtitle = "Designated Agent: $KAIRO_LEGAL_CONTACT_EMAIL",
                ) {
                    Text(
                        "If you believe any community template, artist track, or user-submitted asset infringes your copyright, send a written notice to $KAIRO_LEGAL_CONTACT_EMAIL containing:\n" +
                            "1) Identification of the copyrighted work claimed to be infringed.\n" +
                            "2) The exact track/template title or creator handle inside KAIRO.\n" +
                            "3) Your contact information and a good-faith statement of authorization.\n" +
                            "Verified notices are processed promptly.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
fun KairoViralGrowthScreen(
    projects: List<ProjectEntity>,
    viralOutroEnabled: Boolean,
    onSetViralOutroEnabled: (Boolean) -> Unit,
    onExportRemixCode: (ProjectEntity) -> String,
    onImportRemixCode: (String, onCreated: (String) -> Unit) -> Unit,
    onOpenedProject: (String) -> Unit,
    onStatusToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    var selectedProject by remember(projects) { mutableStateOf(projects.firstOrNull()) }
    var generatedCode by remember { mutableStateOf("") }
    var pasteCodeInput by remember { mutableStateOf("") }
    var selectedHook by remember { mutableStateOf("Edited 100% free in KAIRO — zero paywalls, 1,000+ viral FX & AI beat sync!") }

    val viralHooks = remember {
        listOf(
            "Edited 100% free in KAIRO — zero paywalls, 1,000+ viral FX & AI beat sync!",
            "Made this R34 velocity edit in 30 seconds with KAIRO AI Auto-Director #KairoEdit #AMV",
            "Remix my exact timeline in KAIRO using this KAIRO-RMX code! #CapCutAlternative #VelocityEdit",
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF0B1325), Color(0xFF1F1147), Color(0xFF0A3948))),
                    )
                    .padding(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KairoMetricBadge("VIRAL CREATOR ENGINE", accent = kairoColors.kairoCyan, icon = Icons.Rounded.Campaign)
                    Text("Make Your Edits & KAIRO Go Viral", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        "Turn every edit into a shareable remixable template code, attach optional 'Edited with KAIRO' end-cards, and post one-tap social hooks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1D5DB),
                    )
                }
            }
        }

        // 1. Optional "Edited with KAIRO" Viral End-Card
        item {
            KairoSectionCard(
                title = "Organic Viral End-Card ('Edited with KAIRO')",
                subtitle = "Optional end-slate toggle during MP4 export — never forced",
                trailing = {
                    Switch(
                        checked = viralOutroEnabled,
                        onCheckedChange = onSetViralOutroEnabled,
                        modifier = Modifier.testTag("viral_outro_toggle"),
                    )
                },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(16.dp))
                    Text(
                        if (viralOutroEnabled) "Active: Exports highlight your KAIRO remix handle cleanly" else "Disabled: Clean borderless export",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        // 2. Portable Remix Code Exporter
        item {
            KairoSectionCard(
                title = "Shareable KAIRO-RMX Remix Codes",
                subtitle = "Drop your timeline recipe in TikTok bios, YouTube descriptions & Discord",
                trailing = { KairoMetricBadge("INSTANT REMIX", icon = Icons.Rounded.QrCode2) },
            ) {
                if (projects.isEmpty()) {
                    Text("Create a project first to generate a portable KAIRO-RMX remix code.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        projects.take(8).forEach { proj ->
                            FilterChip(
                                selected = selectedProject?.id == proj.id,
                                onClick = {
                                    selectedProject = proj
                                    generatedCode = ""
                                },
                                label = { Text(proj.title) },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                selectedProject?.let { proj ->
                                    generatedCode = onExportRemixCode(proj)
                                    onStatusToast("Generated KAIRO-RMX code for '${proj.title}'")
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("generate_remix_code_button"),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate Code")
                        }
                        if (generatedCode.isNotEmpty()) {
                            OutlinedButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("KAIRO Remix Code", generatedCode))
                                onStatusToast("Copied KAIRO-RMX code!")
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy")
                            }
                        }
                    }
                    if (generatedCode.isNotEmpty()) {
                        OutlinedTextField(
                            value = generatedCode,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Shareable Remix Code") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Remix my KAIRO Edit!")
                                    putExtra(Intent.EXTRA_TEXT, "$selectedHook\n\nRemix Code:\n$generatedCode")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share KAIRO Remix"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Remix Bundle", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 3. Import Friend's Remix Code
        item {
            KairoSectionCard(
                title = "Import Someone's KAIRO-RMX Code",
                subtitle = "Paste a KAIRO-RMX code from Discord, YouTube, or TikTok to open their edit structure",
            ) {
                OutlinedTextField(
                    value = pasteCodeInput,
                    onValueChange = { pasteCodeInput = it },
                    placeholder = { Text("KAIRO-RMX:H4sI...") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("import_remix_code_input"),
                )
                Button(
                    onClick = {
                        onImportRemixCode(pasteCodeInput) { newId ->
                            pasteCodeInput = ""
                            onOpenedProject(newId)
                        }
                    },
                    enabled = pasteCodeInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("import_remix_code_button"),
                ) {
                    Text("Decode & Open in Studio")
                }
            }
        }

        // 4. Viral Social Caption & Hashtag Kit
        item {
            KairoSectionCard(
                title = "Viral Hook & Hashtag Launcher",
                subtitle = "Tap any proven short-form caption hook and share directly",
            ) {
                viralHooks.forEach { hook ->
                    FilterChip(
                        selected = selectedHook == hook,
                        onClick = { selectedHook = hook },
                        label = { Text(hook.take(46) + if (hook.length > 46) "..." else "") },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("KAIRO Viral Hook", selectedHook))
                            onStatusToast("Copied viral caption hook!")
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Copy Hook")
                    }
                    Button(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "$selectedHook\n#KairoEdit #AMV #VelocityEdit #MobileEditing")
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Post Viral Hook"))
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Post")
                    }
                }
            }
        }
    }
}

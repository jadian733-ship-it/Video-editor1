package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiDirectorUiState
import com.example.core.model.AiDirectorPlan
import com.example.core.model.KairoViralStyles
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackType
import com.example.ui.theme.LocalKairoColors

import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import com.example.security.AiProviderMode
import com.example.security.VaultEnvSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KairoAiDirectorSheet(
    document: TimelineProjectDocument,
    aiState: AiDirectorUiState,
    vaultSummary: VaultEnvSummary = VaultEnvSummary(),
    onOpenAiProviderConfig: () -> Unit = {},
    onAskAiDirector: (String) -> Unit,
    onApplyAiPlan: (AiDirectorPlan) -> Unit,
    onApplyViralStyle: (String) -> Unit,
    onImportClipsClick: () -> Unit,
    onClearAiState: () -> Unit,
    onDismiss: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    var promptText by rememberSaveable { mutableStateOf("") }
    val visualCount = remember(document.clips) {
        document.clips.count { it.mediaType == TrackType.VIDEO || it.mediaType == TrackType.IMAGE }
    }

    val quickPrompts = remember {
        listOf(
            "R34 GT-R phonk velocity edit with zoom blur, RGB split, mirror flips & beat drops",
            "Wheel-spin slow-mo car reel with radial blur & moody cinema grade",
            "Fast beat-drop AMV with blackout flash cuts, camera shake & impact frames",
            "Ghost double-exposure overlay with dreamy soft light & film grain",
            "Clean 35mm cinema highlight with warm halation & smooth zoom",
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = kairoColors.editorSurface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 12.dp),
        ) {
            // Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(kairoColors.kairoCyan.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = kairoColors.kairoCyan,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Kairo AI Auto-Director",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = "Pro velocity cuts, beat flashes & shaders in 1 tap",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9CA3AF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("close_ai_director_sheet"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close AI Director", tint = Color.White)
                }
            }

            HorizontalDivider(color = kairoColors.editorBorder)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 320.dp, max = 560.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Surface(
                        onClick = onOpenAiProviderConfig,
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF101824),
                        border = BorderStroke(1.dp, kairoColors.kairoCyan.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("ai_director_provider_banner"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(16.dp))
                                Column {
                                    val activeText = when (vaultSummary.aiProviderMode) {
                                        AiProviderMode.KAIRO_CLOUD -> "Engine: Kairo Cloud AI (Built-In)"
                                        AiProviderMode.PUTER_JS -> "Engine: Puter.js (${vaultSummary.puterModel})"
                                        AiProviderMode.CUSTOM_TOKEN -> "Engine: Custom Token (${vaultSummary.aiModel})"
                                    }
                                    Text(activeText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("Tap to Sign in with Puter or use ANY encrypted AI token", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
                                }
                            }
                            Icon(Icons.Rounded.Settings, contentDescription = "Configure AI Token", tint = kairoColors.kairoCyan, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (visualCount == 0) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = kairoColors.kairoCyan.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, kairoColors.kairoCyan.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Drop your clips on the timeline first so AI edits them instantly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE5E7EB),
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                )
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onImportClipsClick()
                                    },
                                    border = BorderStroke(1.dp, kairoColors.kairoCyan),
                                ) {
                                    Text("Add Clips", color = kairoColors.kairoCyan, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // Gemini Prompt Section
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF171A21),
                        border = BorderStroke(1.dp, kairoColors.editorBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Describe the edit you want (or pick a vibe)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                            OutlinedTextField(
                                value = promptText,
                                onValueChange = { promptText = it },
                                placeholder = {
                                    Text(
                                        "e.g. Make an R34 GT-R phonk edit synced to beats with zoom blur & mirror cuts",
                                        color = Color(0xFF6B7280),
                                        fontSize = 13.sp,
                                    )
                                },
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = kairoColors.kairoCyan,
                                    unfocusedBorderColor = kairoColors.editorBorder,
                                    cursorColor = kairoColors.kairoCyan,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_director_prompt_input"),
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                quickPrompts.forEachIndexed { idx, idea ->
                                    val shortChip = when (idx) {
                                        0 -> "R34 Phonk Velocity"
                                        1 -> "Wheel-Spin Slow-Mo"
                                        2 -> "Beat-Drop AMV"
                                        3 -> "Ghost Double-Exposure"
                                        else -> "35mm Cinema"
                                    }
                                    FilterChip(
                                        selected = promptText == idea,
                                        onClick = { promptText = idea },
                                        label = { Text(shortChip, fontSize = 11.sp) },
                                    )
                                }
                            }

                            val isBusy = aiState is AiDirectorUiState.Loading || aiState is AiDirectorUiState.Streaming
                            Button(
                                onClick = {
                                    onAskAiDirector(
                                        promptText.ifBlank { quickPrompts.first() },
                                    )
                                },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = kairoColors.kairoCyan,
                                    contentColor = Color(0xFF07090C),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("ai_director_generate_button"),
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF07090C),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    val statusLabel = when (aiState) {
                                        is AiDirectorUiState.Loading -> aiState.stage
                                        is AiDirectorUiState.Streaming -> "${aiState.stage} (${aiState.streamedChars} chars)"
                                        else -> "Working..."
                                    }
                                    Text(statusLabel, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Generate Custom AI Edit", fontWeight = FontWeight.Bold)
                                }
                            }

                            // AI Result or Transparent Error Surface
                            when (aiState) {
                                is AiDirectorUiState.Error -> {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = kairoColors.error.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, kairoColors.error.copy(alpha = 0.45f)),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = kairoColors.error, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = aiState.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFFCA5A5),
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                                is AiDirectorUiState.Success -> {
                                    val plan = aiState.plan
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFF101824),
                                        border = BorderStroke(1.dp, kairoColors.kairoCyan.copy(alpha = 0.5f)),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(17.dp))
                                                    Text(
                                                        text = plan.editTitle,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                    )
                                                }
                                                Text(
                                                    text = "${plan.aspectRatio} • ${plan.targetBpm} BPM",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = kairoColors.kairoCyan,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                            Text(
                                                text = plan.summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFD1D5DB),
                                            )
                                            Text(
                                                text = "Velocity: ${plan.speedRampPreset} • Look: ${plan.moodLutName} • Shaders: ${plan.shaderEffects.joinToString(", ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF9CA3AF),
                                            )
                                            if (plan.directorTips.isNotEmpty()) {
                                                plan.directorTips.take(3).forEach { tip ->
                                                    Text(
                                                        text = "• $tip",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                        color = Color(0xFF93C5FD),
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                OutlinedButton(
                                                    onClick = onClearAiState,
                                                    border = BorderStroke(1.dp, kairoColors.editorBorder),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Text("Clear", color = Color.White)
                                                }
                                                Button(
                                                    onClick = {
                                                        onApplyAiPlan(plan)
                                                        onDismiss()
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = kairoColors.kairoCyan,
                                                        contentColor = Color(0xFF07090C),
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1.6f)
                                                        .testTag("ai_director_apply_plan_button"),
                                                ) {
                                                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Apply Entire Edit", fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }
                }

                // Instant 1-Tap Viral Style Recipes ("Edit Like This")
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "1-Tap Viral Style Recipes (No Setup Needed)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = "Instant beat cuts, velocity ramps, blurs & color grades — undo anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9CA3AF),
                        )
                    }
                }

                items(KairoViralStyles.recipes, key = { it.id }) { recipe ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF171A21),
                        border = BorderStroke(1.dp, kairoColors.editorBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onApplyViralStyle(recipe.id)
                                onDismiss()
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = kairoColors.kairoCyan.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = recipe.badge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = kairoColors.kairoCyan,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    Text(
                                        text = "${recipe.defaultBpm.toInt()} BPM • ${recipe.speedRampPreset}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF9CA3AF),
                                    )
                                }
                                Text(
                                    text = recipe.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                                Text(
                                    text = recipe.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = Color(0xFFB4B9C4),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Button(
                                onClick = {
                                    onApplyViralStyle(recipe.id)
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = kairoColors.kairoCyan,
                                    contentColor = Color(0xFF07090C),
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("apply_viral_style_${recipe.id}"),
                            ) {
                                Icon(Icons.Rounded.MovieFilter, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Apply", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

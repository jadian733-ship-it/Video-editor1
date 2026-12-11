package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.security.AiProviderMode
import com.example.security.KairoEncryptedVault
import com.example.security.KairoSecurityScanner
import com.example.security.VaultEnvSummary
import com.example.ui.theme.LocalKairoColors

private class PuterJsBridge(
    private val onTokenCaptured: (token: String, username: String) -> Unit,
) {
    @JavascriptInterface
    fun submitPuterAuth(token: String, username: String) {
        val clean = token.trim()
        if (clean.length >= 12) {
            onTokenCaptured(clean, username.trim())
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KairoAiTokenConfigSheet(
    vaultSummary: VaultEnvSummary,
    onSelectMode: (AiProviderMode) -> Unit,
    onSavePuterSession: (token: String, username: String, model: String) -> Unit,
    onClearPuterSession: () -> Unit,
    onSaveCustomAi: (baseUrl: String, apiKey: String, model: String) -> Unit,
    onStatusToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    var selectedMode by remember(vaultSummary.aiProviderMode) { mutableStateOf(vaultSummary.aiProviderMode) }
    var showPuterWebLogin by remember { mutableStateOf(false) }

    var puterTokenInput by remember { mutableStateOf("") }
    var puterModelInput by remember(vaultSummary.puterModel) { mutableStateOf(vaultSummary.puterModel) }

    var customBaseUrl by remember(vaultSummary.aiBaseUrl) { mutableStateOf(vaultSummary.aiBaseUrl) }
    var customApiKey by remember { mutableStateOf("") }
    var customModel by remember(vaultSummary.aiModel) { mutableStateOf(vaultSummary.aiModel) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = kairoColors.editorSurface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = kairoColors.kairoCyan)
                    Column {
                        Text("Encrypted AI Providers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("AES-256-GCM Hardware KeyStore • Use Puter.js or Any AI Token", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }
            HorizontalDivider(color = kairoColors.editorBorder)

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Provider Switcher
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AiProviderMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = {
                                selectedMode = mode
                                onSelectMode(mode)
                            },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("ai_provider_chip_${mode.name}"),
                        )
                    }
                }

                // Zero-plaintext encryption banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF101824),
                    border = BorderStroke(1.dp, kairoColors.kairoCyan.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(20.dp))
                        Text(
                            "Your API keys and Puter tokens stay strictly on-device, encrypted with Android KeyStore AES-256-GCM. KAIRO never logs or transmits tokens to analytics.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1D5DB),
                        )
                    }
                }

                when (selectedMode) {
                    AiProviderMode.KAIRO_CLOUD -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF171A21),
                            border = BorderStroke(1.dp, kairoColors.editorBorder),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Kairo Cloud AI (Built-In)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(
                                    "Uses KAIRO's built-in Gemini AI Logic multimodal director with zero extra tokens needed. Ideal for instant beat cuts and frame analysis.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF9CA3AF),
                                )
                                Button(
                                    onClick = {
                                        onSelectMode(AiProviderMode.KAIRO_CLOUD)
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Use Kairo Cloud AI", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    AiProviderMode.PUTER_JS -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF171A21),
                            border = BorderStroke(1.dp, kairoColors.editorBorder),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Puter.js AI Account", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                    if (vaultSummary.hasPuterToken) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = kairoColors.success, modifier = Modifier.size(15.dp))
                                            Text(
                                                vaultSummary.puterUsername.ifBlank { "Connected (Encrypted)" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = kairoColors.success,
                                            )
                                        }
                                    }
                                }

                                Text("Choose Model via Puter:", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD1D5DB))
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("gpt-4o", "claude-3-7-sonnet", "gemini-2.5-pro", "deepseek-chat", "o3-mini").forEach { m ->
                                        FilterChip(
                                            selected = puterModelInput == m,
                                            onClick = { puterModelInput = m },
                                            label = { Text(m, fontSize = 11.sp) },
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { showPuterWebLogin = !showPuterWebLogin },
                                        colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                                        modifier = Modifier.weight(1f).testTag("puter_webview_login_button"),
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (showPuterWebLogin) "Hide Puter Login" else "Sign in with Puter", fontWeight = FontWeight.Bold)
                                    }
                                    if (vaultSummary.hasPuterToken) {
                                        OutlinedButton(
                                            onClick = {
                                                onClearPuterSession()
                                                onStatusToast("Cleared encrypted Puter token")
                                            },
                                            border = BorderStroke(1.dp, kairoColors.error.copy(alpha = 0.5f)),
                                        ) {
                                            Text("Disconnect", color = Color(0xFFFCA5A5))
                                        }
                                    }
                                }

                                if (showPuterWebLogin) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF0C0E14)),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        AndroidView(
                                            factory = { ctx ->
                                                WebView(ctx).apply {
                                                    settings.javaScriptEnabled = true
                                                    settings.domStorageEnabled = true
                                                    addJavascriptInterface(
                                                        PuterJsBridge { tok, user ->
                                                            post {
                                                                onSavePuterSession(tok, user, puterModelInput)
                                                                showPuterWebLogin = false
                                                                onStatusToast("Puter session encrypted & connected!")
                                                            }
                                                        },
                                                        "KairoPuterBridge",
                                                    )
                                                    webChromeClient = WebChromeClient()
                                                    webViewClient = object : WebViewClient() {
                                                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                                            val url = request?.url?.toString().orEmpty()
                                                            return !url.startsWith("https://")
                                                        }
                                                    }
                                                    val html = """
                                                        <!DOCTYPE html><html><body style="background:#0c0e14;color:#fff;font-family:sans-serif;padding:16px;text-align:center;">
                                                        <h3>Puter.js AI Sign-In</h3>
                                                        <p style="font-size:13px;color:#9ca3af;">Sign in with your Puter account to connect GPT, Claude, Gemini & DeepSeek securely to KAIRO.</p>
                                                        <button onclick="startAuth()" style="background:#00e5ff;color:#07090c;border:none;padding:12px 20px;border-radius:10px;font-weight:bold;font-size:14px;">Authorize Puter AI</button>
                                                        <p id="status" style="margin-top:12px;font-size:12px;color:#6ee7b7;"></p>
                                                        <script src="https://js.puter.com/v2/"></script>
                                                        <script>
                                                        async function startAuth() {
                                                          try {
                                                            document.getElementById('status').innerText = 'Opening Puter login...';
                                                            await puter.auth.signIn();
                                                            const user = await puter.auth.getUser().catch(() => ({username:'PuterUser'}));
                                                            const tok = puter.authToken || localStorage.getItem('puter.auth.token') || '';
                                                            if (tok) {
                                                              KairoPuterBridge.submitPuterAuth(tok, user.username || 'PuterUser');
                                                              document.getElementById('status').innerText = 'Encrypted & Connected!';
                                                            } else {
                                                              document.getElementById('status').innerText = 'Signed in — copy token or use paste field below.';
                                                            }
                                                          } catch (e) {
                                                            document.getElementById('status').innerText = 'Login cancelled or blocked.';
                                                          }
                                                        }
                                                        </script></body></html>
                                                    """.trimIndent()
                                                    loadDataWithBaseURL("https://puter.com", html, "text/html", "utf-8", null)
                                                    webViewRef = this
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().height(230.dp),
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                webViewRef?.evaluateJavascript(
                                                    "(function(){try{var t=window.puter&&puter.authToken?puter.authToken:(localStorage.getItem('puter.auth.token')||'');if(t){KairoPuterBridge.submitPuterAuth(t,'PuterUser');return 'OK';}return 'NO_TOKEN';}catch(e){return 'ERR';}})()",
                                                    null,
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                                        ) {
                                            Text("Sync Puter Token from Session", color = kairoColors.kairoCyan)
                                        }
                                    }
                                }

                                HorizontalDivider(color = kairoColors.editorBorder)
                                Text("Or paste Puter Auth Token directly (stored encrypted):", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
                                OutlinedTextField(
                                    value = puterTokenInput,
                                    onValueChange = { puterTokenInput = it },
                                    label = { Text(if (vaultSummary.hasPuterToken) "Replace Puter Auth Token (currently stored)" else "Paste Puter Auth Token") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = kairoColors.kairoCyan),
                                    modifier = Modifier.fillMaxWidth().testTag("puter_token_input"),
                                )
                                Button(
                                    onClick = {
                                        if (puterTokenInput.isNotBlank()) {
                                            onSavePuterSession(puterTokenInput, "Puter Creator", puterModelInput)
                                            puterTokenInput = ""
                                            onStatusToast("Encrypted Puter token saved!")
                                            onDismiss()
                                        } else if (vaultSummary.hasPuterToken) {
                                            onSavePuterSession("", "", puterModelInput)
                                            onStatusToast("Updated Puter model to $puterModelInput")
                                            onDismiss()
                                        } else {
                                            onStatusToast("Sign in or paste a Puter token first")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("puter_save_token_button"),
                                ) {
                                    Text("Save & Use Puter.js AI")
                                }
                            }
                        }
                    }

                    AiProviderMode.CUSTOM_TOKEN -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF171A21),
                            border = BorderStroke(1.dp, kairoColors.editorBorder),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Connect Any AI Model via Encrypted Token", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        Triple("OpenAI", "https://api.openai.com/v1/chat/completions", "gpt-4o-mini"),
                                        Triple("OpenRouter", "https://openrouter.ai/api/v1/chat/completions", "anthropic/claude-3.7-sonnet"),
                                        Triple("Groq", "https://api.groq.com/openai/v1/chat/completions", "llama-3.3-70b-versatile"),
                                        Triple("Together", "https://api.together.xyz/v1/chat/completions", "meta-llama/Llama-3.3-70B-Instruct-Turbo"),
                                    ).forEach { (label, url, mdl) ->
                                        FilterChip(
                                            selected = customBaseUrl == url,
                                            onClick = {
                                                customBaseUrl = url
                                                customModel = mdl
                                            },
                                            label = { Text(label, fontSize = 11.sp) },
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = customBaseUrl,
                                    onValueChange = { customBaseUrl = it },
                                    label = { Text("HTTPS Chat Completions Endpoint") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = kairoColors.kairoCyan),
                                    modifier = Modifier.fillMaxWidth().testTag("custom_ai_url_input"),
                                )
                                OutlinedTextField(
                                    value = customModel,
                                    onValueChange = { customModel = it },
                                    label = { Text("Model ID (e.g. gpt-4o, claude-3.7-sonnet)") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = kairoColors.kairoCyan),
                                    modifier = Modifier.fillMaxWidth().testTag("custom_ai_model_input"),
                                )
                                OutlinedTextField(
                                    value = customApiKey,
                                    onValueChange = { customApiKey = it },
                                    label = { Text(if (vaultSummary.hasCustomAiKey) "Replace Encrypted API Token (currently stored)" else "API Token / Key") },
                                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, tint = kairoColors.kairoCyan) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = kairoColors.kairoCyan),
                                    modifier = Modifier.fillMaxWidth().testTag("custom_ai_token_input"),
                                )
                                Button(
                                    onClick = {
                                        val scan = KairoSecurityScanner.scanExternalUrl(customBaseUrl)
                                        if (!scan.safe) {
                                            onStatusToast(scan.summary)
                                        } else {
                                            onSaveCustomAi(customBaseUrl, customApiKey, customModel)
                                            customApiKey = ""
                                            onStatusToast("Encrypted AI token & endpoint active")
                                            onDismiss()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                                    modifier = Modifier.fillMaxWidth().testTag("custom_ai_save_button"),
                                ) {
                                    Text("Encrypt Token & Activate", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

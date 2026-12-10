// language: Kotlin, file: ui/screens/SettingsScreen.kt, target: Jetpack Compose
package com.romio.remotecontrol.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.romio.remotecontrol.AppViewModelFactory
import com.romio.remotecontrol.R
import com.romio.remotecontrol.security.NativeSecrets
import com.romio.remotecontrol.ui.components.ConfirmDialog
import com.romio.remotecontrol.ui.components.GlassButton
import com.romio.remotecontrol.ui.components.GlassSurface
import com.romio.remotecontrol.ui.components.GlassToggle
import com.romio.remotecontrol.ui.components.RefreshableBox
import com.romio.remotecontrol.ui.components.ScreenHeader
import com.romio.remotecontrol.ui.components.SectionHeader
import com.romio.remotecontrol.ui.components.StatusPill
import com.romio.remotecontrol.ui.theme.Cyan
import com.romio.remotecontrol.ui.theme.Violet
import com.romio.remotecontrol.vm.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    factory: AppViewModelFactory,
    onBack: () -> Unit,
    onOpenGithub: () -> Unit
) {
    val vm: SettingsViewModel = viewModel(factory = factory)
    val settings by vm.settings.collectAsState()
    val message by vm.message.collectAsState()
    val context = LocalContext.current
    var showAbout by remember { mutableStateOf(false) }
    var confirmDisconnect by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    RefreshableBox(
        refreshing = refreshing,
        onRefresh = {
            if (!refreshing) {
                refreshing = true
                vm.refresh()
                scope.launch {
                    delay(700)
                    refreshing = false
                }
            }
        }
    ) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        ScreenHeader(
            title = "Settings",
            subtitle = "Theme and account",
            onBack = onBack
        )

        message?.let { text ->
            Spacer(Modifier.height(12.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = Cyan)
        }

        Spacer(Modifier.height(18.dp))
        SectionHeader(title = "Appearance")
        Spacer(Modifier.height(10.dp))

        GlassSurface(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Dark theme",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    GlassToggle(
                        checked = settings.darkTheme,
                        onCheckedChange = { vm.setDarkTheme(it) }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Animations",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    GlassToggle(
                        checked = settings.animations,
                        onCheckedChange = { vm.setAnimations(it) }
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionHeader(title = "GitHub account")
        Spacer(Modifier.height(10.dp))

        GlassSurface(Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = if (settings.githubLogin.isBlank()) "Not connected" else settings.githubLogin,
                        ok = settings.githubLogin.isNotBlank()
                    )
                    Spacer(Modifier.weight(1f))
                    MiniButton(
                        text = if (settings.githubLogin.isBlank()) "Connect" else "Manage",
                        accent = settings.githubLogin.isBlank()
                    ) { onOpenGithub() }
                }
                if (settings.githubLogin.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    MiniButton("Disconnect", danger = true) { confirmDisconnect = true }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Tokens are encrypted with an Android Keystore AES-256 key and never written into published files.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader(title = "About")
        Spacer(Modifier.height(10.dp))

        GlassSurface(Modifier.fillMaxWidth()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                GlassButton(
                    text = "About The App",
                    icon = Icons.Rounded.Info,
                    onClick = { showAbout = true },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                TelegramButton(onClick = { openTelegram(context) })

                Spacer(Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IndiaFlag()
                    Spacer(Modifier.width(8.dp))
                    Text(
                        NativeSecrets.developer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(8.dp))
                    IndiaFlag()
                }

                Spacer(Modifier.height(14.dp))
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f))
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Version 1.0.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(30.dp))
        Text(
            "All configuration traffic is HTTPS-only. No private user data is collected.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(50.dp))
    }
    }

    if (showAbout) {
        AboutAppDialog(onDismiss = { showAbout = false })
    }

    if (confirmDisconnect) {
        ConfirmDialog(
            title = "Disconnect GitHub?",
            message = "The saved token will be removed from this device. You can reconnect anytime by pasting it again.",
            confirmLabel = "Disconnect",
            onConfirm = { vm.disconnectGithub() },
            onDismiss = { confirmDisconnect = false }
        )
    }
}

@Composable
private fun TelegramButton(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFF2AABEE), Color(0xFF229ED9)))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.ic_telegram),
            contentDescription = null,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            NativeSecrets.telegram_label,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White
        )
    }
}

@Composable
private fun IndiaFlag(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_india_flag),
        contentDescription = "India",
        modifier = modifier
            .size(width = 24.dp, height = 16.dp)
            .clip(RoundedCornerShape(2.dp))
    )
}

private fun openTelegram(context: Context) {
    val telegram = Intent(
        Intent.ACTION_VIEW,
        Uri.parse(NativeSecrets.telegram_scheme)
    )
    val web = Intent(
        Intent.ACTION_VIEW,
        Uri.parse(NativeSecrets.telegram_url)
    )
    val opened = runCatching { context.startActivity(telegram) }.isSuccess ||
        runCatching { context.startActivity(web) }.isSuccess
    if (!opened) {
        Toast.makeText(context, "Telegram or a browser is required", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun AboutAppDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(26.dp)
                )
                .padding(22.dp)
        ) {
            Text(
            "About The App",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            "ऐप को कैसे इस्तेमाल करें",
            style = MaterialTheme.typography.titleMedium,
            color = Violet
        )
        Text(
            "यह ऐप GitHub पर JSON, C++ या DEX जैसी files बनाने, edit करने और publish करने के लिए है। हर project Home page पर एक folder की तरह save होता है।",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))

        Column(
            Modifier
                .heightIn(max = 340.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AboutLine(
                "1. Classic GitHub token बनाना",
                "GitHub website खोलें → Settings → Developer settings → Personal access tokens → Tokens (classic) → Generate new token (classic)। Note में 'Controller' लिखें और expiry चुनें।"
            )
            AboutLine(
                "2. Classic token में scopes",
                "repo ✅ (नई repository बनाना + JSON/file पढ़ना-लिखना), delete_repo ✅ (app से repo delete करना), read:user ✅ (account पहचानना)। फिर Generate token दबाएँ और ghp_ से शुरू होने वाला token copy करें — token दोबारा नहीं दिखेगा, इसे safe रखें।"
            )
            AboutLine(
                "3. Token connect करना",
                "App में GitHub tab खोलें → token पेस्ट करें → Connect दबाएँ। Login होते ही आपकी सारी repositories load हो जाएँगी।"
            )
            AboutLine(
                "4. नया project बनाना",
                "JSON tab → New Project → project का नाम डालें → type चुनें (JSON / C++ / DEX / Text) → code पेस्ट करें।"
            )
            AboutLine(
                "5. Generate Raw Link / Update Json",
                "Save दबाने पर project device में folder की तरह save होता है। Generate Raw Link दबाने पर GitHub पर project के नाम से एक unique repository बनती है और raw link मिलता है। Update Json दबाने पर सिर्फ JSON content update होता है, raw link कभी नहीं बदलता।"
            )
            AboutLine(
                "6. Repo lock / delete",
                "GitHub tab → Repositories में हर repo के आगे lock icon है। Lock करने पर वह repo app से delete नहीं हो सकता। Unlocked repo को trash icon से delete कर सकते हैं — delete करने से GitHub से पूरी repository हट जाती है, इसलिए confirm किया जाता है।"
            )
            AboutLine(
                "7. Home project folders",
                "Home पर हर project एक folder card है। वहाँ से project खोलें, edit करें, Raw URL copy करें, lock करें या delete करें। Locked project edit/publish/delete नहीं हो सकता।"
            )
            AboutLine(
                "8. Publish history",
                "GitHub tab में Publish history card पर tap करने से पुरानी versions दिखती हैं। वहाँ से Clear history कर सकते हैं।"
            )
            AboutLine(
                "9. Settings",
                "Settings में theme, animations और GitHub account manage होता है।"
            )
            AboutLine(
                "10. Token सुरक्षित रखें",
                "Token सिर्फ इस device में Android Keystore से encrypted रहता है और published files में कभी नहीं जाता। Token किसी को share न करें।"
            )
            AboutLine(
                "11. Restore from GitHub",
                "Project का JSON GitHub repository में भी saved रहता है। App data clear हो जाए तो JSON tab → 'Restore Projects from GitHub' दबाएँ — app आपके published projects उसी raw link के साथ वापस ले आता है।"
            )

            Spacer(Modifier.height(6.dp))

            Text(
                "How to use (English)",
                style = MaterialTheme.typography.titleMedium,
                color = Violet
            )
            Text(
                "This app creates, edits and publishes JSON, C++ or DEX payloads on GitHub. Every project is saved as a folder on the Home page.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AboutLine(
                "1. Create a classic GitHub token",
                "Open GitHub → Settings → Developer settings → Personal access tokens → Tokens (classic) → Generate new token (classic). Add a note like 'Controller' and choose an expiration."
            )
            AboutLine(
                "2. Classic token scopes",
                "repo ✅ (create repositories + read/write JSON files), delete_repo ✅ (delete repositories from the app), read:user ✅ (detect your account). Tap Generate token and copy the ghp_… token — GitHub shows it only once, so keep it safe."
            )
            AboutLine(
                "3. Connect inside the app",
                "Open the GitHub tab → paste the token → tap Connect. Your full repository list loads automatically."
            )
            AboutLine(
                "4. Create a project",
                "Open the JSON tab → New Project → enter a name → choose a type (JSON / C++ / DEX / Text) → paste your code."
            )
            AboutLine(
                "5. Generate Raw Link / Update Json",
                "Save stores the project as a folder on this device. Generate Raw Link creates a unique GitHub repository for this project and returns its raw link. Update Json only updates the JSON content and never changes the raw link."
            )
            AboutLine(
                "6. Lock or delete a repository",
                "GitHub tab → Repositories. Tap the lock icon to protect a repository: a locked repo cannot be deleted from the app. An unlocked repo shows a trash icon; deleting asks for confirmation and permanently removes the repository from GitHub."
            )
            AboutLine(
                "7. Home project folders",
                "Each project appears as a folder card on Home. Open, edit, copy the Raw URL, lock or delete it there. A locked project cannot be edited, published or deleted."
            )
            AboutLine(
                "8. Publish history",
                "Tap the Publish history card in the GitHub tab to view previous versions. Use Clear history to remove the local list."
            )
            AboutLine(
                "9. Settings",
                "Settings holds the theme, animations and GitHub account controls."
            )
            AboutLine(
                "10. Keep the token safe",
                "The token is stored only on this device, encrypted with Android Keystore, and is never written into published files. Never share it with anyone."
            )
            AboutLine(
                "11. Restore from GitHub",
                "Every published project is also saved in its GitHub repository. If app data is cleared, open the JSON tab → 'Restore Projects from GitHub' and the app brings your projects back with the same raw links."
            )
        }

        Spacer(Modifier.height(16.dp))
        GlassButton(
            text = "Got it",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
        }
    }
}

@Composable
private fun AboutLine(title: String, body: String) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

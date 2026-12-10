// language: Kotlin, file: ui/screens/GithubManagerScreen.kt, target: Jetpack Compose
package com.romio.remotecontrol.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.romio.remotecontrol.AppViewModelFactory
import com.romio.remotecontrol.data.local.PublishHistoryEntity
import com.romio.remotecontrol.data.remote.RepoDto
import com.romio.remotecontrol.ui.components.ConfirmDialog
import com.romio.remotecontrol.ui.components.GlassButton
import com.romio.remotecontrol.ui.components.GlassDialog
import com.romio.remotecontrol.ui.components.GlassField
import com.romio.remotecontrol.ui.components.GlassIconButton
import com.romio.remotecontrol.ui.components.GlassSurface
import com.romio.remotecontrol.ui.components.PremiumLoader
import com.romio.remotecontrol.ui.components.RefreshableBox
import com.romio.remotecontrol.ui.components.ScreenHeader
import com.romio.remotecontrol.ui.components.SectionHeader
import com.romio.remotecontrol.ui.components.StatusPill
import com.romio.remotecontrol.ui.theme.Cyan
import com.romio.remotecontrol.ui.theme.Rose
import com.romio.remotecontrol.ui.theme.Violet
import com.romio.remotecontrol.vm.GithubViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GithubManagerScreen(
    factory: AppViewModelFactory,
    onBack: () -> Unit
) {
    val vm: GithubViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsState()
    val history by vm.history.collectAsState()
    val clipboard = LocalClipboardManager.current

    var token by remember { mutableStateOf("") }
    var showHistory by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<RepoDto?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    RefreshableBox(
        refreshing = refreshing,
        onRefresh = {
            if (!refreshing) {
                refreshing = true
                if (ui.connected) vm.loadRepos()
                scope.launch {
                    delay(1200)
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
            title = "GitHub Manager",
            subtitle = if (ui.connected) "Connected as ${ui.login}" else "Secure token publishing",
            onBack = onBack
        )

        Spacer(Modifier.height(18.dp))

        if (!ui.connected) {
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Cloud, contentDescription = null, tint = Violet)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Connect GitHub",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        "Classic token with repo + delete_repo scopes (repo scope also lets the app " +
                            "create one original repository per project). Stored in Android Keystore, never published.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    GlassField(
                        value = token,
                        onValueChange = { token = it },
                        label = "Personal access token",
                        placeholder = "ghp_…",
                        visualTransformation = PasswordVisualTransformation(),
                        trailing = {
                            if (ui.busy) {
                                PremiumLoader(modifier = Modifier.height(20.dp))
                            }
                        }
                    )
                    GlassButton(
                        text = "Connect",
                        onClick = { vm.connect(token) },
                        loading = ui.busy,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            GlassSurface(Modifier.fillMaxWidth()) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                ui.login,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Token sealed in Keystore",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill("Connected", true)
                        Spacer(Modifier.width(8.dp))
                        GlassIconButton(
                            icon = Icons.Rounded.Logout,
                            contentDescription = "Disconnect",
                            tint = Rose,
                            onClick = { confirmLogout = true }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniButton("Refresh repos") { vm.loadRepos() }
                        MiniButton("Test Raw URL") { vm.testRawUrl() }
                    }
                }
            }
        }

        ui.status?.let { status ->
            Spacer(Modifier.height(10.dp))
            Text(
                status,
                style = MaterialTheme.typography.bodyMedium,
                color = if (status.contains("fail", true) || status.contains("invalid", true)) Rose
                else Cyan
            )
        }

        if (ui.connected) {
            Spacer(Modifier.height(18.dp))
            SectionHeader(
                title = "Repositories",
                subtitle = if (ui.repos.isEmpty()) "Tap refresh to load all repositories"
                else "All ${ui.repos.size} repositories"
            )
            Spacer(Modifier.height(10.dp))

            if (ui.busy && ui.repos.isEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    PremiumLoader()
                }
            }

            ui.repos.forEach { item ->
                val fullName = item.fullName ?: listOfNotNull(
                    item.owner?.login,
                    item.name
                ).joinToString("/")
                val locked = ui.lockedRepos.contains(vm.repoKey(fullName))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = if (locked) Rose else Violet,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            fullName.ifBlank { "(unnamed repository)" },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                item.defaultBranch ?: "main",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (item.private == true) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = "Private",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            if (locked) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Locked",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Rose
                                )
                            }
                        }
                    }
                    RepoAction(
                        icon = if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        description = if (locked) "Unlock repository" else "Lock repository",
                        tint = if (locked) Rose else MaterialTheme.colorScheme.onSurfaceVariant
                    ) { vm.toggleRepoLock(fullName) }
                    if (!locked) {
                        RepoAction(
                            icon = Icons.Rounded.DeleteOutline,
                            description = "Delete repository",
                            tint = Rose
                        ) { pendingDelete = item }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            GlassSurface(
                Modifier.fillMaxWidth(),
                onClick = { showHistory = true }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.History,
                        contentDescription = null,
                        tint = Violet
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Publish history",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            if (history.isEmpty()) "No versions published yet"
                            else "${history.size} version(s) · tap to open",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(60.dp))
    }
    }

    if (showHistory) {
        HistoryDialog(
            history = history,
            onCopy = { url -> clipboard.setText(AnnotatedString(url)) },
            onClear = { if (history.isNotEmpty()) confirmClear = true },
            onDismiss = { showHistory = false }
        )
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Clear publish history?",
            message = "This removes the version list from this device. Files already on GitHub and project folders are untouched.",
            confirmLabel = "Clear",
            onConfirm = { vm.clearHistory() },
            onDismiss = { confirmClear = false }
        )
    }

    if (confirmLogout) {
        ConfirmDialog(
            title = "Logout from GitHub?",
            message = "The token will be removed from this device and publishing will stop. Your projects and GitHub repositories stay safe.",
            confirmLabel = "Logout",
            onConfirm = {
                confirmLogout = false
                vm.disconnect()
            },
            onDismiss = { confirmLogout = false }
        )
    }

    pendingDelete?.let { repo ->
        val fullName = repo.fullName ?: listOfNotNull(
            repo.owner?.login,
            repo.name
        ).joinToString("/")
        ConfirmDialog(
            title = "Delete $fullName?",
            message = "This permanently deletes the repository from GitHub, including all files in it. This cannot be undone. Lock the repository instead if you only want to protect it.",
            confirmLabel = "Delete repo",
            onConfirm = { vm.deleteRepo(repo) },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun RepoAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit
) {
    androidx.compose.foundation.layout.Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun HistoryDialog(
    history: List<PublishHistoryEntity>,
    onCopy: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    GlassDialog(onDismiss = onDismiss) {
        Text(
            "Publish history",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (history.isEmpty()) "No versions published yet."
            else "${history.size} published version(s) on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        if (history.isNotEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 330.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                history.forEach { entry ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "v${entry.version} · ${entry.project}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusPill(entry.status, entry.status == "published")
                        }
                        Text(
                            SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault())
                                .format(Date(entry.timestamp)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                entry.rawUrl,
                                style = MaterialTheme.typography.labelSmall,
                                color = Cyan,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            GlassIconButton(
                                icon = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy URL",
                                onClick = { onCopy(entry.rawUrl) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniButton(
                "Clear history",
                modifier = Modifier.weight(1f),
                danger = true
            ) { onClear() }
            MiniButton(
                "Close",
                modifier = Modifier.weight(1f)
            ) { onDismiss() }
        }
    }
}

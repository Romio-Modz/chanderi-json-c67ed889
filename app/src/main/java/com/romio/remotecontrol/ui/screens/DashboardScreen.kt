// language: Kotlin, file: ui/screens/DashboardScreen.kt, target: Jetpack Compose
package com.romio.remotecontrol.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.SystemUpdate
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.romio.remotecontrol.AppViewModelFactory
import com.romio.remotecontrol.R
import com.romio.remotecontrol.data.local.ProjectEntity
import com.romio.remotecontrol.ui.components.ConfirmDialog
import com.romio.remotecontrol.ui.components.EmptyState
import com.romio.remotecontrol.ui.components.GlassButton
import com.romio.remotecontrol.ui.components.GlassField
import com.romio.remotecontrol.ui.components.GlassSurface
import com.romio.remotecontrol.ui.components.RefreshableBox
import com.romio.remotecontrol.ui.components.SectionHeader
import com.romio.remotecontrol.ui.components.StatusPill
import com.romio.remotecontrol.ui.navigation.Routes
import com.romio.remotecontrol.ui.theme.Cyan
import com.romio.remotecontrol.ui.theme.Violet
import com.romio.remotecontrol.vm.DashboardViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    factory: AppViewModelFactory,
    onNavigate: (String) -> Unit
) {
    val vm: DashboardViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsState()
    var projectQuery by remember { mutableStateOf("") }
    val visibleProjects = remember(ui.projects, projectQuery) {
        val q = projectQuery.trim().lowercase()
        if (q.isBlank()) ui.projects
        else ui.projects.filter {
            it.name.lowercase().contains(q) ||
                it.rawUrl.lowercase().contains(q) ||
                it.type.lowercase().contains(q)
        }
    }
    val clipboard = LocalClipboardManager.current
    var pendingDelete by remember { mutableStateOf<ProjectEntity?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val lastUpdated = if (ui.lastUpdated == 0L) "Never"
    else SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(ui.lastUpdated))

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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.app_logo),
                contentDescription = "Romio Remote Control",
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.size(12.dp))
            Text(
                "Romio Remote Control",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.size(8.dp))
            StatusPill(
                text = if (ui.githubConnected) "GitHub" else "Offline",
                ok = ui.githubConnected
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                Modifier.weight(1f),
                "Projects",
                ui.projects.size.toString(),
                Icons.Rounded.Folder
            )
            StatCard(
                Modifier.weight(1f),
                "Last update",
                lastUpdated,
                Icons.Rounded.SystemUpdate
            )
        }

        Spacer(Modifier.height(18.dp))

        SectionHeader(title = "Connection", subtitle = "GitHub publishing pipeline")
        Spacer(Modifier.height(12.dp))

        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            onClick = { onNavigate(Routes.GITHUB) }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Cloud,
                    contentDescription = null,
                    tint = Violet,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (ui.githubConnected) "GitHub connected" else "GitHub not connected",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (ui.githubConnected) ui.githubLogin.ifBlank { "Token stored in Keystore" }
                        else "Tap to add a personal access token",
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

        Spacer(Modifier.height(12.dp))

        GlassSurface(Modifier.fillMaxWidth(), padding = 16.dp) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Raw JSON",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.weight(1f))
                    StatusPill(
                        text = if (ui.lastRawUrl.isBlank()) "None" else "Saved",
                        ok = ui.lastRawUrl.isNotBlank()
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    ui.lastRawUrl.ifBlank { "Publish a project to generate the real Raw URL" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (ui.lastRawUrl.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                    else Cyan,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        ui.rawUrlStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (ui.lastRawUrl.isNotBlank()) {
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable {
                                    clipboard.setText(AnnotatedString(ui.lastRawUrl))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "Copy Raw URL",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        SectionHeader(
            title = "Projects",
            subtitle = if (ui.projects.isEmpty()) "Saved folders appear here"
            else if (projectQuery.isBlank()) "${ui.projects.size} saved folder(s)"
            else "${visibleProjects.size} of ${ui.projects.size} folder(s)"
        )
        Spacer(Modifier.height(12.dp))

        if (ui.projects.isNotEmpty()) {
            GlassField(
                value = projectQuery,
                onValueChange = { projectQuery = it },
                placeholder = "Search projects by name or link…"
            )
            Spacer(Modifier.height(12.dp))
        }

        if (ui.projects.isEmpty()) {
            EmptyState(
                title = "Nothing saved yet",
                message = "Open the JSON tab, create a project and publish it. It will appear here as a folder."
            ) {
                GlassButton(
                    text = "Open JSON tab",
                    onClick = { onNavigate(Routes.PROJECTS) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else if (visibleProjects.isEmpty()) {
            Text(
                "No project matches \"${projectQuery.trim()}\"",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            visibleProjects.forEach { project ->
                ProjectFolderCard(
                    project = project,
                    onClick = { onNavigate(Routes.projectEdit(project.id)) },
                    onCopy = {
                        if (project.rawUrl.isNotBlank()) {
                            clipboard.setText(AnnotatedString(project.rawUrl))
                        }
                    },
                    onToggleLock = { vm.setLocked(project, !project.locked) },
                    onDelete = { pendingDelete = project },
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
        }

        Spacer(Modifier.height(30.dp))
        Text(
            "Romio Remote Control",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(Modifier.height(12.dp))
    }
    }

    pendingDelete?.let { project ->
        ConfirmDialog(
            title = "Delete ${project.name}?",
            message = "This removes the folder from this device. Published GitHub files are untouched.",
            onConfirm = { vm.deleteProject(project) },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun StatCard(
    modifier: Modifier,
    label: String,
    value: String,
    icon: ImageVector
) {
    GlassSurface(modifier, padding = 16.dp) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = Violet,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

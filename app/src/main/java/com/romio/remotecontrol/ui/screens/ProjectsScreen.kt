// language: Kotlin, file: ui/screens/ProjectsScreen.kt, target: Jetpack Compose
package com.romio.remotecontrol.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.romio.remotecontrol.AppViewModelFactory
import com.romio.remotecontrol.data.local.ProjectEntity
import com.romio.remotecontrol.ui.components.ConfirmDialog
import com.romio.remotecontrol.ui.components.EmptyState
import com.romio.remotecontrol.ui.components.GlassButton
import com.romio.remotecontrol.ui.components.GlassDialog
import com.romio.remotecontrol.ui.components.GlassField
import com.romio.remotecontrol.ui.components.GlassSurface
import com.romio.remotecontrol.ui.components.RefreshableBox
import com.romio.remotecontrol.ui.components.ScreenHeader
import com.romio.remotecontrol.ui.components.SectionHeader
import com.romio.remotecontrol.ui.theme.Cyan
import com.romio.remotecontrol.ui.theme.Rose
import com.romio.remotecontrol.ui.theme.Violet
import com.romio.remotecontrol.vm.ProjectTypes
import com.romio.remotecontrol.vm.ProjectViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectsScreen(
    factory: AppViewModelFactory,
    onOpenProject: (String) -> Unit
) {
    val vm: ProjectViewModel = viewModel(factory = factory)
    val projects by vm.projects.collectAsState()
    val restore by vm.restore.collectAsState()
    var query by remember { mutableStateOf("") }
    val visibleProjects = remember(projects, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) projects
        else projects.filter {
            it.name.lowercase().contains(q) ||
                it.rawUrl.lowercase().contains(q) ||
                it.type.lowercase().contains(q)
        }
    }
    val clipboard = LocalClipboardManager.current
    var showCreate by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ProjectEntity?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    RefreshableBox(
        refreshing = refreshing,
        onRefresh = {
            if (!refreshing) {
                refreshing = true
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
            title = "Projects",
            subtitle = "JSON, C++ or DEX payloads"
        )

        Spacer(Modifier.height(18.dp))

        GlassButton(
            text = "New Project",
            icon = Icons.Rounded.Add,
            onClick = { showCreate = true },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        GlassButton(
            text = "Restore Projects from GitHub",
            onClick = { vm.restoreFromGitHub() },
            enabled = !restore.running,
            loading = restore.running,
            modifier = Modifier.fillMaxWidth()
        )

        restore.message?.let { text ->
            Spacer(Modifier.height(8.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelSmall,
                color = Cyan
            )
        }

        if (projects.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            GlassField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search projects by name or link…"
            )
        }

        Spacer(Modifier.height(20.dp))

        if (projects.isEmpty()) {
            EmptyState(
                title = "No projects yet",
                message = "Create a project, paste your JSON or C++ code and publish it to GitHub. App data clear hone par 'Restore Projects from GitHub' se wapas la sakte ho."
            )
        } else {
            SectionHeader(
                title = "Saved projects",
                subtitle = if (query.isBlank()) {
                    "${projects.size} folder(s)"
                } else {
                    "${visibleProjects.size} of ${projects.size} folder(s)"
                }
            )
            Spacer(Modifier.height(10.dp))
            if (visibleProjects.isEmpty()) {
                Text(
                    "No project matches \"${query.trim()}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                visibleProjects.forEach { project ->
                    ProjectFolderCard(
                        project = project,
                        onClick = { onOpenProject(project.id) },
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
        }

        Spacer(Modifier.height(40.dp))
    }
    }

    if (showCreate) {
        NewProjectDialog(
            onDismiss = { showCreate = false },
            onConfirm = { name, type ->
                vm.create(name, type) { id ->
                    showCreate = false
                    onOpenProject(id)
                }
            }
        )
    }

    pendingDelete?.let { project ->
        ConfirmDialog(
            title = "Delete ${project.name}?",
            message = "This removes the project folder from this device. Files already published on GitHub are untouched.",
            onConfirm = { vm.deleteProject(project) },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
fun ProjectFolderCard(
    project: ProjectEntity,
    onClick: () -> Unit,
    onCopy: () -> Unit,
    onToggleLock: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val updated = remember(project.updatedAt) {
        SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()).format(Date(project.updatedAt))
    }
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        padding = 14.dp,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Violet.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (project.locked) Icons.Rounded.Lock else Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = if (project.locked) Rose else Violet,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    project.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TypeBadge(project.type)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        updated,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    project.rawUrl.ifBlank { "Not published yet" },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (project.rawUrl.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else Cyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            if (project.rawUrl.isNotBlank()) {
                MiniAction(Icons.Rounded.ContentCopy, "Copy raw URL", Cyan, onCopy)
            }
            MiniAction(
                if (project.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                if (project.locked) "Unlock" else "Lock",
                if (project.locked) Rose else MaterialTheme.colorScheme.onSurfaceVariant,
                onToggleLock
            )
            if (!project.locked) {
                MiniAction(Icons.Rounded.DeleteOutline, "Delete", Rose, onDelete)
            }
        }
    }
}

@Composable
private fun MiniAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun TypeBadge(type: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Violet.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            type,
            style = MaterialTheme.typography.labelSmall,
            color = Violet
        )
    }
}

@Composable
fun NewProjectDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(ProjectTypes.JSON) }

    GlassDialog(onDismiss = onDismiss) {
        Text(
            "New Project",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Name the folder and pick what kind of code you will paste.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        GlassField(
            value = name,
            onValueChange = { name = it },
            label = "Project name",
            placeholder = "my_config"
        )
        Spacer(Modifier.height(14.dp))
        Text(
            "Content type",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        ProjectTypeChips(selected = type, onSelected = { type = it })
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton(
                text = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            GlassButton(
                text = "Create",
                onClick = { if (name.isNotBlank()) onConfirm(name.trim(), type) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ProjectTypeChips(
    selected: String,
    onSelected: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProjectTypes.all.forEach { type ->
            val isSelected = type == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isSelected) Violet.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                    .clickable { onSelected(type) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    type,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) Violet else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

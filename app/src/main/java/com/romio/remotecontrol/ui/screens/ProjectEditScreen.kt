// language: Kotlin, file: ui/screens/ProjectEditScreen.kt, target: Jetpack Compose
package com.romio.remotecontrol.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.romio.remotecontrol.AppViewModelFactory
import com.romio.remotecontrol.ui.components.ConfirmDialog
import com.romio.remotecontrol.ui.components.GlassButton
import com.romio.remotecontrol.ui.components.GlassField
import com.romio.remotecontrol.ui.components.GlassIconButton
import com.romio.remotecontrol.ui.components.GlassSurface
import com.romio.remotecontrol.ui.components.RefreshableBox
import com.romio.remotecontrol.ui.components.ScreenHeader
import com.romio.remotecontrol.ui.theme.Cyan
import com.romio.remotecontrol.ui.theme.Rose
import com.romio.remotecontrol.ui.theme.Violet
import com.romio.remotecontrol.vm.ProjectTypes
import com.romio.remotecontrol.vm.ProjectViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ProjectEditScreen(
    factory: AppViewModelFactory,
    projectId: String,
    onBack: () -> Unit,
    onOpenGithub: () -> Unit
) {
    val vm: ProjectViewModel = viewModel(factory = factory)
    val s by vm.editor.collectAsState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var confirmLock by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(projectId) { vm.open(projectId) }

    // Celebrate a successful publish with a short toast. The status carries the
    // version, so each successful update fires exactly once.
    LaunchedEffect(s.status) {
        val status = s.status ?: return@LaunchedEffect
        if (status.startsWith("Published v")) {
            val label = when {
                s.createdLink -> "Raw link create ho gaya"
                s.type == ProjectTypes.JSON -> "JSON update ho gaya"
                else -> "Update ho gaya"
            }
            Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
        }
    }

    val statusError = s.status?.let {
        it.contains("fail", true) || it.contains("invalid", true) ||
            it.contains("not found", true) || it.contains("locked", true)
    } == true

    RefreshableBox(
        refreshing = refreshing,
        onRefresh = {
            if (!refreshing) {
                refreshing = true
                vm.refresh(projectId)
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
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        ScreenHeader(
            title = s.name.ifBlank { "Project" },
            subtitle = s.type + if (s.dirty) " · unsaved" else "",
            onBack = onBack,
            actions = {
                GlassIconButton(
                    icon = if (s.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = if (s.locked) "Unlock project" else "Lock project",
                    tint = if (s.locked) Rose else MaterialTheme.colorScheme.onSurface,
                    onClick = { if (s.locked) confirmLock = true else vm.toggleLock() }
                )
                GlassIconButton(
                    icon = Icons.Rounded.Save,
                    contentDescription = "Save",
                    onClick = { vm.save() }
                )
            }
        )

        s.status?.let { status ->
            Spacer(Modifier.height(10.dp))
            Text(
                status,
                style = MaterialTheme.typography.bodyMedium,
                color = if (statusError) Rose else Cyan,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (s.locked) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Rose.copy(alpha = 0.10f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = Rose,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Locked. Unlock from the icon above to edit or publish.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Rose,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        GlassField(
            value = s.name,
            onValueChange = vm::setName,
            label = "Project name",
            enabled = !s.locked
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "CONTENT TYPE",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        ProjectTypeChips(selected = s.type, onSelected = vm::setType)

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "CODE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${s.content.count { it == '\n' } + 1} lines",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))

        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            padding = 12.dp
        ) {
            CodeEditor(
                text = s.content,
                enabled = !s.locked,
                onTextChange = vm::setContent,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (s.rawUrl.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    s.rawUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = Cyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "COPY",
                    style = MaterialTheme.typography.labelSmall,
                    color = Violet,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { clipboard.setText(AnnotatedString(s.rawUrl)) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val hasLink = s.rawUrl.isNotBlank()
            GlassButton(
                text = "Generate Raw Link",
                onClick = { vm.generateRawLink() },
                enabled = !s.locked && !s.publishing && !hasLink,
                loading = s.publishing && !hasLink,
                modifier = Modifier.weight(1f)
            )
            GlassButton(
                text = if (s.type == ProjectTypes.JSON) "Update Json" else "Update File",
                onClick = { vm.publish() },
                enabled = !s.locked && !s.publishing && hasLink,
                loading = s.publishing && hasLink,
                modifier = Modifier.weight(1f)
            )
        }
    }
    }

    if (confirmLock) {
        ConfirmDialog(
            title = "Unlock ${s.name}?",
            message = "Unlocking allows editing, publishing and deleting this project again.",
            confirmLabel = "Unlock",
            onConfirm = { vm.toggleLock() },
            onDismiss = { confirmLock = false }
        )
    }
}

@Composable
private fun CodeEditor(
    text: String,
    enabled: Boolean,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    val lineCount = remember(text) { text.count { it == '\n' } + 1 }

    Box(modifier) {
        Row(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
        ) {
            Column(Modifier.padding(end = 10.dp)) {
                repeat(lineCount) { index ->
                    Text(
                        (index + 1).toString(),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 19.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
                }
            }
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                enabled = enabled,
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.6f)
                ),
                cursorBrush = SolidColor(Violet),
                minLines = lineCount,
                decorationBox = { inner ->
                    Box {
                        if (text.isEmpty()) {
                            Text(
                                "Paste your code here…",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                        inner()
                    }
                }
            )
        }
    }
}

// language: Kotlin, file: ui/screens/JsonEditorScreen.kt, target: Jetpack Compose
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.romio.remotecontrol.AppViewModelFactory
import com.romio.remotecontrol.data.local.JsonDocEntity
import com.romio.remotecontrol.ui.components.ConfirmDialog
import com.romio.remotecontrol.ui.components.GlassDialog
import com.romio.remotecontrol.ui.components.GlassField
import com.romio.remotecontrol.ui.components.GlassIconButton
import com.romio.remotecontrol.ui.components.GlassSurface
import com.romio.remotecontrol.ui.components.GlassToggle
import com.romio.remotecontrol.ui.components.PremiumLoader
import com.romio.remotecontrol.ui.components.ScreenHeader
import com.romio.remotecontrol.ui.components.SectionHeader
import com.romio.remotecontrol.ui.theme.Cyan
import com.romio.remotecontrol.ui.theme.Rose
import com.romio.remotecontrol.ui.theme.Violet
import com.romio.remotecontrol.vm.JsonEditorViewModel

@Composable
fun JsonEditorScreen(
    factory: AppViewModelFactory,
    onBack: () -> Unit
) {
    val vm: JsonEditorViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
            }.getOrNull()
            vm.importJson(raw ?: "")
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)
                    ?.bufferedWriter()
                    ?.use { it.write(state.text) }
            }
        }
    }

    var showCreate by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val currentDoc = state.docs.firstOrNull { it.id == state.currentId }
    val statusError = state.status?.let {
        it.contains("fail", true) || it.contains("invalid", true) || it.contains("Cannot", true)
    } == true

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        ScreenHeader(
            title = "JSON Editor",
            subtitle = state.docName + if (state.dirty) " · unsaved" else "",
            onBack = onBack,
            actions = {
                GlassIconButton(
                    icon = Icons.Rounded.Save,
                    contentDescription = "Save",
                    onClick = { vm.save() }
                )
                Box {
                    GlassIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "More",
                        onClick = { showMenu = true }
                    )
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("New JSON file") },
                            onClick = { showMenu = false; showCreate = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Rename current") },
                            enabled = currentDoc != null,
                            onClick = { showMenu = false; showRename = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy JSON") },
                            onClick = { showMenu = false; clipboard.setText(AnnotatedString(state.text)) }
                        )
                        DropdownMenuItem(
                            text = { Text("Import JSON…") },
                            onClick = {
                                showMenu = false
                                importLauncher.launch(
                                    arrayOf("application/json", "text/plain", "*/*")
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Export JSON…") },
                            onClick = {
                                showMenu = false
                                exportLauncher.launch(state.docName)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Sync from managers") },
                            onClick = { showMenu = false; vm.syncFromManagers() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete current") },
                            enabled = currentDoc != null,
                            onClick = { showMenu = false; confirmDelete = true }
                        )
                    }
                }
            }
        )

        Spacer(Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.docs, key = { it.id }) { doc ->
                EditorChip(
                    label = doc.name,
                    selected = doc.id == state.currentId,
                    onClick = { vm.selectDoc(doc) }
                )
            }
            item {
                EditorChip(label = "+ File", selected = false, onClick = { showCreate = true })
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            ModeChip("Visual", selected = state.visualMode) { vm.toggleMode() }
            Spacer(Modifier.width(8.dp))
            ModeChip("Raw", selected = !state.visualMode) { vm.toggleMode() }
            Spacer(Modifier.weight(1f))
            GlassIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "Search and replace",
                onClick = { showSearch = !showSearch }
            )
            Spacer(Modifier.width(8.dp))
            GlassIconButton(
                icon = Icons.Rounded.Visibility,
                contentDescription = "Preview dialog",
                onClick = { showPreview = true }
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToolAction(Icons.Rounded.Undo, "Undo", enabled = state.canUndo) { vm.undo() }
            ToolAction(Icons.Rounded.Redo, "Redo", enabled = state.canRedo) { vm.redo() }
            ToolAction(Icons.Rounded.FormatAlignLeft, "Format") { vm.format() }
            ToolAction(Icons.Rounded.CheckCircleOutline, "Validate") { vm.validate() }
            ToolAction(Icons.Rounded.ContentCopy, "Copy") {
                clipboard.setText(AnnotatedString(state.text))
            }
            ToolAction(Icons.Rounded.Sync, "Sync") { vm.syncFromManagers() }
        }

        if (showSearch) {
            Spacer(Modifier.height(10.dp))
            GlassSurface(Modifier.fillMaxWidth(), padding = 12.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassField(
                            value = state.search,
                            onValueChange = vm::setSearch,
                            placeholder = "Search",
                            modifier = Modifier.weight(1f)
                        )
                        GlassField(
                            value = state.replace,
                            onValueChange = vm::setReplace,
                            placeholder = "Replace",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EditorChip("Replace next", false) { vm.replaceNext() }
                        EditorChip("Replace all", false) { vm.replaceAll() }
                    }
                }
            }
        }

        state.status?.let { status ->
            Spacer(Modifier.height(8.dp))
            Text(
                status,
                style = MaterialTheme.typography.bodyMedium,
                color = if (statusError) Rose else Cyan,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(10.dp))

        Box(Modifier.weight(1f)) {
            if (state.visualMode) {
                VisualEditor(vm, state.text)
            } else {
                RawJsonEditor(
                    text = state.text,
                    onTextChange = vm::onTextChange,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (state.lastPublishUrl.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    state.lastPublishUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = Cyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                GlassIconButton(
                    icon = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy raw URL",
                    onClick = {
                        clipboard.setText(AnnotatedString(state.lastPublishUrl))
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        if (!state.isValid && !state.publishing) {
            Text(
                "JSON auto-fix chalega (dates quoted). Phir bhi error ho to file as-is publish hogi.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
        }

        com.romio.remotecontrol.ui.components.GlassButton(
            text = "Publish Update",
            onClick = { vm.publish("") },
            loading = state.publishing,
            enabled = !state.publishing,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showCreate) {
        NameDialog(
            title = "New JSON file",
            initial = "config.json",
            confirm = "Create",
            onDismiss = { showCreate = false },
            onConfirm = { name -> vm.createDoc(name); showCreate = false }
        )
    }
    if (showRename) {
        NameDialog(
            title = "Rename file",
            initial = state.docName,
            confirm = "Rename",
            onDismiss = { showRename = false },
            onConfirm = { name -> vm.renameDoc(name); showRename = false }
        )
    }
    if (showPreview) {
        GlassDialog(onDismiss = { showPreview = false }) {
            val dialog = vm.visualDialog()
            Text(
                "Dialog preview",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(12.dp))
            if (dialog == null) {
                Text(
                    "No dialog block in this document",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                DialogPreviewCard(
                    title = dialog.title,
                    message = dialog.message,
                    imageUrl = dialog.image,
                    background = dialog.background,
                    buttons = dialog.buttons.map { it.text }
                )
            }
            Spacer(Modifier.height(16.dp))
            com.romio.remotecontrol.ui.components.GlassButton(
                text = "Close",
                onClick = { showPreview = false },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    if (confirmDelete && currentDoc != null) {
        ConfirmDialog(
            title = "Delete ${currentDoc.name}?",
            message = "The document is removed from this device. Published files on GitHub are untouched.",
            onConfirm = { vm.deleteDoc(currentDoc) },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun EditorChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) Violet.copy(alpha = 0.25f)
                else Color.White.copy(alpha = 0.06f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    EditorChip(label, selected, onClick)
}

@Composable
private fun ToolAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 0.9f else 0.3f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RawJsonEditor(
    text: String,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val scroll = rememberScrollState()
    val lineCount = remember(text) { text.count { it == '\n' } + 1 }

    GlassSurface(modifier = modifier, padding = 12.dp) {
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
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(Violet),
                visualTransformation = JsonHighlightTransformation(dark),
                minLines = lineCount,
                decorationBox = { inner ->
                    Box {
                        if (text.isEmpty()) {
                            Text(
                                "{ }",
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

@Composable
private fun VisualEditor(vm: JsonEditorViewModel, text: String) {
    val dialog = remember(text) { vm.visualDialog() }
    val features = remember(text) { vm.visualFeatures() }
    var newKey by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        if (dialog == null) {
            GlassSurface(Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        "No dialog block",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Add one to configure a remote dialog visually.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    EditorChip("Add dialog block", true) {
                        vm.setDialogBool("enabled", true)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        } else {
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Dialog",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "Enabled",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(8.dp))
                        GlassToggle(
                            checked = dialog.enabled,
                            onCheckedChange = { vm.setDialogBool("enabled", it) }
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Visible",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        GlassToggle(
                            checked = dialog.visible,
                            onCheckedChange = { vm.setDialogBool("visible", it) }
                        )
                    }
                    GlassField(
                        value = dialog.title,
                        onValueChange = { vm.setDialogString("title", it) },
                        label = "Title"
                    )
                    GlassField(
                        value = dialog.message,
                        onValueChange = { vm.setDialogString("message", it) },
                        label = "Message",
                        singleLine = false,
                        minLines = 2
                    )
                    GlassField(
                        value = dialog.image,
                        onValueChange = { vm.setDialogString("image", it) },
                        label = "Image URL",
                        keyboardType = KeyboardType.Uri
                    )
                    GlassField(
                        value = dialog.background,
                        onValueChange = { vm.setDialogString("background", it) },
                        label = "Background"
                    )
                    GlassField(
                        value = dialog.priority.toString(),
                        onValueChange = { vm.setDialogInt("priority", it.toIntOrNull() ?: 0) },
                        label = "Priority",
                        keyboardType = KeyboardType.Number
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Buttons",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    dialog.buttons.forEachIndexed { index, button ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GlassField(
                                    value = button.text,
                                    onValueChange = {
                                        vm.updateButton(index, "text", it)
                                    },
                                    placeholder = "Text",
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                GlassIconButton(
                                    icon = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove",
                                    tint = Rose,
                                    onClick = { vm.removeButton(index) }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassField(
                                    value = button.action,
                                    onValueChange = {
                                        vm.updateButton(index, "action", it)
                                    },
                                    placeholder = "action",
                                    modifier = Modifier.weight(1f)
                                )
                                if (button.action == "open_url") {
                                    GlassField(
                                        value = button.url.orEmpty(),
                                        onValueChange = {
                                            vm.updateButton(index, "url", it)
                                        },
                                        placeholder = "https://…",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    EditorChip("+ Add button", false) { vm.addButton() }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        GlassSurface(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Features",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                features.forEach { (key, value) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            key,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        GlassToggle(
                            checked = value,
                            onCheckedChange = { vm.setFeature(key, it) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassField(
                        value = newKey,
                        onValueChange = { newKey = it },
                        placeholder = "new_flag",
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    EditorChip("Add", false) {
                        if (newKey.isNotBlank()) {
                            vm.setFeature(newKey.trim(), true)
                            newKey = ""
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun NameDialog(
    title: String,
    initial: String,
    confirm: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    GlassDialog(onDismiss = onDismiss) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(12.dp))
        GlassField(
            value = value,
            onValueChange = { value = it },
            label = "File name",
            placeholder = "config.json"
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            com.romio.remotecontrol.ui.components.GlassButton(
                text = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            com.romio.remotecontrol.ui.components.GlassButton(
                text = confirm,
                onClick = { if (value.isNotBlank()) onConfirm(value) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private class JsonHighlightTransformation(private val dark: Boolean) : VisualTransformation {
    private val keyColor = if (dark) Color(0xFF8AB4FF) else Color(0xFF3246C7)
    private val stringColor = if (dark) Color(0xFF9AE6B4) else Color(0xFF1F7A4D)
    private val numberColor = if (dark) Color(0xFFFFC66D) else Color(0xFF9A5B00)
    private val literalColor = if (dark) Color(0xFFFF8FA3) else Color(0xFFB3264A)

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val builder = AnnotatedString.Builder(raw)

        Regex("-?\\b\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?\\b").findAll(raw).forEach { m ->
            builder.addStyle(SpanStyle(color = numberColor), m.range.first, m.range.last + 1)
        }
        Regex("\\b(true|false|null)\\b").findAll(raw).forEach { m ->
            builder.addStyle(SpanStyle(color = literalColor), m.range.first, m.range.last + 1)
        }
        Regex("\"(?:\\\\.|[^\"\\\\])*\"").findAll(raw).forEach { m ->
            val after = raw.substring(m.range.last + 1).trimStart()
            val isKey = after.startsWith(":")
            builder.addStyle(
                SpanStyle(color = if (isKey) keyColor else stringColor),
                m.range.first,
                m.range.last + 1
            )
        }

        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}

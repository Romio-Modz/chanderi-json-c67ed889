// language: Kotlin, file: ui/screens/RawUrlManagerScreen.kt, target: Jetpack Compose
package com.romio.remotecontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiTethering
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.romio.remotecontrol.AppViewModelFactory
import com.romio.remotecontrol.data.local.SavedUrlEntity
import com.romio.remotecontrol.ui.components.ConfirmDialog
import com.romio.remotecontrol.ui.components.GlassButton
import com.romio.remotecontrol.ui.components.GlassDialog
import com.romio.remotecontrol.ui.components.GlassField
import com.romio.remotecontrol.ui.components.GlassIconButton
import com.romio.remotecontrol.ui.components.GlassSurface
import com.romio.remotecontrol.ui.components.PremiumLoader
import com.romio.remotecontrol.ui.components.ScreenHeader
import com.romio.remotecontrol.ui.components.SectionHeader
import com.romio.remotecontrol.ui.theme.Cyan
import com.romio.remotecontrol.ui.theme.Rose
import com.romio.remotecontrol.ui.theme.Violet
import com.romio.remotecontrol.vm.UrlViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RawUrlManagerScreen(
    factory: AppViewModelFactory,
    onBack: () -> Unit
) {
    val vm: UrlViewModel = viewModel(factory = factory)
    val urls by vm.urls.collectAsState()
    val ui by vm.ui.collectAsState()
    val clipboard = LocalClipboardManager.current

    var name by remember { mutableStateOf("") }
    var project by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<SavedUrlEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<SavedUrlEntity?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        ScreenHeader(
            title = "Raw URL Manager",
            subtitle = "${urls.size} saved endpoint(s)",
            onBack = onBack
        )

        Spacer(Modifier.height(18.dp))

        GlassSurface(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Add Raw URL",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                GlassField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Name",
                    placeholder = "Production config"
                )
                GlassField(
                    value = project,
                    onValueChange = { project = it },
                    label = "Project",
                    placeholder = "romio-config"
                )
                GlassField(
                    value = url,
                    onValueChange = { url = it },
                    label = "HTTPS Raw URL",
                    placeholder = "https://raw.githubusercontent.com/…",
                    keyboardType = KeyboardType.Uri
                )
                GlassButton(
                    text = "Save URL",
                    onClick = {
                        vm.add(name, project, url)
                        if (url.trim().startsWith("https://")) {
                            name = ""
                            project = ""
                            url = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        ui.message?.let { message ->
            Spacer(Modifier.height(10.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (message.contains("fail", true) || message.contains("only", true)) Rose else Cyan
            )
        }

        Spacer(Modifier.height(18.dp))
        SectionHeader(title = "Saved endpoints")
        Spacer(Modifier.height(10.dp))

        urls.forEach { row ->
            GlassSurface(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                padding = 16.dp
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Link,
                            contentDescription = null,
                            tint = Violet,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                row.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                row.project,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (ui.busyUrl == row.id) {
                            PremiumLoader(modifier = Modifier.height(22.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        row.url,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Cyan,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Last sync: " + (
                            row.lastSync?.let {
                                SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault())
                                    .format(Date(it))
                            } ?: "never"
                            ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniButton("Test", modifier = Modifier.weight(1f)) { vm.test(row) }
                        MiniButton("Fetch", modifier = Modifier.weight(1f)) { vm.fetch(row) }
                        GlassIconButton(
                            Icons.Rounded.ContentCopy,
                            "Copy URL",
                            onClick = { clipboard.setText(AnnotatedString(row.url)) }
                        )
                        GlassIconButton(
                            Icons.Rounded.Edit,
                            "Edit",
                            onClick = { editing = row }
                        )
                        GlassIconButton(
                            Icons.Rounded.DeleteOutline,
                            "Delete",
                            tint = Rose,
                            onClick = { pendingDelete = row }
                        )
                    }
                }
            }
        }

        if (urls.isEmpty()) {
            Text(
                "No endpoints saved. URLs published from the JSON editor appear here automatically.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(60.dp))
    }

    editing?.let { row ->
        var editName by remember(row) { mutableStateOf(row.name) }
        var editProject by remember(row) { mutableStateOf(row.project) }
        var editUrl by remember(row) { mutableStateOf(row.url) }
        GlassDialog(onDismiss = { editing = null }) {
            Text(
                "Edit endpoint",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(12.dp))
            GlassField(editName, { editName = it }, label = "Name")
            Spacer(Modifier.height(8.dp))
            GlassField(editProject, { editProject = it }, label = "Project")
            Spacer(Modifier.height(8.dp))
            GlassField(
                editUrl,
                { editUrl = it },
                label = "HTTPS Raw URL",
                keyboardType = KeyboardType.Uri
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton("Cancel", { editing = null }, modifier = Modifier.weight(1f))
                GlassButton(
                    "Save",
                    {
                        if (editUrl.startsWith("https://")) {
                            vm.edit(
                                row.copy(
                                    name = editName,
                                    project = editProject,
                                    url = editUrl
                                )
                            )
                            editing = null
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    pendingDelete?.let { row ->
        ConfirmDialog(
            title = "Delete endpoint?",
            message = "\"${row.name}\" will be removed from local storage.",
            onConfirm = { vm.delete(row) },
            onDismiss = { pendingDelete = null }
        )
    }

    ui.fetchedJson?.let { json ->
        GlassDialog(onDismiss = { vm.clearFetched() }) {
            Text(
                "Fetched JSON",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.25f))
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    json,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(
                    "Copy",
                    {
                        clipboard.setText(AnnotatedString(json))
                        vm.clearFetched()
                    },
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    "Close",
                    { vm.clearFetched() },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

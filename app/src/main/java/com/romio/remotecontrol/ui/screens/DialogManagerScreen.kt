// language: Kotlin, file: ui/screens/DialogManagerScreen.kt, target: Jetpack Compose
package com.romio.remotecontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.romio.remotecontrol.AppViewModelFactory
import com.romio.remotecontrol.data.local.DialogEntity
import com.romio.remotecontrol.ui.components.ConfirmDialog
import com.romio.remotecontrol.ui.components.EmptyState
import com.romio.remotecontrol.ui.components.GlassIconButton
import com.romio.remotecontrol.ui.components.GlassSurface
import com.romio.remotecontrol.ui.components.GlassToggle
import com.romio.remotecontrol.ui.components.ScreenHeader
import com.romio.remotecontrol.ui.components.StatusPill
import com.romio.remotecontrol.ui.theme.Rose
import com.romio.remotecontrol.ui.theme.Violet
import com.romio.remotecontrol.vm.DialogViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DialogManagerScreen(
    factory: AppViewModelFactory,
    onBack: () -> Unit,
    onEdit: (String?) -> Unit
) {
    val vm: DialogViewModel = viewModel(factory = factory)
    val dialogs by vm.dialogs.collectAsState()
    var pendingDelete by remember { mutableStateOf<DialogEntity?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        ScreenHeader(
            title = "Dialog Manager",
            subtitle = "${dialogs.size} dialog(s) in the stack",
            onBack = onBack,
            actions = {
                GlassIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "New dialog",
                    onClick = { onEdit(null) }
                )
            }
        )
        Spacer(Modifier.height(18.dp))

        if (dialogs.isEmpty()) {
            EmptyState(
                title = "No dialogs yet",
                message = "Create a dialog, configure its buttons, then publish from the JSON editor."
            ) {
                androidx.compose.material3.Text(
                    "Tap + above to begin",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(dialogs, key = { it.id }) { dialog ->
                    DialogCard(
                        dialog = dialog,
                        onEdit = { onEdit(dialog.id) },
                        onDelete = { pendingDelete = dialog },
                        onToggleEnabled = { vm.toggleEnabled(dialog, it) },
                        onToggleVisible = { vm.toggleVisible(dialog, it) },
                        onDuplicate = { vm.duplicate(dialog) }
                    )
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }

    pendingDelete?.let { dialog ->
        ConfirmDialog(
            title = "Delete dialog?",
            message = "\"${dialog.title}\" will be removed from the configuration. This cannot be undone.",
            onConfirm = { vm.delete(dialog) },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun DialogCard(
    dialog: DialogEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleVisible: (Boolean) -> Unit,
    onDuplicate: () -> Unit
) {
    GlassSurface(Modifier.fillMaxWidth(), padding = 18.dp, glow = dialog.enabled) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        dialog.title.ifBlank { "Untitled dialog" },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        dialog.message.ifBlank { "No message" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    text = if (dialog.enabled) "Live" else "Off",
                    ok = dialog.enabled
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MiniMeta("Priority ${dialog.priority}")
                MiniMeta(
                    if (dialog.expiresAt == null) "Never expires"
                    else "Expires " + SimpleDateFormat("dd MMM", Locale.getDefault())
                        .format(Date(dialog.expiresAt))
                )
                if (!dialog.visible) MiniMeta("Hidden")
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Enabled",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.size(8.dp))
                GlassToggle(checked = dialog.enabled, onCheckedChange = onToggleEnabled)
                Spacer(Modifier.weight(1f))
                Text(
                    "Visible",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.size(8.dp))
                GlassToggle(checked = dialog.visible, onCheckedChange = onToggleVisible)
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniButton("Edit", accent = true, modifier = Modifier.weight(1f), onClick = onEdit)
                MiniButton("Duplicate", modifier = Modifier.weight(1f), onClick = onDuplicate)
                MiniButton(
                    "Delete",
                    danger = true,
                    modifier = Modifier.weight(1f),
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
private fun MiniMeta(text: String) {
    Box(
        Modifier
            .padding(end = 6.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun MiniButton(
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    val bg = when {
        danger -> Rose.copy(alpha = 0.14f)
        accent -> Violet.copy(alpha = 0.20f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
    }
    val borderColor = when {
        danger -> Rose.copy(alpha = 0.45f)
        accent -> Violet.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
    }
    Box(
        modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (danger) Rose else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

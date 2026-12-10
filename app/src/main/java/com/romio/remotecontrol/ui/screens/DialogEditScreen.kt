// language: Kotlin, file: ui/screens/DialogEditScreen.kt, target: Jetpack Compose
package com.romio.remotecontrol.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.romio.remotecontrol.AppViewModelFactory
import com.romio.remotecontrol.ui.components.GlassButton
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
import com.romio.remotecontrol.vm.DialogEditViewModel

@Composable
fun DialogEditScreen(
    factory: AppViewModelFactory,
    dialogId: String?,
    onDone: () -> Unit
) {
    val vm: DialogEditViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsState()

    LaunchedEffect(dialogId) { vm.load(dialogId) }

    if (!state.loaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PremiumLoader()
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        ScreenHeader(
            title = if (dialogId == null) "New Dialog" else "Edit Dialog",
            subtitle = "Changes go live on the next publish",
            onBack = onDone,
            actions = {
                GlassIconButton(
                    icon = Icons.Rounded.Check,
                    contentDescription = "Save dialog",
                    onClick = { vm.save(onDone) }
                )
            }
        )

        Spacer(Modifier.height(18.dp))

        SectionHeader(title = "Content")
        Spacer(Modifier.height(10.dp))
        GlassSurface(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassField(
                    value = state.title,
                    onValueChange = { v -> vm.update { it.copy(title = v) } },
                    label = "Title",
                    placeholder = "ROMIO MODZ"
                )
                GlassField(
                    value = state.message,
                    onValueChange = { v -> vm.update { it.copy(message = v) } },
                    label = "Message",
                    placeholder = "New update available!",
                    singleLine = false,
                    minLines = 3
                )
                GlassField(
                    value = state.imageUrl,
                    onValueChange = { v -> vm.update { it.copy(imageUrl = v) } },
                    label = "Image URL",
                    placeholder = "https://…",
                    keyboardType = KeyboardType.Uri
                )
                GlassField(
                    value = state.background,
                    onValueChange = { v -> vm.update { it.copy(background = v) } },
                    label = "Background (color or image URL)",
                    placeholder = "#0B0D16 or https://…"
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionHeader(title = "Behavior")
        Spacer(Modifier.height(10.dp))
        GlassSurface(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Enabled",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    GlassToggle(
                        checked = state.enabled,
                        onCheckedChange = { v -> vm.update { it.copy(enabled = v) } }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Visible",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    GlassToggle(
                        checked = state.visible,
                        onCheckedChange = { v -> vm.update { it.copy(visible = v) } }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassField(
                        value = state.priority.toString(),
                        onValueChange = { v ->
                            vm.update { it.copy(priority = v.toIntOrNull() ?: 0) }
                        },
                        label = "Priority",
                        placeholder = "0",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                    GlassField(
                        value = state.expiresInDays.toString(),
                        onValueChange = { v ->
                            vm.update { it.copy(expiresInDays = v.toIntOrNull() ?: 0) }
                        },
                        label = "Expires in days",
                        placeholder = "0 = never",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionHeader(
            title = "Buttons",
            subtitle = "action: dismiss · open_url · copy"
        )
        Spacer(Modifier.height(10.dp))

        state.buttons.forEachIndexed { index, button ->
            GlassSurface(Modifier.fillMaxWidth(), padding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Button ${index + 1}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (state.buttons.size > 1) {
                            GlassIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove button",
                                tint = Rose,
                                onClick = { vm.removeButton(index) }
                            )
                        }
                    }
                    GlassField(
                        value = button.text,
                        onValueChange = { v -> vm.updateButton(index) { it.copy(text = v) } },
                        label = "Text",
                        placeholder = "UPDATE"
                    )
                    GlassField(
                        value = button.action,
                        onValueChange = { v -> vm.updateButton(index) { it.copy(action = v) } },
                        label = "Action",
                        placeholder = "dismiss"
                    )
                    if (button.action == "open_url") {
                        GlassField(
                            value = button.url.orEmpty(),
                            onValueChange = { v -> vm.updateButton(index) { it.copy(url = v) } },
                            label = "URL",
                            placeholder = "https://…",
                            keyboardType = KeyboardType.Uri
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        TextButton(onClick = { vm.addButton() }) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = Cyan)
            Spacer(Modifier.size(6.dp))
            Text("Add button", color = Cyan)
        }

        Spacer(Modifier.height(18.dp))
        SectionHeader(title = "Preview")
        Spacer(Modifier.height(10.dp))
        DialogPreviewCard(
            title = state.title,
            message = state.message,
            imageUrl = state.imageUrl,
            background = state.background,
            buttons = state.buttons.map { it.text }
        )

        if (state.error != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                state.error!!,
                style = MaterialTheme.typography.bodyMedium,
                color = Rose
            )
        }

        Spacer(Modifier.height(22.dp))
        GlassButton(
            text = "Save dialog",
            onClick = { vm.save(onDone) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
fun DialogPreviewCard(
    title: String,
    message: String,
    imageUrl: String,
    background: String,
    buttons: List<String>
) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Violet.copy(alpha = 0.28f), Color(0xFF0B0D16), Cyan.copy(alpha = 0.16f))
                )
            )
            .padding(20.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (imageUrl.isNotBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = "Dialog image preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Spacer(Modifier.height(14.dp))
            }
            Text(
                title.ifBlank { "Dialog title" },
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Spacer(Modifier.height(6.dp))
            Text(
                message.ifBlank { "Dialog message preview" },
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.82f)
            )
            Spacer(Modifier.height(18.dp))
            buttons.forEach { label ->
                val fill = if (label.uppercase() == "CLOSE") {
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.08f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    )
                } else {
                    Brush.linearGradient(listOf(Violet, Cyan))
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(fill)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label.ifBlank { "BUTTON" },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}

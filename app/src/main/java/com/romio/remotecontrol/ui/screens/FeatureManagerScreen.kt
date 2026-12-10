// language: Kotlin, file: ui/screens/FeatureManagerScreen.kt, target: Jetpack Compose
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.romio.remotecontrol.AppViewModelFactory
import com.romio.remotecontrol.data.model.DefaultFeatures
import com.romio.remotecontrol.ui.components.GlassField
import com.romio.remotecontrol.ui.components.GlassIconButton
import com.romio.remotecontrol.ui.components.GlassSurface
import com.romio.remotecontrol.ui.components.GlassToggle
import com.romio.remotecontrol.ui.components.ScreenHeader
import com.romio.remotecontrol.ui.components.SectionHeader
import com.romio.remotecontrol.ui.theme.Cyan
import com.romio.remotecontrol.ui.theme.Rose
import com.romio.remotecontrol.ui.theme.Violet
import com.romio.remotecontrol.vm.FeatureViewModel

@Composable
fun FeatureManagerScreen(
    factory: AppViewModelFactory,
    onBack: () -> Unit
) {
    val vm: FeatureViewModel = viewModel(factory = factory)
    val features by vm.features.collectAsState()
    var newKey by remember { mutableStateOf("") }
    var newLabel by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        ScreenHeader(
            title = "Key & Feature Manager",
            subtitle = "${features.count { it.enabled }} of ${features.size} flags active",
            onBack = onBack
        )

        Spacer(Modifier.height(18.dp))
        SectionHeader(title = "Remote flags", subtitle = "Published under features{}")
        Spacer(Modifier.height(12.dp))

        features.forEach { feature ->
            GlassSurface(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                padding = 16.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (feature.enabled) Cyan
                                else Color.White.copy(alpha = 0.18f)
                            )
                    )
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            feature.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            feature.key,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    GlassToggle(
                        checked = feature.enabled,
                        onCheckedChange = { vm.toggle(feature, it) }
                    )
                }
                if (feature.key !in DefaultFeatures.entries.map { it.first }) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        GlassIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove flag",
                            tint = Rose,
                            onClick = { vm.remove(feature.key) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SectionHeader(title = "Add custom flag")
        Spacer(Modifier.height(10.dp))
        GlassSurface(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassField(
                    value = newKey,
                    onValueChange = { newKey = it },
                    label = "Key",
                    placeholder = "module_three"
                )
                GlassField(
                    value = newLabel,
                    onValueChange = { newLabel = it },
                    label = "Label",
                    placeholder = "Module Three"
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Violet.copy(alpha = 0.2f))
                        .clickable {
                            vm.add(newKey, newLabel, enabled = true)
                            newKey = ""
                            newLabel = ""
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Cyan)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            "Add flag",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "Maintenance mode disables client features at fetch time. Keys are configuration flags only — no input interception, no hidden collection.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(60.dp))
    }
}

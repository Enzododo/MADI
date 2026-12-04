@file:OptIn(ExperimentalMaterial3Api::class)

package com.noteflow.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(dark: Boolean, onSetDark: (Boolean) -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Settings") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } })
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            Text("Appearance", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(16.dp))
            listOf("Light" to false, "Dark" to true).forEach { (label, value) ->
                Row(Modifier.fillMaxWidth().clickable { onSetDark(value) }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = dark == value, onClick = { onSetDark(value) })
                    Text(label)
                }
            }
        }
    }
}

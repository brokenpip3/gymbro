package com.brokenpip3.gymbro.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
internal fun DefinitionRowMenu(
    name: String,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    exportEnabled: Boolean,
    exportUnavailableMessage: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(imageVector = GymbroIcons.More, contentDescription = "Actions for $name")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(text = "Edit") },
                onClick = {
                    expanded = false
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = {
                    Column {
                        Text(text = "Export as JSON")
                        exportUnavailableMessage?.let { Text(text = it, style = MaterialTheme.typography.bodySmall) }
                    }
                },
                enabled = exportEnabled,
                onClick = {
                    expanded = false
                    onExport()
                },
            )
            DropdownMenuItem(
                text = { Text(text = "Delete") },
                onClick = {
                    expanded = false
                    onDelete()
                },
            )
        }
    }
}

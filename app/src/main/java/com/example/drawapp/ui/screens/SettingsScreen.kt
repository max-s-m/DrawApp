package com.example.drawapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.drawapp.model.Brush
import com.example.drawapp.model.UserSettings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.example.drawapp.model.BrushType
import androidx.compose.ui.text.style.TextAlign

@Composable
fun SettingsScreen(
    currentSettings: UserSettings,
    availableBrushes: List<Brush>,
    onResetDefaults: () -> UserSettings,
    onSave: (UserSettings) -> Unit,
    onCancel: () -> Unit
) {
    var isDarkTheme by remember(currentSettings) { mutableStateOf(currentSettings.isDarkTheme) }
    var defaultBrushId by remember(currentSettings) { mutableStateOf(currentSettings.defaultBrushId) }
    var autoSaveMin by remember(currentSettings) { mutableIntStateOf(currentSettings.autoSaveIntervalMin) }

    var brushMenuExpanded by remember { mutableStateOf(false) }
    var intervalMenuExpanded by remember { mutableStateOf(false) }

    val intervalOptions = listOf(0 to "Вимкнено", 1 to "1 хв", 3 to "3 хв", 5 to "5 хв", 10 to "10 хв")
    val selectedBrushName = availableBrushes.find { it.id == defaultBrushId }?.name ?: "Олівець"
    val selectedIntervalName = intervalOptions.find { it.first == autoSaveMin }?.second ?: "$autoSaveMin хв"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Налаштування",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(32.dp))

        // Перемикач: Світла тема | Темна тема
        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { isDarkTheme = false },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (!isDarkTheme) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text("Світла тема")
            }
            OutlinedButton(
                onClick = { isDarkTheme = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isDarkTheme) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text("Темна тема")
            }
        }

        Spacer(Modifier.height(28.dp))

        // Пензель за замовчуванням
        // Допоміжна функція для вибору іконки за типом пензля
        fun iconForBrush(type: BrushType?) = when (type) {
            BrushType.PENCIL -> Icons.Default.Edit
            BrushType.MARKER -> Icons.Default.Brush
            BrushType.AIRBRUSH -> Icons.Default.BlurOn
            BrushType.TEXTURED -> Icons.Default.Gesture
            BrushType.SPRAY -> Icons.Default.Grain
            else -> Icons.Default.Brush
        }

        // Пензель за замовчуванням
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Пензель за\nзамовчуванням",
                style = MaterialTheme.typography.bodyLarge
            )
            Box {
                val selectedBrushType = availableBrushes.find { it.id == defaultBrushId }?.type
                IconButton(onClick = { brushMenuExpanded = true }) {
                    Icon(iconForBrush(selectedBrushType), contentDescription = selectedBrushName)
                }
                DropdownMenu(
                    expanded = brushMenuExpanded,
                    onDismissRequest = { brushMenuExpanded = false }
                ) {
                    availableBrushes.filter { it.isUnlocked }.forEach { brush ->
                        DropdownMenuItem(
                            text = { Text(brush.name) },
                            leadingIcon = {
                                Icon(iconForBrush(brush.type), contentDescription = null)
                            },
                            onClick = {
                                defaultBrushId = brush.id
                                brushMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Інтервал автозбереження
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Інтервал\nавтозбереження",
                style = MaterialTheme.typography.bodyLarge
            )
            Box {
                OutlinedButton(onClick = { intervalMenuExpanded = true }) {
                    Text(selectedIntervalName)
                }
                DropdownMenu(
                    expanded = intervalMenuExpanded,
                    onDismissRequest = { intervalMenuExpanded = false }
                ) {
                    intervalOptions.forEach { (minutes, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                autoSaveMin = minutes
                                intervalMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(36.dp))

        // Скинути за замовчуванням
        OutlinedButton(
            onClick = {
                val def = onResetDefaults()
                isDarkTheme = def.isDarkTheme
                defaultBrushId = def.defaultBrushId
                autoSaveMin = def.autoSaveIntervalMin
            },
            modifier = Modifier.fillMaxWidth(0.8f)
        ) {
            Text(
                text = "Скинути за замовчуванням",
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.weight(1f))

        // Скасувати | Зберегти
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("Скасувати")
            }
            Spacer(Modifier.padding(horizontal = 12.dp))
            Button(
                onClick = {
                    onSave(
                        currentSettings.copy(
                            isDarkTheme = isDarkTheme,
                            defaultBrushId = defaultBrushId,
                            autoSaveIntervalMin = autoSaveMin
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Зберегти")
            }
        }
    }
}
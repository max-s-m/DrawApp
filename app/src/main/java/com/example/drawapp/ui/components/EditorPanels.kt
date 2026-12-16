package com.example.drawapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.drawapp.model.BackgroundTemplate
import com.example.drawapp.model.Brush
import com.example.drawapp.model.Layer
import com.example.drawapp.model.RemotePalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrushesBottomSheet(
    brushes: List<Brush>,
    selectedBrush: Brush,
    brushSize: Float,
    brushAlpha: Float,
    onSelectBrush: (Brush) -> Unit,
    onSizeChange: (Float) -> Unit,
    onAlphaChange: (Float) -> Unit,
    onOpenApiCatalog: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Вибір пензля", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = {
                    onDismiss()
                    onOpenApiCatalog()
                }) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Більше (API)")
                }
            }
            Spacer(Modifier.height(12.dp))

            brushes.forEach { brush ->
                val isSelected = brush.id == selectedBrush.id
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable(enabled = brush.isUnlocked) {
                            onSelectBrush(brush)
                        },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(brush.name, fontWeight = FontWeight.Medium)
                            Text("Тип: ${brush.type.displayName}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (!brush.isUnlocked) {
                            Text("Не завантажено (API)", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        } else if (isSelected) {
                            Text("Обрано", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Розмір: ${brushSize.toInt()} px")
            Slider(value = brushSize, onValueChange = onSizeChange, valueRange = 2f..100f)

            Text("Прозорість: ${(brushAlpha * 100).toInt()}%")
            Slider(value = brushAlpha, onValueChange = onAlphaChange, valueRange = 0.05f..1f)

            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ColorPickerBottomSheet(
    selectedColor: Int,
    recentColors: List<Int>,
    apiPalettes: List<RemotePalette>,
    isLoadingApi: Boolean,
    onSelectColor: (Int) -> Unit,
    onFetchPaletteFromApi: () -> Unit,
    onDismiss: () -> Unit
) {
    var r by remember(selectedColor) { mutableIntStateOf(android.graphics.Color.red(selectedColor)) }
    var g by remember(selectedColor) { mutableIntStateOf(android.graphics.Color.green(selectedColor)) }
    var b by remember(selectedColor) { mutableIntStateOf(android.graphics.Color.blue(selectedColor)) }
    val previewColor = android.graphics.Color.rgb(r, g, b)

    val basicPalette = listOf(
        android.graphics.Color.BLACK, android.graphics.Color.DKGRAY,
        android.graphics.Color.GRAY, android.graphics.Color.WHITE,
        android.graphics.Color.RED, android.graphics.Color.parseColor("#F97316"),
        android.graphics.Color.YELLOW, android.graphics.Color.GREEN,
        android.graphics.Color.CYAN, android.graphics.Color.BLUE,
        android.graphics.Color.MAGENTA, android.graphics.Color.parseColor("#7C3AED")
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Палітра кольорів", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color(previewColor), CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
            }

            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (basicPalette + recentColors).distinct().forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(Color(c), CircleShape)
                            .border(
                                width = if (c == previewColor) 3.dp else 1.dp,
                                color = if (c == previewColor) MaterialTheme.colorScheme.primary else Color.Gray,
                                shape = CircleShape
                            )
                            .clickable {
                                r = android.graphics.Color.red(c)
                                g = android.graphics.Color.green(c)
                                b = android.graphics.Color.blue(c)
                                onSelectColor(c)
                            }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("R: $r")
            Slider(value = r.toFloat(), onValueChange = { r = it.toInt(); onSelectColor(android.graphics.Color.rgb(r, g, b)) }, valueRange = 0f..255f)
            Text("G: $g")
            Slider(value = g.toFloat(), onValueChange = { g = it.toInt(); onSelectColor(android.graphics.Color.rgb(r, g, b)) }, valueRange = 0f..255f)
            Text("B: $b")
            Slider(value = b.toFloat(), onValueChange = { b = it.toInt(); onSelectColor(android.graphics.Color.rgb(r, g, b)) }, valueRange = 0f..255f)

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Палітри з API", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = onFetchPaletteFromApi, enabled = !isLoadingApi) {
                    if (isLoadingApi) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Отримати з API")
                }
            }

            apiPalettes.take(2).forEach { palette ->
                Spacer(Modifier.height(6.dp))
                Text(palette.name, style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    palette.colors.forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(Color(c), RoundedCornerShape(6.dp))
                                .border(1.dp, Color.Gray, RoundedCornerShape(6.dp))
                                .clickable {
                                    r = android.graphics.Color.red(c)
                                    g = android.graphics.Color.green(c)
                                    b = android.graphics.Color.blue(c)
                                    onSelectColor(c)
                                }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayersBottomSheet(
    layers: List<Layer>,
    activeLayerId: String?,
    onSelectLayer: (String) -> Unit,
    onAddLayer: () -> Unit,
    onImportImageAsLayer: () -> Unit,
    onToggleVisibility: (String) -> Unit,
    onOpacityChange: (String, Float) -> Unit,
    onMoveLayer: (String, Boolean) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onMergeLayers: () -> Unit,
    onDismiss: () -> Unit
) {
    val sortedLayers = remember(layers) { layers.sortedByDescending { it.orderIndex } }
    val activeLayer = sortedLayers.find { it.id == activeLayerId }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Керування шарами", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onImportImageAsLayer) {
                        Icon(Icons.Default.Image, contentDescription = "Фото")
                    }
                    IconButton(onClick = onAddLayer) {
                        Icon(Icons.Default.Add, contentDescription = "Шар")
                    }
                }
            }

            if (activeLayer != null) {
                Spacer(Modifier.height(8.dp))
                Text("Прозорість (${activeLayer.name}): ${(activeLayer.opacity * 100).toInt()}%")
                Slider(
                    value = activeLayer.opacity,
                    onValueChange = { onOpacityChange(activeLayer.id, it) },
                    valueRange = 0f..1f
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(sortedLayers, key = { it.id }) { layer ->
                    val isActive = layer.id == activeLayerId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectLayer(layer.id) },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            width = if (isActive) 2.dp else 1.dp,
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggleVisibility(layer.id) }) {
                                Icon(
                                    imageVector = if (layer.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Видимість"
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(layer.name, fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal)
                                Text("Штрихів: ${layer.strokes.size}", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { onMoveLayer(layer.id, true) }) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Вгору")
                            }
                            IconButton(onClick = { onMoveLayer(layer.id, false) }) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Вниз")
                            }
                            IconButton(onClick = { onDeleteLayer(layer.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Видалити", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            if (layers.size > 1) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onMergeLayers,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Об'єднати всі шари")
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundBottomSheet(
    templates: List<BackgroundTemplate>,
    currentColor: Int,
    onSelectSolidColor: (Int) -> Unit,
    onSelectTemplate: (BackgroundTemplate) -> Unit,
    onOpenApiCatalog: () -> Unit,
    onDismiss: () -> Unit
) {
    val quickColors = listOf(
        Color.White.toArgb(),
        Color(0xFF1E1E24).toArgb(),
        Color(0xFFFEF3C7).toArgb(),
        Color(0xFFDBEAFE).toArgb(),
        Color(0xFFDCFCE7).toArgb(),
        Color(0xFFFCE7F3).toArgb()
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Фон полотна", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = {
                    onDismiss()
                    onOpenApiCatalog()
                }) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Фони (API)")
                }
            }

            Spacer(Modifier.height(10.dp))
            Text("Суцільний колір фону:", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                quickColors.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(c), RoundedCornerShape(6.dp))
                            .border(
                                width = if (c == currentColor) 3.dp else 1.dp,
                                color = if (c == currentColor) MaterialTheme.colorScheme.primary else Color.Gray,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { onSelectSolidColor(c) }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Шаблони фону:", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))

            templates.forEach { tpl ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable(enabled = tpl.isUnlocked) { onSelectTemplate(tpl) },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${tpl.name} (${tpl.style.displayName})")
                        if (!tpl.isUnlocked) {
                            Text("Потрібно завантажити з API", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun RemoteAssetsDialog(
    brushes: List<Brush>,
    backgrounds: List<BackgroundTemplate>,
    isLoading: Boolean,
    onUnlockAsset: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Каталог ресурсів (API)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Пензлі") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Фони") })
                }

                Spacer(Modifier.height(12.dp))

                if (isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (selectedTab == 0) {
                    brushes.filter { it.isPremium }.forEach { brush ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(brush.name, fontWeight = FontWeight.Medium)
                                Text(brush.type.displayName, style = MaterialTheme.typography.bodySmall)
                            }
                            if (brush.isUnlocked) {
                                Text("Завантажено", color = MaterialTheme.colorScheme.primary)
                            } else {
                                Button(onClick = { onUnlockAsset(brush.id) }) {
                                    Text("Завантажити")
                                }
                            }
                        }
                    }
                } else {
                    backgrounds.filter { it.isPremium }.forEach { bg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bg.name, fontWeight = FontWeight.Medium)
                                Text(bg.style.displayName, style = MaterialTheme.typography.bodySmall)
                            }
                            if (bg.isUnlocked) {
                                Text("Завантажено", color = MaterialTheme.colorScheme.primary)
                            } else {
                                Button(onClick = { onUnlockAsset(bg.id) }) {
                                    Text("Завантажити")
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("❌")
                }
            }
        }
    }
}

@Composable
fun ExportArtworkDialog(
    defaultTitle: String,
    onExport: (fileName: String, isPng: Boolean) -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    var fileName by remember { mutableStateOf(defaultTitle) }
    var isPng by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(12.dp), tonalElevation = 6.dp) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Експорт зображення", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("Ім'я файлу") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
                Text("Формат:", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = isPng, onClick = { isPng = true })
                    Text("PNG", modifier = Modifier.clickable { isPng = true })
                    Spacer(Modifier.width(16.dp))
                    RadioButton(selected = !isPng, onClick = { isPng = false })
                    Text("JPG", modifier = Modifier.clickable { isPng = false })
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        onExport(fileName, isPng)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Зберегти на пристрій")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        onShare()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Поділитися")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Скасувати")
                }
            }
        }
    }
}
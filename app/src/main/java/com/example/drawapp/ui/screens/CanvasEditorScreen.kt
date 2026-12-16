package com.example.drawapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.drawapp.model.Artwork
import com.example.drawapp.model.BackgroundTemplate
import com.example.drawapp.model.Brush
import com.example.drawapp.model.BrushType
import com.example.drawapp.model.RemotePalette
import com.example.drawapp.model.Stroke
import com.example.drawapp.model.StrokePoint
import com.example.drawapp.ui.components.BackgroundBottomSheet
import com.example.drawapp.ui.components.BrushesBottomSheet
import com.example.drawapp.ui.components.ColorPickerBottomSheet
import com.example.drawapp.ui.components.ExportArtworkDialog
import com.example.drawapp.ui.components.LayersBottomSheet
import com.example.drawapp.ui.components.RemoteAssetsDialog
import com.example.drawapp.utils.ArtworkRenderer
import kotlin.math.min
import androidx.compose.foundation.clickable
import androidx.compose.runtime.mutableFloatStateOf

private enum class InlineSliderMode { NONE, SIZE, ALPHA }

@Composable
fun CanvasEditorScreen(
    artwork: Artwork,
    activeLayerId: String?,
    brushes: List<Brush>,
    backgrounds: List<BackgroundTemplate>,
    selectedBrush: Brush,
    selectedColor: Int,
    brushSize: Float,
    brushAlpha: Float,
    isEraserMode: Boolean,
    recentColors: List<Int>,
    apiPalettes: List<RemotePalette>,
    isLoadingApi: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onBackToGallery: () -> Unit,
    onOpenSettings: () -> Unit,
    onImportLayerImage: () -> Unit,
    onExport: (String, Boolean) -> Unit,
    onShare: () -> Unit,
    onStrokeCompleted: (List<StrokePoint>) -> Unit,
    onSelectBrush: (Brush) -> Unit,
    onToggleEraser: (Boolean?) -> Unit,
    onSelectColor: (Int) -> Unit,
    onSizeChange: (Float) -> Unit,
    onAlphaChange: (Float) -> Unit,
    onSelectLayer: (String) -> Unit,
    onAddLayer: () -> Unit,
    onToggleLayerVisibility: (String) -> Unit,
    onLayerOpacityChange: (String, Float) -> Unit,
    onMoveLayer: (String, Boolean) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onMergeLayers: () -> Unit,
    onBackgroundColorChange: (Int) -> Unit,
    onApplyBackgroundTemplate: (BackgroundTemplate) -> Unit,
    onUnlockApiAsset: (String) -> Unit,
    onFetchPaletteFromApi: () -> Unit
) {
    var showProjectMenu by remember { mutableStateOf(false) }
    var showBrushesSheet by remember { mutableStateOf(false) }
    var showColorSheet by remember { mutableStateOf(false) }
    var showLayersSheet by remember { mutableStateOf(false) }
    var showBackgroundSheet by remember { mutableStateOf(false) }
    var showApiDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var inlineSlider by remember { mutableStateOf(InlineSliderMode.NONE) }

    Column(modifier = Modifier.fillMaxSize()) {
        // 1. Верхня панель: Undo/Redo | Зберегти | Меню проєкту ... Назад (галерея)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onUndo, enabled = canUndo) {
                    Icon(Icons.Default.Undo, contentDescription = "Undo")
                }
                IconButton(onClick = onRedo, enabled = canRedo) {
                    Icon(Icons.Default.Redo, contentDescription = "Redo")
                }
                IconButton(onClick = onSave) {
                    Icon(Icons.Default.Save, contentDescription = "Зберегти")
                }

                Box {
                    IconButton(onClick = { showProjectMenu = true }) {
                        Icon(Icons.Default.Menu, contentDescription = "Проєкт")
                    }
                    DropdownMenu(
                        expanded = showProjectMenu,
                        onDismissRequest = { showProjectMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Зберегти роботу") },
                            onClick = {
                                showProjectMenu = false
                                onSave()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Імпортувати фото як шар") },
                            onClick = {
                                showProjectMenu = false
                                onImportLayerImage()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Експортувати (PNG/JPG)") },
                            onClick = {
                                showProjectMenu = false
                                showExportDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Поділитися") },
                            onClick = {
                                showProjectMenu = false
                                onShare()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Налаштування") },
                            onClick = {
                                showProjectMenu = false
                                onOpenSettings()
                            }
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                IconButton(onClick = onBackToGallery) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                }
            }
        }

        // 2. Панель інструментів малювання: Пензель, гумка, колір, шари, фон, розмір, прозорість
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isEraserMode) onToggleEraser(false) else showBrushesSheet = true
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (!isEraserMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Пензель")
                    }

                    OutlinedButton(
                        onClick = { onToggleEraser(null) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isEraserMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.AutoFixNormal, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Гумка")
                    }

                    OutlinedButton(
                        onClick = { showColorSheet = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .background(Color(selectedColor), CircleShape)
                                .border(1.dp, Color.Gray, CircleShape)
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Колір")
                    }

                    OutlinedButton(
                        onClick = { showLayersSheet = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Шари (${artwork.layers.size})")
                    }

                    OutlinedButton(
                        onClick = { showBackgroundSheet = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.FormatPaint, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Фон")
                    }

                    OutlinedButton(
                        onClick = {
                            inlineSlider = if (inlineSlider == InlineSliderMode.SIZE) InlineSliderMode.NONE else InlineSliderMode.SIZE
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (inlineSlider == InlineSliderMode.SIZE) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Розмір: ${brushSize.toInt()}")
                    }

                    OutlinedButton(
                        onClick = {
                            inlineSlider = if (inlineSlider == InlineSliderMode.ALPHA) InlineSliderMode.NONE else InlineSliderMode.ALPHA
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (inlineSlider == InlineSliderMode.ALPHA) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Проз.: ${(brushAlpha * 100).toInt()}%")
                    }
                }

                if (inlineSlider == InlineSliderMode.SIZE) {
                    Slider(
                        value = brushSize,
                        onValueChange = onSizeChange,
                        valueRange = 2f..100f,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                } else if (inlineSlider == InlineSliderMode.ALPHA) {
                    Slider(
                        value = brushAlpha,
                        onValueChange = onAlphaChange,
                        valueRange = 0.05f..1f,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }

        // 3. Полотно для малювання
        DrawingCanvasBox(
            artwork = artwork,
            activeLayerId = activeLayerId,
            selectedBrush = selectedBrush,
            selectedColor = selectedColor,
            brushSize = brushSize,
            brushAlpha = brushAlpha,
            isEraserMode = isEraserMode,
            onStrokeCompleted = onStrokeCompleted,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }

    // Спливаючі панелі та діалоги
    if (showBrushesSheet) {
        BrushesBottomSheet(
            brushes = brushes,
            selectedBrush = selectedBrush,
            brushSize = brushSize,
            brushAlpha = brushAlpha,
            onSelectBrush = onSelectBrush,
            onSizeChange = onSizeChange,
            onAlphaChange = onAlphaChange,
            onOpenApiCatalog = { showApiDialog = true },
            onDismiss = { showBrushesSheet = false }
        )
    }

    if (showColorSheet) {
        ColorPickerBottomSheet(
            selectedColor = selectedColor,
            recentColors = recentColors,
            apiPalettes = apiPalettes,
            isLoadingApi = isLoadingApi,
            onSelectColor = onSelectColor,
            onFetchPaletteFromApi = onFetchPaletteFromApi,
            onDismiss = { showColorSheet = false }
        )
    }

    if (showLayersSheet) {
        LayersBottomSheet(
            layers = artwork.layers,
            activeLayerId = activeLayerId,
            onSelectLayer = onSelectLayer,
            onAddLayer = onAddLayer,
            onImportImageAsLayer = {
                showLayersSheet = false
                onImportLayerImage()
            },
            onToggleVisibility = onToggleLayerVisibility,
            onOpacityChange = onLayerOpacityChange,
            onMoveLayer = onMoveLayer,
            onDeleteLayer = onDeleteLayer,
            onMergeLayers = onMergeLayers,
            onDismiss = { showLayersSheet = false }
        )
    }

    if (showBackgroundSheet) {
        BackgroundBottomSheet(
            templates = backgrounds,
            currentColor = artwork.backgroundColor,
            onSelectSolidColor = onBackgroundColorChange,
            onSelectTemplate = onApplyBackgroundTemplate,
            onOpenApiCatalog = { showApiDialog = true },
            onDismiss = { showBackgroundSheet = false }
        )
    }

    if (showApiDialog) {
        RemoteAssetsDialog(
            brushes = brushes,
            backgrounds = backgrounds,
            isLoading = isLoadingApi,
            onUnlockAsset = onUnlockApiAsset,
            onDismiss = { showApiDialog = false }
        )
    }

    if (showExportDialog) {
        ExportArtworkDialog(
            defaultTitle = artwork.title,
            onExport = onExport,
            onShare = onShare,
            onDismiss = { showExportDialog = false }
        )
    }
}

@Composable
private fun DrawingCanvasBox(
    artwork: Artwork,
    activeLayerId: String?,
    selectedBrush: Brush,
    selectedColor: Int,
    brushSize: Float,
    brushAlpha: Float,
    isEraserMode: Boolean,
    onStrokeCompleted: (List<StrokePoint>) -> Unit,
    modifier: Modifier = Modifier
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val activePoints = remember { mutableStateListOf<StrokePoint>() }
    var drawTick by remember { mutableIntStateOf(0) }

    var userScale by remember(artwork.id) { mutableFloatStateOf(1f) }
    var userOffset by remember(artwork.id) { mutableStateOf(Offset.Zero) }

    val currentArtworkState by rememberUpdatedState(artwork)
    val currentOnComplete by rememberUpdatedState(onStrokeCompleted)

    fun computeTransform(): Triple<Float, Float, Float> {
        val bw = boxSize.width.toFloat()
        val bh = boxSize.height.toFloat()
        if (bw <= 0f || bh <= 0f) return Triple(1f, 0f, 0f)
        val pad = 24f
        val availW = (bw - pad * 2).coerceAtLeast(1f)
        val availH = (bh - pad * 2).coerceAtLeast(1f)
        val baseScale = min(availW / currentArtworkState.width, availH / currentArtworkState.height)
        val totalScale = baseScale * userScale
        val offsetX = bw / 2f + userOffset.x - (currentArtworkState.width * totalScale) / 2f
        val offsetY = bh / 2f + userOffset.y - (currentArtworkState.height * totalScale) / 2f
        return Triple(totalScale, offsetX, offsetY)
    }

    fun screenToArtwork(pos: Offset): StrokePoint? {
        val (scale, offsetX, offsetY) = computeTransform()
        if (scale <= 0f) return null
        val ax = (pos.x - offsetX) / scale
        val ay = (pos.y - offsetY) / scale
        return StrokePoint(
            x = ax.coerceIn(0f, currentArtworkState.width.toFloat()),
            y = ay.coerceIn(0f, currentArtworkState.height.toFloat())
        )
    }

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .onSizeChanged { boxSize = it }
            .pointerInput(artwork.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var isTransforming = false
                    var hadTwoFingers = false
                    var prevCentroid = Offset.Zero
                    var prevDistance = 0f

                    val firstPt = screenToArtwork(down.position)
                    if (firstPt != null) {
                        activePoints.clear()
                        activePoints.add(firstPt)
                        drawTick++
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break

                        if (pressed.size >= 2) {
                            isTransforming = true
                            if (activePoints.isNotEmpty()) {
                                activePoints.clear()
                                drawTick++
                            }
                            val p1 = pressed[0].position
                            val p2 = pressed[1].position
                            val centroid = (p1 + p2) / 2f
                            val dist = (p1 - p2).getDistance()

                            if (hadTwoFingers && prevDistance > 10f && dist > 10f) {
                                val pan = centroid - prevCentroid
                                val zoom = dist / prevDistance
                                val oldScale = userScale
                                val newScale = (oldScale * zoom).coerceIn(0.5f, 8f)
                                val actualZoom = newScale / oldScale

                                val boxCenter = Offset(boxSize.width / 2f, boxSize.height / 2f)
                                val offsetFromCenter = prevCentroid - boxCenter
                                userOffset = (userOffset - offsetFromCenter) * actualZoom + offsetFromCenter + pan
                                userScale = newScale
                            }

                            prevCentroid = centroid
                            prevDistance = dist
                            hadTwoFingers = true
                            pressed.forEach { it.consume() }
                        } else {
                            hadTwoFingers = false
                            if (!isTransforming) {
                                pressed[0].consume()
                                screenToArtwork(pressed[0].position)?.let { pt ->
                                    activePoints.add(pt)
                                    drawTick++
                                }
                            }
                        }
                    }

                    if (!isTransforming && activePoints.isNotEmpty()) {
                        currentOnComplete(activePoints.toList())
                        activePoints.clear()
                        drawTick++
                    }
                }
            }
    ) {
        val activeStroke = if (activePoints.isNotEmpty() && drawTick >= 0) {
            Stroke(
                points = activePoints.toList(),
                color = selectedColor,
                strokeWidth = brushSize,
                alpha = brushAlpha,
                brushType = if (isEraserMode) BrushType.ERASER else selectedBrush.type
            )
        } else {
            null
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawTick.let {
                val (scale, offsetX, offsetY) = computeTransform()
                drawIntoCanvas { canvas ->
                    val nativeCanvas = canvas.nativeCanvas
                    nativeCanvas.save()
                    nativeCanvas.translate(offsetX, offsetY)
                    nativeCanvas.scale(scale, scale)
                    nativeCanvas.clipRect(
                        0f,
                        0f,
                        artwork.width.toFloat(),
                        artwork.height.toFloat()
                    )
                    ArtworkRenderer.renderArtworkToCanvas(
                        canvas = nativeCanvas,
                        artwork = artwork,
                        activeLayerId = activeLayerId,
                        activeStroke = activeStroke
                    )
                    nativeCanvas.restore()
                }
            }
        }

        if (userScale != 1f || userOffset != Offset.Zero) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clickable {
                        userScale = 1f
                        userOffset = Offset.Zero
                    },
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = "${(userScale * 100).toInt()}% • Скинути",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
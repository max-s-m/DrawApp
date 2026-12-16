package com.example.drawapp.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.drawapp.data.DrawingApiServiceImpl
import com.example.drawapp.data.DrawingRepository
import com.example.drawapp.data.SqliteLocalDatabaseDao
import com.example.drawapp.model.Artwork
import com.example.drawapp.model.BackgroundTemplate
import com.example.drawapp.model.Brush
import com.example.drawapp.model.BrushType
import com.example.drawapp.model.HistoryAction
import com.example.drawapp.model.Layer
import com.example.drawapp.model.RemotePalette
import com.example.drawapp.model.Stroke
import com.example.drawapp.model.StrokePoint
import com.example.drawapp.model.UserSettings
import com.example.drawapp.utils.ArtworkRenderer
import com.example.drawapp.utils.FileExportManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class DrawingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DrawingRepository(
        localDao = SqliteLocalDatabaseDao(application),
        apiService = DrawingApiServiceImpl()
    )
    private val fileManager = FileExportManager(application)

    private val _artworks = MutableStateFlow<List<Artwork>>(emptyList())
    val artworks: StateFlow<List<Artwork>> = _artworks.asStateFlow()

    private val _settings = MutableStateFlow(UserSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private val _currentArtwork = MutableStateFlow<Artwork?>(null)
    val currentArtwork: StateFlow<Artwork?> = _currentArtwork.asStateFlow()

    private val _activeLayerId = MutableStateFlow<String?>(null)
    val activeLayerId: StateFlow<String?> = _activeLayerId.asStateFlow()

    private val _brushes = MutableStateFlow<List<Brush>>(emptyList())
    val brushes: StateFlow<List<Brush>> = _brushes.asStateFlow()

    private val _backgrounds = MutableStateFlow<List<BackgroundTemplate>>(emptyList())
    val backgrounds: StateFlow<List<BackgroundTemplate>> = _backgrounds.asStateFlow()

    private val _selectedBrush = MutableStateFlow(
        Brush("brush_pencil", "Олівець", BrushType.PENCIL, 8f, 1f)
    )
    val selectedBrush: StateFlow<Brush> = _selectedBrush.asStateFlow()

    private val _selectedColor = MutableStateFlow(Color.BLACK)
    val selectedColor: StateFlow<Int> = _selectedColor.asStateFlow()

    private val _brushSize = MutableStateFlow(12f)
    val brushSize: StateFlow<Float> = _brushSize.asStateFlow()

    private val _brushAlpha = MutableStateFlow(1f)
    val brushAlpha: StateFlow<Float> = _brushAlpha.asStateFlow()

    private val _isEraserMode = MutableStateFlow(false)
    val isEraserMode: StateFlow<Boolean> = _isEraserMode.asStateFlow()

    private val _recentColors = MutableStateFlow(
        listOf(
            Color.BLACK, Color.WHITE, Color.RED, Color.BLUE,
            Color.GREEN, Color.YELLOW, Color.MAGENTA, Color.CYAN
        )
    )
    val recentColors: StateFlow<List<Int>> = _recentColors.asStateFlow()

    private val _apiPalettes = MutableStateFlow<List<RemotePalette>>(emptyList())
    val apiPalettes: StateFlow<List<RemotePalette>> = _apiPalettes.asStateFlow()

    private val _isLoadingApi = MutableStateFlow(false)
    val isLoadingApi: StateFlow<Boolean> = _isLoadingApi.asStateFlow()

    private val undoStack = ArrayDeque<HistoryAction>()
    private val redoStack = ArrayDeque<HistoryAction>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var autoSaveJob: Job? = null

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val loadedSettings = repository.getSettings()
            _settings.value = loadedSettings
            _selectedColor.value = loadedSettings.lastSelectedColor

            val loadedBrushes = repository.fetchBrushes()
            _brushes.value = loadedBrushes
            val defBrush = loadedBrushes.find { it.id == loadedSettings.defaultBrushId }
                ?: loadedBrushes.firstOrNull()
            if (defBrush != null) {
                _selectedBrush.value = defBrush
                _brushSize.value = defBrush.defaultSize
            }

            _backgrounds.value = repository.fetchBackgroundTemplates()
            _artworks.value = repository.getAllArtworks()
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun createNewArtwork(title: String, width: Int, height: Int, backgroundColor: Int) {
        val safeW = width.coerceIn(100, 2048)
        val safeH = height.coerceIn(100, 2048)
        val layer = Layer(name = "Шар 1", orderIndex = 0)
        val artwork = Artwork(
            title = title.ifBlank { "Новий малюнок" },
            width = safeW,
            height = safeH,
            backgroundColor = backgroundColor,
            layers = listOf(layer)
        )
        openArtwork(artwork)
        saveCurrentArtwork(silent = true)
    }

    fun importImageAsNewArtwork(uri: Uri) {
        viewModelScope.launch {
            val bitmap = fileManager.importBitmap(uri)
            if (bitmap == null) {
                _statusMessage.value = "Не вдалося завантажити зображення"
                return@launch
            }
            val artworkId = UUID.randomUUID().toString()
            val layerId = UUID.randomUUID().toString()
            val savedPath = repository.saveLayerBitmap(artworkId, layerId, bitmap)
            val layer = Layer(
                id = layerId,
                name = "Імпортований шар",
                orderIndex = 0,
                baseBitmapPath = savedPath,
                baseBitmap = bitmap
            )
            val artwork = Artwork(
                id = artworkId,
                title = "Імпорт ${System.currentTimeMillis() % 10000}",
                width = bitmap.width.coerceIn(100, 2048),
                height = bitmap.height.coerceIn(100, 2048),
                backgroundColor = Color.WHITE,
                layers = listOf(layer)
            )
            openArtwork(artwork)
            saveCurrentArtwork(silent = true)
        }
    }

    fun importImageAsLayer(uri: Uri) {
        val artwork = _currentArtwork.value ?: return
        viewModelScope.launch {
            val bitmap = fileManager.importBitmap(uri)
            if (bitmap == null) {
                _statusMessage.value = "Не вдалося імпортувати зображення"
                return@launch
            }
            val layerId = UUID.randomUUID().toString()
            val path = repository.saveLayerBitmap(artwork.id, layerId, bitmap)
            val newOrder = (artwork.layers.maxOfOrNull { it.orderIndex } ?: -1) + 1
            val newLayer = Layer(
                id = layerId,
                name = "Фото-шар ${artwork.layers.size + 1}",
                orderIndex = newOrder,
                baseBitmapPath = path,
                baseBitmap = bitmap
            )
            _currentArtwork.value = artwork.copy(layers = artwork.layers + newLayer)
            _activeLayerId.value = newLayer.id
            _statusMessage.value = "Зображення додано як новий шар"
        }
    }

    fun openArtwork(artwork: Artwork) {
        undoStack.clear()
        redoStack.clear()
        updateHistoryFlags()
        _currentArtwork.value = artwork
        _activeLayerId.value = artwork.layers.lastOrNull()?.id
        startAutoSaveTimer()
    }

    fun closeEditor() {
        autoSaveJob?.cancel()
        saveCurrentArtwork(silent = true)
        _currentArtwork.value = null
        _activeLayerId.value = null
    }

    fun saveCurrentArtwork(silent: Boolean = false) {
        val artwork = _currentArtwork.value ?: return
        viewModelScope.launch {
            val thumbBitmap = ArtworkRenderer.renderToBitmap(artwork, maxDimension = 240)
            val thumbPath = repository.saveThumbnail(artwork.id, thumbBitmap)
            val updated = artwork.copy(
                updatedAt = System.currentTimeMillis(),
                thumbnailPath = thumbPath
            )
            _currentArtwork.value = updated
            repository.saveArtworkToDb(updated)
            _artworks.value = repository.getAllArtworks()
            if (!silent) {
                _statusMessage.value = "Роботу збережено в базу даних"
            }
        }
    }

    fun deleteArtwork(artworkId: String) {
        viewModelScope.launch {
            repository.deleteArtwork(artworkId)
            _artworks.value = repository.getAllArtworks()
            _statusMessage.value = "Проєкт видалено"
        }
    }

    private fun startAutoSaveTimer() {
        autoSaveJob?.cancel()
        val interval = _settings.value.autoSaveIntervalMin
        if (interval <= 0) return
        autoSaveJob = viewModelScope.launch {
            while (true) {
                delay(interval * 60_000L)
                if (_currentArtwork.value != null) {
                    saveCurrentArtwork(silent = true)
                }
            }
        }
    }

    fun addStrokeToActiveLayer(points: List<StrokePoint>) {
        if (points.isEmpty()) return
        val artwork = _currentArtwork.value ?: return
        val targetLayerId = _activeLayerId.value ?: return
        val layer = artwork.layers.find { it.id == targetLayerId } ?: return
        if (!layer.isVisible) {
            _statusMessage.value = "Поточний шар приховано!"
            return
        }

        val stroke = Stroke(
            points = points,
            color = _selectedColor.value,
            strokeWidth = _brushSize.value,
            alpha = _brushAlpha.value,
            brushType = if (_isEraserMode.value) BrushType.ERASER else _selectedBrush.value.type
        )
        val updatedLayers = artwork.layers.map {
            if (it.id == targetLayerId) it.copy(strokes = it.strokes + stroke) else it
        }
        _currentArtwork.value = artwork.copy(layers = updatedLayers)
        undoStack.addLast(HistoryAction(targetLayerId, stroke))
        redoStack.clear()
        updateHistoryFlags()
    }

    fun undo() {
        val artwork = _currentArtwork.value ?: return
        val action = undoStack.removeLastOrNull() ?: return
        val updatedLayers = artwork.layers.map { layer ->
            if (layer.id == action.layerId) {
                layer.copy(strokes = layer.strokes.filterNot { it.id == action.stroke.id })
            } else {
                layer
            }
        }
        _currentArtwork.value = artwork.copy(layers = updatedLayers)
        redoStack.addLast(action)
        updateHistoryFlags()
    }

    fun redo() {
        val artwork = _currentArtwork.value ?: return
        val action = redoStack.removeLastOrNull() ?: return
        val updatedLayers = artwork.layers.map { layer ->
            if (layer.id == action.layerId) {
                layer.copy(strokes = layer.strokes + action.stroke)
            } else {
                layer
            }
        }
        _currentArtwork.value = artwork.copy(layers = updatedLayers)
        undoStack.addLast(action)
        updateHistoryFlags()
    }

    private fun updateHistoryFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun selectBrush(brush: Brush) {
        if (!brush.isUnlocked) return
        _selectedBrush.value = brush
        _brushSize.value = brush.defaultSize
        _isEraserMode.value = false
    }

    fun toggleEraser(enabled: Boolean? = null) {
        _isEraserMode.value = enabled ?: !_isEraserMode.value
    }

    fun selectColor(color: Int) {
        _selectedColor.value = color
        _isEraserMode.value = false
        val current = _recentColors.value.toMutableList()
        current.remove(color)
        current.add(0, color)
        _recentColors.value = current.take(10)
    }

    fun setBrushSize(size: Float) {
        _brushSize.value = size.coerceIn(1f, 120f)
    }

    fun setBrushAlpha(alpha: Float) {
        _brushAlpha.value = alpha.coerceIn(0.05f, 1f)
    }

    // --- Керування шарами ---
    fun selectLayer(layerId: String) {
        _activeLayerId.value = layerId
    }

    fun addLayer() {
        val artwork = _currentArtwork.value ?: return
        val nextOrder = (artwork.layers.maxOfOrNull { it.orderIndex } ?: -1) + 1
        val newLayer = Layer(
            name = "Шар ${artwork.layers.size + 1}",
            orderIndex = nextOrder
        )
        _currentArtwork.value = artwork.copy(layers = artwork.layers + newLayer)
        _activeLayerId.value = newLayer.id
    }

    fun toggleLayerVisibility(layerId: String) {
        val artwork = _currentArtwork.value ?: return
        val updated = artwork.layers.map {
            if (it.id == layerId) it.copy(isVisible = !it.isVisible) else it
        }
        _currentArtwork.value = artwork.copy(layers = updated)
    }

    fun setLayerOpacity(layerId: String, opacity: Float) {
        val artwork = _currentArtwork.value ?: return
        val updated = artwork.layers.map {
            if (it.id == layerId) it.copy(opacity = opacity.coerceIn(0f, 1f)) else it
        }
        _currentArtwork.value = artwork.copy(layers = updated)
    }

    fun moveLayer(layerId: String, moveUp: Boolean) {
        val artwork = _currentArtwork.value ?: return
        val sorted = artwork.layers.sortedBy { it.orderIndex }.toMutableList()
        val idx = sorted.indexOfFirst { it.id == layerId }
        if (idx == -1) return
        val swapIdx = if (moveUp) idx + 1 else idx - 1
        if (swapIdx !in sorted.indices) return
        val temp = sorted[idx]
        sorted[idx] = sorted[swapIdx]
        sorted[swapIdx] = temp
        val reindexed = sorted.mapIndexed { index, layer -> layer.copy(orderIndex = index) }
        _currentArtwork.value = artwork.copy(layers = reindexed)
    }

    fun deleteLayer(layerId: String) {
        val artwork = _currentArtwork.value ?: return
        if (artwork.layers.size <= 1) {
            _statusMessage.value = "Неможливо видалити єдиний шар"
            return
        }
        val remaining = artwork.layers.filterNot { it.id == layerId }
            .sortedBy { it.orderIndex }
            .mapIndexed { index, layer -> layer.copy(orderIndex = index) }
        _currentArtwork.value = artwork.copy(layers = remaining)
        if (_activeLayerId.value == layerId) {
            _activeLayerId.value = remaining.lastOrNull()?.id
        }
    }

    fun mergeAllLayers() {
        val artwork = _currentArtwork.value ?: return
        if (artwork.layers.size <= 1) return
        viewModelScope.launch {
            // Рендеримо без фону (прозорий)
            val tempArt = artwork.copy(backgroundColor = Color.TRANSPARENT)
            val mergedBmp = ArtworkRenderer.renderToBitmap(tempArt)
            val newLayerId = UUID.randomUUID().toString()
            val path = repository.saveLayerBitmap(artwork.id, newLayerId, mergedBmp)
            val mergedLayer = Layer(
                id = newLayerId,
                name = "Об'єднаний шар",
                orderIndex = 0,
                baseBitmapPath = path,
                baseBitmap = mergedBmp
            )
            undoStack.clear()
            redoStack.clear()
            updateHistoryFlags()
            _currentArtwork.value = artwork.copy(layers = listOf(mergedLayer))
            _activeLayerId.value = newLayerId
            _statusMessage.value = "Усі шари об'єднано"
        }
    }

    // --- Фон ---
    fun setBackgroundColor(color: Int) {
        val artwork = _currentArtwork.value ?: return
        _currentArtwork.value = artwork.copy(backgroundColor = color)
    }

    fun applyBackgroundTemplate(template: BackgroundTemplate) {
        if (!template.isUnlocked) return
        val artwork = _currentArtwork.value ?: return
        _currentArtwork.value = artwork.copy(
            backgroundColor = template.primaryColor,
            backgroundStyle = template.style,
            backgroundSecondaryColor = template.secondaryColor
        )
    }

    // --- API ---
    fun unlockRemoteAsset(assetId: String) {
        viewModelScope.launch {
            _isLoadingApi.value = true
            delay(300) // імітація завантаження ресурсу
            repository.unlockAsset(assetId)
            _brushes.value = repository.fetchBrushes()
            _backgrounds.value = repository.fetchBackgroundTemplates()
            _isLoadingApi.value = false
            _statusMessage.value = "Ресурс завантажено з API"
        }
    }

    fun fetchPaletteFromApi(seedColor: Int = _selectedColor.value) {
        viewModelScope.launch {
            _isLoadingApi.value = true
            val hex = String.format("%06X", 0xFFFFFF and seedColor)
            val palette = repository.fetchColorPalette(hex)
            _apiPalettes.value = listOf(palette) + _apiPalettes.value.filterNot { it.id == palette.id }
            _isLoadingApi.value = false
            _statusMessage.value = "Отримано палітру через API"
        }
    }

    // --- Експорт та поширення ---
    fun exportArtwork(artwork: Artwork, fileName: String, isPng: Boolean) {
        viewModelScope.launch {
            val bmp = ArtworkRenderer.renderToBitmap(artwork)
            val res = fileManager.exportToImage(bmp, fileName, isPng)
            _statusMessage.value = res.getOrElse { "Помилка експорту: ${it.message}" }
        }
    }

    fun shareArtwork(artwork: Artwork) {
        viewModelScope.launch {
            val bmp = ArtworkRenderer.renderToBitmap(artwork)
            fileManager.shareImage(bmp, artwork.title)
        }
    }

    // --- Налаштування ---
    fun saveSettings(newSettings: UserSettings) {
        viewModelScope.launch {
            val merged = newSettings.copy(lastSelectedColor = _selectedColor.value)
            repository.saveSettings(merged)
            _settings.value = merged
            if (_currentArtwork.value != null) {
                startAutoSaveTimer()
            }
            _statusMessage.value = "Налаштування збережено"
        }
    }

    fun resetSettingsToDefaults(): UserSettings {
        return UserSettings()
    }
}
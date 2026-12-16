package com.example.drawapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.drawapp.model.Artwork
import com.example.drawapp.ui.components.ExportArtworkDialog
import com.example.drawapp.ui.screens.CanvasEditorScreen
import com.example.drawapp.ui.screens.GalleryScreen
import com.example.drawapp.ui.screens.SettingsScreen
import com.example.drawapp.viewmodel.DrawingViewModel

private enum class ScreenRoute {
    GALLERY, EDITOR, SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DrawAppRoot()
        }
    }
}

@Composable
fun DrawAppRoot(viewModel: DrawingViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsState()
    val artworks by viewModel.artworks.collectAsState()
    val currentArtwork by viewModel.currentArtwork.collectAsState()
    val activeLayerId by viewModel.activeLayerId.collectAsState()
    val brushes by viewModel.brushes.collectAsState()
    val backgrounds by viewModel.backgrounds.collectAsState()
    val selectedBrush by viewModel.selectedBrush.collectAsState()
    val selectedColor by viewModel.selectedColor.collectAsState()
    val brushSize by viewModel.brushSize.collectAsState()
    val brushAlpha by viewModel.brushAlpha.collectAsState()
    val isEraserMode by viewModel.isEraserMode.collectAsState()
    val recentColors by viewModel.recentColors.collectAsState()
    val apiPalettes by viewModel.apiPalettes.collectAsState()
    val isLoadingApi by viewModel.isLoadingApi.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val canRedo by viewModel.canRedo.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    var currentRoute by remember { mutableStateOf(ScreenRoute.GALLERY) }
    var previousRouteForSettings by remember { mutableStateOf(ScreenRoute.GALLERY) }
    var galleryExportTarget by remember { mutableStateOf<Artwork?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val importNewProjectLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            viewModel.importImageAsNewArtwork(it)
            currentRoute = ScreenRoute.EDITOR
        }
    }

    val importLayerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            viewModel.importImageAsLayer(it)
        }
    }

    val colorScheme = if (settings.isDarkTheme) darkColorScheme() else lightColorScheme()

    MaterialTheme(colorScheme = colorScheme) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentRoute) {
                    ScreenRoute.GALLERY -> {
                        GalleryScreen(
                            artworks = artworks,
                            onOpenSettings = {
                                previousRouteForSettings = ScreenRoute.GALLERY
                                currentRoute = ScreenRoute.SETTINGS
                            },
                            onOpenArtwork = { artwork ->
                                viewModel.openArtwork(artwork)
                                currentRoute = ScreenRoute.EDITOR
                            },
                            onCreateArtwork = { title, w, h, color ->
                                viewModel.createNewArtwork(title, w, h, color)
                                currentRoute = ScreenRoute.EDITOR
                            },
                            onImportNewProject = {
                                importNewProjectLauncher.launch("image/*")
                            },
                            onExportArtwork = { artwork ->
                                galleryExportTarget = artwork
                            },
                            onShareArtwork = { artwork ->
                                viewModel.shareArtwork(artwork)
                            },
                            onDeleteArtwork = { artwork ->
                                viewModel.deleteArtwork(artwork.id)
                            }
                        )
                    }

                    ScreenRoute.EDITOR -> {
                        BackHandler {
                            viewModel.closeEditor()
                            currentRoute = ScreenRoute.GALLERY
                        }
                        val art = currentArtwork
                        if (art != null) {
                            CanvasEditorScreen(
                                artwork = art,
                                activeLayerId = activeLayerId,
                                brushes = brushes,
                                backgrounds = backgrounds,
                                selectedBrush = selectedBrush,
                                selectedColor = selectedColor,
                                brushSize = brushSize,
                                brushAlpha = brushAlpha,
                                isEraserMode = isEraserMode,
                                recentColors = recentColors,
                                apiPalettes = apiPalettes,
                                isLoadingApi = isLoadingApi,
                                canUndo = canUndo,
                                canRedo = canRedo,
                                onUndo = { viewModel.undo() },
                                onRedo = { viewModel.redo() },
                                onSave = { viewModel.saveCurrentArtwork(silent = false) },
                                onBackToGallery = {
                                    viewModel.closeEditor()
                                    currentRoute = ScreenRoute.GALLERY
                                },
                                onOpenSettings = {
                                    previousRouteForSettings = ScreenRoute.EDITOR
                                    currentRoute = ScreenRoute.SETTINGS
                                },
                                onImportLayerImage = {
                                    importLayerLauncher.launch("image/*")
                                },
                                onExport = { fileName, isPng ->
                                    viewModel.exportArtwork(art, fileName, isPng)
                                },
                                onShare = {
                                    viewModel.shareArtwork(art)
                                },
                                onStrokeCompleted = { pts ->
                                    viewModel.addStrokeToActiveLayer(pts)
                                },
                                onSelectBrush = { viewModel.selectBrush(it) },
                                onToggleEraser = { viewModel.toggleEraser(it) },
                                onSelectColor = { viewModel.selectColor(it) },
                                onSizeChange = { viewModel.setBrushSize(it) },
                                onAlphaChange = { viewModel.setBrushAlpha(it) },
                                onSelectLayer = { viewModel.selectLayer(it) },
                                onAddLayer = { viewModel.addLayer() },
                                onToggleLayerVisibility = { viewModel.toggleLayerVisibility(it) },
                                onLayerOpacityChange = { id, op -> viewModel.setLayerOpacity(id, op) },
                                onMoveLayer = { id, up -> viewModel.moveLayer(id, up) },
                                onDeleteLayer = { viewModel.deleteLayer(it) },
                                onMergeLayers = { viewModel.mergeAllLayers() },
                                onBackgroundColorChange = { viewModel.setBackgroundColor(it) },
                                onApplyBackgroundTemplate = { viewModel.applyBackgroundTemplate(it) },
                                onUnlockApiAsset = { viewModel.unlockRemoteAsset(it) },
                                onFetchPaletteFromApi = { viewModel.fetchPaletteFromApi() }
                            )
                        }
                    }

                    ScreenRoute.SETTINGS -> {
                        BackHandler {
                            currentRoute = previousRouteForSettings
                        }
                        SettingsScreen(
                            currentSettings = settings,
                            availableBrushes = brushes,
                            onResetDefaults = { viewModel.resetSettingsToDefaults() },
                            onSave = { newSettings ->
                                viewModel.saveSettings(newSettings)
                                currentRoute = previousRouteForSettings
                            },
                            onCancel = {
                                currentRoute = previousRouteForSettings
                            }
                        )
                    }
                }
            }
        }

        galleryExportTarget?.let { targetArt ->
            ExportArtworkDialog(
                defaultTitle = targetArt.title,
                onExport = { fileName, isPng ->
                    viewModel.exportArtwork(targetArt, fileName, isPng)
                },
                onShare = {
                    viewModel.shareArtwork(targetArt)
                },
                onDismiss = { galleryExportTarget = null }
            )
        }
    }
}
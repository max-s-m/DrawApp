package com.example.drawapp.model

import android.graphics.Bitmap
import android.graphics.Color
import java.util.UUID

enum class BrushType(val displayName: String) {
    PENCIL("Олівець"),
    MARKER("Маркер"),
    AIRBRUSH("Аерограф"),
    TEXTURED("Текстурний"),
    SPRAY("Спрей"),
    ERASER("Гумка")
}

data class Brush(
    val id: String,
    val name: String,
    val type: BrushType,
    val defaultSize: Float,
    val hardness: Float,
    val isPremium: Boolean = false,
    val isUnlocked: Boolean = true
)

enum class BackgroundStyle(val displayName: String) {
    SOLID("Суцільний колір"),
    GRID("Сітка"),
    DOTS("Крапки"),
    LINED("Лінійка"),
    GRADIENT("Градієнт")
}

data class BackgroundTemplate(
    val id: String,
    val name: String,
    val style: BackgroundStyle,
    val primaryColor: Int,
    val secondaryColor: Int,
    val isPremium: Boolean = false,
    val isUnlocked: Boolean = true
)

data class StrokePoint(
    val x: Float,
    val y: Float
)

data class Stroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<StrokePoint>,
    val color: Int,
    val strokeWidth: Float,
    val alpha: Float,
    val brushType: BrushType
)

data class Layer(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val orderIndex: Int,
    val isVisible: Boolean = true,
    val opacity: Float = 1f,
    val strokes: List<Stroke> = emptyList(),
    val baseBitmapPath: String? = null,
    val baseBitmap: Bitmap? = null
)

data class Artwork(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val width: Int,
    val height: Int,
    val backgroundColor: Int,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.SOLID,
    val backgroundSecondaryColor: Int = Color.LTGRAY,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val layers: List<Layer> = emptyList(),
    val thumbnailPath: String? = null
)

data class UserSettings(
    val defaultBrushId: String = "brush_pencil",
    val lastSelectedColor: Int = Color.BLACK,
    val autoSaveIntervalMin: Int = 5,
    val isDarkTheme: Boolean = false
)

data class RemotePalette(
    val id: String,
    val name: String,
    val colors: List<Int>
)

data class HistoryAction(
    val layerId: String,
    val stroke: Stroke
)
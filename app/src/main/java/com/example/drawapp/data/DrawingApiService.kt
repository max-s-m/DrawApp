package com.example.drawapp.data

import android.graphics.Color
import com.example.drawapp.model.BackgroundStyle
import com.example.drawapp.model.BackgroundTemplate
import com.example.drawapp.model.Brush
import com.example.drawapp.model.BrushType
import com.example.drawapp.model.RemotePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

interface DrawingApiService {
    suspend fun getAvailableBrushes(): List<Brush>
    suspend fun getBackgroundTemplates(): List<BackgroundTemplate>
    suspend fun fetchRemoteColorPalette(seedHex: String): RemotePalette
}

class DrawingApiServiceImpl : DrawingApiService {

    override suspend fun getAvailableBrushes(): List<Brush> = withContext(Dispatchers.IO) {
        listOf(
            Brush("brush_pencil", "Олівець", BrushType.PENCIL, 8f, 1.0f, isPremium = false, isUnlocked = true),
            Brush("brush_marker", "Маркер", BrushType.MARKER, 22f, 0.7f, isPremium = false, isUnlocked = true),
            Brush("brush_airbrush", "Аерограф", BrushType.AIRBRUSH, 36f, 0.4f, isPremium = false, isUnlocked = true),
            Brush("brush_textured", "Вугілля (API)", BrushType.TEXTURED, 18f, 0.85f, isPremium = true, isUnlocked = false),
            Brush("brush_spray", "Спрей (API)", BrushType.SPRAY, 28f, 0.6f, isPremium = true, isUnlocked = false)
        )
    }

    override suspend fun getBackgroundTemplates(): List<BackgroundTemplate> = withContext(Dispatchers.IO) {
        listOf(
            BackgroundTemplate("bg_white", "Чистий білий", BackgroundStyle.SOLID, Color.WHITE, Color.LTGRAY, false, true),
            BackgroundTemplate("bg_dark", "Темне полотно", BackgroundStyle.SOLID, Color.parseColor("#1E1E24"), Color.DKGRAY, false, true),
            BackgroundTemplate("bg_grid", "Сітка (API)", BackgroundStyle.GRID, Color.WHITE, Color.parseColor("#CBD5E1"), true, false),
            BackgroundTemplate("bg_dots", "Крапки (API)", BackgroundStyle.DOTS, Color.parseColor("#FFFDF7"), Color.parseColor("#94A3B8"), true, false),
            BackgroundTemplate("bg_lined", "Зошит (API)", BackgroundStyle.LINED, Color.WHITE, Color.parseColor("#93C5FD"), true, false),
            BackgroundTemplate("bg_gradient", "Градієнт неба (API)", BackgroundStyle.GRADIENT, Color.parseColor("#E0F2FE"), Color.parseColor("#BAE6FD"), true, false)
        )
    }

    override suspend fun fetchRemoteColorPalette(seedHex: String): RemotePalette = withContext(Dispatchers.IO) {
        val cleanHex = seedHex.removePrefix("#").take(6).padEnd(6, '0')
        try {
            val url = URL("https://www.thecolorapi.com/scheme?hex=$cleanHex&mode=analogic&count=6")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4000
                readTimeout = 4000
            }
            if (conn.responseCode == 200) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val colorsArr = json.getJSONArray("colors")
                val parsed = mutableListOf<Int>()
                for (i in 0 until colorsArr.length()) {
                    val hexValue = colorsArr.getJSONObject(i)
                        .getJSONObject("hex")
                        .getString("value")
                    parsed.add(Color.parseColor(hexValue))
                }
                if (parsed.isNotEmpty()) {
                    return@withContext RemotePalette(
                        id = "api_$cleanHex",
                        name = "API Палітра (#$cleanHex)",
                        colors = parsed
                    )
                }
            }
        } catch (_: Exception) {
            // Резервна палітра, якщо на емуляторі відсутній інтернет
        }
        RemotePalette(
            id = "fallback_$cleanHex",
            name = "Гармонійна палітра (Офлайн-кеш)",
            colors = listOf(
                Color.parseColor("#EF4444"),
                Color.parseColor("#F97316"),
                Color.parseColor("#EAB308"),
                Color.parseColor("#22C55E"),
                Color.parseColor("#3B82F6"),
                Color.parseColor("#A855F7")
            )
        )
    }
}
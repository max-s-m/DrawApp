package com.example.drawapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.drawapp.model.Artwork
import com.example.drawapp.model.BackgroundStyle
import com.example.drawapp.model.BrushType
import com.example.drawapp.model.Layer
import com.example.drawapp.model.Stroke
import com.example.drawapp.model.StrokePoint
import com.example.drawapp.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

interface LocalDatabaseDao {
    suspend fun insertArtwork(artwork: Artwork)
    suspend fun queryArtworks(): List<Artwork>
    suspend fun deleteArtwork(artworkId: String)
    suspend fun insertSettings(settings: UserSettings)
    suspend fun querySettings(): UserSettings?
    suspend fun unlockAsset(assetId: String)
    suspend fun queryUnlockedAssetIds(): Set<String>
    fun saveLayerBitmap(artworkId: String, layerId: String, bitmap: Bitmap): String
    fun saveThumbnail(artworkId: String, bitmap: Bitmap): String
    fun loadBitmap(path: String?): Bitmap?
}

class SqliteLocalDatabaseDao(private val context: Context) :
    SQLiteOpenHelper(context, "drawapp.db", null, 1), LocalDatabaseDao {

    private val storageDir: File
        get() = File(context.filesDir, "artworks").apply { if (!exists()) mkdirs() }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE artworks (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                width INTEGER NOT NULL,
                height INTEGER NOT NULL,
                background_color INTEGER NOT NULL,
                background_style TEXT NOT NULL,
                background_sec_color INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                layers_json TEXT NOT NULL,
                thumbnail_path TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE settings (
                id INTEGER PRIMARY KEY,
                default_brush_id TEXT NOT NULL,
                last_color INTEGER NOT NULL,
                auto_save_min INTEGER NOT NULL,
                is_dark_theme INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE unlocked_assets (
                asset_id TEXT PRIMARY KEY
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS artworks")
        db.execSQL("DROP TABLE IF EXISTS settings")
        db.execSQL("DROP TABLE IF EXISTS unlocked_assets")
        onCreate(db)
    }

    override suspend fun insertArtwork(artwork: Artwork) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("id", artwork.id)
            put("title", artwork.title)
            put("width", artwork.width)
            put("height", artwork.height)
            put("background_color", artwork.backgroundColor)
            put("background_style", artwork.backgroundStyle.name)
            put("background_sec_color", artwork.backgroundSecondaryColor)
            put("created_at", artwork.createdAt)
            put("updated_at", artwork.updatedAt)
            put("layers_json", serializeLayers(artwork.layers))
            put("thumbnail_path", artwork.thumbnailPath)
        }
        writableDatabase.insertWithOnConflict("artworks", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        Unit
    }

    override suspend fun queryArtworks(): List<Artwork> = withContext(Dispatchers.IO) {
        val list = mutableListOf<Artwork>()
        val cursor = readableDatabase.rawQuery(
            "SELECT * FROM artworks ORDER BY updated_at DESC",
            null
        )
        cursor.use { c ->
            while (c.moveToNext()) {
                val styleName = c.getString(c.getColumnIndexOrThrow("background_style"))
                val style = runCatching { BackgroundStyle.valueOf(styleName) }
                    .getOrDefault(BackgroundStyle.SOLID)
                val layersJson = c.getString(c.getColumnIndexOrThrow("layers_json"))
                list.add(
                    Artwork(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        title = c.getString(c.getColumnIndexOrThrow("title")),
                        width = c.getInt(c.getColumnIndexOrThrow("width")),
                        height = c.getInt(c.getColumnIndexOrThrow("height")),
                        backgroundColor = c.getInt(c.getColumnIndexOrThrow("background_color")),
                        backgroundStyle = style,
                        backgroundSecondaryColor = c.getInt(c.getColumnIndexOrThrow("background_sec_color")),
                        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
                        updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at")),
                        layers = deserializeLayers(layersJson),
                        thumbnailPath = c.getString(c.getColumnIndexOrThrow("thumbnail_path"))
                    )
                )
            }
        }
        list
    }

    override suspend fun deleteArtwork(artworkId: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("artworks", "id = ?", arrayOf(artworkId))
        storageDir.listFiles()?.forEach { file ->
            if (file.name.startsWith(artworkId)) {
                file.delete()
            }
        }
        Unit
    }

    override suspend fun insertSettings(settings: UserSettings) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("id", 1)
            put("default_brush_id", settings.defaultBrushId)
            put("last_color", settings.lastSelectedColor)
            put("auto_save_min", settings.autoSaveIntervalMin)
            put("is_dark_theme", if (settings.isDarkTheme) 1 else 0)
        }
        writableDatabase.insertWithOnConflict("settings", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        Unit
    }

    override suspend fun querySettings(): UserSettings? = withContext(Dispatchers.IO) {
        val cursor = readableDatabase.rawQuery("SELECT * FROM settings WHERE id = 1", null)
        cursor.use { c ->
            if (c.moveToFirst()) {
                UserSettings(
                    defaultBrushId = c.getString(c.getColumnIndexOrThrow("default_brush_id")),
                    lastSelectedColor = c.getInt(c.getColumnIndexOrThrow("last_color")),
                    autoSaveIntervalMin = c.getInt(c.getColumnIndexOrThrow("auto_save_min")),
                    isDarkTheme = c.getInt(c.getColumnIndexOrThrow("is_dark_theme")) == 1
                )
            } else {
                null
            }
        }
    }

    override suspend fun unlockAsset(assetId: String) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply { put("asset_id", assetId) }
        writableDatabase.insertWithOnConflict("unlocked_assets", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        Unit
    }

    override suspend fun queryUnlockedAssetIds(): Set<String> = withContext(Dispatchers.IO) {
        val result = mutableSetOf<String>()
        val cursor = readableDatabase.rawQuery("SELECT asset_id FROM unlocked_assets", null)
        cursor.use { c ->
            while (c.moveToNext()) {
                result.add(c.getString(0))
            }
        }
        result
    }

    override fun saveLayerBitmap(artworkId: String, layerId: String, bitmap: Bitmap): String {
        val file = File(storageDir, "${artworkId}_layer_${layerId}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file.absolutePath
    }

    override fun saveThumbnail(artworkId: String, bitmap: Bitmap): String {
        val file = File(storageDir, "${artworkId}_thumb.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
        }
        return file.absolutePath
    }

    override fun loadBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return BitmapFactory.decodeFile(file.absolutePath)
    }

    private fun serializeLayers(layers: List<Layer>): String {
        val arr = JSONArray()
        for (layer in layers) {
            val obj = JSONObject().apply {
                put("id", layer.id)
                put("name", layer.name)
                put("orderIndex", layer.orderIndex)
                put("isVisible", layer.isVisible)
                put("opacity", layer.opacity.toDouble())
                put("baseBitmapPath", layer.baseBitmapPath ?: "")
                val strokesArr = JSONArray()
                for (stroke in layer.strokes) {
                    val sObj = JSONObject().apply {
                        put("id", stroke.id)
                        put("color", stroke.color)
                        put("strokeWidth", stroke.strokeWidth.toDouble())
                        put("alpha", stroke.alpha.toDouble())
                        put("brushType", stroke.brushType.name)
                        val pts = JSONArray()
                        for (p in stroke.points) {
                            pts.put(p.x.toDouble())
                            pts.put(p.y.toDouble())
                        }
                        put("points", pts)
                    }
                    strokesArr.put(sObj)
                }
                put("strokes", strokesArr)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun deserializeLayers(json: String): List<Layer> {
        val result = mutableListOf<Layer>()
        val arr = JSONArray(json)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val basePath = obj.optString("baseBitmapPath").takeIf { it.isNotBlank() }
            val strokesArr = obj.getJSONArray("strokes")
            val strokes = mutableListOf<Stroke>()
            for (j in 0 until strokesArr.length()) {
                val sObj = strokesArr.getJSONObject(j)
                val ptsArr = sObj.getJSONArray("points")
                val points = mutableListOf<StrokePoint>()
                var k = 0
                while (k + 1 < ptsArr.length()) {
                    points.add(
                        StrokePoint(
                            x = ptsArr.getDouble(k).toFloat(),
                            y = ptsArr.getDouble(k + 1).toFloat()
                        )
                    )
                    k += 2
                }
                val bType = runCatching {
                    BrushType.valueOf(sObj.getString("brushType"))
                }.getOrDefault(BrushType.PENCIL)
                strokes.add(
                    Stroke(
                        id = sObj.getString("id"),
                        points = points,
                        color = sObj.getInt("color"),
                        strokeWidth = sObj.getDouble("strokeWidth").toFloat(),
                        alpha = sObj.getDouble("alpha").toFloat(),
                        brushType = bType
                    )
                )
            }
            result.add(
                Layer(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    orderIndex = obj.getInt("orderIndex"),
                    isVisible = obj.getBoolean("isVisible"),
                    opacity = obj.getDouble("opacity").toFloat(),
                    strokes = strokes,
                    baseBitmapPath = basePath,
                    baseBitmap = loadBitmap(basePath)
                )
            )
        }
        return result.sortedBy { it.orderIndex }
    }
}
package com.example.drawapp.data

import android.graphics.Bitmap
import com.example.drawapp.model.Artwork
import com.example.drawapp.model.BackgroundTemplate
import com.example.drawapp.model.Brush
import com.example.drawapp.model.RemotePalette
import com.example.drawapp.model.UserSettings

class DrawingRepository(
    private val localDao: LocalDatabaseDao,
    private val apiService: DrawingApiService
) {
    suspend fun saveArtworkToDb(artwork: Artwork) {
        localDao.insertArtwork(artwork)
    }

    suspend fun getAllArtworks(): List<Artwork> {
        return localDao.queryArtworks()
    }

    suspend fun deleteArtwork(artworkId: String) {
        localDao.deleteArtwork(artworkId)
    }

    suspend fun saveSettings(settings: UserSettings) {
        localDao.insertSettings(settings)
    }

    suspend fun getSettings(): UserSettings {
        return localDao.querySettings() ?: UserSettings()
    }

    suspend fun fetchBrushes(): List<Brush> {
        val unlocked = localDao.queryUnlockedAssetIds()
        return apiService.getAvailableBrushes().map { brush ->
            brush.copy(isUnlocked = !brush.isPremium || unlocked.contains(brush.id))
        }
    }

    suspend fun fetchBackgroundTemplates(): List<BackgroundTemplate> {
        val unlocked = localDao.queryUnlockedAssetIds()
        return apiService.getBackgroundTemplates().map { bg ->
            bg.copy(isUnlocked = !bg.isPremium || unlocked.contains(bg.id))
        }
    }

    suspend fun unlockAsset(assetId: String) {
        localDao.unlockAsset(assetId)
    }

    suspend fun fetchColorPalette(seedHex: String): RemotePalette {
        return apiService.fetchRemoteColorPalette(seedHex)
    }

    fun saveLayerBitmap(artworkId: String, layerId: String, bitmap: Bitmap): String {
        return localDao.saveLayerBitmap(artworkId, layerId, bitmap)
    }

    fun saveThumbnail(artworkId: String, bitmap: Bitmap): String {
        return localDao.saveThumbnail(artworkId, bitmap)
    }
}
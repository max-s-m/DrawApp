package com.example.drawapp.ui.screens

import android.app.Activity
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.drawapp.model.Artwork
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.res.painterResource
import com.example.drawapp.R

@Composable
fun GalleryScreen(
    artworks: List<Artwork>,
    onOpenSettings: () -> Unit,
    onOpenArtwork: (Artwork) -> Unit,
    onCreateArtwork: (String, Int, Int, Int) -> Unit,
    onImportNewProject: () -> Unit,
    onExportArtwork: (Artwork) -> Unit,
    onShareArtwork: (Artwork) -> Unit,
    onDeleteArtwork: (Artwork) -> Unit
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Верхня панель: Налаштування | Назва додатка | Закрити
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Налаштування")
            }
            Text(
                text = "DrawApp",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { (context as? Activity)?.finish() }) {
                Icon(Icons.Default.Close, contentDescription = "Закрити")
            }
        }

        Spacer(Modifier.height(16.dp))

        // Блок логотипу
        Image(
            painter = painterResource(id = R.drawable.app_logo),
            contentDescription = "Логотип",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(100.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                .padding(6.dp)
        )

        Spacer(Modifier.height(16.dp))

        // Кнопка "Створити новий проєкт"
        Button(
            onClick = { showCreateDialog = true },
            modifier = Modifier.fillMaxWidth(0.8f)
        ) {
            Text("Створити новий проєкт")
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = "Мої проєкти:",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(Modifier.height(8.dp))

        if (artworks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Поки що немає збережених малюнків.\nНатисніть «Створити новий проєкт».",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            // 4-колонковий список проєктів відповідно до макета:
            // Мініатюра | Назва | Поділитись / Експортувати | Видалити
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(artworks, key = { it.id }) { artwork ->
                    ArtworkRowItem(
                        artwork = artwork,
                        onClick = { onOpenArtwork(artwork) },
                        onExport = { onExportArtwork(artwork) },
                        onShare = { onShareArtwork(artwork) },
                        onDelete = { onDeleteArtwork(artwork) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        NewCanvasDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, w, h, color ->
                showCreateDialog = false
                onCreateArtwork(title, w, h, color)
            },
            onImportImage = {
                showCreateDialog = false
                onImportNewProject()
            }
        )
    }
}

@Composable
private fun ArtworkRowItem(
    artwork: Artwork,
    onClick: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val thumbBitmap = remember(artwork.thumbnailPath, artwork.updatedAt) {
        artwork.thumbnailPath?.let { BitmapFactory.decodeFile(it) }
    }
    val dateText = remember(artwork.updatedAt) {
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(artwork.updatedAt))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Мініатюра
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline)
                    .background(Color(artwork.backgroundColor)),
                contentAlignment = Alignment.Center
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap.asImageBitmap(),
                        contentDescription = artwork.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.Image, contentDescription = null)
                }
            }

            Spacer(Modifier.width(10.dp))

            // 2. Назва та деталі проєкту
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = artwork.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${artwork.width}x${artwork.height} • $dateText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 3. Кнопки Поділитись / Експортувати
            IconButton(onClick = onShare) {
                Icon(Icons.Default.Share, contentDescription = "Поділитись")
            }
            IconButton(onClick = onExport) {
                Icon(Icons.Default.Download, contentDescription = "Експортувати")
            }

            // 4. Кнопка Видалити
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Видалити",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun NewCanvasDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Int, Int, Int) -> Unit,
    onImportImage: () -> Unit
) {
    var title by remember { mutableStateOf("Новий малюнок") }
    var widthText by remember { mutableStateOf("1080") }
    var heightText by remember { mutableStateOf("1440") }
    val bgColors = listOf(
        android.graphics.Color.WHITE,
        android.graphics.Color.BLACK,
        android.graphics.Color.parseColor("#FEF3C7"),
        android.graphics.Color.parseColor("#DBEAFE"),
        android.graphics.Color.parseColor("#FCE7F3"),
        android.graphics.Color.parseColor("#E5E7EB")
    )
    var selectedBg by remember { mutableIntStateOf(bgColors.first()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Створити проєкт", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Назва роботи") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = widthText,
                        onValueChange = { widthText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("w (ширина)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("h (висота)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text("Початковий колір полотна:", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    bgColors.forEach { colorInt ->
                        val isSelected = selectedBg == colorInt
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(Color(colorInt), RoundedCornerShape(6.dp))
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { selectedBg = colorInt }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            val w = widthText.toIntOrNull() ?: 1080
                            val h = heightText.toIntOrNull() ?: 1440
                            onCreate(title, w, h, selectedBg)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Створити")
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Скасувати")
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f))
                    Text("  або  ", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider(modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onImportImage,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Імпортувати зображення")
                }
            }
        }
    }
}
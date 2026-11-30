package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.DrawableRes
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class WallpaperStyle(
    val key: String,
    val label: String,
    val subtitle: String,
    @param:DrawableRes val drawableResId: Int?
) {
    FOX_MASCOT(
        key = "fox_mascot",
        label = "CodeLingo Fox",
        subtitle = "Midnight navy + fox mascot",
        drawableResId = R.drawable.img_codelingo_wallpaper
    ),
    TECH_ASCENT(
        key = "tech_ascent",
        label = "Tech Ascent",
        subtitle = "Emerald & cyan geometry",
        drawableResId = R.drawable.img_hero_learning_banner
    ),
    CLEAN_SOLID(
        key = "clean_solid",
        label = "Clean Solid",
        subtitle = "Minimal solid surface",
        drawableResId = null
    );

    companion object {
        fun fromKey(key: String?): WallpaperStyle =
            entries.find { it.key == key } ?: FOX_MASCOT
    }
}

private val Context.wallpaperDataStore by preferencesDataStore(name = "codelingo_wallpaper_prefs")

object WallpaperPreferences {
    private val KEY_WALLPAPER_STYLE = stringPreferencesKey("wallpaper_style")

    fun observeWallpaperStyle(context: Context): Flow<WallpaperStyle> =
        context.applicationContext.wallpaperDataStore.data.map { prefs ->
            WallpaperStyle.fromKey(prefs[KEY_WALLPAPER_STYLE])
        }

    suspend fun setWallpaperStyle(context: Context, style: WallpaperStyle) {
        context.applicationContext.wallpaperDataStore.edit { prefs ->
            prefs[KEY_WALLPAPER_STYLE] = style.key
        }
    }

    suspend fun saveWallpaperToPictures(context: Context, style: WallpaperStyle): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resId = style.drawableResId
                    ?: throw IllegalStateException("Select an image wallpaper to save.")
                val bitmap = BitmapFactory.decodeResource(context.resources, resId)
                    ?: throw IllegalStateException("Unable to decode wallpaper asset.")
                val fileName = "codelingo_${style.key}.jpg"

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/CodeLingo"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("Could not create MediaStore entry.")
                    try {
                        resolver.openOutputStream(uri)?.use { out ->
                            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)) {
                                throw IllegalStateException("Failed to write wallpaper image.")
                            }
                        } ?: throw IllegalStateException("Failed to open output stream.")

                        val completed = ContentValues().apply {
                            put(MediaStore.Images.Media.IS_PENDING, 0)
                        }
                        resolver.update(uri, completed, null, null)
                        "Saved to Pictures/CodeLingo/$fileName"
                    } catch (t: Throwable) {
                        resolver.delete(uri, null, null)
                        throw t
                    }
                } else {
                    val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                        ?: context.filesDir
                    if (!dir.exists()) dir.mkdirs()
                    val outFile = File(dir, fileName)
                    FileOutputStream(outFile).use { out ->
                        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)) {
                            throw IllegalStateException("Failed to write wallpaper image.")
                        }
                    }
                    "Saved ${outFile.name}"
                }
            }
        }
}

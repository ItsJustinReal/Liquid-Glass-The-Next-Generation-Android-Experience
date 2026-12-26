package com.example.data.model

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import java.io.File
import java.io.FileOutputStream

enum class AppIconStyle(
    val label: String,
    val subtitle: String,
    val bgStart: Color,
    val bgEnd: Color,
    val fgTint: Color
) {
    LIQUID_BLUE(
        label = "Liquid Blue",
        subtitle = "Default frosted handset",
        bgStart = Color(0xFF0572F1),
        bgEnd = Color(0xFF1A91FF),
        fgTint = Color.White
    ),
    OBSIDIAN(
        label = "Obsidian Dark",
        subtitle = "Pure AMOLED black glass",
        bgStart = Color(0xFF0B0B0F),
        bgEnd = Color(0xFF23252E),
        fgTint = Color(0xFFF4F6FA)
    ),
    EMERALD(
        label = "Emerald Call",
        subtitle = "Classic vibrant phone green",
        bgStart = Color(0xFF1EB84F),
        bgEnd = Color(0xFF3BD66B),
        fgTint = Color.White
    ),
    AURORA(
        label = "Aurora Glass",
        subtitle = "Glass Lab blue-purple blend",
        bgStart = Color(0xFF0C466D),
        bgEnd = Color(0xFF76259A),
        fgTint = Color.White
    ),
    CRIMSON(
        label = "Crimson",
        subtitle = "Bold ruby glass badge",
        bgStart = Color(0xFFD63229),
        bgEnd = Color(0xFFFF5C52),
        fgTint = Color.White
    ),
    CUSTOM_IMAGE(
        label = "Custom Image",
        subtitle = "Chosen from folder or gallery",
        bgStart = Color(0xFF2C2F3A),
        bgEnd = Color(0xFF474C5C),
        fgTint = Color.White
    );

    companion object {
        val builtInStyles = listOf(LIQUID_BLUE, OBSIDIAN, EMERALD, AURORA, CRIMSON)
    }
}

object CustomIconStorage {
    private const val FILE_NAME = "custom_app_icon.png"

    fun iconFile(context: Context): File = File(context.filesDir, FILE_NAME)

    fun saveFromUri(context: Context, uri: Uri): Result<String> = runCatching {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Could not open selected image.")
        val rawBitmap = input.use { BitmapFactory.decodeStream(it) }
            ?: throw IllegalArgumentException("Selected file is not a supported image.")

        val targetSize = 256
        val squared = centerCropSquare(rawBitmap, targetSize)
        val outFile = iconFile(context)
        FileOutputStream(outFile).use { fos ->
            squared.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        if (squared !== rawBitmap) rawBitmap.recycle()
        outFile.absolutePath
    }

    fun loadBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val f = File(path)
        if (!f.exists() || !f.canRead()) return null
        return runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
    }

    fun deleteCustomIcon(context: Context) {
        runCatching { iconFile(context).delete() }
    }

    fun renderBuiltInBitmap(style: AppIconStyle, sizePx: Int = 256): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
            style.bgStart.toArgb(),
            style.bgEnd.toArgb(),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(
            RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()),
            sizePx * 0.22f,
            sizePx * 0.22f,
            paint
        )

        // Subtle glass specular highlight arc at top
        paint.shader = LinearGradient(
            0f, 0f, 0f, sizePx * 0.55f,
            android.graphics.Color.argb(65, 255, 255, 255),
            android.graphics.Color.argb(0, 255, 255, 255),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(
            RectF(0f, 0f, sizePx.toFloat(), sizePx * 0.55f),
            sizePx * 0.22f,
            sizePx * 0.22f,
            paint
        )

        // Crisp stylized phone handset silhouette
        paint.shader = null
        paint.color = style.fgTint.toArgb()
        paint.strokeWidth = sizePx * 0.105f
        paint.strokeCap = Paint.Cap.ROUND
        paint.style = Paint.Style.STROKE

        val pad = sizePx * 0.28f
        val arcRect = RectF(pad, pad, sizePx - pad, sizePx - pad)
        canvas.drawArc(arcRect, 125f, 110f, false, paint)

        paint.style = Paint.Style.FILL
        canvas.drawCircle(sizePx * 0.34f, sizePx * 0.65f, sizePx * 0.085f, paint)
        canvas.drawCircle(sizePx * 0.66f, sizePx * 0.35f, sizePx * 0.085f, paint)

        return bitmap
    }

    fun requestPinCustomShortcut(
        context: Context,
        style: AppIconStyle,
        customIconPath: String?,
        label: String = "Glass Phone"
    ): Result<Boolean> = runCatching {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            return@runCatching false
        }
        val bitmap = if (style == AppIconStyle.CUSTOM_IMAGE) {
            loadBitmap(customIconPath) ?: renderBuiltInBitmap(AppIconStyle.LIQUID_BLUE)
        } else {
            renderBuiltInBitmap(style)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
        }
        val shortcutId = "glass_phone_icon_${style.name.lowercase()}_${if (style == AppIconStyle.CUSTOM_IMAGE) System.currentTimeMillis() else "std"}"
        val shortcut = ShortcutInfoCompat.Builder(context, shortcutId)
            .setShortLabel(label)
            .setIcon(IconCompat.createWithBitmap(bitmap))
            .setIntent(intent)
            .build()

        ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }

    private fun centerCropSquare(source: Bitmap, targetSize: Int): Bitmap {
        val minDim = minOf(source.width, source.height)
        val x = (source.width - minDim) / 2
        val y = (source.height - minDim) / 2
        val cropped = Bitmap.createBitmap(source, x, y, minDim, minDim)
        val scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        if (cropped !== source && cropped !== scaled) cropped.recycle()
        return scaled
    }
}

@Composable
fun AppIconPreviewBadge(
    style: AppIconStyle,
    customIconPath: String?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val corner = size * 0.24f
    val shape = RoundedCornerShape(corner)
    val customBitmap = remember(style, customIconPath) {
        if (style == AppIconStyle.CUSTOM_IMAGE) CustomIconStorage.loadBitmap(customIconPath) else null
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (size > 60.dp) 12.dp else 3.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.22f),
                spotColor = Color.Black.copy(alpha = 0.22f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(style.bgStart, style.bgEnd))
            )
            .border(
                BorderStroke(1.dp, Color.White.copy(alpha = 0.42f)),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap.asImageBitmap(),
                contentDescription = "Custom app icon",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = style.label,
                tint = style.fgTint,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

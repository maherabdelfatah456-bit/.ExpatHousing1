package com.example.expathousing.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.example.expathousing.R
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageStorageHelper {

    private const val DRAWABLE_PREFIX = "drawable://"

    fun copyAndDownscaleImage(
        context: Context,
        sourceUri: Uri,
        subFolder: String,
        maxDimension: Int = 1080
    ): String? {
        return try {
            val resolver = context.contentResolver
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            resolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOptions)
            }

            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return null
            }

            val sampleSize = calculateInSampleSize(
                boundsOptions.outWidth,
                boundsOptions.outHeight,
                maxDimension,
                maxDimension
            )

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }
            val decodedBitmap = resolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOptions)
            } ?: return null

            val scaledBitmap = scaleDownIfNeeded(decodedBitmap, maxDimension)
            if (scaledBitmap !== decodedBitmap) {
                decodedBitmap.recycle()
            }

            val targetDir = File(context.filesDir, subFolder).apply {
                if (!exists()) mkdirs()
            }
            val targetFile = File(targetDir, "img_${UUID.randomUUID()}.jpg")
            FileOutputStream(targetFile).use { out ->
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            scaledBitmap.recycle()
            targetFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun loadApartmentImage(context: Context, imageView: ImageView, imagePath: String?) {
        val model: Any = resolveModel(context, imagePath, R.drawable.apt_interior_living)
        Glide.with(context)
            .load(model)
            .placeholder(R.drawable.apt_interior_living)
            .error(R.drawable.apt_interior_living)
            .centerCrop()
            .transition(DrawableTransitionOptions.withCrossFade(200))
            .into(imageView)
    }

    fun loadCircularAvatar(context: Context, imageView: ImageView, avatarPath: String?) {
        val model: Any = resolveModel(context, avatarPath, R.drawable.ic_avatar_placeholder)
        Glide.with(context)
            .load(model)
            .placeholder(R.drawable.ic_avatar_placeholder)
            .error(R.drawable.ic_avatar_placeholder)
            .circleCrop()
            .into(imageView)
    }

    private fun resolveModel(context: Context, path: String?, fallbackResId: Int): Any {
        if (path.isNullOrBlank()) return fallbackResId
        if (path.startsWith(DRAWABLE_PREFIX)) {
            val resName = path.removePrefix(DRAWABLE_PREFIX)
            val resId = context.resources.getIdentifier(resName, "drawable", context.packageName)
            return if (resId != 0) resId else fallbackResId
        }
        val file = File(path)
        return if (file.exists()) file else fallbackResId
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap

        val ratio = width.toFloat() / height.toFloat()
        val newWidth: Int
        val newHeight: Int
        if (ratio > 1f) {
            newWidth = maxDimension
            newHeight = (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            newHeight = maxDimension
            newWidth = (maxDimension * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }
}

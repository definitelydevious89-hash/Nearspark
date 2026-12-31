package com.example.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val MAX_AI_DIMENSION = 720
private const val MAX_STORAGE_DIMENSION = 320
private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"

data class EncodedProfilePhoto(
    val aiBitmap: Bitmap,
    val firestoreDataUri: String,
)

fun processSelectedPhoto(context: Context, uri: Uri): EncodedProfilePhoto? {
    val rawBitmap = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        return null
    } ?: return null

    val aiBitmap = scaleDownBitmap(rawBitmap, MAX_AI_DIMENSION)
    val thumbBitmap = scaleDownBitmap(rawBitmap, MAX_STORAGE_DIMENSION)

    val outputStream = ByteArrayOutputStream()
    thumbBitmap.compress(Bitmap.CompressFormat.JPEG, 72, outputStream)
    val encoded = Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    return EncodedProfilePhoto(
        aiBitmap = aiBitmap,
        firestoreDataUri = "$DATA_URI_PREFIX$encoded",
    )
}

fun scaleDownBitmap(source: Bitmap, maxEdge: Int): Bitmap {
    val width = source.width
    val height = source.height
    val longest = max(width, height)
    if (longest <= maxEdge) return source
    val ratio = maxEdge.toFloat() / longest.toFloat()
    val targetW = (width * ratio).roundToInt().coerceAtLeast(1)
    val targetH = (height * ratio).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, targetW, targetH, true)
}

fun decodeDataUriToBitmap(dataUri: String): Bitmap? {
    if (!dataUri.startsWith(DATA_URI_PREFIX)) return null
    return try {
        val base64Part = dataUri.removePrefix(DATA_URI_PREFIX)
        val bytes = Base64.decode(base64Part, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

fun readCoarseLocation(context: Context): Pair<Double, Double>? {
    val hasCoarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    if (!hasCoarse) return null

    return try {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = manager.getProviders(true)
        var bestLat: Double? = null
        var bestLon: Double? = null
        var bestAccuracy = Float.MAX_VALUE
        for (provider in providers) {
            @Suppress("MissingPermission")
            val loc = manager.getLastKnownLocation(provider)
            if (loc != null && loc.accuracy < bestAccuracy) {
                bestAccuracy = loc.accuracy
                // Round to 2 decimals (~1.1km grid) for neighborhood privacy
                bestLat = (loc.latitude * 100.0).roundToInt() / 100.0
                bestLon = (loc.longitude * 100.0).roundToInt() / 100.0
            }
        }
        if (bestLat != null && bestLon != null) bestLat to bestLon else null
    } catch (_: Exception) {
        null
    }
}

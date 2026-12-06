package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.google.firebase.Timestamp
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.max

object MediaHelper {
  private const val MAX_DIMENSION_PX = 960
  private const val TARGET_MAX_BYTES = 175_000

  fun encodeImageUriToDataUri(context: Context, uri: Uri): String? {
    return runCatching {
      val resolver = context.contentResolver
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
      val maxDim = max(bounds.outWidth, bounds.outHeight)
      var sampleSize = 1
      while (maxDim / sampleSize > MAX_DIMENSION_PX * 2) {
        sampleSize *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val raw =
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
          ?: return null

      val scale =
        if (max(raw.width, raw.height) > MAX_DIMENSION_PX) {
          MAX_DIMENSION_PX.toFloat() / max(raw.width, raw.height).toFloat()
        } else {
          1f
        }
      val bitmap =
        if (scale < 1f) {
          Bitmap.createScaledBitmap(
            raw,
            (raw.width * scale).toInt().coerceAtLeast(1),
            (raw.height * scale).toInt().coerceAtLeast(1),
            true,
          )
        } else {
          raw
        }

      var quality = 82
      val out = ByteArrayOutputStream()
      bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
      while (out.size() > TARGET_MAX_BYTES && quality > 30) {
        out.reset()
        quality -= 12
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
      }
      if (bitmap !== raw) bitmap.recycle()
      raw.recycle()

      val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
      "data:image/jpeg;base64,$b64"
    }.getOrNull()
  }

  fun decodeCoilModel(urlOrDataUri: String?): Any? {
    if (urlOrDataUri.isNullOrBlank()) return null
    if (urlOrDataUri.startsWith("data:image")) {
      val commaIdx = urlOrDataUri.indexOf(',')
      if (commaIdx <= 0 || commaIdx >= urlOrDataUri.length - 1) return null
      val b64Part = urlOrDataUri.substring(commaIdx + 1)
      return runCatching { Base64.decode(b64Part, Base64.DEFAULT) }.getOrNull()
    }
    return urlOrDataUri
  }

  fun formatRelativeTime(timestamp: Timestamp?): String {
    val ts = timestamp ?: return "Just now"
    val diffMs = System.currentTimeMillis() - ts.toDate().time
    val mins = diffMs / 60_000L
    return when {
      mins < 1 -> "Just now"
      mins < 60 -> "${mins}m"
      mins < 1440 -> "${mins / 60}h"
      mins < 10_080 -> "${mins / 1440}d"
      else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(ts.toDate())
    }
  }
}

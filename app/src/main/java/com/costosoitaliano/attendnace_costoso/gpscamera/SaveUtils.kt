package com.costosoitaliano.attendnace_costoso.gpscamera

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.google.android.gms.location.FusedLocationProviderClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*


suspend fun composeAndSave(
    ctx: Context,
    cameraBitmap: Bitmap,
    fused: FusedLocationProviderClient,
    hasLocation: Boolean,
    onDone: (Uri?) -> Unit
) = withContext(Dispatchers.IO) {
    val cr = ctx.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "CI_${System.currentTimeMillis()}.jpg")
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
    }
    val uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)

    val info = if (hasLocation) resolveLocationInfo(ctx) else LocationInfo("Unknown", 0.0, 0.0, "Unknown", "Unknown")
    val stamped = drawOverlay(cameraBitmap, info)

    uri?.let {
        cr.openOutputStream(it)?.use { stream ->
            stamped.compress(Bitmap.CompressFormat.JPEG, 92, stream)
        }
        cr.openFileDescriptor(it, "rw")?.use { pfd ->
            val exif = ExifInterface(pfd.fileDescriptor)
            if (info.lat != 0.0 && info.lon != 0.0) exif.setLatLong(info.lat, info.lon)
            exif.setAttribute(
                ExifInterface.TAG_DATETIME_ORIGINAL,
                SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.getDefault()).format(Date())
            )
            exif.saveAttributes()
        }
    }
    onDone(uri)
}

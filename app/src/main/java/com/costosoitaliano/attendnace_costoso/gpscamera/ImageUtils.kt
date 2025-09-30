package com.costosoitaliano.attendnace_costoso.gpscamera

import android.graphics.*
import androidx.camera.core.ImageProxy

fun ImageProxy.toBitmap(isFrontCamera: Boolean): Bitmap {
    val buffer = planes[0].buffer
    buffer.rewind()
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

    val rotation = imageInfo.rotationDegrees
    val matrix = Matrix().apply {
        postRotate(rotation.toFloat())
        if (isFrontCamera) postScale(-1f, 1f, bitmap.width / 2f, bitmap.height / 2f)
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

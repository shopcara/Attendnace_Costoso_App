//package com.costosoitaliano.attendnace_costoso.capturemodule
//
//import android.Manifest
//import android.content.ContentValues
//import android.content.Context
//import android.graphics.*
//import android.net.Uri
//import android.provider.MediaStore
//import android.util.Log
//import androidx.activity.compose.rememberLauncherForActivityResult
//import androidx.activity.result.contract.ActivityResultContracts
//import androidx.camera.core.*
//import androidx.camera.lifecycle.ProcessCameraProvider
//import androidx.camera.view.PreviewView
//import androidx.compose.foundation.layout.*
//import androidx.compose.material3.*
//import androidx.compose.runtime.*
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.platform.LocalContext
//import androidx.compose.ui.platform.LocalLifecycleOwner
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.viewinterop.AndroidView
//import androidx.core.content.ContextCompat
//import com.google.android.gms.location.LocationServices
//import java.io.File
//import java.io.OutputStream
//import java.text.SimpleDateFormat
//import java.util.*
//import androidx.exifinterface.media.ExifInterface
//
//data class CaptureResult(
//    val imageUri: Uri?,
//    val location: String,
//    val timestamp: String
//)
//
//// ✅ Save final image to Gallery with EXIF
//fun saveToGalleryWithExif(
//    context: Context,
//    bitmap: Bitmap,
//    fileName: String,
//    lat: Double?,
//    lon: Double?,
//    timestamp: String
//): Uri? {
//    val resolver = context.contentResolver
//    val contentValues = ContentValues().apply {
//        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
//        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
//        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AttendanceApp")
//        put(MediaStore.Images.Media.IS_PENDING, 1)
//    }
//
//    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
//    if (uri != null) {
//        resolver.openOutputStream(uri).use { out: OutputStream? ->
//            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
//        }
//
//        // ✅ Update EXIF
//        val fd = resolver.openFileDescriptor(uri, "rw")?.fileDescriptor
//        if (fd != null) {
//            val exif = ExifInterface(fd)
//            exif.setAttribute(ExifInterface.TAG_DATETIME, timestamp)
//            if (lat != null && lon != null) {
//                exif.setGpsInfo(android.location.Location("gps").apply {
//                    latitude = lat
//                    longitude = lon
//                })
//            }
//            exif.saveAttributes()
//        }
//
//        contentValues.clear()
//        contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
//        resolver.update(uri, contentValues, null, null)
//    }
//    return uri
//}
//
//// ✅ Add watermark text (location + timestamp) to bitmap
//fun addWatermarkToBitmap(original: Bitmap, locationText: String, timestamp: String): Bitmap {
//    val bitmap = original.copy(Bitmap.Config.ARGB_8888, true)
//    val canvas = Canvas(bitmap)
//
//    val paint = Paint().apply {
//        color = Color.WHITE
//        textSize = 40f
//        isAntiAlias = true
//        setShadowLayer(5f, 2f, 2f, Color.BLACK)
//    }
//
//    canvas.drawText(locationText, 20f, bitmap.height - 80f, paint)
//    canvas.drawText(timestamp, 20f, bitmap.height - 30f, paint)
//
//    return bitmap
//}
//
//@Composable
//fun CaptureScreen(
//    onResult: (CaptureResult) -> Unit
//) {
//    val context = LocalContext.current
//    val lifecycleOwner = LocalLifecycleOwner.current
//
//    // Permissions
//    val permissionLauncher = rememberLauncherForActivityResult(
//        contract = ActivityResultContracts.RequestMultiplePermissions(),
//        onResult = {}
//    )
//    LaunchedEffect(Unit) {
//        permissionLauncher.launch(
//            arrayOf(
//                Manifest.permission.CAMERA,
//                Manifest.permission.ACCESS_FINE_LOCATION
//            )
//        )
//    }
//
//    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
//    val previewView = remember { PreviewView(context) }
//
//    LaunchedEffect(Unit) {
//        val cameraProvider = ProcessCameraProvider.getInstance(context).get()
//        val preview = Preview.Builder().build().also {
//            it.setSurfaceProvider(previewView.surfaceProvider)
//        }
//
//        imageCapture = ImageCapture.Builder()
//            .setFlashMode(ImageCapture.FLASH_MODE_AUTO)
//            .build()
//
//        try {
//            cameraProvider.unbindAll()
//            cameraProvider.bindToLifecycle(
//                lifecycleOwner,
//                CameraSelector.DEFAULT_BACK_CAMERA,
//                preview,
//                imageCapture
//            )
//        } catch (exc: Exception) {
//            Log.e("CameraX", "Use case binding failed", exc)
//        }
//    }
//
//    Column(
//        modifier = Modifier.fillMaxSize(),
//        verticalArrangement = Arrangement.SpaceBetween
//    ) {
//        AndroidView(
//            factory = { previewView },
//            modifier = Modifier.weight(1f).fillMaxWidth()
//        )
//
//        Button(
//            onClick = {
//                val photoFile = File(
//                    context.cacheDir,
//                    "capture_${System.currentTimeMillis()}.jpg"
//                )
//                val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
//
//                imageCapture?.takePicture(
//                    outputOptions,
//                    ContextCompat.getMainExecutor(context),
//                    object : ImageCapture.OnImageSavedCallback {
//                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
//                            val fused = LocationServices.getFusedLocationProviderClient(context)
//                            fused.lastLocation.addOnSuccessListener { loc ->
//                                val locationText = if (loc != null) {
//                                    "Lat: ${loc.latitude}, Lng: ${loc.longitude}"
//                                } else "No location"
//
//                                val timestamp = SimpleDateFormat(
//                                    "yyyy-MM-dd HH:mm:ss",
//                                    Locale.getDefault()
//                                ).format(Date())
//
//                                // ✅ Apply watermark on bitmap
//                                val bitmap = BitmapFactory.decodeFile(photoFile.absolutePath)
//                                val watermarkedBitmap = addWatermarkToBitmap(bitmap, locationText, timestamp)
//
//                                // ✅ Save to Gallery with EXIF
//                                val uri = saveToGalleryWithExif(
//                                    context,
//                                    watermarkedBitmap,
//                                    "attendance_${System.currentTimeMillis()}.jpg",
//                                    loc?.latitude,
//                                    loc?.longitude,
//                                    timestamp
//                                )
//
//                                onResult(CaptureResult(uri, locationText, timestamp))
//                            }
//                        }
//
//                        override fun onError(exc: ImageCaptureException) {
//                            Log.e("CameraX", "Photo capture failed: ${exc.message}", exc)
//                        }
//                    }
//                )
//            },
//            modifier = Modifier.fillMaxWidth().padding(16.dp)
//        ) {
//            Text("Capture Image with Location & Time")
//        }
//    }
//}

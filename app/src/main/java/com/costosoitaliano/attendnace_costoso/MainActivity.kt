//package com.costosoitaliano.attendnace_costoso
//
//import android.Manifest
//import android.content.ContentValues
//import android.content.pm.PackageManager
//import android.graphics.*
//import android.net.Uri
//import android.os.Build
//import android.os.Bundle
//import android.provider.MediaStore
//import android.util.Log
//import androidx.activity.ComponentActivity
//import androidx.activity.compose.setContent
//import androidx.activity.result.contract.ActivityResultContracts
//import androidx.camera.core.*
//import androidx.camera.lifecycle.ProcessCameraProvider
//import androidx.camera.view.PreviewView
//import androidx.compose.foundation.layout.*
//import androidx.compose.material3.*
//import androidx.compose.runtime.*
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.platform.LocalContext
//import androidx.compose.ui.platform.LocalLifecycleOwner
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.viewinterop.AndroidView
//import androidx.core.content.ContextCompat
//import androidx.exifinterface.media.ExifInterface
//import com.google.android.gms.location.LocationServices
//import kotlinx.coroutines.Dispatchers
//import kotlinx.coroutines.launch
//import kotlinx.coroutines.suspendCancellableCoroutine
//import kotlinx.coroutines.withContext
//import java.text.SimpleDateFormat
//import java.time.ZoneId
//import java.time.ZonedDateTime
//import java.time.format.DateTimeFormatter
//import java.util.Locale
//import java.util.concurrent.ExecutorService
//import java.util.concurrent.Executors
//import androidx.lifecycle.lifecycleScope
//import android.location.Location
//import androidx.activity.compose.rememberLauncherForActivityResult
//import awaitNullable
//import android.view.Surface
//import kotlin.coroutines.resume
//import kotlin.math.max
//
//class MainActivity : ComponentActivity() {
//    private lateinit var cameraExecutor: ExecutorService
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        cameraExecutor = Executors.newSingleThreadExecutor()
//
//        setContent {
//            MaterialTheme(colorScheme = darkColorScheme()) {
//                Surface(Modifier.fillMaxSize()) {
//                    CameraScreen()
//                }
//            }
//        }
//    }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        cameraExecutor.shutdown()
//    }
//}
//
//@Composable
//fun CameraScreen() {
//    val context = LocalContext.current
//    val lifecycleOwner = LocalLifecycleOwner.current
//
//    var hasCamera by remember { mutableStateOf(false) }
//    var hasLocation by remember { mutableStateOf(false) }
//
//    val launcher = rememberLauncherForActivityResult(
//        contract = ActivityResultContracts.RequestMultiplePermissions()
//    ) { map ->
//        hasCamera = map[Manifest.permission.CAMERA] == true
//        hasLocation = (map[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
//                (map[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
//    }
//
//
//    LaunchedEffect(Unit) {
//        val toAsk = buildList {
//            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.CAMERA)
//            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.ACCESS_FINE_LOCATION)
//            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.ACCESS_COARSE_LOCATION)
//            if (Build.VERSION.SDK_INT >= 33 &&
//                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED
//            ) add(Manifest.permission.READ_MEDIA_IMAGES)
//        }
//        if (toAsk.isNotEmpty()) launcher.launch(toAsk.toTypedArray()) else {
//            hasCamera = true; hasLocation = true
//        }
//    }
//
//    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
//
//    Column(Modifier.fillMaxSize()) {
//        AndroidView(
//            modifier = Modifier.weight(1f),
//            factory = { ctx ->
//                val previewView = PreviewView(ctx)
//                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
//                cameraProviderFuture.addListener({
//                    val cameraProvider = cameraProviderFuture.get()
//                    val preview = Preview.Builder().build().also {
//                        it.setSurfaceProvider(previewView.surfaceProvider)
//                    }
//                    val rotation = previewView.display?.rotation ?: Surface.ROTATION_0
//
//                    imageCapture = ImageCapture.Builder()
//                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
//                        .setTargetRotation(rotation)
//                        .build()
//                    try {
//                        cameraProvider.unbindAll()
//                        cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, imageCapture)
//                    } catch (e: Exception) {
//                        Log.e("GPSCam", "Bind failed", e)
//                    }
//                }, ContextCompat.getMainExecutor(ctx))
//                previewView
//            }
//        )
//
//        CaptureBar(imageCapture = imageCapture, hasLocation = hasLocation)
//    }
//}
//
//@Composable
//private fun CaptureBar(imageCapture: ImageCapture?, hasLocation: Boolean) {
//    val ctx = LocalContext.current
//    val fused = remember { LocationServices.getFusedLocationProviderClient(ctx) }
//
//    var saving by remember { mutableStateOf(false) }
//    var lastSavedUri by remember { mutableStateOf<Uri?>(null) }
//
//    Column(
//        Modifier
//            .fillMaxWidth()
//            .padding(
//                bottom = WindowInsets.navigationBars
//                    .asPaddingValues()
//                    .calculateBottomPadding() + 16.dp
//            ),
//        horizontalAlignment = Alignment.CenterHorizontally
//    ) {
//        if (lastSavedUri != null) {
//            Text("Saved: $lastSavedUri", modifier = Modifier.padding(top = 6.dp))
//        }
//        Button(
//            onClick = {
//                val ic = imageCapture ?: return@Button
//                saving = true
//
//                ic.takePicture(ContextCompat.getMainExecutor(ctx), object : ImageCapture.OnImageCapturedCallback() {
//                    override fun onCaptureSuccess(image: ImageProxy) {
//
//                        val bitmap = image.toBitmap(isFrontCamera = true)
//                        image.close()
//
//                        (ctx as ComponentActivity).lifecycleScope.launch {
//                            composeAndSave(ctx, bitmap, fused, hasLocation) { uri ->
//                                lastSavedUri = uri
//                                saving = false
//                            }
//                        }
//                    }
//                    override fun onError(exception: ImageCaptureException) {
//                        Log.e("GPSCam", "Capture error", exception)
//                        saving = false
//                    }
//                })
//
//            },
//            enabled = !saving,
//            modifier = Modifier.padding(vertical = 8.dp)
//        ) {
//            Text(if (saving) "Saving…" else "Capture")
//        }
//    }
//}
//
//
//private fun ImageProxy.toBitmap(isFrontCamera: Boolean): Bitmap {
//    val buffer = planes[0].buffer
//    buffer.rewind()
//    val bytes = ByteArray(buffer.remaining())
//    buffer.get(bytes)
//    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
//
//    // Correct rotation & mirroring
//    val rotation = imageInfo.rotationDegrees
//    val matrix = Matrix().apply {
//        postRotate(rotation.toFloat())
//
//        if (isFrontCamera) {
//            // Mirror for front camera
//            postScale(-1f, 1f, bitmap.width / 2f, bitmap.height / 2f)
//        }
//    }
//
//    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
//}
//
//
//
//private data class LocationInfo(
//    val address: String,
//    val lat: Double,
//    val lon: Double,
//    val timeText: String,
//    val gmtOffset: String
//)
//
//private suspend fun resolveLocationInfo(ctx: android.content.Context): LocationInfo = withContext(Dispatchers.IO) {
//    val fused = LocationServices.getFusedLocationProviderClient(ctx)
//
//    val loc = try {
//        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
//            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
//        ) {
//            fused.awaitNullable(ctx)
//        } else null
//    } catch (_: SecurityException) {
//        null
//    }
//
//    val lat = loc?.latitude ?: 0.0
//    val lon = loc?.longitude ?: 0.0
//
//    val geocoder = android.location.Geocoder(ctx, Locale.getDefault())
//    val addr = try {
//        geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()?.let { a ->
//            buildString {
//                append(a.subLocality ?: a.locality ?: "")
//                if (!isEmpty()) append(", ")
//                append(a.adminArea ?: "")
//                append(", India")
//            }
//        } ?: "Unknown"
//    } catch (e: Exception) { "Unknown" }
//
//    val now = ZonedDateTime.now()
//    val timeText = now.format(DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a"))
//    val offset = ZoneId.systemDefault().rules.getOffset(now.toInstant()).id // e.g. "+05:30"
//
//    LocationInfo(address = addr, lat = lat, lon = lon, timeText = timeText, gmtOffset = offset)
//}
//
//private suspend fun composeAndSave(
//    ctx: android.content.Context,
//    cameraBitmap: Bitmap,
//    fused: com.google.android.gms.location.FusedLocationProviderClient,
//    hasLocation: Boolean,
//    onDone: (Uri?) -> Unit
//) {
//    val cr = ctx.contentResolver
//    val values = ContentValues().apply {
//        put(MediaStore.Images.Media.DISPLAY_NAME, "CI_${System.currentTimeMillis()}.jpg")
//        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
//    }
//    val uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
//
//    val info = if (hasLocation) resolveLocationInfo(ctx) else LocationInfo("Unknown", 0.0, 0.0, "Unknown", "Unknown")
//    val stamped = drawOverlay(cameraBitmap, info)
//
//    uri?.let {
//        cr.openOutputStream(it)?.use { stream ->
//            stamped.compress(Bitmap.CompressFormat.JPEG, 92, stream)
//        }
//        cr.openFileDescriptor(it, "rw")?.use { pfd ->
//            val exif = ExifInterface(pfd.fileDescriptor)
//            if (info.lat != 0.0 && info.lon != 0.0) exif.setLatLong(info.lat, info.lon)
//            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.getDefault()).format(java.util.Date()))
//            exif.saveAttributes()
//        }
//    }
//    onDone(uri)
//}
//
//private fun drawOverlay(src: Bitmap, info: LocationInfo): Bitmap {
//    val w = src.width
//    val h = src.height
//    val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
//    val c = Canvas(result)
//    c.drawBitmap(src, 0f, 0f, null)
//
//    // Panel height
//    val panelHeight = (h * 0.20f).coerceAtLeast(400f)
//    val panelTop = h - panelHeight
//
//    // Background overlay
//    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
//        color = Color.parseColor("#E61F1F1F")
//    }
//    c.drawRect(0f, panelTop, w.toFloat(), h.toFloat(), bgPaint)
//
//    // Scaling factor
//    val scaleFactor = max(w, h) / 1080f
//    val titleSizeRaw = 20f * scaleFactor
//    val textSizeRaw = 20f * scaleFactor
//    val badgeSizeRaw = 20f * scaleFactor
//
//    // (Optional) You can *not* clamp, or clamp more loosely
//    // If you clamp too aggressively, increasing raw sizes may not take effect
//    // Here I remove the minimum clamp entirely for demonstration
//    val actualTitleSize = titleSizeRaw
//    val actualTextSize = textSizeRaw
//    val actualBadgeSize = badgeSizeRaw
//
//    // Debug logging (if in Android) — helps you see what sizes are computed
//    Log.d("GPSOverlay", "scaleFactor=$scaleFactor, titleSizeRaw=$titleSizeRaw, textSizeRaw=$textSizeRaw")
//
//    // Padding / layout
//    val horizontalPadding = w * 0.05f
//    val verticalPadding = h * 0.04f
//    val lineSpacingFactor = 0.3f // 30% of text height
//
//    // Paints
//    val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
//
//    val titlePaint = Paint(white).apply {
//        textSize = actualTitleSize
//        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
//    }
//    val textPaint = Paint(white).apply {
//        textSize = actualTextSize
//        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
//    }
//    val badgePaint = Paint(white).apply {
//        textSize = actualBadgeSize
//        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
//    }
//
//    // Prepare the strings
//    val title = if (info.address.length > 40) {
//        info.address.substring(0, 40) + "..."
//    } else info.address
//    val coord = "Lat: ${"%.6f".format(Locale.US, info.lat)}  Long: ${"%.6f".format(Locale.US, info.lon)}"
//    val time = info.timeText
//    val gmt = "GMT ${info.gmtOffset}"
//
//    // Use FontMetrics to compute text height more accurately
//    fun heightFromFM(p: Paint): Float {
//        val fm = p.fontMetrics
//        return fm.descent - fm.ascent  // includes full vertical span
//    }
//    val titleHeight = heightFromFM(titlePaint)
//    val textHeight = heightFromFM(textPaint)
//
//    // Starting Y position
//    var currentY = panelTop + verticalPadding - titlePaint.fontMetrics.ascent
//    // (Note: subtract ascent so the text baseline positions correctly)
//
//    // Draw title
//    c.drawText(title, horizontalPadding, currentY, titlePaint)
//    currentY += titleHeight + (titleHeight * lineSpacingFactor)
//
//    // Draw coordinates
//    c.drawText(coord, horizontalPadding, currentY, textPaint)
//    currentY += textHeight + (textHeight * lineSpacingFactor)
//
//    // Draw time
//    c.drawText(time, horizontalPadding, currentY, textPaint)
//    currentY += textHeight + (textHeight * lineSpacingFactor)
//
//    // Draw GMT
//    c.drawText(gmt, horizontalPadding, currentY, textPaint)
//
//    // Draw badge
//    val badgeText = "GPS Map Camera"
//    val badgeTextWidth = badgePaint.measureText(badgeText)
//    val badgeBgPadding = actualBadgeSize * 0.8f
//    val badgeRect = RectF(
//        w - badgeTextWidth - badgeBgPadding * 2 - horizontalPadding,
//        panelTop + verticalPadding,
//        w - horizontalPadding,
//        panelTop + verticalPadding + actualBadgeSize + badgeBgPadding * 2
//    )
//
//    val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
//        color = Color.parseColor("#CC2196F3")
//    }
//    val cornerRadius = actualBadgeSize * 0.5f
//    c.drawRoundRect(badgeRect, cornerRadius, cornerRadius, badgeBgPaint)
//
//    c.drawText(
//        badgeText,
//        badgeRect.left + badgeBgPadding,
//        badgeRect.top + badgeBgPadding - badgePaint.fontMetrics.ascent,
//        badgePaint
//    )
//
//    return result
//}


package com.costosoitaliano.attendnace_costoso

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import com.costosoitaliano.attendnace_costoso.gpscamera.CameraScreen
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val cameraExecutor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface {
                    CameraScreen(cameraExecutor)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}


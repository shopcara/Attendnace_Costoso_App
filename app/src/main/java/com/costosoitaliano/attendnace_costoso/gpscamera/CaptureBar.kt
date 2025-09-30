package com.costosoitaliano.attendnace_costoso.gpscamera

import android.net.Uri
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch

@Composable
fun CaptureBar(imageCapture: ImageCapture?, hasLocation: Boolean) {
    val ctx = LocalContext.current
    val fused = remember { LocationServices.getFusedLocationProviderClient(ctx) }

    var saving by remember { mutableStateOf(false) }
    var lastSavedUri by remember { mutableStateOf<Uri?>(null) }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(
                bottom = WindowInsets.navigationBars
                    .asPaddingValues()
                    .calculateBottomPadding() + 16.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (lastSavedUri != null) {
            Text("Saved: $lastSavedUri", modifier = Modifier.padding(top = 6.dp))
        }
        Button(
            onClick = {
                val ic = imageCapture ?: return@Button
                saving = true

                ic.takePicture(
                    ContextCompat.getMainExecutor(ctx),
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            val bitmap = image.toBitmap(isFrontCamera = true)
                            image.close()

                            (ctx as ComponentActivity).lifecycleScope.launch {
                                composeAndSave(ctx, bitmap, fused, hasLocation) { uri ->
                                    lastSavedUri = uri
                                    saving = false
                                }
                            }
                        }

                        override fun onError(exception: ImageCaptureException) {
                            Log.e("GPSCam", "Capture error", exception)
                            saving = false
                        }
                    })
            },
            enabled = !saving,
            modifier = Modifier.padding(8.dp)
        ) {
            Text(if (saving) "Saving…" else "Capture")
        }
    }
}

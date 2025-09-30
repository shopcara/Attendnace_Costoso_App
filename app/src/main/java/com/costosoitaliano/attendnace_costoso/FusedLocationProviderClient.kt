import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import android.location.Location
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

suspend fun FusedLocationProviderClient.awaitNullable(ctx: Context): Location? =
    suspendCancellableCoroutine { cont ->
        try {
            val hasPermission = ContextCompat.checkSelfPermission(
                ctx,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        ctx,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED

            if (!hasPermission) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }

            this.lastLocation
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resume(null) }

        } catch (se: SecurityException) {
            cont.resume(null) // fallback if permission somehow missing
        }
    }

package io.github.shaoxianshi.gallery.ui.gallery

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat

/** 扫描前的权限申请。返回一个可反复调用的“开始扫描”动作。 */
@Composable
internal fun rememberLibraryScanStarter(
    context: Context,
    onStart: () -> Unit,
): () -> Unit {
    var pending by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        pending = false
        onStart()
    }
    return {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!granted(context, Manifest.permission.POST_NOTIFICATIONS)) {
                permissions += Manifest.permission.POST_NOTIFICATIONS
            }
            if (!granted(context, Manifest.permission.READ_MEDIA_IMAGES)) {
                permissions += Manifest.permission.READ_MEDIA_IMAGES
            }
            if (!granted(context, Manifest.permission.READ_MEDIA_VIDEO)) {
                permissions += Manifest.permission.READ_MEDIA_VIDEO
            }
        } else if (!granted(context, Manifest.permission.READ_EXTERNAL_STORAGE)) {
            permissions += Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            !granted(context, Manifest.permission.ACCESS_MEDIA_LOCATION)
        ) {
            permissions += Manifest.permission.ACCESS_MEDIA_LOCATION
        }
        if (permissions.isEmpty()) {
            onStart()
        } else {
            pending = true
            launcher.launch(permissions.toTypedArray())
        }
    }
}

private fun granted(context: Context, permission: String): Boolean {
    return ContextCompat.checkSelfPermission(context, permission) ==
        PackageManager.PERMISSION_GRANTED
}

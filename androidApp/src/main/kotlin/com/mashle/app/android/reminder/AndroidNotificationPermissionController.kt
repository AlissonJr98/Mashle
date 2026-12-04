package com.mashle.app.android.reminder

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.mashle.app.domain.reminder.NotificationPermissionController

/**
 * Controlador Android para solicitar POST_NOTIFICATIONS no Android 13+ de forma amigável.
 */
class AndroidNotificationPermissionController(
    private val activity: AppCompatActivity
) : NotificationPermissionController {

    private var pendingCallback: ((Boolean) -> Unit)? = null

    private val launcher: ActivityResultLauncher<String> =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            pendingCallback?.invoke(granted)
            pendingCallback = null
        }

    override fun hasPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            activity,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    override fun requestPermission(onResult: (granted: Boolean) -> Unit) {
        if (hasPermission()) {
            onResult(true)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingCallback = onResult
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onResult(true)
        }
    }
}

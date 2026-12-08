package com.scareaway.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.scareaway.app.ui.MainViewModel
import com.scareaway.app.ui.ScareAwayApp
import com.scareaway.app.ui.UiEvent
import com.scareaway.app.ui.theme.ScareAwayTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private var notificationsEnabled by mutableStateOf(true)

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            refreshNotificationState()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        // Hardware volume keys control the alarm stream while the app is open.
        volumeControlStream = AudioManager.STREAM_ALARM

        setContent {
            ScareAwayTheme {
                ScareAwayApp(viewModel = viewModel, notificationsEnabled = notificationsEnabled)
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.events.collect { event -> handleEvent(event) }
            }
        }

        if (savedInstanceState == null) requestNotificationPermissionIfNeeded()
    }

    override fun onResume() {
        super.onResume()
        refreshNotificationState()
    }

    private fun handleEvent(event: UiEvent) {
        when (event) {
            is UiEvent.OpenDialer -> openDialer(event.number)
            is UiEvent.ShowMessage -> Toast.makeText(this, event.text, Toast.LENGTH_LONG).show()
        }
    }

    /**
     * ACTION_DIAL only opens the phone app with the number filled in. It never places the call
     * and needs no CALL_PHONE permission: the user has to press the call button themselves.
     */
    private fun openDialer(number: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
        try {
            startActivity(intent)
            viewModel.onDialerOpened()
        } catch (e: ActivityNotFoundException) {
            viewModel.onDialerFailed()
            Toast.makeText(this, "No phone app found. Dial $number manually.", Toast.LENGTH_LONG).show()
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun refreshNotificationState() {
        notificationsEnabled = NotificationManagerCompat.from(this).areNotificationsEnabled()
    }
}

package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.data.model.AppScreen
import com.example.notifications.BorrasonNotificationHelper
import com.example.ui.DeliveryViewModel
import com.example.ui.TezEdaApp

class MainActivity : ComponentActivity() {
    private val viewModel: DeliveryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        BorrasonNotificationHelper.ensureChannel(this)
        handleNotificationIntent(intent)
        setContent {
            TezEdaApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(BorrasonNotificationHelper.EXTRA_OPEN_NOTIFICATIONS, false) == true) {
            viewModel.navigateTo(AppScreen.Notifications)
            intent.removeExtra(BorrasonNotificationHelper.EXTRA_OPEN_NOTIFICATIONS)
        }
    }
}

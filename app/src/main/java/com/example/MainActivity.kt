package com.example

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.DialerTab
import com.example.ui.DialerViewModel
import com.example.ui.PakDialApp
import com.example.ui.theme.PakDialProTheme

class MainActivity : ComponentActivity() {

    private val viewModel: DialerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        handleIncomingDialIntent(intent)
        setContent {
            PakDialProTheme {
                PakDialApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingDialIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDefaultDialerStatus()
    }

    private fun handleIncomingDialIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_DIAL || intent?.action == Intent.ACTION_VIEW) {
            val data: Uri? = intent.data
            if (data?.scheme == "tel") {
                val number = data.schemeSpecificPart
                if (!number.isNullOrBlank()) {
                    viewModel.setDialedNumber(number)
                    viewModel.selectTab(DialerTab.KEYPAD)
                }
            }
        }
    }
}

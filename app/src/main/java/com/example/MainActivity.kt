package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppContainer
import com.example.data.configureAppCheck
import com.example.ui.PilotTabApp
import com.example.ui.viewmodel.PilotTabViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val container = AppContainer(applicationContext)
        val viewModel = ViewModelProvider(
            this,
            PilotTabViewModel.Factory(container)
        )[PilotTabViewModel::class.java]

        setContent {
            PilotTabApp(viewModel = viewModel)
        }
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.MellaDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.MellaRepository
import com.example.location.LocationHelper
import com.example.ui.MellaApp
import com.example.ui.MellaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = MellaDatabase.getInstance(applicationContext)
        val prefs = PreferencesManager(applicationContext)
        val repository = MellaRepository(db.mellaDao(), prefs)
        val locationHelper = LocationHelper(applicationContext)
        val viewModel = ViewModelProvider(
            this,
            MellaViewModel.Factory(repository, locationHelper)
        )[MellaViewModel::class.java]

        setContent {
            MellaApp(viewModel = viewModel)
        }
    }
}

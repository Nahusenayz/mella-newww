package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.MellaDatabase
import com.example.data.local.PreferencesManager
import com.example.data.remote.MellaFirestoreDataSource
import com.example.data.remote.PendingSignupStore
import com.example.data.remote.signOutGoogle
import com.example.data.repository.MellaRepository
import com.example.location.LocationHelper
import com.example.ui.MellaApp
import com.example.ui.MellaViewModel
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.theme.MellaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val auth = remember { Firebase.auth }
            val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
            val user = currentUser

            if (user == null) {
                MellaTheme {
                    GoogleAuthScreen(onAuthSuccess = { /* AuthStateListener drives navigation */ })
                }
            } else {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }

                key(user.uid) {
                    val mellaViewModel: MellaViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val databaseId = app.getString(R.string.firestore_database_id)
                                val firestore = FirebaseFirestore.getInstance(databaseId)
                                val cloud = MellaFirestoreDataSource(firestore, auth)
                                val roomDb = MellaDatabase.getInstance(app)
                                val prefs = PreferencesManager(app)
                                val repository = MellaRepository(roomDb.mellaDao(), prefs)
                                val locationHelper = LocationHelper(app)
                                val pendingSignup = PendingSignupStore.consume(app)
                                MellaViewModel(
                                    repository = repository,
                                    locationHelper = locationHelper,
                                    cloud = cloud,
                                    currentUserId = user.uid,
                                    firebaseUser = user,
                                    pendingSignup = pendingSignup
                                )
                            }
                        }
                    )
                    MellaApp(
                        viewModel = mellaViewModel,
                        onSignOut = {
                            signOutGoogle(
                                credentialManager = credentialManager,
                                scope = scope
                            )
                        }
                    )
                }
            }
        }
    }
}

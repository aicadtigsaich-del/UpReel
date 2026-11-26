package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.UpReelRepository
import com.example.data.firebase.signOutUser
import com.example.data.model.UiState
import com.example.data.preferences.ThemePreferencesRepository
import com.example.ui.components.UpReelBrandBadge
import com.example.ui.navigation.UpReelMainScaffold
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.UpReelTheme
import com.example.ui.viewmodel.UpReelViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppContent()
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        UpReelTheme(darkTheme = true) {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                }
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedUpReelSession(user = user)
        }
    }
}

@Composable
private fun AuthenticatedUpReelSession(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: UpReelViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                UpReelViewModel(
                    repository = UpReelRepository(db),
                    themePrefs = ThemePreferencesRepository(app.applicationContext),
                    currentUserId = user.uid
                )
            }
        }
    )

    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()

    UpReelTheme(darkTheme = darkMode) {
        when (val state = profileState) {
            UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBlack),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        UpReelBrandBadge(showTagline = true)
                        CircularProgressIndicator(color = CrimsonRed)
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBlack),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.message,
                            color = CrispWhite,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { signOutUser(credentialManager, scope) },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = CrispWhite)
                        ) {
                            Text("Sign Out & Retry")
                        }
                    }
                }
            }

            is UiState.Success -> {
                val profile = state.data
                if (profile == null) {
                    OnboardingProfileScreen(
                        suggestedName = user.displayName.orEmpty(),
                        suggestedEmail = user.email.orEmpty(),
                        suggestedAvatarUrl = user.photoUrl?.toString().orEmpty(),
                        onCreateProfile = { username, displayName, bio, avatarUrl, onDone ->
                            viewModel.createAccountProfile(
                                username = username,
                                displayName = displayName,
                                bio = bio,
                                avatarUrl = avatarUrl,
                                email = user.email.orEmpty(),
                                onComplete = onDone
                            )
                        },
                        onSignOut = { signOutUser(credentialManager, scope) }
                    )
                } else {
                    UpReelMainScaffold(viewModel = viewModel)
                }
            }
        }
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiFriendsRepository
import com.example.data.ChatSettings
import com.example.data.RosChatRepository
import com.example.data.SettingsStore
import com.example.data.configureAppCheck
import com.example.ui.ChatViewModel
import com.example.ui.RosChatApp
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.RosChatTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must execute BEFORE setContent, ViewModels, or any Firebase.ai/Firestore calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val settingsStore = SettingsStore(applicationContext)
        val repository = RosChatRepository(applicationContext)
        val aiRepository = AiFriendsRepository()

        setContent {
            val settings by settingsStore.settingsFlow
                .collectAsStateWithLifecycle(initialValue = ChatSettings())

            RosChatTheme(settings = settings) {
                var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose {
                        Firebase.auth.removeAuthStateListener(listener)
                    }
                }

                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                } else {
                    key(user.uid) {
                        val vm: ChatViewModel = viewModel(
                            key = user.uid,
                            factory = viewModelFactory {
                                initializer {
                                    ChatViewModel(
                                        currentUserId = user.uid,
                                        defaultDisplayName = user.displayName ?: "",
                                        defaultEmail = user.email ?: "",
                                        repository = repository,
                                        aiRepository = aiRepository,
                                        settingsStore = settingsStore
                                    )
                                }
                            }
                        )
                        RosChatApp(
                            viewModel = vm,
                            onSignedOut = {
                                currentUser = Firebase.auth.currentUser
                            }
                        )
                    }
                }
            }
        }
    }
}

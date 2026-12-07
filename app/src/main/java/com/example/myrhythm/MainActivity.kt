package com.example.myrhythm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val authViewModel = ViewModelProvider(this)[
            AuthViewModel::class.java
        ]

        setContent {
            RhythmTheme {
                val snackbar = remember {
                    SnackbarHostState()
                }

                val message = authViewModel.message

                LaunchedEffect(message) {
                    if (message != null) {
                        snackbar.showSnackbar(message)

                        if (authViewModel.message == message) {
                            authViewModel.clearMessage()
                        }
                    }
                }

                Scaffold(
                    snackbarHost = {
                        SnackbarHost(snackbar)
                    }
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (authViewModel.signedIn) Modifier
                                else Modifier.padding(padding).imePadding()
                            )
                    ) {
                        if (authViewModel.signedIn) {
                            // Разрешение на уведомления и FCM-токен.
                            PushSetup()

                            key(authViewModel.ownerKey) {
                                UserSession(authViewModel)
                            }
                        } else {
                            AuthScreen(authViewModel)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun UserSession(
        authViewModel: AuthViewModel
    ) {
        val sessionOwner = authViewModel.sessionStoreOwner

        val ownerKey = authViewModel.ownerKey

        val factory = remember(ownerKey) {
            object : ViewModelProvider.Factory {

                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(
                    modelClass: Class<T>
                ): T {
                    require(
                        modelClass.isAssignableFrom(
                            RhythmViewModel::class.java
                        )
                    )

                    return RhythmViewModel(
                        application,
                        ownerKey
                    ) as T
                }
            }
        }

        val rhythmViewModel: RhythmViewModel = viewModel(
            viewModelStoreOwner = sessionOwner,
            key = "rhythm_${ownerKey}",
            factory = factory
        )

        MyRhythmApp(
            viewModel = rhythmViewModel,
            authViewModel = authViewModel
        )
    }
}
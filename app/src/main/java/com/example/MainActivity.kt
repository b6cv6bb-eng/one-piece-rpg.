package com.example

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import com.example.firebase.configureAppCheck
import com.example.ui.MainAppScaffold
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.GrandLineTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

                val previousHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            Log.e("GRAND_LINE_CRASH", "Erro fatal na thread ${thread.name}", error)
            previousHandler?.uncaughtException(thread, error)
        }

        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
    Log.e("GRAND_LINE_CRASH", "Erro fatal na thread ${thread.name}", error)
        }
        
        // Mandatory Step 1: Configure App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            GrandLineTheme {
                AuthScreen(onAuthSuccess = {})
            }
        }
    }
}

@Composable
fun GrandLineAppRoot(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }

        auth.addAuthStateListener(listener)

        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            MainAppScaffold(currentUserId = user.uid)
        }
    }
}

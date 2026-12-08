package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.SessionPreferences
import com.example.data.local.TimetableDatabase
import com.example.data.repository.GeminiApiAiRepository
import com.example.data.repository.TimetableRepository
import com.example.ui.screens.MainAppShell
import com.example.ui.screens.SsoAuthScreen
import com.example.ui.theme.SsoTimetableTheme
import com.example.ui.viewmodel.TimetableViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SsoTimetableTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val vm: TimetableViewModel = viewModel(
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                    "APPLICATION_KEY missing"
                                }
                                val db = TimetableDatabase.getInstance(app)
                                val prefs = SessionPreferences(app)
                                val repo = TimetableRepository(db.timetableDao(), prefs)
                                val aiRepo = GeminiApiAiRepository(repo)
                                TimetableViewModel(repo, aiRepo)
                            }
                        }
                    )
                    val uiState by vm.uiState.collectAsStateWithLifecycle()
                    val chatState by vm.chatState.collectAsStateWithLifecycle()

                    when {
                        uiState.isLoading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        uiState.signedInFaculty == null -> {
                            SsoAuthScreen(
                                facultyList = uiState.allFaculty,
                                onSelectFaculty = vm::signInWithSso,
                                onSignInWithInput = vm::signInByEmailOrBadge
                            )
                        }
                        else -> {
                            MainAppShell(
                                uiState = uiState,
                                chatState = chatState,
                                viewModel = vm
                            )
                        }
                    }
                }
            }
        }
    }
}

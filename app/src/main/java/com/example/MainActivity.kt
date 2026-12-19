package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.signOut
import com.example.data.JarvisFirestoreRepository
import com.example.data.configureAppCheck
import com.example.ui.JarvisViewModel
import com.example.ui.components.HudBackground
import com.example.ui.components.JarvisBottomBar
import com.example.ui.components.JarvisNavRail
import com.example.ui.components.JarvisTab
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CoreScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.JarvisTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )

        setContent {
            JarvisTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val user = currentUser!!
        val uid = user.uid
        key(uid) {
            AuthenticatedJarvisApp(
                uid = uid,
                email = user.email,
                displayName = user.displayName
            )
        }
    }
}

@Composable
private fun AuthenticatedJarvisApp(
    uid: String,
    email: String?,
    displayName: String?
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Always resolve the provisioned named database ID from firebase_applet_config.xml
    val firestoreRepo = remember(appContext) {
        val dbId = appContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(dbId)
        JarvisFirestoreRepository(db)
    }

    val viewModel: JarvisViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                JarvisViewModel(
                    appContext = appContext,
                    firestoreRepository = firestoreRepo,
                    currentUserId = uid,
                    userEmail = email,
                    userDisplayName = displayName
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: JarvisTab.CORE.route

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onForegroundChanged(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.onForegroundChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updateMicPermission(granted, permanentlyDenied = !granted)
        if (!granted) {
            val isBn = uiState.settings.languageMode.isBengaliUi
            viewModel.showError(
                if (isBn) "ভয়েস ইনপুটের জন্য মাইক্রোফোন অনুমতি প্রয়োজন।"
                else "Microphone permission is needed for voice input and wake word detection."
            )
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.updateMicPermission(granted)
    }

    fun onMicTrigger() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            viewModel.updateMicPermission(true)
            viewModel.toggleListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun navigateTo(tab: JarvisTab) {
        navController.navigate(tab.route) {
            popUpTo(JarvisTab.CORE.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    HudBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            val navHostContent: @Composable (Modifier) -> Unit = { contentModifier ->
                NavHost(
                    navController = navController,
                    startDestination = JarvisTab.CORE.route,
                    modifier = contentModifier
                ) {
                    composable(JarvisTab.CORE.route) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            CoreScreen(
                                uiState = uiState,
                                onMicClick = ::onMicTrigger,
                                onStopSpeaking = viewModel::stopSpeaking,
                                onReplayLast = {
                                    uiState.lastAssistantMessage?.let(viewModel::speakMessage)
                                },
                                onToggleLanguage = viewModel::cycleLanguageMode,
                                onOpenChat = { navigateTo(JarvisTab.CHAT) },
                                onQuickPrompt = { prompt -> viewModel.sendPrompt(prompt) },
                                onRetryError = viewModel::retryLastFailedPrompt,
                                onDismissError = viewModel::dismissError
                            )
                        }
                    }

                    composable(JarvisTab.CHAT.route) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            ChatScreen(
                                uiState = uiState,
                                onComposerChange = viewModel::updateComposerText,
                                onSend = viewModel::sendComposerMessage,
                                onMicClick = ::onMicTrigger,
                                onSpeakMessage = viewModel::speakMessage,
                                onQuickPrompt = { prompt -> viewModel.sendPrompt(prompt) },
                                onClearChat = viewModel::clearConversation,
                                onToggleLanguage = viewModel::cycleLanguageMode,
                                onRetryError = viewModel::retryLastFailedPrompt,
                                onDismissError = viewModel::dismissError
                            )
                        }
                    }

                    composable(JarvisTab.SETTINGS.route) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            SettingsScreen(
                                uiState = uiState,
                                onSelectLanguage = viewModel::setLanguageMode,
                                onToggleAutoSpeak = viewModel::setAutoSpeak,
                                onSpeechRateChange = viewModel::setSpeechRate,
                                onSpeechPitchChange = viewModel::setSpeechPitch,
                                onSelectStyle = viewModel::setResponseStyle,
                                onToggleWakeWord = viewModel::setWakeWordEnabled,
                                onSaveWakePhrase = viewModel::setWakePhrase,
                                onTestVoice = viewModel::testVoice,
                                onRequestMicPermission = {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onClearChat = viewModel::clearConversation,
                                onSignOut = {
                                    viewModel.onForegroundChanged(false)
                                    signOut(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }
                    }
                }
            }

            if (useRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    JarvisNavRail(
                        currentRoute = currentRoute,
                        onSelectTab = ::navigateTo
                    )
                    navHostContent(Modifier.weight(1f).fillMaxSize())
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    navHostContent(Modifier.weight(1f).fillMaxSize())
                    JarvisBottomBar(
                        currentRoute = currentRoute,
                        onSelectTab = ::navigateTo
                    )
                }
            }
        }
    }
}

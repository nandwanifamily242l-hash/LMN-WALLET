package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.repository.TaskRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.ShareUtils
import com.example.ui.home.HomeScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.TaskViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private var pendingChecklistShareCode by mutableStateOf<String?>(null)
    private var pendingLmnWalletShareCode by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.util.configureAppCheck(this, intent)
        handleIncomingIntent(intent)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigationRoot(
                        pendingChecklistShareCode = pendingChecklistShareCode,
                        onChecklistShareCodeConsumed = { pendingChecklistShareCode = null },
                        pendingLmnWalletShareCode = pendingLmnWalletShareCode,
                        onLmnWalletShareCodeConsumed = { pendingLmnWalletShareCode = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val dataString = intent?.dataString ?: return
        val uri = intent.data
        if (uri != null && uri.scheme.equals("https", ignoreCase = true) &&
            uri.host?.endsWith("github.io", ignoreCase = true) == true
        ) {
            val rawPath = uri.path.orEmpty()
                .replace(Regex("/(lmnwallet|checklist)/.*$", RegexOption.IGNORE_CASE), "")
                .trimEnd('/')
            val learnedBase = "https://${uri.host}$rawPath"
            ShareUtils.saveGitHubPagesBaseUrl(this, learnedBase)
        }
        val lmnCode = ShareUtils.extractLmnWalletShareCode(dataString)
        val checklistCode = ShareUtils.extractChecklistShareCode(dataString)
        when {
            dataString.contains("lmnwallet", ignoreCase = true) && !lmnCode.isNullOrBlank() -> {
                pendingLmnWalletShareCode = lmnCode
            }
            !lmnCode.isNullOrBlank() && lmnCode.startsWith("LMN", ignoreCase = true) -> {
                pendingLmnWalletShareCode = lmnCode
            }
            dataString.contains("checklist", ignoreCase = true) && !checklistCode.isNullOrBlank() -> {
                pendingChecklistShareCode = checklistCode
            }
            !checklistCode.isNullOrBlank() && checklistCode.startsWith("HK", ignoreCase = true) -> {
                pendingChecklistShareCode = checklistCode
            }
        }
    }
}

@Composable
fun AppNavigationRoot(
    pendingChecklistShareCode: String? = null,
    onChecklistShareCodeConsumed: () -> Unit = {},
    pendingLmnWalletShareCode: String? = null,
    onLmnWalletShareCodeConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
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
            pendingShareCode = pendingChecklistShareCode ?: pendingLmnWalletShareCode,
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val repository = remember(user.uid) {
            TaskRepository(context)
        }
        val viewModel: TaskViewModel = viewModel(
            key = user.uid,
            factory = TaskViewModel.Factory(repository)
        )

        LaunchedEffect(pendingChecklistShareCode, user.uid) {
            if (!pendingChecklistShareCode.isNullOrBlank()) {
                viewModel.openSharedChecklistByCode(pendingChecklistShareCode)
                onChecklistShareCodeConsumed()
            }
        }

        LaunchedEffect(pendingLmnWalletShareCode, user.uid) {
            if (!pendingLmnWalletShareCode.isNullOrBlank()) {
                viewModel.openLmnWalletByCode(pendingLmnWalletShareCode)
                onLmnWalletShareCodeConsumed()
            }
        }

        HomeScreen(
            viewModel = viewModel,
            onSignOut = {
                signOutUser(
                    context = context,
                    credentialManager = credentialManager,
                    scope = coroutineScope,
                    onComplete = {
                        currentUser = null
                    }
                )
            }
        )
    }
}

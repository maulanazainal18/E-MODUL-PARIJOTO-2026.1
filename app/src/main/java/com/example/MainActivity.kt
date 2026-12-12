package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.ModulKelasRepository
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOut
import com.example.data.model.UserProfile
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ClassroomDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RoleSelectionScreen
import com.example.ui.state.ClassroomDetailViewModel
import com.example.ui.state.HomeViewModel
import com.example.ui.state.ProfileViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.ModulKelasTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_CLASSROOM = "classroom/{classId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ModulKelasTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedRoot(user = user)
        }
    }
}

@Composable
private fun AuthenticatedRoot(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileViewModel: ProfileViewModel = viewModel(
        key = "profile_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                ProfileViewModel(ModulKelasRepository(db), user.uid)
            }
        }
    )

    val profileState by profileViewModel.profileState.collectAsStateWithLifecycle()
    val isSaving by profileViewModel.isSaving.collectAsStateWithLifecycle()
    val errorMessage by profileViewModel.errorMessage.collectAsStateWithLifecycle()

    val performSignOut: () -> Unit = {
        signOut(credentialManager = credentialManager, scope = scope)
    }

    when (val state = profileState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = performSignOut) {
                        Text("Keluar")
                    }
                }
            }
        }
        is UiState.Success -> {
            val profile = state.data
            if (profile == null) {
                RoleSelectionScreen(
                    initialDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Pengguna",
                    photoUrl = user.photoUrl?.toString(),
                    isSaving = isSaving,
                    errorMessage = errorMessage,
                    onConfirmRole = { name, role ->
                        profileViewModel.saveRoleProfile(
                            displayName = name,
                            role = role,
                            photoUrl = user.photoUrl?.toString()
                        )
                    },
                    onSignOut = performSignOut
                )
            } else {
                AuthenticatedNavGraph(
                    profile = profile,
                    onSignOut = performSignOut
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedNavGraph(
    profile: UserProfile,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = ROUTE_HOME
    ) {
        composable(ROUTE_HOME) {
            val homeViewModel: HomeViewModel = viewModel(
                key = "home_${profile.userId}_${profile.role}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        HomeViewModel(ModulKelasRepository(db), profile.userId, profile.userRole)
                    }
                }
            )
            HomeScreen(
                profile = profile,
                viewModel = homeViewModel,
                onOpenClassroom = { classId ->
                    navController.navigate("classroom/$classId")
                },
                onSignOut = onSignOut
            )
        }

        composable(
            route = ROUTE_CLASSROOM,
            arguments = listOf(navArgument("classId") { type = NavType.StringType })
        ) { backStackEntry ->
            val classId = backStackEntry.arguments?.getString("classId").orEmpty()
            val detailViewModel: ClassroomDetailViewModel = viewModel(
                key = "detail_${profile.userId}_${classId}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        ClassroomDetailViewModel(
                            repository = ModulKelasRepository(db),
                            classId = classId,
                            currentUserId = profile.userId,
                            userRole = profile.userRole
                        )
                    }
                }
            )
            ClassroomDetailScreen(
                profile = profile,
                viewModel = detailViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

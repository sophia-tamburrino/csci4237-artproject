package com.example.myartapp

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.myartapp.ui.theme.MyArtAppTheme
import kotlinx.coroutines.launch
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyArtAppTheme {
                AppNavigationScreen()
            }
        }
    }
}

//First page login or register. Connects with firebase auth.
@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("my_prefs", Context.MODE_PRIVATE) }

    var username by remember {
        mutableStateOf(prefs.getString("username", "") ?: "")
    }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    // Disable interactions while network calls are in progress
    val isFormValid = username.isNotBlank() && password.isNotBlank() && !isLoading

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text("Login", style = MaterialTheme.typography.headlineMedium)

        Spacer(Modifier.height(40.dp))

        OutlinedTextField(
            value = username,
            onValueChange = {
                username = it
                error = null
            },
            label = { Text("Email") },
            singleLine = true,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                error = null
            },
            label = { Text("Password") },
            singleLine = true,
            enabled = !isLoading,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(30.dp))

        // LOGIN BUTTON
        Button(
            onClick = {
                isLoading = true
                error = null

                scope.launch {
                    try {
                        val cleanEmail = username.trim()
                        AuthRepository.login(cleanEmail, password)

                        // Save to SharedPreferences only upon successful login
                        prefs.edit { putString("username", cleanEmail) }

                        onLoginSuccess()
                    } catch (e: Exception) {
                        error = e.message ?: "Login failed"
                    } finally {
                        isLoading = false
                    }
                }
            },
            enabled = isFormValid,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Login")
        }

        Spacer(Modifier.height(20.dp))

        // REGISTER BUTTON
        Button(
            onClick = {
                isLoading = true
                error = null

                scope.launch {
                    try {
                        val cleanEmail = username.trim()
                        AuthRepository.register(cleanEmail, password)

                        // Save to SharedPreferences upon successful registration
                        prefs.edit { putString("username", cleanEmail) }

                        //make a new artprofile with default values
                        val user = ArtProfile(username=username, artlist = emptyList(), score=0.0)

                        // Here, add the new user to the database.
                        val userRef = Firebase.database.getReference("artProfiles")
                        val newUserRef = userRef.push()
                        newUserRef.setValue(user)
                            .addOnSuccessListener {
                                Log.d("FirebaseWrite", "User added successfully!")
                            }
                            .addOnFailureListener {
                                Log.e("FirebaseWrite", "Failed to add user")
                            }

                        //
                        Toast.makeText(context, "Registration Successful!", Toast.LENGTH_LONG).show()
                    } catch (e: Exception) {
                        error = e.message ?: "Registration failed"
                    } finally {
                        isLoading = false
                    }
                }
            },
            enabled = isFormValid,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Register")
        }

        if (isLoading) {
            Spacer(Modifier.height(20.dp))
            CircularProgressIndicator()
        }

        error?.let {
            Spacer(Modifier.height(20.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
    }
}

// For setting up the nav bar locations!
enum class Destination (
    val route: String,
    val label: String,
    @DrawableRes val icon: Int,
    val contentDescription: String
) {
    UPLOAD("upload", "Upload", R.drawable.upload_icon, "Upload artwork"),
    PROFILE("profile", "Profile", R.drawable.prof_icon, "Profile"),
    LEADERBOARD("leaderboard", "Leaders", R.drawable.leaderboard_icon, "Leaderboard"),
    POINTS("points", "Points", R.drawable.score_icon, "Point values")
}

//main page with the nav bar
@Composable
fun HomeScaffold(onSignOut: () -> Unit) {
    val tabNavController = rememberNavController()   // separate controller
    val backStackEntry by tabNavController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            tabNavController.navigate(destination.route) {
                                popUpTo(tabNavController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(
                            painter = painterResource(destination.icon),
                            contentDescription = destination.contentDescription,
                            modifier = Modifier.size(24.dp),
                            tint = Color.Unspecified
                        ) },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { contentPadding ->
        NavHost(
            navController = tabNavController,
            startDestination = Destination.UPLOAD.route,
            modifier = Modifier.padding(contentPadding)
        ) {
            composable(Destination.UPLOAD.route) {
                UploadScreen(onPhotoSelected = { tabNavController.navigate("analyze") })
            }
            composable("analyze") { AnalyzeScreen() }   // not a tab
            composable(Destination.PROFILE.route) { ProfileScreen(onSignOut = onSignOut) }
            composable(Destination.LEADERBOARD.route) { LeaderboardScreen() }
            composable(Destination.POINTS.route) { PointsGuideScreen() }
        }
    }
}

@Composable
fun UploadScreen(onPhotoSelected: () -> Unit) {
    Text("Upload Screen")

}

@Composable
fun PointsGuideScreen() {
    Text("Points Guide")
}

@Composable
fun LeaderboardScreen() {
    Text("Leaderboard!")
}

@Composable
fun ProfileScreen(onSignOut: () -> Unit) {
    Text("Profile")
}

@Composable
fun AnalyzeScreen() {
    TODO("Not yet implemented")
}

//Overall nav screen, beginning on the login page.
@Composable
fun AppNavigationScreen() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = "login_screen"
    ) {
        composable("login_screen") {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate("home_page")
                }
            )
        }
        composable("home_page") {
            HomeScaffold(
                onSignOut = {
                    Firebase.auth.signOut()
                    navController.navigate("login_screen") {
                        popUpTo("home_page") { inclusive = true }
                    }
                }
            )
        }

    }
}
@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    MyArtAppTheme {
        Greeting("Android")
    }
}
package com.example.myartapp

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.graphics.ColorUtils
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import com.example.myartapp.ui.theme.DeepInk
import com.example.myartapp.ui.theme.MyArtAppTheme
import com.example.myartapp.ui.theme.Sage
import kotlinx.coroutines.launch
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import java.io.File
import kotlin.math.pow
import kotlin.math.sqrt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyArtAppTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavigationScreen()
                }
            }
        }
    }
}

//First page login or register. Connects with firebase auth.
@Composable
fun LoginScreen(onLoginSuccess: () -> Unit,
                onRegister: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("my_prefs", Context.MODE_PRIVATE) }

    var username by remember {
        mutableStateOf(prefs.getString("username", "") ?: "")
    }
    var password by remember {
        mutableStateOf(prefs.getString("password", "") ?: "")
    }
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

        Spacer(Modifier.height(50.dp))
        //replace every string
        Text(stringResource(R.string.login), style = MaterialTheme.typography.headlineMedium)


        Spacer(Modifier.height(40.dp))

        Icon(
            painter = painterResource(R.drawable.baseline_brush_24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(72.dp)
        )

        Spacer(Modifier.height(40.dp))

        OutlinedTextField(
            value = username,
            onValueChange = {
                username = it
                error = null
            },
            label = { Text(stringResource(R.string.email)) },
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
            label = { Text(stringResource(R.string.password)) },
            singleLine = true,
            enabled = !isLoading,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(30.dp))

        //maybe here have a toggle for remembering credentials?
        var rememberCreds by remember { mutableStateOf(false) }
        Text(stringResource(R.string.remembercreds))
        Switch(
            checked = rememberCreds,
            onCheckedChange = {
                //remember credentials
                rememberCreds = it
            }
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

                        if (rememberCreds) { //if the user wants to remember these credentials for next time
                            prefs.edit { putString("username", cleanEmail) }
                            prefs.edit { putString("password", password) } //is this safe prob not
                        }
                        else {
                            prefs.edit { putString("username", "") }
                            prefs.edit { putString("password", "") }
                        }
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
            Text(stringResource(R.string.login))
        }

        Spacer(Modifier.height(20.dp))

        // REGISTER BUTTON
        Button(
            { onRegister() }
        ) {
            Text(stringResource(R.string.register))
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

@Composable
fun Registration(onRegistrationSuccess: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("my_prefs", Context.MODE_PRIVATE) }

    var username by remember {
        mutableStateOf(prefs.getString("username", "") ?: "")
    }
    var password by remember { mutableStateOf("") }
    var password_confirm by remember { mutableStateOf("") } // for requirements
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    // Disable interactions while network calls are in progress
    val isFormValid = username.isNotBlank() && password.isNotBlank() && !isLoading && (password == password_confirm) //extra restraint

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(Modifier.height(50.dp))
        Text(stringResource(R.string.registration), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(40.dp))

        Icon(
            painter = painterResource(R.drawable.baseline_brush_24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(72.dp)
        )

        Spacer(Modifier.height(40.dp))

        OutlinedTextField(
            value = username,
            onValueChange = {
                username = it
                error = null
            },
            label = { Text(stringResource(R.string.email)) },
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
            label = { Text(stringResource(R.string.password)) },
            singleLine = true,
            enabled = !isLoading,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(30.dp))

        OutlinedTextField(
            value = password_confirm,
            onValueChange = {
                password_confirm = it
                error = null
            },
            label = { Text(stringResource(R.string.confirm)) },
            singleLine = true,
            enabled = !isLoading,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(30.dp))


        // add an error here if the two passwords don't match. gray out register button if they dont match!
        if (password != password_confirm) {
            Text("PASSWORDS DO NOT MATCH", color = MaterialTheme.colorScheme.error)
        }
        else {
            Text("") //just so spacing doesnt get messed up
        }

        Spacer(Modifier.height(30.dp))

        //Register button
        Button(
            onClick = {
                isLoading = true
                error = null
                scope.launch {
                    try {
                        val cleanEmail = username.trim()
                        AuthRepository.register(cleanEmail, password)


                        //make a new artprofile with default values
                        val user =
                            ArtProfile(username = username, artlist = emptyMap(), score = 0.0)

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
                        Toast.makeText(context, "Registration Successful!", Toast.LENGTH_LONG)
                            .show()
                        onRegistrationSuccess()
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
            Text(stringResource(R.string.confirm))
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
    POINTS("points", "Discover", R.drawable.score_icon, "Point values")
}

//main page with the nav bar
@Composable
fun HomeScaffold(onSignOut: () -> Unit) {
    val context = LocalContext.current
    val tabNavController = rememberNavController()   // separate controller
    val backStackEntry by tabNavController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val artworkViewModel: ArtworkViewModel = viewModel()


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
                        label = { Text(destination.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = DeepInk,
                            selectedTextColor = DeepInk,
                            indicatorColor = Sage
                        )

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
                UploadScreen(
                    photoUri = artworkViewModel.photoUri,
                    onPhotoPicked = artworkViewModel::setPhoto,
                    onAnalyze = { tabNavController.navigate("analyze") }
                )
            }
            composable("analyze") {
                AnalyzeScreen(
                    vm = artworkViewModel,
                    onConfirm = { match ->
                        // next step: calculate points, upload photo, save to Firestore
                        // "match" is the users selected artwork
                        // call the current user, update their artlist
                        val email = Firebase.auth.currentUser?.email
                        Firebase.database.getReference("artProfiles")
                            .orderByChild("username").equalTo(email).get()
                            .addOnSuccessListener { snapshot ->
                                val child = snapshot.children.firstOrNull()
                                if (child == null) {
                                    Log.e("Collect", "No profile found for $email")
                                    Toast.makeText(context, "Profile not found", Toast.LENGTH_SHORT).show()
                                    return@addOnSuccessListener
                                }

                                val art = match.artwork
                                val updates = mapOf<String, Any>(
                                    "artlist/${art.id}" to art,
                                    "score" to ServerValue.increment(art.worth.toDouble())
                                )
                                child.ref.updateChildren(updates)
                                    .addOnSuccessListener {
                                        Toast.makeText(context, "Added to your artlist & points updated!", Toast.LENGTH_SHORT).show()
                                        tabNavController.navigate(Destination.PROFILE.route)
                                    }
                                    .addOnFailureListener {
                                        Log.e("Collect", "Update failed", it)
                                        Toast.makeText(context, "Failed to update artlist", Toast.LENGTH_SHORT).show()
                                    }
                            }
                            .addOnFailureListener {
                                Log.e("Collect", "Query failed", it)
                                Toast.makeText(context, "Couldn't find your profile", Toast.LENGTH_SHORT).show()
                            }
//                        val ref = Firebase.database.getReference("artProfiles")
//                        //the Firebase.auth.currentUser should be the user's email
//                        ref.orderByChild("username").equalTo(Firebase.auth.currentUser?.email).get()
//                            .addOnSuccessListener { snapshot ->
//                                val child = snapshot.children.firstOrNull() ?: return@addOnSuccessListener
//                                //points: match.artwork.worth
//                                val profile = child.getValue(ArtProfile::class.java)
//                                val updatedList = profile?.artlist?.plus(match.artwork)
//                                val updatedScore = profile?.score?.plus(match.artwork.worth)
//                                child.ref.child("artlist").setValue(updatedList)
//                                child.ref.child("score").setValue(updatedScore)
//                                    .addOnSuccessListener {
//                                        Toast.makeText(context, "Added to your artlist & points updated!", Toast.LENGTH_SHORT).show()
//                                    }
//                                    .addOnFailureListener {
//                                        Toast.makeText(context, "Failed to update artlist", Toast.LENGTH_SHORT).show()
//                                    }
//                            }
//                        tabNavController.navigate(Destination.PROFILE.route)
                    }
                )
            }
            composable(Destination.PROFILE.route) { ProfileScreen(onSignOut = onSignOut) }
            composable(Destination.LEADERBOARD.route) { LeaderboardScreen() }
            composable(Destination.POINTS.route) { PointsGuideScreen() } // in another file
        }
    }
}
@Composable
fun UploadScreen(
    photoUri: Uri?,
    onPhotoPicked: (Uri) -> Unit,
    onAnalyze: () -> Unit
) {
    val context = LocalContext.current
    var tempPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPhotoPicked(uri) }

    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempPhotoUri != null) {
            onPhotoPicked(tempPhotoUri!!)
            onAnalyze()
        }
    }


    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(stringResource(R.string.collect), style = MaterialTheme.typography.headlineSmall)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (photoUri != null) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = "Selected artwork photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(stringResource(R.string.nophoto))
            }
        }

        Button(onClick = {
            val file = File.createTempFile("artwork_", ".jpg", context.cacheDir)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            tempPhotoUri = uri
            takePicture.launch(uri)
        }) {
            Text(stringResource(R.string.takephoto))
        }

        OutlinedButton(onClick = {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }) {
            Text(if (photoUri == null) "Choose photo" else "Choose a different photo")
        }

        Button(onClick = onAnalyze, enabled = photoUri != null) {
            Text(stringResource(R.string.identify))
        }
    }
}

@Composable
fun LeaderboardScreen() {
    val context = LocalContext.current
    var profiles by remember { mutableStateOf<List<ArtProfile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val ref = Firebase.database.getReference("artProfiles")
        ref.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<ArtProfile>()
                for (child in snapshot.children) {
                    val profile = child.getValue(ArtProfile::class.java)
                    if (profile != null) {
                        list.add(profile)
                    }
                }
                profiles = list.sortedByDescending { it.score }
                isLoading = false
            }

            override fun onCancelled(error: DatabaseError) {
                isLoading = false
                //Toast.makeText(context, "Failed to load leaderboard: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = stringResource(R.string.leaders),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (profiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("No users found on the leaderboard yet.", style = MaterialTheme.typography.bodyMedium) //will have enough test data to avoid
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(profiles) { index, profile ->
                    val rank = index + 1
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = when (rank) {
                                        1 -> MaterialTheme.colorScheme.primary
                                        2 -> MaterialTheme.colorScheme.secondary
                                        3 -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "#$rank",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (rank <= 3) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = profile.username.ifBlank { "Anonymous" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${profile.artlist.size} artworks collected",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "${profile.score.toInt()} pts",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(onSignOut: () -> Unit) {
    val context = LocalContext.current
    val email = Firebase.auth.currentUser?.email ?: "User"

    var username by remember { mutableStateOf(email) }
    var score by remember { mutableStateOf(0.0) }
    var artworks by remember { mutableStateOf<List<Artwork>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }


    LaunchedEffect(email) {
        val ref = Firebase.database.getReference("artProfiles")
        ref.orderByChild("username").equalTo(email).get()
            .addOnSuccessListener { snapshot ->
                isLoading = false
                val child = snapshot.children.firstOrNull()
                if (child != null) {
                    val profile = child.getValue(ArtProfile::class.java)
                    if (profile != null) {
                        username = profile.username.ifBlank { email }
                        score = profile.score
                        artworks = profile.artlist.values.toList()
                    }
                }
            }
            .addOnFailureListener {
                isLoading = false
                Toast.makeText(context, "Failed to load profile", Toast.LENGTH_SHORT).show()
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        // Username at the top
        Text(
            text = username,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Points below username
        Text(
            text = "Points: ${score.toInt()}",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.myart),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (artworks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.noart),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            // All of their artworks displayed side by side (horizontally scrolling row)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(artworks) { artwork ->
                    Card(
                        modifier = Modifier
                            .width(180.dp)
                            .fillMaxHeight(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        ) {
                            if (artwork.url.isNotBlank()) {
                                AsyncImage(
                                    model = artwork.url,
                                    contentDescription = artwork.title,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            Text(
                                text = artwork.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                            if (artwork.artist.isNotBlank()) {
                                Text(
                                    text = artwork.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = "Worth: ${artwork.worth}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Sign Out")
        }
    }
}

//helper functions for analyzing the artwork
fun topSwatches(bitmap: Bitmap): List<Palette.Swatch> =
    Palette.from(bitmap).maximumColorCount(16).generate()
        .swatches.sortedByDescending { it.population }.take(5)
private fun labDistance(c1: Int, c2: Int): Double {
    val a = DoubleArray(3); val b = DoubleArray(3)
    ColorUtils.colorToLAB(c1, a); ColorUtils.colorToLAB(c2, b)
    return sqrt((a[0]-b[0]).pow(2) + (a[1]-b[1]).pow(2) + (a[2]-b[2]).pow(2))
}
fun paletteDistance(user: List<Palette.Swatch>, candidate: List<Palette.Swatch>): Double {
    if (user.isEmpty() || candidate.isEmpty()) return Double.MAX_VALUE
    val total = user.sumOf { it.population }.toDouble()
    return user.sumOf { u ->
        candidate.minOf { c -> labDistance(u.rgb, c.rgb) } * (u.population / total)
    }
}
@Composable
fun AnalyzeScreen(vm: ArtworkViewModel, onConfirm: (Match) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val state = vm.analyzeState

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AsyncImage(
                model = vm.photoUri,
                contentDescription = "Your photo",
                modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Fit
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.placard)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Button(
                onClick = { vm.analyze(query) },
                enabled = query.isNotBlank() && state !is AnalyzeState.Loading
            ) { Text(stringResource(R.string.matches)) }
        }
         //the actual matching process with pallete that goes to match.kt
        when (state) {
            is AnalyzeState.Loading -> item { CircularProgressIndicator() }
            is AnalyzeState.Error -> item { Text(state.message, color = MaterialTheme.colorScheme.error) }
            is AnalyzeState.Results -> {
                items(state.matches) { match ->
                    val isSelected = vm.selected == match
                    Card(
                        onClick = { vm.select(match) },
                        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AsyncImage(
                                model = match.artwork.url,
                                contentDescription = match.artwork.title,
                                modifier = Modifier.size(90.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column {
                                Text(match.artwork.title, style = MaterialTheme.typography.titleMedium)
                                Text(match.artwork.artist, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            }
                        }
                    }
                }
                item {
                    vm.selected?.let { sel ->
                        Text(sel.artwork.desc.ifBlank { "No description available." })
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = {
                            // here, we update the user's profile with a list of artworks they've added to their collection.
                            onConfirm(sel) //brings to profile page
                        }) { Text(stringResource(R.string.add)) }
                    }
                }
            }
            AnalyzeState.Idle -> {}
        }
    }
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
                },
                onRegister = {
                    //pass through a text value that displays "successfully registered"?
                    navController.navigate("registration")
                }
            )
        }
        composable("registration") {
            Registration(
                onRegistrationSuccess = {
                    navController.navigate("login_screen")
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
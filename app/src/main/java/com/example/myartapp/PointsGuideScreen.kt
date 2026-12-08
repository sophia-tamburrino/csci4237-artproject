package com.example.myartapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

@Composable
fun PointsGuideScreen() {
    var searchQuery by remember { mutableStateOf("") }
    var artworks by remember { mutableStateOf<List<Artwork>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Text(stringResource(R.string.guide), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center,)
        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(stringResource(R.string.aic)) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            Button(
                onClick = {
                    if (searchQuery.isNotBlank()) {
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            try {
                                val result = fetchArtworksFromArtic(searchQuery)
                                artworks = result
                            } catch (e: Exception) {
                                errorMessage = e.localizedMessage ?: "Search failed"
                            } finally {
                                isLoading = false
                            }
                        }
                    }
                },
                enabled = searchQuery.isNotBlank() && !isLoading
            ) {
                Text(stringResource(R.string.search))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        errorMessage?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = it, color = MaterialTheme.colorScheme.error)
        }

        Spacer(modifier = Modifier.height(8.dp))

        // List of Artworks
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(artworks) { artwork ->
                ArtworkCard(artwork = artwork)
            }
        }
    }
}

@Composable
fun ArtworkCard(artwork: Artwork) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            if (artwork.url.isNotBlank()) {
                AsyncImage(
                    model = artwork.url,
                    contentDescription = artwork.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(MaterialTheme.shapes.medium),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            Text(text = artwork.title, style = MaterialTheme.typography.titleMedium)
            if (artwork.date.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Date: ${artwork.date}", style = MaterialTheme.typography.bodyMedium)
            }
            if (artwork.desc.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = artwork.desc, style = MaterialTheme.typography.bodySmall, maxLines = 3)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Worth Points: ${artwork.worth}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

suspend fun fetchArtworksFromArtic(query: String): List<Artwork> = withContext(Dispatchers.IO) {
    val encodedQuery = URLEncoder.encode(query, "UTF-8")
    val urlString = "https://api.artic.edu/api/v1/artworks/search?q=$encodedQuery&fields=id,title,date_display,short_description,image_id"
    val url = URL(urlString)
    val connection = url.openConnection() as HttpURLConnection
    connection.requestMethod = "GET"
    connection.setRequestProperty("User-Agent", "MyArtApp/1.0 (Android)")
    connection.connectTimeout = 15000
    connection.readTimeout = 15000

    val responseCode = connection.responseCode
    if (responseCode != HttpURLConnection.HTTP_OK) {
        val errorBody = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: "Unknown error"
        throw Exception("API Error ($responseCode): $errorBody")
    }

    val responseString = connection.inputStream.bufferedReader().use { it.readText() }
    val jsonRoot = JSONObject(responseString)

    val configObj = jsonRoot.optJSONObject("config")
    val iiifUrl = configObj?.optString("iiif_url") ?: "https://www.artic.edu/iiif/2"

    val dataArray = jsonRoot.optJSONArray("data") ?: return@withContext emptyList()
    val list = mutableListOf<Artwork>()

    for (i in 0 until dataArray.length()) {
        val item = dataArray.getJSONObject(i)
        val id = item.optInt("id", 0)
        val title = item.optString("title", "Untitled")
        val date = item.optString("date_display", "")
        val description = item.optString("short_description", "")
        //val rank = item.optInt("boost_rank", 0)
        val cleanDesc = description.replace(Regex("<[^>]*>"), "")
        val imageId = item.optString("image_id", "")
        val imageUrl = if (imageId.isNotBlank()) "$iiifUrl/$imageId/full/843,/0/default.jpg" else ""

        val worth = (id % 1000).toDouble() + 50.0

        list.add(
            Artwork(
                title = title,
                desc = cleanDesc,
                url = imageUrl,
                date = date,
                worth = worth,
                id = id
            )
        )
    }
    list
}

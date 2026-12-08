package com.example.myartapp

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.core.graphics.drawable.toBitmap
import androidx.core.text.HtmlCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

data class Match(val artwork: Artwork, val distance: Double)

sealed interface AnalyzeState {
    data object Idle : AnalyzeState
    data object Loading : AnalyzeState
    data class Results(val matches: List<Match>) : AnalyzeState
    data class Error(val message: String) : AnalyzeState
}

class ArtworkViewModel(app: Application) : AndroidViewModel(app) {
    var photoUri by mutableStateOf<Uri?>(null); private set
    var analyzeState by mutableStateOf<AnalyzeState>(AnalyzeState.Idle); private set
    var selected by mutableStateOf<Match?>(null); private set

    private val imageLoader = ImageLoader(app)

    fun setPhoto(uri: Uri?) { photoUri = uri; analyzeState = AnalyzeState.Idle; selected = null }
    fun select(match: Match) { selected = match }

    //for loading the bitmap used in analyzing the top 3 artworks
    private suspend fun loadBitmap(data: Any): Bitmap? {
        val request = ImageRequest.Builder(getApplication())
            .data(data)
            .size(300)
            .allowHardware(false)   // required: Palette can't read hardware bitmaps
            .build()
        return (imageLoader.execute(request) as? SuccessResult)?.drawable?.toBitmap()
    }

    fun analyze(query: String) {
        val uri = photoUri ?: return //users photo
        viewModelScope.launch {
            analyzeState = AnalyzeState.Loading
            try {
                val response = ArticClient.api.search(query) // finding a written match on artic api with user query
                val iiif = response.config?.iiifUrl ?: "https://www.artic.edu/iiif/2"
                val userBitmap = loadBitmap(uri)
                    ?: return@launch run { analyzeState = AnalyzeState.Error("Couldn't read your photo") }
                val userSwatches = withContext(Dispatchers.Default) { topSwatches(userBitmap) } //top swatches finds art with similar color palletes

                val matches = response.data
                    .filter { !it.imageId.isNullOrBlank() }
                    .map { art ->
                        async {
                            val url = "$iiif/${art.imageId}/full/200,/0/default.jpg"
                            val bmp = loadBitmap(url) ?: return@async null
                            val dist = withContext(Dispatchers.Default) {
                                paletteDistance(userSwatches, topSwatches(bmp))
                            }
                            Match(
                                Artwork(
                                    id = art.id,
                                    title = art.title.orEmpty(),
                                    artist = art.artistDisplay.orEmpty(),
                                    url = "$iiif/${art.imageId}/full/400,/0/default.jpg",
                                    worth = (art.id % 1000).toDouble() + 50.0,
                                    desc = art.description.orEmpty() //for stripping html and json leftovers
                                        .replace(Regex("<[^>]*>"), "")
                                        .replace("\\n", " ")
                                        .replace("\\t", " ")
                                        .replace("\\\"", "\"")
                                        .replace(Regex("\\s+"), " ")
                                        .trim()
                                ),
                                dist
                            )
                        }
                    }
                    .awaitAll().filterNotNull()
                    .sortedBy { it.distance }
                    .take(3)

                analyzeState = if (matches.isEmpty()) AnalyzeState.Error("No matches found. Try another title or artist.")
                else AnalyzeState.Results(matches)
            } catch (e: Exception) {
                analyzeState = AnalyzeState.Error("Something went wrong: ${e.message}")
            }
        }
    }
}
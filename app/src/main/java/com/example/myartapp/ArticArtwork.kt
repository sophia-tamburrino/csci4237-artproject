package com.example.myartapp

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class SearchResponse(val data: List<ArticArtwork>, val config: ArticConfig?)
data class ArticConfig(@SerializedName("iiif_url") val iiifUrl: String?)

data class ArticArtwork(
    val id: Int,
    val title: String?,
    @SerializedName("artist_display") val artistDisplay: String?,
    @SerializedName("image_id") val imageId: String?,
    @SerializedName("date_display") val dateDisplay: String?,
    val description: String?,
    @SerializedName("is_boosted") val isBoosted: Boolean?,
    @SerializedName("gallery_title") val galleryTitle: String?
)

interface ArticApi {
    @GET("artworks/search")
    suspend fun search(
        @Query("q") query: String,
        @Query("fields") fields: String =
            "id,title,artist_display,image_id,date_display,description,is_boosted,gallery_title",
        @Query("limit") limit: Int = 10
    ): SearchResponse
}

object ArticClient {
    val api: ArticApi = Retrofit.Builder()
        .baseUrl("https://api.artic.edu/api/v1/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ArticApi::class.java)
}
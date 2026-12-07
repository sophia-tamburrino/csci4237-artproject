package com.example.myartapp

data class ArtProfile(
    val username: String = "",
    val artlist: Map<String, Artwork> = emptyMap(),
    val score: Double = 0.0,
)

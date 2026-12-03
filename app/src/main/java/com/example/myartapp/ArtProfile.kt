package com.example.myartapp

data class ArtProfile(
    val username: String = "",
    val artlist: List<Artwork> = emptyList(),
    val score: Double = 0.0,
)

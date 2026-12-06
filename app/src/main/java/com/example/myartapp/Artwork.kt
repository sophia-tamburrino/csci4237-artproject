package com.example.myartapp

data class Artwork (
    val title: String="",
    val desc: String="",
    val url : String="",
    val date: String="",
    val worth: Double=0.0, // Will be determined by boost_rank number - Manual indication of what rank this artwork should take in search results. Noncontiguous.
    val id: Int=0,
    val artist: String="",
)
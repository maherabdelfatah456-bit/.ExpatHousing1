package com.example.expathousing.model

data class Apartment(
    val id: Long,
    val ownerId: Long,
    val title: String,
    val university: String,
    val price: Double,
    val isAvailable: Boolean,
    val hasWifi: Boolean,
    val hasAc: Boolean,
    val hasWasher: Boolean,
    val beds: Int,
    val description: String,
    val landlordPhone: String,
    val imagePaths: List<String>,
    val avgRating: Double,
    val createdAt: Long,
    val isFavorite: Boolean = false
)

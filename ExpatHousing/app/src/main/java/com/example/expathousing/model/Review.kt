package com.example.expathousing.model

data class Review(
    val id: Long,
    val apartmentId: Long,
    val userId: Long,
    val userName: String,
    val rating: Int,
    val comment: String,
    val createdAt: Long
)

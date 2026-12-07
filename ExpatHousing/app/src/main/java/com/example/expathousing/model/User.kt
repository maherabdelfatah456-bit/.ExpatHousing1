package com.example.expathousing.model

data class User(
    val id: Long,
    val fullName: String,
    val username: String,
    val phone: String,
    val university: String,
    val avatarPath: String?
)

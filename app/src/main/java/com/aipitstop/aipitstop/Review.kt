package com.aipitstop.aipitstop


data class Review(
    val reviewerId: String = "",
    val freelancerId: String = "",
    val reviewerName: String = "",
    val rating: Double = 0.0,
    val comment: String = "",
    val timestamp: Long = 0L
)

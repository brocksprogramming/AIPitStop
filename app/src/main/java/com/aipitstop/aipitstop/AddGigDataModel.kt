package com.aipitstop.aipitstop

import com.google.firebase.Timestamp
import java.util.UUID

data class Gig(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val estimatedCompletionTime: Int = 0,
    val startDate: Timestamp = Timestamp.now(),
    val timeForRating: Long = 0L,
    val gigBudget: Int = 0,
    val catTagOne: String = "",
    val catTagTwo: String = "",
    val catTagThree: String = "",
    val catTagFour: String = "",
    val acceptedBy: List<String> = emptyList()
)


package com.aipitstop.aipitstop

import java.util.Date

data class NotificationItem(
    val id: String,
    val username: String,
    val type: NotificationType,
    val gigId: String,
    val freelancerId: String,
    val timeStamp: Date)
enum class NotificationType {
    CHAT, GIG
}

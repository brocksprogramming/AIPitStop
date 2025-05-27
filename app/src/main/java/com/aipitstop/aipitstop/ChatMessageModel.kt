/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/

package com.aipitstop.aipitstop

import java.util.Date

data class ChatMessageModel(
    val messageId: String,        // Unique identifier for the message
    val senderId: String,         // Unique identifier for the message sender
    val senderName: String,       // Display name of the message sender
    val content: String?,          // Text content of the message
    val timestamp: Date,          // Timestamp indicating when the message was sent
    val isRead: Boolean           // Indicates whether the message has been read
)

enum class MessageType {
    TEXT,
}


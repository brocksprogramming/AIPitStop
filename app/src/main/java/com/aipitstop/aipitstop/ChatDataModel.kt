/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/
package com.aipitstop.aipitstop

import java.util.Date

data class ChatDataModel(
    val userId: String = "",
    val roomId: String = "",
    val username: String = "",
    val txtReceiverMessage: String = "",
    val txtSenderMessage: String = "",
    val chatSenderName: String = "",
    val chatReceiverName: String = "",
    val profileImageUri: String? = "",
    val date: String = "",
    val timestamp: Date = Date(),          // Timestamp indicating when the message was sent
    val isRead: Boolean = false           // Indicates whether the message has been read
)
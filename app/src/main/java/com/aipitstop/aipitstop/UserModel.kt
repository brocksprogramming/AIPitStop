/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/
package com.aipitstop.aipitstop

data class UserModel(
    val name: String = "",
    val email: String = "",
    val profileImageUrl: String = "",
    val projectsCompleted: Int = 0,
    val numberOfReviews: Int = 0,
    val bioDescription: String = "",
    val completionTimeProfile: Int = 0,
    val rate: Int = 0,
    val rating: Double = 0.0,
    val reviews: List<Review> = emptyList(),
    val gptTokens: Int = 0
)

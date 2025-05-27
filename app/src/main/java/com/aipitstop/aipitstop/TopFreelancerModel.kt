/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/
package com.aipitstop.aipitstop


data class TopFreelancerModel(
    val id: String = "",
    val name: String = "",
    val completionTime: Int = 0,
    val projectsCompleted: Int = 0,
    val reviewsAmount: Int = 0,
    val rating: Double = 0.0,
    val profileImageUrl: String = "",
    val rate: Double = 0.0, // Add the rate field
    val email: String = ""
)

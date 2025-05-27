/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/
package com.aipitstop.aipitstop

import android.util.Log
import android.widget.EditText
import androidx.databinding.BindingAdapter
import androidx.databinding.InverseMethod
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class UserViewModel : ViewModel() {
    // Add a parameterless constructor
    // Secondary constructor that takes an instance of UserDB
    private val userRepository: UserRepository = UserRepository()
    private val db = FirebaseFirestore.getInstance()
    private val _userRating = MutableLiveData<Double>()
    val userRating: LiveData<Double> = _userRating
    private val _freelancer = MutableLiveData<TopFreelancerModel?>()
    val freelancer: LiveData<TopFreelancerModel?> = _freelancer
    suspend fun getFreelancerRating(userId: String) {
        try {
            val snapshot = db.collection("reviews")
                .whereEqualTo("userId", userId)
                .get()
                .await()

            if (snapshot.isEmpty) {
                _userRating.value = 0.0
            } else {
                val reviews = snapshot.documents.mapNotNull { document ->
                    document.toObject(Review::class.java)
                }
                val totalReviews = reviews.size
                val sumOfRatings = reviews.sumOf { it.rating }
                val averageRating = if (totalReviews > 0) sumOfRatings / totalReviews else 0.0
                _userRating.value = averageRating
            }
        } catch (e: Exception) {
            // Handle the exception appropriately
            Log.e(
                "TopFreelancerRepository",
                "Error fetching freelancer rating from Firestore: ${e.message}",
                e
            )
            throw e
        }
    }

    private var tokens = 0
    suspend fun updateFreelancerInFirebase(freelancer: TopFreelancerModel) {
        try {
            val freelancerRef = db.collection("freelancers").document(freelancer.id)
            freelancerRef.set(freelancer, SetOptions.merge())
                .await()
        } catch (e: Exception) {
            // Handle any errors that occur during the update
            Log.e("TopFreelancerRepository", "Error updating freelancer in Firebase", e)
        }
    }

    fun addFreelancer(
        name: String,
        completionTime: Int,
        projectsCompleted: Int,
        reviewsAmount: Int,
        rating: Double,
        profileImageUrl: String,
        rate: Double,
        email: String
    ) {
        viewModelScope.launch {
            userRepository.addFreelancer(
                name,
                completionTime,
                projectsCompleted,
                reviewsAmount,
                rating,
                profileImageUrl,
                rate,
                email
            )
        }
    }

    fun getUser(userId: String): LiveData<UserModel?> {
        val userLiveData = MutableLiveData<UserModel?>()
        viewModelScope.launch {
            val user = userRepository.getUser(userId)
            userLiveData.postValue(user)
        }
        return userLiveData
    }

    fun getTokensFromRepository(userId: String): Int {
        viewModelScope.launch {
            tokens = userRepository.getTokens(userId)
        }
        return tokens
    }

    fun getReviewsForUser(userId: String): LiveData<List<Review>> {
        return userRepository.getReviewsForUser(userId)
    }

    fun getUserProfile(id: String): LiveData<UserModel?> {
        val userProfile = MutableLiveData<UserModel?>()
        userRepository.getUserProfileFromFirebase(id).observeForever { user ->
            userProfile.value = user
        }
        return userProfile
    }

    fun saveUserProfile(userProfile: UserModel) {
        userRepository.saveUserProfile(userProfile)
    }

    suspend fun getFreelancerById(id: String) {
        try {
            val snapshot = db.collection("freelancers")
                .document(id)
                .get()
                .await()
            if(snapshot.exists()) {
                _freelancer.value = snapshot.toObject(TopFreelancerModel::class.java)
            } else {
                _freelancer.value = null
            }
        } catch (e: Exception) {
            // Handle the exception appropriately
            Log.e("TopFreelancerRepository", "Error fetching freelancer by ID from Firestore: ${e.message}", e)
            throw e
        }
    }
}
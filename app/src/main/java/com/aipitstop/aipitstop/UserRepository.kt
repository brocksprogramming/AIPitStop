/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/
package com.aipitstop.aipitstop

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class UserRepository: ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    private val userId = FirebaseAuth.getInstance().currentUser?.uid
    suspend fun getUser(userId: String): UserModel? {
        return try {
            val snapshot = db.collection("userProfiles").document(userId).get().await()
            snapshot.toObject(UserModel::class.java)
        } catch (e: Exception) {
            Log.e("GetUser", "Error getting user from Firebase", e)
            null
        }
    }

    suspend fun getTokens(userId: String): Int {
        // If the token balance is not found in the local database, retrieve it from Firebase
        return try {
            val snapshot = db.collection("userProfiles").document(userId).get().await()
            val userProfile = snapshot.toObject(UserModel::class.java)
            userProfile?.gptTokens ?: 0
        } catch (e: Exception) {
            Log.e("GetTokens", "Error getting tokens from Firebase", e)
            0
        }
    }
fun getReviewsForUser(userId: String): LiveData<List<Review>> {
    // Retrieve reviews from Firebase
    val reviewsLiveData = MutableLiveData<List<Review>>()
    db.collection("reviews")
        .whereEqualTo("freelancerId", userId)
        .get()
        .addOnSuccessListener { querySnapshot ->
            val reviews = querySnapshot.documents.mapNotNull { document ->
                document.toObject(Review::class.java)
            }
            reviewsLiveData.value = reviews
        }
        .addOnFailureListener { exception ->
            Log.e("GetReviewsForUser", "Error getting reviews", exception)
        }
    return reviewsLiveData
}
    fun saveUserProfile(userProfile: UserModel) {
        val userProfileMap = mapOf(
            "name" to userProfile.name,
            "profileImageUrl" to userProfile.profileImageUrl,
            "projectsCompleted" to userProfile.projectsCompleted,
            "numberOfReviews" to userProfile.numberOfReviews,
            "bioDescription" to userProfile.bioDescription,
            "completionTimeProfile" to userProfile.completionTimeProfile,
            "email" to userProfile.email,
            "rate" to userProfile.rate,
            "gptTokens" to userProfile.gptTokens
        )
        if(userId != null) {
            db.collection("userProfiles").document(userId)
                .set(userProfileMap)
                .addOnSuccessListener {
                    Log.d("SaveUserProfile", "User profile saved successfully")
                }
                .addOnFailureListener { exception ->
                    Log.e("SaveUserProfile", "Error saving user profile", exception)
                }
        }
    }
    fun addFreelancer(name: String, completionTime: Int, projectsCompleted: Int, reviewsAmount: Int, rating: Double, profileImageUrl: String, rate: Double, email: String) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        val freelancerId = currentUser?.uid ?: ""
        val freelancer = TopFreelancerModel(
            id = freelancerId,
            name = name,
            completionTime = completionTime,
            projectsCompleted = projectsCompleted,
            reviewsAmount = reviewsAmount,
            rating = rating,
            profileImageUrl = profileImageUrl,
            rate = rate,
            email = email
        )
        // Insert the freelancer into the Firebase database
        try {
            viewModelScope.launch {
                db.collection("freelancers").document(freelancer.id).set(freelancer).await()
            }
        } catch (e: Exception) {
            Log.d("AddFreelancerException", "There was an exception", e)
        }
    }

        fun getUserProfileFromFirebase(id: String): LiveData<UserModel?> {
        val userProfile = MutableLiveData<UserModel?>()
        val db = FirebaseFirestore.getInstance()
        db.collection("userProfiles").document(id)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val user = document.toObject(UserModel::class.java)
                    userProfile.value = user
                } else {
                    userProfile.value = null
                    Log.d("ElseInSuccess", "This was triggered.")
                }
            }
            .addOnFailureListener { exception ->
                // Handle any errors
                Log.e("UserRepository", "Error getting user profile from Firebase", exception)
                userProfile.value = null
            }
        return userProfile
    }
    private fun fetchFromFirebase(id: String, completion: (UserModel?) -> Unit) {
        db.collection("userProfiles").document(id).get()
            .addOnSuccessListener { document ->
                val userProfile = document.toObject(UserModel::class.java)
                completion(userProfile)
            }
            .addOnFailureListener { exception ->
                Log.d("FetchUserProfile", "get failed with ", exception)
                completion(null)
            }
    }
}
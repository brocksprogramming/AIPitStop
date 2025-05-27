package com.aipitstop.aipitstop

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class
TopFreelancerRepository {
    private val firestore = FirebaseFirestore.getInstance()
    suspend fun getUser(userId: String): UserModel? {
        return try {
            val snapshot = firestore.collection("userProfiles").document(userId).get().await()
            snapshot.toObject(UserModel::class.java)
        } catch (e: Exception) {
            Log.e("GetUser", "Error getting user from Firebase", e)
            null
        }
    }
    fun getFreelancerById(freelancerId: String): LiveData<TopFreelancerModel> {
        val freelancerLiveData = MutableLiveData<TopFreelancerModel>()

        firestore.collection("freelancers")
            .document(freelancerId)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val freelancer = document?.toObject(TopFreelancerModel::class.java)
                    freelancerLiveData.value = freelancer ?: TopFreelancerModel(
                        id = "",
                        name = "",
                        completionTime = 0,
                        projectsCompleted = 0,
                        reviewsAmount = 0,
                        rating = 0.0,
                        profileImageUrl = "",
                        rate = 0.0,
                        email = ""
                    )
                }
            }
            .addOnFailureListener { exception ->
                ErrorAndValidation().checkCodeForError { Throwable("There was an error getting the freelancer.") }
            }

        return freelancerLiveData
    }
    suspend fun fetchFreelancersFromFirebase(page: Int, pageSize: Int): List<TopFreelancerModel> {
        try {
            val startIndex = (page - 1) * pageSize
            val endIndex = startIndex + pageSize - 1

            val snapshot = firestore.collection("freelancers")
                .orderBy("name")
                .startAt(startIndex)
                .endAt(endIndex)
                .get()
                .await()

            val freelancers = snapshot.documents.mapNotNull { document ->
                document.toObject(TopFreelancerModel::class.java)
            }
            return freelancers
        } catch (e: Exception) {
            // Handle the exception
            return emptyList()
        }
    }
}
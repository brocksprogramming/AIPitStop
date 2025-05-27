package com.aipitstop.aipitstop

import android.util.Log
import androidx.lifecycle.LiveData
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class ReviewRepository {
    suspend fun retrieveReviewsFromFirebase(entityId: String): List<Review> {
        val reviews = mutableListOf<Review>()
        try {
            val snapshot = FirebaseFirestore.getInstance()
                .collection("reviews")
                .whereEqualTo("entityId", entityId)
                .get()
                .await()

            for (document in snapshot.documents) {
                val review = document.toObject(Review::class.java)
                review?.let {
                    reviews.add(it)
                }
            }
        } catch (e: Exception) {
            // Handle any errors that occur during the retrieval process
            Log.e("ReviewRepository", "Error retrieving reviews from Firebase", e)
        }

        return reviews
    }

    // Other repository methods...
}
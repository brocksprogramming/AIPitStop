package com.aipitstop.aipitstop

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class GigCompletionViewModel : ViewModel() {
    val db = FirebaseFirestore.getInstance()

    private fun calculateAverageRating(freelancerId: String, newRating: Double, callback: (Double) -> Unit) {
        db.collection("reviews")
            .whereEqualTo("freelancerId", freelancerId)
            .get()
            .addOnSuccessListener { querySnapshot ->
                var totalRating = 0.0
                var reviewCount = 0

                for (document in querySnapshot.documents) {
                    val rating = document.getDouble("rating") ?: 0.0
                    totalRating += rating
                    reviewCount++
                }

                totalRating += newRating
                reviewCount++

                val averageRating = totalRating / reviewCount
                callback(averageRating)
            }
            .addOnFailureListener {
                callback(0.0)
            }
    }

    fun submitReview(
        userId: String,
        reviewerName: String,
        rating: Float,
        comment: String,
        callback: (Boolean) -> Unit
    ) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        val reviewerId = currentUser?.uid ?: ""

        val review = Review(
            reviewerId = reviewerId,
            freelancerId = userId,
            reviewerName = reviewerName,
            rating = rating.toDouble(),
            comment = comment,
            timestamp = System.currentTimeMillis()
        )
        // Check if the review already exists
        // Check if a review already exists for the given freelancer and reviewer combination
        db.collection("reviews")
            .whereEqualTo("freelancerId", userId)
            .whereEqualTo("reviewerId", reviewerId)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (querySnapshot.isEmpty) {
                    // No existing review found, proceed with submitting the new review
                    db.collection("reviews")
                        .add(review)
                        .addOnSuccessListener {
                            calculateAverageRating(
                                userId,
                                rating.toDouble()
                            ) { averageRating ->
                                // Update the projectsCompleted and reviewsAmount fields in the user document
                                db.collection("userProfiles")
                                    .document(userId)
                                    .get()
                                    .addOnSuccessListener { userDocument ->
                                        if (userDocument != null) {
                                            val userModel =
                                                userDocument.toObject(UserModel::class.java)
                                            if (userModel != null) {
                                                val updatedUserProjectsCompleted =
                                                    userModel.projectsCompleted + 1
                                                val updatedUserReviewsAmount =
                                                    userModel.numberOfReviews + 1
                                                db.collection("userProfiles")
                                                    .document(userId)
                                                    .update(
                                                        mapOf(
                                                            "projectsCompleted" to updatedUserProjectsCompleted,
                                                            "numberOfReviews" to updatedUserReviewsAmount,
                                                            "rating" to averageRating
                                                        )
                                                    )
                                                    .addOnSuccessListener {
                                                        // Check if the user has an account in the freelancers collection
                                                        db.collection("freelancers")
                                                            .document(userId)
                                                            .get()
                                                            .addOnSuccessListener { freelancerDocument ->
                                                                if (freelancerDocument != null && freelancerDocument.exists()) {
                                                                    val freelancerModel =
                                                                        freelancerDocument.toObject(
                                                                            TopFreelancerModel::class.java
                                                                        )
                                                                    if (freelancerModel != null) {
                                                                        val updatedFreelancerProjectsCompleted =
                                                                            freelancerModel.projectsCompleted + 1
                                                                        val updatedFreelancerReviewsAmount =
                                                                            freelancerModel.reviewsAmount + 1
                                                                        db.collection("freelancers")
                                                                            .document(userId)
                                                                            .update(
                                                                                mapOf(
                                                                                    "projectsCompleted" to updatedFreelancerProjectsCompleted,
                                                                                    "reviewsAmount" to updatedFreelancerReviewsAmount,
                                                                                    "rating" to averageRating
                                                                                )
                                                                            )
                                                                            .addOnSuccessListener {
                                                                                callback(true)
                                                                            }
                                                                            .addOnFailureListener {
                                                                                callback(false)
                                                                                Log.e(
                                                                                    "FailedReviewSubmission",
                                                                                    "Failed submission",
                                                                                    it
                                                                                )
                                                                            }
                                                                    } else {
                                                                        callback(true)
                                                                    }
                                                                } else {
                                                                    callback(true)
                                                                }
                                                            }
                                                            .addOnFailureListener {
                                                                callback(false)
                                                                Log.e(
                                                                    "FailedReviewSubmission",
                                                                    "Failed submission",
                                                                    it
                                                                )
                                                            }
                                                    }
                                                    .addOnFailureListener {
                                                        callback(false)
                                                        Log.e(
                                                            "FailedReviewSubmission",
                                                            "Failed submission",
                                                            it
                                                        )
                                                    }
                                            } else {
                                                callback(false)
                                            }
                                        } else {
                                            callback(false)
                                        }
                                    }
                                    .addOnFailureListener {
                                        callback(false)
                                        Log.e("FailedReviewSubmission", "Failed submission", it)
                                    }
                            }
                        }
                        .addOnFailureListener {
                            callback(false)
                            Log.e("FailedReviewSubmission", "Failed submission", it)
                        }
                }
            }
        }
    }
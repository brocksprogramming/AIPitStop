/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/
package com.aipitstop.aipitstop

import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.tasks.await
import java.util.UUID

class DiscoverController {
    val db = FirebaseFirestore.getInstance()

    fun storeImageFromFB(userId: String, imageUrl: String) {
        // Assuming you have a Firestore database
        val db = FirebaseFirestore.getInstance()
        val userRef = db.collection("users").document(userId)

        // Save the image URL in the user document
        userRef.update("profileImageUrl", imageUrl)
            .addOnSuccessListener {
                // Image URL saved successfully
            }
            .addOnFailureListener { e ->
                // Handle failures
                val TAG = "ProfilePicError"
                Log.e(TAG, "Error updating profile image URL", e)
            }
    }

    fun fetchGigs(orderBy: String, direction: Query.Direction, limit: Long, page: Int): Task<QuerySnapshot> {
        Log.d("DiscoverController", "order by: $orderBy, direction: $direction")
        val offset = page * limit
        return db.collection("gigs")
            .orderBy(orderBy, direction)
            .startAfter(offset)
            .limit(limit)
            .get()
    }
    fun fetchUserGigs(userId: String, orderBy: String, direction: Query.Direction): Task<QuerySnapshot> {
        val query = db.collection("gigs")
            .whereEqualTo("userId", userId)
            .orderBy(orderBy, direction)
            .get()
        return query
    }
    fun deleteUserGigs(id: UUID): Task<Void> {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            return db.collection("gigs")
                .whereEqualTo("id", id.toString())
                .whereEqualTo("userId", currentUser.uid)
                .get()
                .continueWithTask { task ->
                    val batch = db.batch()
                    for (document in task.result?.documents ?: emptyList()) {
                        batch.delete(document.reference)
                    }
                    batch.commit()
                }
        } else {
            // Return a failed task if the user is not logged in
            return Tasks.forException(Exception("User not logged in"))
        }
    }
    fun searchGigs(query: String): Task<QuerySnapshot> {
        return db.collection("gigs")
            .whereGreaterThanOrEqualTo("title", query)
            .whereLessThanOrEqualTo("title", query + "\uf8ff")
            .get()
    }
    fun fetchGigsByCategory(category: String): Task<QuerySnapshot> {
        return db.collection("gigs")
            .whereEqualTo("catTagOne", category)
            .whereEqualTo("catTagTwo", category)
            .whereEqualTo("catTagThree", category)
            .whereEqualTo("catTagFour", category)
            .get()
    }
}
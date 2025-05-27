package com.aipitstop.aipitstop

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class GigAcceptanceController {
    private val db = FirebaseFirestore.getInstance()

    // Method to fetch gigs accepted by a specific user
    fun getAcceptedGigs(userId: String, callback: (List<Gig>) -> Unit) {
        db.collection("gigs")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { documents ->
                val gigs = documents.toObjects(Gig::class.java)
                callback(gigs)
            }
            .addOnFailureListener { exception ->
                // Handle the error appropriately
                Log.e("GigAcceptanceController", "Error fetching accepted gigs: ", exception)
            }
    }

    fun getGigDetails(gigId: String, callback: (Gig) -> Unit) {
        db.collection("gigs").document(gigId)
            .get()
            .addOnSuccessListener { snapshot ->
                val gig = snapshot.toObject(Gig::class.java)
                if (gig != null) {
                    callback(gig)
                }
            }
    }

    fun acceptGig(gigId: String, callback: () -> Unit) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId != null) {
            db.collection("gigs")
                .whereEqualTo("id", gigId)
                .limit(1)
                .get()
                .addOnSuccessListener { querySnapshot ->
                    if (!querySnapshot.isEmpty) {
                        val documentSnapshot = querySnapshot.documents[0]
                        documentSnapshot.reference.update(
                            "acceptedBy",
                            FieldValue.arrayUnion(userId)
                        )
                            .addOnSuccessListener {
                                Log.d("AcceptGig", "User $userId successfully added to gig $gigId")
                                callback()
                            }
                            .addOnFailureListener { exception ->
                                Log.d("FailedToAcceptGig", "Failed to accept gig", exception)
                            }
                    } else {
                        Log.d("GigNotFound", "No gig found with ID: $gigId")
                    }
                }
                .addOnFailureListener { exception ->
                    Log.d("FailedToFetchGig", "Failed to fetch gig", exception)
                }
        } else {
            Log.d("UserNotLoggedIn", "No user is currently logged in")
        }
    }
}
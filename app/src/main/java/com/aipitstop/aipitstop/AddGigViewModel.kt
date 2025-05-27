package com.aipitstop.aipitstop

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await


class AddGigViewModel: ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    private val _gigAddedEvent = MutableLiveData<Boolean>()
    val gigAddedEvent: LiveData<Boolean> = _gigAddedEvent
    suspend fun getUserController(userId: String): UserModel? {
        return try {
            val snapshot = db.collection("userProfiles").document(userId).get().await()
            snapshot.toObject(UserModel::class.java)
        } catch (e: Exception) {
            Log.e("GetUser", "Error getting user from Firebase", e)
            null
        }
    }
    fun getUser(userId: String): LiveData<UserModel?> {
        val userLiveData = MutableLiveData<UserModel?>()
        viewModelScope.launch {
            val user = getUserController(userId)
            userLiveData.postValue(user)
        }
        return userLiveData
    }
    fun addGig(gig: Gig) {
        // Make sure that there are no errors tryng to add the gig to the firebase database
        ErrorAndValidation().checkCodeForError {
            // Create a new document in the "gigs" collection
            db.collection("gigs").add(gig)
                .addOnSuccessListener {
                    // Successfully added the gig
                    _gigAddedEvent.postValue(true)
                }
                .addOnFailureListener { e ->
                    // Handle the failure
                    Log.w(TAG, "Error adding gig", e)
                    _gigAddedEvent.postValue(false)
                }
        }
    }

    companion object {
        private const val TAG = "AddGigViewModel"
    }

    fun onGigAddedComplete() {
        // Notify observers that the gig addition process is complete
        _gigAddedEvent.value = false // Reset the event or use another mechanism to acknowledge the completion
    }

}

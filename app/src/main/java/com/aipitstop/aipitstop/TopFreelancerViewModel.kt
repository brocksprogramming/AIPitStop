package com.aipitstop.aipitstop

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.tasks.await

class TopFreelancerViewModel : ViewModel() {
    val firestore = FirebaseFirestore.getInstance()
    private val _freelancers = MutableLiveData<List<TopFreelancerModel>>()
    val freelancers: LiveData<List<TopFreelancerModel>> = _freelancers
    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage
    private val _selectedFreelancer = MutableLiveData<TopFreelancerModel>()
    private val _searchResults = MutableLiveData<List<TopFreelancerModel>>()
    val searchResults: LiveData<List<TopFreelancerModel>> = _searchResults
    private val topFreelancerRepository = TopFreelancerRepository()
    // TODO I need to paginate the results and make a search method
    fun getUser(userId: String): LiveData<UserModel?> {
        val userLiveData = MutableLiveData<UserModel?>()
        viewModelScope.launch {
            val user = topFreelancerRepository.getUser(userId)
            userLiveData.postValue(user)
        }
        return userLiveData
    }
    fun searchFreelancers(query: String) {
        val foundFreelancers: MutableList<TopFreelancerModel> = mutableListOf()
        try {
            firestore.collection("freelancers")
                .whereEqualTo("name", query).get()
                .addOnSuccessListener { snapShot ->
                    for (document in snapShot) {
                        val freelancer = document.toObject(TopFreelancerModel::class.java)
                        foundFreelancers.add(freelancer)
                    }
                    _searchResults.value = foundFreelancers
                }
                .addOnFailureListener { exception ->
                    ErrorAndValidation().checkCodeForError { exception.message }
                }
        } catch (e: Exception) {
            ErrorAndValidation().checkCodeForError { e.message }
        }
    }

        suspend fun fetchFreelancersFromFirebase(limit: Int) {
            try {

                val query = firestore.collection("freelancers")
                    .orderBy("name")
                    .limit(limit.toLong())

                val snapshot = query.get().await()

                val freelancers = snapshot.documents.mapNotNull { document ->
                    document.toObject(TopFreelancerModel::class.java)
                }

                _freelancers.value = freelancers

            } catch (e: Exception) {
                Log.e("TopFreelancerRepository", "Error fetching freelancers from Firestore: ${e.message}", e)
                _errorMessage.value = "Failed to fetch freelancers"
            }
        }

    suspend fun getFreelancerById(id: String) {
        try {
            val snapshot = firestore.collection("freelancers")
                .document(id)
                .get()
                .await()

            val freelancer = snapshot.toObject(TopFreelancerModel::class.java)
            freelancer?.let {
                _selectedFreelancer.value = it
            }
        } catch (e: Exception) {
            // Handle the exception appropriately
            Log.e("TopFreelancerRepository", "Error fetching freelancer by ID from Firestore: ${e.message}", e)
            throw e
        }
    }
}


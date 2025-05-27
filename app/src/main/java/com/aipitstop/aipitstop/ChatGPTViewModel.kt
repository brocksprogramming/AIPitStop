package com.aipitstop.aipitstop

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch


class ChatGPTViewModel(context: Context): ViewModel() {
    private val chatGPTController = ChatGPTController(context)
    private val _chatMessagesLiveData = MutableLiveData<List<ChatGPTMessage>>()
    private val _tokenRemovalStatus = MutableLiveData<Boolean>()
    val tokenRemovalStatus: LiveData<Boolean> = _tokenRemovalStatus
    val chatMessagesLiveData: LiveData<List<ChatGPTMessage>> get() = _chatMessagesLiveData

    val db = FirebaseFirestore.getInstance()
    val user = FirebaseAuth.getInstance().currentUser?.uid
    fun getUser(userId: String): LiveData<UserModel?> {
        val userLiveData = MutableLiveData<UserModel?>()
        viewModelScope.launch {
            val user = chatGPTController.getUser(userId)
            userLiveData.postValue(user)
        }
        return userLiveData
    }
    fun sendMessage(message: String) {
        chatGPTController.sendMessage(message) { response, tokenCount ->
            val newUserMessage = ChatGPTMessage(message, true)
            val newChatGPTResponse = ChatGPTMessage(response, false)

            val updatedMessages = ArrayList(_chatMessagesLiveData.value ?: emptyList())
            updatedMessages.add(newUserMessage)
            updatedMessages.add(newChatGPTResponse)

            if (user != null) {
                removeTokensFromUser(user, tokenCount, MainActivity())
            }

            _chatMessagesLiveData.postValue(updatedMessages)
        }
    }
    // Add the tokens to the user
    fun addTokensToUser(userId: String, tokensToAdd: Int) {
        val userRef = db.collection("userProfiles").document(userId)
        db.runTransaction { transaction ->
            val snapshot = transaction.get(userRef)
            val currentTokens = snapshot.getLong("tokens") ?: 0L
            val newTokenCount = currentTokens + tokensToAdd
            transaction.update(userRef, "tokens", newTokenCount)
            newTokenCount
        }.addOnSuccessListener { newTokenCount ->
            Log.d("ViewModel", "Transaction success: User tokens updated to $newTokenCount")
        }.addOnFailureListener { e ->
            Log.w("ViewModel", "Transaction failure: ", e)
        }
    }
    // Check how many tokens the user has and remove the tokens from the user.
    fun removeTokensFromUser(userId: String, tokensToRemove: Int, context: Context) {
        val db = FirebaseFirestore.getInstance()
        val userRef = db.collection("userProfiles").document(userId)

        userRef.get().addOnSuccessListener { document ->
            if (document != null && document.exists()) {
                val currentTokens = document.getLong("gptTokens") ?: 0L

                if (currentTokens >= tokensToRemove) {
                    val newTokenCount = currentTokens - tokensToRemove

                    userRef.update("gptTokens", newTokenCount)
                        .addOnSuccessListener {
                            Log.d("ViewModel", "User tokens updated to $newTokenCount")
                            _tokenRemovalStatus.value = true
                        }
                        .addOnFailureListener { e ->
                            Log.w("ViewModel", "Error updating user tokens", e)
                            _tokenRemovalStatus.value = false
                        }
                } else {
                    userRef.update("gptTokens", 0)
                    Toast.makeText(context, "You don't have enough tokens for the current prompt", Toast.LENGTH_SHORT).show()
                    _tokenRemovalStatus.value = false
                }
            } else {
                Log.d("ViewModel", "User profile document does not exist")
                _tokenRemovalStatus.value = false
            }
        }.addOnFailureListener { e ->
            Log.w("ViewModel", "Error retrieving user profile", e)
            _tokenRemovalStatus.value = false
        }
    }
    // Add this method to fetch the token amount from Firebase
    fun fetchTokenAmount(): LiveData<Long> {
        val tokenAmountLiveData = MutableLiveData<Long>()
        val userRef = db.collection("userProfiles").document(user ?: "")

        userRef.get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val tokenAmount = document.getLong("gptTokens") ?: 0L
                    tokenAmountLiveData.value = tokenAmount
                } else {
                    tokenAmountLiveData.value = 0L
                }
            }
            .addOnFailureListener { e ->
                Log.w("ViewModel", "Error retrieving user profile", e)
                tokenAmountLiveData.value = 0L
            }

        return tokenAmountLiveData
    }
}

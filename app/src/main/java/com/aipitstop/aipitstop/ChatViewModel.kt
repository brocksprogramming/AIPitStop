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
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.util.Timer
import java.util.TimerTask

class ChatViewModel : ViewModel() {
    private val chatController = ChatController()
    private val _chatMessagesLiveData = MutableLiveData<List<ChatDataModel>>()
    val chatMessagesLiveData: LiveData<List<ChatDataModel>> = _chatMessagesLiveData
    private val _userProfile = MutableLiveData<UserModel?>()
    val userProfile: LiveData<UserModel?> = _userProfile
    private val _chatRoomIdLiveData = MutableLiveData<String>()
    val chatRoomIdLiveData: LiveData<String> = _chatRoomIdLiveData
    private val firestore = FirebaseFirestore.getInstance()
    private val _freelancerName = MutableLiveData<String>()
    private lateinit var timer: Timer
    private lateinit var chatRoomId: String
    val freelancerName: LiveData<String> get() = _freelancerName
    val _username = MutableLiveData<String>()
    val username: LiveData<String> = _username
    fun getUser(userId: String): LiveData<UserModel?> {
        val userLiveData = MutableLiveData<UserModel?>()
        viewModelScope.launch {
            val user = chatController.getUser(userId)
            userLiveData.postValue(user)
        }
        return userLiveData
    }

    fun fetchFreelancerName(freelancerId: String) {
        firestore.collection("freelancers").document(freelancerId)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val name = document.getString("name") ?: ""
                    _freelancerName.value = name
                } else {
                    _freelancerName.value = "Unknown"
                }
            }
            .addOnFailureListener { exception ->
                Log.e("ChatViewModel", "Error fetching freelancer name", exception)
                _freelancerName.value = "Unknown"
            }
    }
    fun fetchUserName(userId: String) {
        firestore.collection("userProfiles").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val name = document.getString("name") ?: ""
                    _username.value = name
                } else {
                    _username.value = "Unknown"
                }
            }
            .addOnFailureListener {
                _freelancerName.value = "Unknown"
            }

    }
    fun fetchChatMessages(chatRoomId: String) {
        chatController.fetchChatMessages(chatRoomId,
            onSuccess = { messages ->
                _chatMessagesLiveData.postValue(messages)
            },
            onFailure = { exception ->
                Log.e("ChatViewModel", "Error fetching chat messages", exception)
            }
        )
    }

    fun sendMessage(chatRoomId: String, message: List<ChatDataModel>) {
        message.forEach { message ->
            chatController.sendMessage(chatRoomId, message,
                onSuccess = {
                    // Message sent successfully, update the live data
                    val updatedMessages = _chatMessagesLiveData.value?.plus(message) ?: listOf(message)
                    _chatMessagesLiveData.value = updatedMessages
                },
                onFailure = { exception ->
                    Log.e("ChatViewModel", "Error sending message", exception)
                }
            )
        }
    }
    fun getUserProfileFromFirebase(id: String): LiveData<UserModel?> {
        val db = FirebaseFirestore.getInstance()
        db.collection("userProfiles").document(id)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val user = document.toObject(UserModel::class.java)
                    _userProfile.value = user
                } else {
                    _userProfile.value = null
                    Log.d("ElseInSuccess", "This was triggered.")
                }
            }
            .addOnFailureListener { exception ->
                // Handle any errors
                Log.e("UserRepository", "Error getting user profile from Firebase", exception)
                _userProfile.value = null
            }
        return userProfile
    }
    fun getOrCreateChatRoomId(userId1: String, userId2: String) {
        chatController.getOrCreateChatRoomId(userId1, userId2) { chatRoomId ->
            this.chatRoomId = chatRoomId
            _chatRoomIdLiveData.value = chatRoomId
            startPeriodicChatUpdate()
        }
    }
    private fun startPeriodicChatUpdate() {
        timer = Timer()
        timer.schedule(object : TimerTask() {
            override fun run() {
                fetchChatMessages(chatRoomId)
            }
        }, 0, 5000) // Update every 5 seconds (adjust as needed)
    }

    private fun stopPeriodicChatUpdate() {
        timer.cancel()
    }
    override fun onCleared() {
        super.onCleared()
        stopPeriodicChatUpdate()
    }
}

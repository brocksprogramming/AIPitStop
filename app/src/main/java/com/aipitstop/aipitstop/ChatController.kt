/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/
package com.aipitstop.aipitstop


import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.tasks.await


class ChatController {

    private val db = FirebaseFirestore.getInstance()
    suspend fun getUser(userId: String): UserModel? {
        return try {
            val snapshot = db.collection("userProfiles").document(userId).get().await()
            snapshot.toObject(UserModel::class.java)
        } catch (e: Exception) {
            Log.e("GetUser", "Error getting user from Firebase", e)
            null
        }
    }
    fun getOrCreateChatRoomId(userId1: String, userId2: String, callback: (String) -> Unit) {
        val ids = listOf(userId1, userId2).sorted()  // Ensure consistent ordering
        val potentialRoomId = ids.joinToString("-")

        // Check if a chat room with these sorted user IDs already exists
        db.collection("chatRooms")
            .whereEqualTo("userId1", ids[0])
            .whereEqualTo("userId2", ids[1])
            .limit(1)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    // No existing chat room, create a new one
                    val newChatRoom = hashMapOf(
                        "userId1" to ids[0],
                        "userId2" to ids[1]
                    )
                    db.collection("chatRooms").document(potentialRoomId).set(newChatRoom).addOnSuccessListener {
                        // Successfully created new chat room
                        callback(potentialRoomId)
                    }.addOnFailureListener {
                        // Handle failures of creating a new chat room, possibly retry or log
                    }
                } else {
                    // Existing chat room found
                    callback(documents.documents.first().id)
                }
            }
            .addOnFailureListener { exception ->
                // Handle the case where Firestore query failed
                Log.e("Firebase", "Error fetching chat rooms: ", exception)
            }
    }
    fun sendMessage(chatRoomId: String, message: ChatDataModel, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        val messageData = hashMapOf(
            "userId" to message.userId,
            "roomId" to message.roomId,
            "username" to message.username,
            "txtReceiverMessage" to message.txtReceiverMessage,
            "txtSenderMessage" to message.txtSenderMessage,
            "chatSenderName" to message.chatSenderName,
            "chatReceiverName" to message.chatReceiverName,
            "profileImageUri" to message.profileImageUri,
            "date" to message.date,
            "timestamp" to message.timestamp,
            "isRead" to message.isRead
        )

        db.collection("chatRooms").document(chatRoomId).collection("messages")
            .add(messageData)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { exception ->
                onFailure(exception)
            }
    }

    fun getChats(callback: (List<ChatDataModel>) -> Unit) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        db.collection("chatRooms")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { snapshot ->
                val chats = snapshot.toObjects(ChatDataModel::class.java)
                callback(chats)
            }
    }

    fun fetchChatMessages(chatRoomId: String, onSuccess: (List<ChatDataModel>) -> Unit, onFailure: (Exception) -> Unit) {
        db.collection("chatRooms").document(chatRoomId).collection("messages")
            .orderBy("timestamp")
            .get()
            .addOnSuccessListener { documents ->
                val messages = documents.toObjects(ChatDataModel::class.java)
                onSuccess(messages)
            }
            .addOnFailureListener { exception ->
                onFailure(exception)
            }
    }
    fun fetchUserData(userId: String, onSuccess: (UserModel) -> Unit, onFailure: (Exception) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        db.collection("userProfiles").document(userId)
            .get()
            .addOnSuccessListener { document ->
                val userProfile = document.toObject(UserModel::class.java)
                userProfile?.let {
                    onSuccess(it)
                } ?: run {
                    onFailure(Exception("User profile not found"))
                }
            }
            .addOnFailureListener { _ ->
                onFailure(Exception("There was an error getting the user data."))
            }
    }
        private fun QuerySnapshot.toChatDataModelList(): List<ChatDataModel> {
            return this.documents.mapNotNull { document ->
                try {
                    document.toObject(ChatDataModel::class.java)?.copy(userId = document.id)
                } catch (e: Exception) {
                    null
                }
            }
        }


    // Reference to the chat messages collection in Firestore
    private val chatMessagesCollection = db.collection("chatMessages")

    // LiveData for observing chat messages
    private val _chatMessagesLiveData = MutableLiveData<List<ChatMessageModel>>()

    // LiveData for observing errors
    private val _errorLiveData = MutableLiveData<String>()

    init {
        listenForMessages()
    }

    // Function to listen for new messages
    private fun listenForMessages() {
        chatMessagesCollection.orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    _errorLiveData.value = "Listen failed: ${e.message}"
                    return@addSnapshotListener
                }

                val messages = mutableListOf<ChatMessageModel>()
                for (doc in snapshot!!) {
                    val message = doc.toObject(ChatMessageModel::class.java)
                    messages.add(message)
                }
                _chatMessagesLiveData.value = messages
            }
    }
}



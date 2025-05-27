package com.aipitstop.aipitstop

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Date

class DiscoverViewModel: ViewModel() {
    private val _gigList = MutableLiveData<List<Gig>>()
    val gigList: LiveData<List<Gig>> = _gigList
    private val _searchResults = MutableLiveData<List<Gig>>()
    val searchResults: LiveData<List<Gig>> = _searchResults
    private val _filteredGigs = MutableLiveData<List<Gig>>()
    val filteredGigs: LiveData<List<Gig>> = _filteredGigs
    private val _userGigs = MutableLiveData<List<Gig>>()
    val userGigs: LiveData<List<Gig>> = _userGigs
    private val _hasMoreGigs = MutableLiveData(true)
    val hasMoreGigs: LiveData<Boolean> = _hasMoreGigs
    private val _isLoading = MutableLiveData<Boolean>()
    private var _currentQuery = MutableLiveData<String>()
    private val gigController = GigAcceptanceController()
    private val _notifications = MutableLiveData<List<NotificationItem>>()
    val notifications: LiveData<List<NotificationItem>> = _notifications
    private val _hasMoreFilteredGigs = MutableLiveData(true)
    val hasMoreFilteredGigs: LiveData<Boolean> = _hasMoreFilteredGigs
    private val _hasMoreSearchedGigs = MutableLiveData(true)
    val hasMoreSearchedGigs: LiveData<Boolean> = _hasMoreSearchedGigs
    val db = FirebaseFirestore.getInstance()
    var isLastPage = false
    // TODO the fetchAll gigs isn't working because of the descending order startDate is in and has to do with the startAt. It's probably also why lastvisible wasn't working. Maybe reverse the order?

    fun fetchAllGigs(orderBy: String, direction: Query.Direction, limit: Long) {
        viewModelScope.launch {
            val query = db.collection("gigs")
                .orderBy(orderBy, direction)
                .limit(limit)

            try {
                val querySnapshot = query.get().await()
                val gigs = querySnapshot.toObjects(Gig::class.java)
                _gigList.value = gigs
            } catch (exception: Exception) {
                Log.e(TAG, "Error fetching gigs: ", exception)
            }
        }
    }

    fun fetchUserGigs(userId: String, orderBy: String, direction: Query.Direction, limit: Long) {
        viewModelScope.launch {
            val query = db.collection("gigs")
                .whereEqualTo("userId", userId)
                .orderBy(orderBy, direction)
                .limit(limit)

            query.get().addOnSuccessListener { documents ->
                val gigs = documents.toObjects(Gig::class.java)
                _userGigs.value = gigs
            }.addOnFailureListener {
                // Handle the failure case
            }
        }
    }

    suspend fun searchGigs(queryString: String, limit: Long) {
        val query = db.collection("gigs")
            .whereEqualTo("title", queryString)
            .orderBy("startDate", Query.Direction.DESCENDING)
            .limit(limit)

        val querySnapshot = query.get().await()
        val results = querySnapshot.toObjects(Gig::class.java)
        _searchResults.value = results
    }

    fun filterGigsByCategory(category: String, limit: Long) {
        if (category.isEmpty() || category == "All Categories") {
            _filteredGigs.value = _gigList.value
            _isLoading.value = false
        } else {
            val queries = listOf(
                db.collection("gigs").whereEqualTo("catTagOne", category),
                db.collection("gigs").whereEqualTo("catTagTwo", category),
                db.collection("gigs").whereEqualTo("catTagThree", category),
                db.collection("gigs").whereEqualTo("catTagFour", category)
            )

            val tasks = queries.map { query ->
                query.orderBy("startDate", Query.Direction.DESCENDING)
                    .limit(limit)
                    .get()
            }

            Tasks.whenAllSuccess<QuerySnapshot>(tasks)
                .addOnSuccessListener { querySnapshots ->
                    val gigs = mutableListOf<Gig>()
                    for (querySnapshot in querySnapshots) {
                        gigs.addAll(querySnapshot.toObjects(Gig::class.java))
                    }
                    gigs.sortByDescending { it.startDate }
                    _filteredGigs.value = gigs
                }
                .addOnFailureListener { exception ->
                    Log.e(TAG, "Error filtering gigs by category", exception)
                }
        }
    }


    fun fetchNotifications() {
        // Gets the current user from firebase
        val currentUser = FirebaseAuth.getInstance().currentUser
        val notificationItems = mutableListOf<NotificationItem>()
        // Checks if the user is null
        if (currentUser != null) {
            val userId = currentUser.uid
            val freelanceCollection = db.collection("freelancers")

            // Get the gigs for the specific user using the userId
            gigController.getAcceptedGigs(userId) { gigs ->
                val freelanceFetchedTasks = mutableListOf<Task<DocumentSnapshot>>()
                // Foreach gig go through and get the document with the freelancerId
                gigs.forEach { gig ->
                    gig.acceptedBy.forEach { freelancerId ->
                        val freelanceFetchedTask = freelanceCollection.document(freelancerId).get()
                        freelanceFetchedTasks.add(freelanceFetchedTask)
                    }
                }

                Tasks.whenAllSuccess<DocumentSnapshot>(freelanceFetchedTasks)
                    .addOnSuccessListener { freelanceSnapshots ->
                        val maxAcceptedBySize = gigs.maxOfOrNull { it.acceptedBy.size } ?: 1
                        freelanceSnapshots.forEachIndexed { index, freelanceSnapshot ->
                            val user = freelanceSnapshot.toObject(TopFreelancerModel::class.java)
                            val userName = user?.name ?: ""
                            val gigIndex = index / maxAcceptedBySize
                            val gig = gigs[gigIndex]
                            if (gig.acceptedBy.isNotEmpty()) {
                                val freelancerId = gig.acceptedBy[index % gig.acceptedBy.size]
                                val notificationId =
                                    "${gig.id}_$freelancerId" // Generate a unique notification ID
                                notificationItems.add(
                                    NotificationItem(
                                        id = notificationId,
                                        username = "${gig.title} was accepted by: $userName",
                                        type = NotificationType.GIG,
                                        gigId = gig.id,
                                        freelancerId = freelancerId, // Add this to the notification
                                        timeStamp = gig.startDate.toDate()
                                    )
                                )
                            }
                            _notifications.postValue(notificationItems)
                        }
                    }
                    .addOnFailureListener { exception ->
                        Log.e(TAG, "Error fetching user profiles", exception)
                    }
            }

            // Fetch chat notifications from freelancers and users
            val queries = listOf(
            db.collection("chatRooms").whereEqualTo("userId1", currentUser.uid),
            db.collection("chatRooms").whereEqualTo("userId2", currentUser.uid))
            val tasks = queries.map { query ->
                query.get().continueWithTask { chatRoomTask ->
                    if (chatRoomTask.isSuccessful) {
                        val chatRoomSnapshots = chatRoomTask.result
                        val messagesTasks = chatRoomSnapshots.documents.map { chatRoomSnapshot ->
                            chatRoomSnapshot.reference.collection("messages").get()
                        }
                        Tasks.whenAllSuccess<QuerySnapshot>(messagesTasks)
                    } else {
                        Tasks.forException<QuerySnapshot>(chatRoomTask.exception!!)
                    }
                }
            }

            Tasks.whenAllSuccess<List<QuerySnapshot>>(tasks)
                .addOnSuccessListener { querySnapshots ->
                    val processedParticipantIds = mutableSetOf<String>()
                    querySnapshots.forEach { querySnapshot ->
                        querySnapshot.forEach { chatSnapshots ->
                            chatSnapshots.forEach { chatSnapshot ->
                                val chat = chatSnapshot.toObject(ChatDataModel::class.java)
                                val splitRoomId = chat.roomId.split("-")
                                var otherParticipantId: String? = null
                                splitRoomId.forEach { particularUserId ->
                                    if (currentUser.uid != particularUserId) {
                                        otherParticipantId = particularUserId
                                    }
                                }
                                otherParticipantId?.let { participantId ->
                                    if (otherParticipantId != "") {
                                        // Check if the participant ID has already been processed
                                        if (!processedParticipantIds.contains(otherParticipantId)) {
                                            // Add the participant ID to the set of processed IDs
                                            processedParticipantIds.add(participantId)
                                            // Check if the other participant is a freelancer or a user
                                            db.collection("freelancers").document(participantId)
                                                .get()
                                                .addOnSuccessListener { freelanceSnapshot ->
                                                    if (freelanceSnapshot.exists()) {
                                                        // The other participant is a freelancer
                                                        val user = freelanceSnapshot.toObject(
                                                            TopFreelancerModel::class.java
                                                        )
                                                        val userName = user?.name ?: ""
                                                        val notificationId = chat.roomId
                                                        notificationItems.add(
                                                            NotificationItem(
                                                                id = notificationId,
                                                                username = "Chat with freelancer: $userName",
                                                                type = NotificationType.CHAT,
                                                                gigId = "",
                                                                freelancerId = participantId,
                                                                timeStamp = chat.timestamp
                                                            )
                                                        )
                                                        _notifications.postValue(notificationItems)
                                                    } else {
                                                        // The other participant is a user
                                                        db.collection("userProfiles")
                                                            .document(participantId)
                                                            .get()
                                                            .addOnSuccessListener { userSnapshot ->
                                                                val user =
                                                                    userSnapshot.toObject(UserModel::class.java)
                                                                val userName = user?.name ?: ""
                                                                val notificationId = chat.roomId
                                                                notificationItems.add(
                                                                    NotificationItem(
                                                                        id = notificationId,
                                                                        username = "Chat with: $userName",
                                                                        type = NotificationType.CHAT,
                                                                        gigId = "",
                                                                        freelancerId = participantId,
                                                                        timeStamp = chat.timestamp
                                                                    )
                                                                )
                                                                _notifications.postValue(
                                                                    notificationItems
                                                                )
                                                            }
                                                    }
                                                }.addOnFailureListener { exception ->
                                                    Log.e(
                                                        TAG,
                                                        "Error getting freelancer",
                                                        exception
                                                    )
                                                }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                .addOnFailureListener { exception ->
                    Log.e(TAG, "Error fetching chats", exception)
                }
        }
    }


    fun deleteNotification(notificationId: String, gigId: String, freelancerId: String, type: NotificationType, timestamp: Date) {
        val notificationItems = _notifications.value?.toMutableList() ?: mutableListOf()
        val iterator = notificationItems.iterator()
        while (iterator.hasNext()) {
            val item = iterator.next()
            if (item.id == notificationId) {
                iterator.remove()
                break
            }
        }
        _notifications.value = notificationItems

        when (type) {
            NotificationType.GIG ->
                // Remove the freelancerId from the acceptedBy list
                db.collection("gigs")
                    .whereEqualTo("id", gigId)
                    .get()
                    .addOnSuccessListener { documents ->
                        if (documents.size() > 0) {
                            val document = documents.first()
                            document.reference.update(
                                "acceptedBy",
                                FieldValue.arrayRemove(freelancerId)
                            )
                                .addOnSuccessListener {
                                    Log.d(TAG, "Freelancer removed from gig successfully")
                                }
                                .addOnFailureListener { e ->
                                    Log.e(TAG, "Error removing freelancer from gig", e)
                                }
                        } else {
                            Log.d(TAG, "Gig not found with ID: $gigId")
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Error querying gigs", e)
                    }
            NotificationType.CHAT -> {
                // Remove the chat notification from the database
// Remove the chat notification from the database
                db.collection("chatRooms").document(notificationId).get()
                    .addOnSuccessListener { document ->
                        // Remove the chatrooms document for the particular chatroom ID
                        document.reference.delete()
                    }.addOnFailureListener {
                        Log.e(TAG, "Error getting chatroom Id", it)
                    }
            }
        }
    }
        // Fetch chats

    companion object {
        private const val TAG = "DiscoverViewModel"
    }
}

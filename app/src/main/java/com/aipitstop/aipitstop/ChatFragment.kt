/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/

package com.aipitstop.aipitstop

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.aipitstop.aipitstop.databinding.FragmentChatBinding
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatFragment(private val otherUserId: String) : Fragment() {
    // Get the current user ID
    private val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
    private val chatViewModel = ChatViewModel()
    private lateinit var chatAdapter: ChatAdapter
    private lateinit var binding: FragmentChatBinding
    private lateinit var chatController: ChatController
    private lateinit var profileImageUri: String
    private lateinit var senderName: String
    private lateinit var editTextChatMessage: EditText
    private lateinit var chatRoomId: String
    private val errorAndValidation: ErrorAndValidation = ErrorAndValidation()
    private var score: Double = 0.0
    private var magnitude: Double = 0.0
    private var isProfileLoaded = false
    private var isMessageObservable = false
    fun isLoggedIn() {
        if (FirebaseAuth.getInstance().currentUser == null) {
            // User is not logged in, navigate to the login fragment
            // Create an instance of the LoginFragment
            val loginFragment = LoginFragment()
            // Use the supportFragmentManager to begin a transaction, replace the current fragment with LoginFragment
            // Make sure this code is executed within an activity context. If you're in a fragment, use requireActivity().supportFragmentManager
            requireActivity().supportFragmentManager.beginTransaction().apply {
                replace(R.id.fragment_container, loginFragment)
                addToBackStack(null) // Optional: Add this transaction to the back stack
                commit()
            }
        } else {
            errorAndValidation.checkCodeForError { Throwable("User was not logged in.") }
            MainActivity().finish()
        }
    }



    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if(userId != null) {
            // Check if the user has made a user profile.
            chatViewModel.getUser(userId).observe(viewLifecycleOwner){ user ->
                if(user == null){
                    Toast.makeText(context, "Sorry, you must create a profile.", Toast.LENGTH_SHORT).show()
                    backToDiscoverFragment()
                }
            }
        }
        chatController = ChatController()
        // Check if the user is logged in
        isLoggedIn()
        binding = FragmentChatBinding.inflate(inflater, container, false)

        // Check for any errors in the code and if they are found log them
        // Check if the user is logged in
        val currentUser = FirebaseAuth.getInstance().currentUser


        // Check if the user is logged in
        if (currentUser == null) {
            // User not logged in, redirect to LoginFragment
            redirectToLoginFragment()
            return binding.root // Return the view to avoid further execution (optional based on implementation)
        }
        if (currentUserId != null) {

            // Initialize the adapter with an empty list or initial data
            chatAdapter = ChatAdapter(emptyList(), currentUserId)
            // Check the code for errors and if any are found log them
            // Trigger message loading
            chatViewModel.getOrCreateChatRoomId(currentUserId, otherUserId)
        } else {
            // If the user can't be gotten then log an error.
            ErrorAndValidation().checkCodeForError { Throwable("There has been an error getting the user.") }
            // Close out the activity
            MainActivity().finish()
        }
        chatViewModel.chatMessagesLiveData.observe(viewLifecycleOwner) { messages ->
            chatAdapter.updateData(messages)
            binding.recyclerView.scrollToPosition(chatAdapter.itemCount - 1)
        }

        // Observe LiveData from the ViewModel
        observeChatMessages()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Set the recycler view to the chat adapter
        setupRecyclerView()
        // Set the profileImageUri and senderName to a default value
        profileImageUri = ""
        senderName = ""
        // Load the user profile
        loadUserProfile()
        // Disable send button until profile is loaded
        binding.btnSend.isEnabled = false

        // Send button onClickListener
        binding.btnSend.setOnClickListener {
            if (isProfileLoaded) {
                sendMessage()
            } else {
                Toast.makeText(requireContext(), "Profile is loading, please wait.", Toast.LENGTH_SHORT).show()
            }
        }
        binding.backArrowChat?.setOnClickListener {
            backToDiscoverFragment()
        }
        // Call to function that gets the user profile
        chatViewModel.getUserProfileFromFirebase(currentUserId.toString())
        chatViewModel.userProfile.observe(viewLifecycleOwner) { userProfile ->
            profileImageUri = userProfile?.profileImageUrl ?: ""
            senderName = userProfile?.name ?: ""
            // Set the sender and receiver's names
            binding.txtSenderName.text = senderName ?: ""
        }

        binding.txtReceiverName.text = otherUserId
        // Assigning editTextChatMessage here works because the view has been created
        editTextChatMessage = view.findViewById(R.id.editTextChatMessage)
        val errorAndValidation = ErrorAndValidation()

        binding.btnGigCompleted.setOnClickListener {
            openGigCompletionFragment()
        }
        // Fetch and observe freelancer's name
        chatViewModel.fetchFreelancerName(otherUserId)
        chatViewModel.freelancerName.observe(viewLifecycleOwner) { freelancerName ->
            binding.txtReceiverName.text = freelancerName
        }
        chatViewModel.fetchUserName(otherUserId)
        chatViewModel.username.observe(viewLifecycleOwner) { otherUsername ->
            binding.txtReceiverName.text = otherUsername
        }
        chatViewModel.chatRoomIdLiveData.observe(viewLifecycleOwner) {
            this.chatRoomId = it
            // Fetch the chat messages
            chatViewModel.fetchChatMessages(it)
            // Enable send button
            binding.btnSend.isEnabled = true
        }
        chatViewModel.chatMessagesLiveData.observe(viewLifecycleOwner) { chatMessages ->
            // Update the recycler view with the fetched chat messages
            chatAdapter.updateData(chatMessages)
        }
    }
    private fun loadUserProfile() {
        chatViewModel.getUserProfileFromFirebase(currentUserId.toString())
        chatViewModel.userProfile.observe(viewLifecycleOwner) { userProfile ->
            profileImageUri = userProfile?.profileImageUrl ?: ""
            senderName = userProfile?.name ?: ""
            binding.txtSenderName.text = senderName
            isProfileLoaded = true
            binding.btnSend.isEnabled = true
        }
    }

    private fun sendMessage() {
        if (!::chatRoomId.isInitialized) {
            Toast.makeText(requireContext(), "Chat room is not initialized yet", Toast.LENGTH_SHORT).show()
            return
        }
        val messageText = editTextChatMessage.text.toString()
        val sanitizedMessage = errorAndValidation.sanitizeString(messageText)
        val timestamp = Date()
        val sanitizedUserId = errorAndValidation.sanitizeString(currentUserId.toString())
        val sanitizedRoomId = errorAndValidation.sanitizeString(chatRoomId)
        val sanitizedUsername = errorAndValidation.sanitizeString(currentUserId.toString())
        val sanitizedSenderName = errorAndValidation.sanitizeString(senderName)
        val sanitizedReceiverName = errorAndValidation.sanitizeString(otherUserId)
        val sanitizedProfileImageUri = profileImageUri
        val sanitizedDate = errorAndValidation.sanitizeString(
            SimpleDateFormat(
                "dd/MM/yyyy",
                Locale.getDefault()
            ).format(timestamp)
        )

        // Validate message before sending
        if (sanitizedMessage.isNotEmpty() && errorAndValidation.validateInput(
                "Chat Text",
                sanitizedMessage
            )
        ) {
            SentimentAnalyzer().analyzeSentiment(sanitizedMessage) { sentiment ->
                if (sentiment != null) {
                    score = sentiment.score
                    magnitude = sentiment.magnitude

                    if (score >= -0.5 && magnitude <= 1.5) {
                        val newMessage = listOf(
                            ChatDataModel(
                                userId = sanitizedUserId,
                                roomId = sanitizedRoomId,
                                username = sanitizedUsername,
                                txtReceiverMessage = sanitizedMessage,
                                txtSenderMessage = sanitizedMessage,
                                chatSenderName = sanitizedSenderName,
                                chatReceiverName = sanitizedReceiverName,
                                profileImageUri = sanitizedProfileImageUri,
                                date = sanitizedDate,
                                timestamp = timestamp,
                                isRead = false
                            )
                        )
                        // Send the message and set isMessageObservable equal to true. This allows the asynchronous method obsereChatMessagesLiveData() to run in time.
                        messageIsObservable(sanitizedRoomId, newMessage)
                        if(isMessageObservable) {
                            observeChatMessagesLiveData()
                        }
                        // Scroll to the bottom to show the latest message
                        binding.recyclerView.scrollToPosition(chatAdapter.itemCount - 1)

                        // Clear the input field
                        editTextChatMessage.setText("")
                    } else {
                        Toast.makeText(
                            requireContext(),
                            "This message has been flagged for improper sentiment",
                            Toast.LENGTH_SHORT
                        ).show()
                        errorAndValidation.checkCodeForError {
                            Throwable(
                                String.format(
                                    "%s%s",
                                    sanitizedUsername,
                                    " used improper sentiment."
                                )
                            )
                        }
                    }
                } else {
                    errorAndValidation.checkCodeForError { Throwable("Sentiment analysis failed in Chat") }
                }
            }
        } else {
            Toast.makeText(
                requireContext(),
                "Message cannot be empty or invalid",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    private fun messageIsObservable(chatRoomId: String, message:List<ChatDataModel>) {
        // Send the message using the ChatViewModel
        chatViewModel.sendMessage(chatRoomId, message)
        isMessageObservable = true
    }
    private fun observeChatMessagesLiveData() {
        // Assuming your adapter has a function to add a message and refresh
        chatViewModel.chatMessagesLiveData.observe(viewLifecycleOwner) { message ->
            chatAdapter.updateData(message)
        }
        isMessageObservable = false
    }
    private fun openGigCompletionFragment() {
        val gigCompletionFragment = GigCompletionFragment()

        // Pass the gigId as an argument to the GigCompletionFragment
        val bundle = Bundle()
        // TODO put the actual gig id in the putString
        bundle.putString("userId", otherUserId) // Replace with your actual gigId
        bundle.putString("userName", senderName)
        gigCompletionFragment.arguments = bundle

        val transaction = requireActivity().supportFragmentManager.beginTransaction()
        transaction.setCustomAnimations(
            R.anim.slide_in_right, // Animation for the entering fragment
            R.anim.slide_out_left, // Animation for the exiting fragment
            R.anim.slide_in_left, // Animation for the fragment returning to the previous state
            R.anim.slide_out_right // Animation for the fragment being popped off the stack
        ).replace(R.id.fragment_container, gigCompletionFragment)
        .addToBackStack(null)
        .commit()
    }
    private fun setupRecyclerView() {
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(context).apply {
                reverseLayout = false
                stackFromEnd = true
            }
            adapter = chatAdapter
        }
    }

    private fun observeChatMessages() {
        chatViewModel.chatMessagesLiveData.observe(viewLifecycleOwner) { messages ->
            chatAdapter.updateData(messages)
        }
    }

    private fun redirectToLoginFragment() {
        // Create an instance of the LoginFragment
        val loginFragment = LoginFragment()
        // Use the supportFragmentManager to begin a transaction, replace the current fragment with LoginFragment
        // Make sure this code is executed within an activity context. If you're in a fragment, use requireActivity().supportFragmentManager
        requireActivity().supportFragmentManager.beginTransaction().apply {
            replace(R.id.fragment_container, loginFragment)
            commit()
        }
        return
    }
    private fun backToDiscoverFragment() {
        // User is not logged in, navigate to the login fragment
        // Create an instance of the LoginFragment
        val discoverFragment = DiscoverFragment()
        // Use the supportFragmentManager to begin a transaction, replace the current fragment with LoginFragment
        // Make sure this code is executed within an activity context. If you're in a fragment, use requireActivity().supportFragmentManager
        requireActivity().supportFragmentManager.beginTransaction().apply {
            replace(R.id.fragment_container, discoverFragment)
            commit()
        }
    }
}
    




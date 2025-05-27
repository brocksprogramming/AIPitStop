package com.aipitstop.aipitstop


import android.content.Context
import android.util.Log
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ChatGPTController(context: Context) {
    private val apiService by lazy {
        ChatGPTApiService.create(context)
    }
    private val db = FirebaseFirestore.getInstance()
    private val userId = FirebaseAuth.getInstance().currentUser?.uid
    suspend fun getUser(userId: String): UserModel? {
        return try {
            val snapshot = db.collection("userProfiles").document(userId).get().await()
            snapshot.toObject(UserModel::class.java)
        } catch (e: Exception) {
            Log.e("GetUser", "Error getting user from Firebase", e)
            null
        }
    }
    fun sendMessage(userMessage: String, callback: (String, Int) -> Unit) {
        val messageList = listOf(
            Message("system", "You are a helpful assistant."),
            Message("user", userMessage)
        )
        val request = ChatGPTRequest(messages = messageList)

        val call = apiService.sendMessage(request)
        call.enqueue(object : Callback<ChatGPTResponse> {
            override fun onResponse(call: Call<ChatGPTResponse>, response: Response<ChatGPTResponse>) {
                if (response.isSuccessful) {
                    val chatGPTResponse = response.body()
                    val assistantMessage = chatGPTResponse?.choices?.firstOrNull()?.message?.content
                    if (assistantMessage != null) {
                        // Estimate the number of tokens in the users message
                        val userTokenCount = ChatGPTFragment().estimateGptTokens(userMessage)
                        // Estimate the number of tokens in the assistant's message
                        val responseTokenCount = ChatGPTFragment().estimateGptTokens(assistantMessage)
                        // Get total tokens used
                        val totalTokens = userTokenCount + responseTokenCount
                        callback(assistantMessage, totalTokens)
                    } else {
                        Toast.makeText(MainActivity(),"Sorry, your chat request was not successful.", Toast.LENGTH_SHORT).show()
                        ErrorAndValidation().checkCodeForError { Throwable("Error in ChatGPTController.") }
                    }
                } else {
                    Toast.makeText(MainActivity(),"Sorry, your chat request was not successful.", Toast.LENGTH_SHORT).show()
                    ErrorAndValidation().checkCodeForError { Throwable("Error in ChatGPTController.") }
                }
            }

            override fun onFailure(call: Call<ChatGPTResponse>, t: Throwable) {
                ErrorAndValidation().checkCodeForError { t.message }
            }
        })
    }
}
package com.aipitstop.aipitstop

import android.util.Log
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

const val TAGRES = "APIRESPONSE"
class SentimentAnalyzer {
    data class SentimentRequest(
        val document: Document
    )

    data class Document(
        val type: String,
        val content: String
    )


    private val service: SentimentAnalysisService by lazy {
        RetrofitClient.retrofitInstance.create(SentimentAnalysisService::class.java)
    }

    private val gson: Gson by lazy {
        Gson()
    }

    fun analyzeSentiment(text: String, callback: (Sentiment?) -> Unit) {
        val document = SentimentAnalyzer.Document(type = "PLAIN_TEXT", content = text)
        val requestBody = SentimentAnalyzer.SentimentRequest(document = document)
        val jsonBody = gson.toJson(requestBody)
        val mediaType = "application/json".toMediaTypeOrNull()
        val request = jsonBody.toRequestBody(mediaType)
        val call = service.analyzeText(request)

        call.enqueue(object : Callback<SentimentResponse> {
            override fun onResponse(
                call: Call<SentimentResponse>,
                response: Response<SentimentResponse>
            ) {
                if (response.isSuccessful) {
                    val sentiment = response.body()?.documentSentiment
                    callback(sentiment)
                    Log.d(TAGRES, "Successful API call")
                } else {
                    // Handle error response
                    callback(null)
                    Log.d(TAGRES, "Unsuccessful API call")
                }
            }

            override fun onFailure(call: Call<SentimentResponse>, t: Throwable) {
                // Handle network failure
                callback(null)
            }
        })
    }
}
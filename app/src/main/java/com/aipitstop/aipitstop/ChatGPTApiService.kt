package com.aipitstop.aipitstop


import android.content.Context
import okhttp3.OkHttpClient
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

interface ChatGPTApiService {
    @POST("/v1/chat/completions")
    fun sendMessage(@Body request: ChatGPTRequest): Call<ChatGPTResponse>

    companion object {
        private const val BASE_URL = "https://api.openai.com/"

        fun create(appContext: Context): ChatGPTApiService {
            val httpClient = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .addHeader("Authorization", "Bearer " + appContext.getString(R.string.chatgpt_api))
                        .build()
                    chain.proceed(request)
                }
                .build()

            val retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .client(httpClient)
                .build()

            return retrofit.create(ChatGPTApiService::class.java)
        }
    }
}
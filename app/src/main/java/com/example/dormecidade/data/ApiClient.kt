package com.example.dormecidade.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {
    val service: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl("http://10.0.2.2:5000/") // IP local para emulador Android
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}

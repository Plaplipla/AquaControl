package com.example.medicioncloro.data.remote

fun interface AccessTokenProvider {
    fun accessToken(): String?
}

object SessionTokenStore : AccessTokenProvider {
    @Volatile
    private var token: String? = null

    override fun accessToken(): String? = token

    fun save(accessToken: String) {
        token = accessToken
    }

    fun clear() {
        token = null
    }
}

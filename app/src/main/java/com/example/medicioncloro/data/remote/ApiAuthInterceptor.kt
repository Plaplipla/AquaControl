package com.example.medicioncloro.data.remote

import okhttp3.Interceptor
import okhttp3.Response

class ApiAuthInterceptor(
    private val tokenProvider: AccessTokenProvider
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val isLoginRequest = request.url.encodedPath.endsWith("/api/v1/auth/login")
        val token = tokenProvider.accessToken()
        val authenticatedRequest = if (isLoginRequest || token.isNullOrBlank()) {
            request
        } else {
            request.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(authenticatedRequest)
    }
}

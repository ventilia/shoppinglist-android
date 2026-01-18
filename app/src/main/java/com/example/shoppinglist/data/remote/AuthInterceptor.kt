package com.example.shoppinglist.data.remote

import android.util.Log
import com.example.shoppinglist.data.local.CookieManager
import com.example.shoppinglist.data.local.TokenManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenManager: TokenManager,
    private val cookieManager: CookieManager
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        var request = originalRequest
        try {

            val cookie = runBlocking { cookieManager.getCookie() }
            Log.d("AuthInterceptor", "Cookie retrieved: ${cookie?.take(10)}...")

            if (!cookie.isNullOrEmpty()) {
                request = request.newBuilder()
                    .header("Cookie", cookie)
                    .build()
                Log.d("AuthInterceptor", "Cookie header added: ${cookie.take(20)}...")
            }
        } catch (e: Exception) {
            Log.e("AuthInterceptor", "Error getting cookie: ${e.message}", e)
        }
        return chain.proceed(request)
    }
}
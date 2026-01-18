package com.example.shoppinglist

import android.app.Application
import android.util.Log
import coil.Coil
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.shoppinglist.data.remote.logging.CustomLoggingInterceptor
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class ShoppingListApplication : Application() {

    @Inject
    lateinit var okHttpClient: OkHttpClient

    override fun onCreate() {
        super.onCreate()
        setupImageLoader()
        checkBackendConnection()
    }

    private fun setupImageLoader() {
        val imageLoader = ImageLoader.Builder(this)
            .okHttpClient(okHttpClient)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizePercent(0.02)
                    .build()
            }
            .crossfade(true)
            .respectCacheHeaders(true)
            .components {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()

        Coil.setImageLoader(imageLoader)
    }

    private fun checkBackendConnection() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Создаем отдельный клиент для проверки без AuthInterceptor
                val client = OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(10, TimeUnit.SECONDS)
                    .addInterceptor(HttpLoggingInterceptor { message ->
                        Log.d("BackendCheck", "Network log: $message")
                    }.apply {
                        level = HttpLoggingInterceptor.Level.BODY
                    })
                    .build()

                val request = Request.Builder()
                    .url("${BuildConfig.BASE_URL}health")
                    .build()

                val response = client.newCall(request).execute()
                Log.d("BackendCheck", "Health check response: ${response.isSuccessful}, ${response.body?.string()}")

                if (!response.isSuccessful) {
                    Log.e("BackendCheck", "Backend returned error status: ${response.code} ${response.message}")
                }

                // Дополнительная проверка доступности
                val loginUrl = Request.Builder()
                    .url("${BuildConfig.BASE_URL}auth/login")
                    .build()

                val loginResponse = client.newCall(loginUrl).execute()
                Log.d("BackendCheck", "Login endpoint accessible: ${loginResponse.isSuccessful}")

            } catch (e: Exception) {
                Log.e("BackendCheck", "Cannot connect to backend: ${e.message}", e)
                Log.e("BackendCheck", "Check if backend is running and accessible at: ${BuildConfig.BASE_URL}")
                Log.e("BackendCheck", "Possible solutions:")
                Log.e("BackendCheck", "1. Make sure backend server is running")
                Log.e("BackendCheck", "2. Check if Docker container for PostgreSQL is running")
                Log.e("BackendCheck", "3. Verify network settings (use 10.0.2.2 for emulator, local IP for real device)")
                Log.e("BackendCheck", "4. Check CORS settings in backend configuration")
                Log.e("BackendCheck", "5. Verify BASE_URL in gradle.properties")
            }
        }
    }
}
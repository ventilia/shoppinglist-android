package com.example.shoppinglist.di

import com.example.shoppinglist.data.local.CookieManager
import com.example.shoppinglist.data.remote.ApiService
import com.example.shoppinglist.data.repository.AuthRepository
import com.example.shoppinglist.data.repository.ListRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
    @Provides
    @Singleton
    fun provideAuthRepository(
        apiService: ApiService,
        cookieManager: CookieManager
    ): AuthRepository {
        return AuthRepository(apiService, cookieManager)
    }

    @Provides
    @Singleton
    fun provideListRepository(apiService: ApiService): ListRepository {
        return ListRepository(apiService)
    }
}
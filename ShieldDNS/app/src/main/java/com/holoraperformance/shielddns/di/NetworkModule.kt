package com.holoraperformance.shielddns.di

import com.holoraperformance.shielddns.data.remote.BlocklistApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

/** Qualifier for the OkHttp client dedicated to blocklist downloads. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DownloadClient

/**
 * Networking used ONLY for blocklist downloads (the DoH/DoT resolver client is
 * built inside the VPN service, bound to the underlying network). No logging
 * interceptor in release; debug adds it via the app module if needed.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    @DownloadClient
    fun provideDownloadClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.MINUTES)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .build()

    @Provides
    @Singleton
    fun provideRetrofit(@DownloadClient client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            // Base URL is unused (every call passes an absolute @Url), but Retrofit
            // requires one.
            .baseUrl("https://localhost/")
            .client(client)
            .addConverterFactory(ScalarsConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideBlocklistApi(retrofit: Retrofit): BlocklistApi =
        retrofit.create(BlocklistApi::class.java)
}

package com.example.smartchat.di

import com.example.smartchat.BuildConfig
import com.example.smartchat.data.remote.api.AiApi
import com.example.smartchat.data.remote.interceptor.AuthInterceptor
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides @Singleton
    fun provideMediaConfig() = com.example.smartchat.data.remote.MediaStorageConfig(
        BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_PUBLISHABLE_KEY)

    @Provides @Singleton @javax.inject.Named("mediaClient")
    fun provideMediaClient(interceptor: com.example.smartchat.data.remote.interceptor.MediaAuthInterceptor): OkHttpClient =
        OkHttpClient.Builder().addNetworkInterceptor(interceptor)
            .connectTimeout(15, TimeUnit.SECONDS).readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS).callTimeout(110, TimeUnit.SECONDS).build()

    @Provides @Singleton
    fun provideMediaApi(@javax.inject.Named("mediaClient") client: OkHttpClient): com.example.smartchat.data.remote.api.MediaApi =
        Retrofit.Builder().baseUrl("https://localhost/").client(client)
            .addConverterFactory(GsonConverterFactory.create()).build()
            .create(com.example.smartchat.data.remote.api.MediaApi::class.java)
    @Provides @javax.inject.Named("smartReplyBaseUrl")
    fun provideSmartReplyBaseUrl(): String = BuildConfig.API_BASE_URL
    @Provides @javax.inject.Named("smartReplyTestMode")
    fun provideSmartReplyTestMode(): Boolean = BuildConfig.SMART_REPLY_TEST_MODE
    @Provides @Singleton fun provideGson(): Gson = GsonBuilder().create()
    @Provides @Singleton
    fun provideOkHttpClient(authInterceptor: AuthInterceptor): OkHttpClient =
        OkHttpClient.Builder().addInterceptor(authInterceptor)
            .connectTimeout(10, TimeUnit.SECONDS).readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS).retryOnConnectionFailure(true).build()
    @Provides @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, gson: Gson): Retrofit =
        Retrofit.Builder().baseUrl(BuildConfig.API_BASE_URL).client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson)).build()
    @Provides @Singleton
    fun provideAiApi(retrofit: Retrofit): AiApi = retrofit.create(AiApi::class.java)
}

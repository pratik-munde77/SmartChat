package com.example.smartchat.data.remote.interceptor

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.tasks.await
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(private val firebaseAuth: FirebaseAuth) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        // OkHttp invokes interceptors on its worker thread; token refresh is time bounded.
        val token = try {
            runBlocking { withTimeout(10_000) { firebaseAuth.currentUser?.getIdToken(false)?.await()?.token } }
        } catch (e: Exception) {
            if (e is FirebaseAuthInvalidUserException) firebaseAuth.signOut()
            throw IOException("Authentication could not be refreshed")
        }
        val request = chain.request().newBuilder().apply {
            if (!token.isNullOrBlank()) header("Authorization", "Bearer $token")
        }.build()
        return chain.proceed(request)
    }
}

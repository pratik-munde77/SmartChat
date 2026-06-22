package com.example.smartchat.domain.usecase.auth

import com.example.smartchat.domain.repository.AuthRepository
import com.example.smartchat.util.Resource
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LoginUseCaseTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var loginUseCase: LoginUseCase

    @Before
    fun setup() {
        authRepository = mockk()
        loginUseCase = LoginUseCase(authRepository)
    }

    @Test
    fun `blank credentials return error`() = runTest {
        val result = loginUseCase("", "password", null)
        assertTrue(result is Resource.Error)
        assertEquals("Email and password are required", (result as Resource.Error).message)
    }

    @Test
    fun `valid credentials delegate to repository`() = runTest {
        coEvery { authRepository.login("user@example.com", "secret", null) } returns Resource.Error("Invalid credentials")

        val result = loginUseCase("user@example.com", "secret", null)
        assertTrue(result is Resource.Error)
    }
}

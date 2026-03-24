package com.example.aiinterviewcoach.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aiinterviewcoach.data.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isLoggedIn: Boolean = false,
    val userName: String = "",
    val userId: String = "",
    val hasInProgressSession: Boolean = false,
    val inProgressSessionId: String = "",
    val inProgressSessionRound: String = ""
)

class AuthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val supabase = SupabaseClient.client

    init {
        checkExistingSession()
    }

    private fun checkExistingSession() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)
                val session = supabase.auth.currentSessionOrNull()
                if (session != null) {
                    val userId = session.user?.id ?: ""
                    // Fetch user profile name
                    val profile = try {
                        supabase.postgrest.from("profiles")
                            .select { filter { eq("id", userId) } }
                            .decodeSingle<Map<String, String>>()
                    } catch (e: Exception) { null }

                    val userName = profile?.get("name") ?: ""

                    // Check for in-progress sessions
                    val inProgressSessions = try {
                        supabase.postgrest.from("sessions")
                            .select {
                                filter {
                                    eq("user_id", userId)
                                    eq("status", "in_progress")
                                }
                            }
                            .decodeList<Map<String, kotlinx.serialization.json.JsonElement>>()
                    } catch (e: Exception) { emptyList() }

                    if (inProgressSessions.isNotEmpty()) {
                        val lastSession = inProgressSessions.last()
                        val sessionId = lastSession["id"]?.toString()?.removeSurrounding("\"") ?: ""
                        // Determine which round they're on based on scores
                        val aptScore = lastSession["aptitude_score"]?.toString()?.toFloatOrNull() ?: 0f
                        val codScore = lastSession["coding_score"]?.toString()?.toFloatOrNull() ?: 0f
                        val intScore = lastSession["interview_score"]?.toString()?.toFloatOrNull() ?: 0f

                        val round = when {
                            aptScore == 0f -> "aptitude"
                            codScore == 0f -> "coding"
                            intScore == 0f -> "interview"
                            else -> "results"
                        }

                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isLoggedIn = true,
                            userId = userId,
                            userName = userName,
                            hasInProgressSession = true,
                            inProgressSessionId = sessionId,
                            inProgressSessionRound = round
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isLoggedIn = true,
                            userId = userId,
                            userName = userName
                        )
                    }
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, error = null)
                supabase.auth.signInWith(Email) {
                    this.email = email
                    this.password = password
                }
                val userId = supabase.auth.currentUserOrNull()?.id ?: ""
                val profile = try {
                    supabase.postgrest.from("profiles")
                        .select { filter { eq("id", userId) } }
                        .decodeSingle<Map<String, String>>()
                } catch (e: Exception) { null }

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isLoggedIn = true,
                    userId = userId,
                    userName = profile?.get("name") ?: ""
                )
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Login failed"
                )
            }
        }
    }

    fun register(name: String, email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, error = null)
                supabase.auth.signUpWith(Email) {
                    this.email = email
                    this.password = password
                }
                val userId = supabase.auth.currentUserOrNull()?.id ?: ""
                // Insert profile
                supabase.postgrest.from("profiles").insert(
                    buildJsonObject {
                        put("id", userId)
                        put("name", name)
                    }
                )
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isLoggedIn = true,
                    userId = userId,
                    userName = name
                )
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Registration failed"
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun dismissInProgressSession() {
        _uiState.value = _uiState.value.copy(hasInProgressSession = false)
    }
}

package com.example.aiinterviewcoach.ui.setup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aiinterviewcoach.data.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class SetupUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedCompany: String = "",
    val selectedDomain: String = "",
    val resumeUri: Uri? = null,
    val resumeFileName: String = ""
)

class SetupViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SetupUiState())
    val uiState: StateFlow<SetupUiState> = _uiState.asStateFlow()

    private val supabase = SupabaseClient.client

    val companies = listOf(
        "Google", "Amazon", "Microsoft", "Meta", "Apple",
        "TCS", "Infosys", "Wipro", "Flipkart", "Razorpay",
        "Swiggy", "Zomato", "CRED", "Adobe", "Salesforce", "Paytm"
    )

    val domains = listOf(
        "Frontend Development", "Backend Development", "Full Stack",
        "DSA", "ML/AI", "Android Development", "DevOps/Cloud",
        "System Design", "Data Engineering", "Cybersecurity"
    )

    fun updateCompany(company: String) {
        _uiState.value = _uiState.value.copy(selectedCompany = company)
    }

    fun updateDomain(domain: String) {
        _uiState.value = _uiState.value.copy(selectedDomain = domain)
    }

    fun updateResume(uri: Uri, fileName: String) {
        _uiState.value = _uiState.value.copy(resumeUri = uri, resumeFileName = fileName)
    }

    fun createSession(
        userName: String,
        resumeBytes: ByteArray?,
        resumeText: String,
        onSuccess: (sessionId: String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, error = null)
                val userId = supabase.auth.currentUserOrNull()?.id ?: throw Exception("Not logged in")
                val state = _uiState.value

                // Upload resume to Supabase Storage
                var resumeUrl = ""
                if (resumeBytes != null) {
                    val path = "$userId/${System.currentTimeMillis()}_resume.pdf"
                    supabase.storage.from("resumes").upload(path, resumeBytes)
                    resumeUrl = supabase.storage.from("resumes").publicUrl(path)
                }

                // Create session in Supabase
                val response = supabase.postgrest.from("sessions").insert(
                    buildJsonObject {
                        put("user_id", userId)
                        put("name", userName)
                        put("company", state.selectedCompany)
                        put("domain", state.selectedDomain)
                        put("resume_url", resumeUrl)
                        put("status", "in_progress")
                    }
                ) { select() }

                val sessionList = response.decodeList<Map<String, kotlinx.serialization.json.JsonElement>>()
                val sessionId = sessionList.firstOrNull()?.get("id")?.toString()?.removeSurrounding("\"")
                    ?: throw Exception("Failed to create session")

                _uiState.value = _uiState.value.copy(isLoading = false)
                onSuccess(sessionId)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to create session"
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}

package com.example.aiinterviewcoach.navigation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared ViewModel scoped to the NavGraph.
 * Holds session-level data shared across all screens.
 */
class SessionViewModel : ViewModel() {

    private val _sessionId = MutableStateFlow("")
    val sessionId: StateFlow<String> = _sessionId.asStateFlow()

    private val _userName = MutableStateFlow("")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _company = MutableStateFlow("")
    val company: StateFlow<String> = _company.asStateFlow()

    private val _domain = MutableStateFlow("")
    val domain: StateFlow<String> = _domain.asStateFlow()

    private val _resumeText = MutableStateFlow("")
    val resumeText: StateFlow<String> = _resumeText.asStateFlow()

    private val _resumeUrl = MutableStateFlow("")
    val resumeUrl: StateFlow<String> = _resumeUrl.asStateFlow()

    fun setSessionData(
        sessionId: String,
        userName: String,
        company: String,
        domain: String,
        resumeText: String,
        resumeUrl: String
    ) {
        _sessionId.value = sessionId
        _userName.value = userName
        _company.value = company
        _domain.value = domain
        _resumeText.value = resumeText
        _resumeUrl.value = resumeUrl
    }

    fun updateSessionId(id: String) { _sessionId.value = id }
    fun updateUserName(name: String) { _userName.value = name }
    fun updateCompany(company: String) { _company.value = company }
    fun updateDomain(domain: String) { _domain.value = domain }
    fun updateResumeText(text: String) { _resumeText.value = text }
    fun updateResumeUrl(url: String) { _resumeUrl.value = url }

    fun clearSession() {
        _sessionId.value = ""
        _company.value = ""
        _domain.value = ""
        _resumeText.value = ""
        _resumeUrl.value = ""
    }
}

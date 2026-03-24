package com.example.aiinterviewcoach.ui.results

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.aiinterviewcoach.data.GeminiService
import com.example.aiinterviewcoach.data.SupabaseClient
import com.example.aiinterviewcoach.data.model.FeedbackReport
import com.example.aiinterviewcoach.data.model.PerformanceBreakdown
import com.example.aiinterviewcoach.util.ReportGenerator
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File

data class ResultsUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val candidateName: String = "",
    val company: String = "",
    val domain: String = "",
    val aptitudeScore: Float = 0f,
    val codingScore: Float = 0f,
    val interviewScore: Float = 0f,
    val overallScore: Float = 0f,
    val report: FeedbackReport? = null,
    val isGeneratingReport: Boolean = false,
    val reportFile: File? = null,
    val reportSaved: Boolean = false
)

class ResultsViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ResultsUiState())
    val uiState: StateFlow<ResultsUiState> = _uiState.asStateFlow()

    private val supabase = SupabaseClient.client
    private val gson = Gson()

    fun loadResults(sessionId: String, company: String, domain: String, candidateName: String) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, error = null)

                // Fetch session data
                val sessionData = supabase.postgrest.from("sessions")
                    .select { filter { eq("id", sessionId) } }
                    .decodeSingle<Map<String, kotlinx.serialization.json.JsonElement>>()

                val aptScore = sessionData["aptitude_score"]?.toString()?.toFloatOrNull() ?: 0f
                val codScore = sessionData["coding_score"]?.toString()?.toFloatOrNull() ?: 0f
                val intScore = sessionData["interview_score"]?.toString()?.toFloatOrNull() ?: 0f
                val overall = (aptScore + codScore + intScore) / 3

                _uiState.value = _uiState.value.copy(
                    candidateName = candidateName,
                    company = company,
                    domain = domain,
                    aptitudeScore = aptScore,
                    codingScore = codScore,
                    interviewScore = intScore,
                    overallScore = overall
                )

                // Generate feedback report via Gemini
                _uiState.value = _uiState.value.copy(isGeneratingReport = true)

                try {
                    val feedbackJson = GeminiService.generateFeedbackReport(
                        aptitudeScore = aptScore,
                        codingScore = codScore,
                        interviewScore = intScore,
                        company = company,
                        domain = domain,
                        transcriptSummary = "Aptitude: $aptScore%, Coding: $codScore%, Interview: $intScore%"
                    )

                    val report = try {
                        parseFeedbackReport(feedbackJson)
                    } catch (_: Exception) {
                        getDefaultReport(aptScore, codScore, intScore)
                    }

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isGeneratingReport = false,
                        report = report
                    )

                    // Save feedback to Supabase
                    try {
                        supabase.postgrest.from("sessions").update(
                            buildJsonObject {
                                put("feedback", feedbackJson)
                                put("status", "completed")
                            }
                        ) { filter { eq("id", sessionId) } }
                    } catch (_: Exception) { }

                } catch (e: Exception) {
                    val defaultReport = getDefaultReport(aptScore, codScore, intScore)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isGeneratingReport = false,
                        report = defaultReport,
                        error = "Used default feedback: ${e.message}"
                    )
                }

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isGeneratingReport = false,
                    error = "Failed to load results: ${e.message}"
                )
            }
        }
    }

    fun downloadReport() {
        val state = _uiState.value
        val report = state.report ?: return
        val context = getApplication<Application>()

        viewModelScope.launch {
            try {
                val file = ReportGenerator.generateReport(
                    context = context,
                    candidateName = state.candidateName,
                    company = state.company,
                    domain = state.domain,
                    aptitudeScore = state.aptitudeScore,
                    codingScore = state.codingScore,
                    interviewScore = state.interviewScore,
                    overallSummary = report.overall_summary,
                    aptitudeAnalysis = report.performance_breakdown.aptitude,
                    codingAnalysis = report.performance_breakdown.coding,
                    interviewAnalysis = report.performance_breakdown.interview,
                    mistakes = report.mistakes_identified,
                    skillGaps = report.skill_gaps,
                    improvements = report.improvement_suggestions,
                    readiness = report.readiness_recommendation,
                    confidenceRating = report.confidence_rating
                )

                _uiState.value = _uiState.value.copy(
                    reportFile = file,
                    reportSaved = file != null
                )

                if (file == null) {
                    _uiState.value = _uiState.value.copy(error = "Failed to generate DOCX report")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Report download failed: ${e.message}")
            }
        }
    }

    private fun parseFeedbackReport(json: String): FeedbackReport {
        val map: Map<String, Any> = gson.fromJson(json, object : TypeToken<Map<String, Any>>() {}.type)
        @Suppress("UNCHECKED_CAST")
        val breakdown = map["performance_breakdown"] as? Map<String, String> ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        return FeedbackReport(
            overall_summary = map["overall_summary"]?.toString() ?: "",
            performance_breakdown = PerformanceBreakdown(
                aptitude = breakdown["aptitude"] ?: "",
                coding = breakdown["coding"] ?: "",
                interview = breakdown["interview"] ?: ""
            ),
            mistakes_identified = (map["mistakes_identified"] as? List<String>) ?: emptyList(),
            skill_gaps = (map["skill_gaps"] as? List<String>) ?: emptyList(),
            improvement_suggestions = (map["improvement_suggestions"] as? List<String>) ?: emptyList(),
            readiness_recommendation = map["readiness_recommendation"]?.toString() ?: "Not Ready",
            confidence_rating = (map["confidence_rating"] as? Double)?.toInt() ?: 5
        )
    }

    private fun getDefaultReport(apt: Float, cod: Float, int: Float): FeedbackReport {
        val overall = (apt + cod + int) / 3
        return FeedbackReport(
            overall_summary = "Your overall score is ${overall.toInt()}%. Review each round for detailed feedback.",
            performance_breakdown = PerformanceBreakdown(
                aptitude = "Aptitude score: ${apt.toInt()}%",
                coding = "Coding score: ${cod.toInt()}%",
                interview = "Interview score: ${int.toInt()}%"
            ),
            mistakes_identified = listOf("Review areas where you scored below 70%"),
            skill_gaps = listOf("Practice more in weaker areas"),
            improvement_suggestions = listOf(
                "Practice aptitude questions daily",
                "Solve coding problems on LeetCode",
                "Practice mock interviews",
                "Review your resume projects thoroughly",
                "Work on communication skills"
            ),
            readiness_recommendation = when { overall >= 70 -> "Ready"; overall >= 40 -> "Partially Ready"; else -> "Not Ready" },
            confidence_rating = (overall / 10).toInt().coerceIn(1, 10)
        )
    }

    fun clearError() { _uiState.value = _uiState.value.copy(error = null) }
}

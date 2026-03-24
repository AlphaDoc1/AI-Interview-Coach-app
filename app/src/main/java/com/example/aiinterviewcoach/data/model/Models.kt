package com.example.aiinterviewcoach.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val id: String = "",
    val name: String = "",
    val created_at: String = ""
)

@Serializable
data class Session(
    val id: String = "",
    val user_id: String = "",
    val name: String = "",
    val company: String = "",
    val domain: String = "",
    val resume_url: String? = null,
    val aptitude_score: Float = 0f,
    val coding_score: Float = 0f,
    val interview_score: Float = 0f,
    val feedback: String? = null,
    val status: String = "in_progress",
    val created_at: String = ""
)

@Serializable
data class Question(
    val id: String = "",
    val company: String = "",
    val domain: String = "",
    val round_type: String = "",
    val question_text: String = "",
    val options: String? = null,      // JSON string array
    val correct_answer: String? = null,
    val difficulty: String = "medium",
    val hints: String? = null,
    val expected_answer: String? = null,
    val created_at: String = ""
)

@Serializable
data class FeedbackReport(
    val overall_summary: String = "",
    val performance_breakdown: PerformanceBreakdown = PerformanceBreakdown(),
    val mistakes_identified: List<String> = emptyList(),
    val skill_gaps: List<String> = emptyList(),
    val improvement_suggestions: List<String> = emptyList(),
    val readiness_recommendation: String = "",
    val confidence_rating: Int = 0
)

@Serializable
data class PerformanceBreakdown(
    val aptitude: String = "",
    val coding: String = "",
    val interview: String = ""
)

@Serializable
data class TestCaseResult(
    val test_number: Int = 0,
    val input: String = "",
    val expected_output: String = "",
    val actual_output: String = "",
    val passed: Boolean = false,
    val reason: String = ""
)

@Serializable
data class CodeEvaluationResult(
    val overall_pass: Boolean = false,
    val score: Int = 0,
    val results: List<TestCaseResult> = emptyList(),
    val feedback: String = ""
)

@Serializable
data class InterviewScoreResult(
    val score: Int = 0,
    val reasoning: String = "",
    val strengths: List<String> = emptyList(),
    val weaknesses: List<String> = emptyList()
)

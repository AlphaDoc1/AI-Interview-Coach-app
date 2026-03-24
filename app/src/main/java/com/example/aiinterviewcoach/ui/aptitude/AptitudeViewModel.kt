package com.example.aiinterviewcoach.ui.aptitude

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aiinterviewcoach.data.FallbackQuestions
import com.example.aiinterviewcoach.data.GeminiService
import com.example.aiinterviewcoach.data.SupabaseClient
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class AptitudeQuestion(
    val questionText: String,
    val options: List<String>,
    val correctAnswer: String,
    val difficulty: String,
    val hints: String
)

data class AptitudeUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val questions: List<AptitudeQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswer: String? = null,
    val score: Int = 0,
    val timeRemaining: Int = 60,
    val isRoundComplete: Boolean = false,
    val scorePercentage: Float = 0f,
    val answeredCount: Int = 0
)

class AptitudeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AptitudeUiState())
    val uiState: StateFlow<AptitudeUiState> = _uiState.asStateFlow()

    private val supabase = SupabaseClient.client
    private val gson = Gson()
    private var timerJob: Job? = null

    fun loadQuestions(company: String, domain: String) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, error = null)

                // 1. Fetch from Supabase
                val existing = try {
                    val response = supabase.postgrest.from("questions")
                        .select {
                            filter {
                                eq("company", company)
                                eq("domain", domain)
                                eq("round_type", "aptitude")
                            }
                            limit(30)
                        }
                    val list = response.decodeList<Map<String, kotlinx.serialization.json.JsonElement>>()
                    list.mapNotNull { parseQuestionFromDb(it) }
                } catch (e: Exception) { emptyList() }

                val questions = existing.toMutableList()

                // 2. If fewer than 30, generate via Gemini
                if (questions.size < 30) {
                    val needed = 30 - questions.size
                    try {
                        val jsonResponse = GeminiService.generateAptitudeQuestions(company, domain, needed)
                        val generated = parseQuestionsFromGemini(jsonResponse)

                        // Insert generated questions into Supabase before use
                        for (q in generated) {
                            try {
                                supabase.postgrest.from("questions").insert(
                                    buildJsonObject {
                                        put("company", company)
                                        put("domain", domain)
                                        put("round_type", "aptitude")
                                        put("question_text", q.questionText)
                                        put("options", gson.toJson(q.options))
                                        put("correct_answer", q.correctAnswer)
                                        put("difficulty", q.difficulty)
                                        put("hints", q.hints)
                                    }
                                )
                            } catch (_: Exception) { }
                        }
                        questions.addAll(generated)
                    } catch (e: Exception) {
                        // Gemini failed — use fallback
                        if (questions.size < 5) {
                            questions.addAll(getFallbackAptitudeQuestions())
                        }
                    }
                }

                // Ensure we have at least some questions
                if (questions.isEmpty()) {
                    questions.addAll(getFallbackAptitudeQuestions())
                }

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    questions = questions.take(30)
                )
                startTimer()

            } catch (e: Exception) {
                // Ultimate fallback
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    questions = getFallbackAptitudeQuestions(),
                    error = "Using offline questions: ${e.message}"
                )
                startTimer()
            }
        }
    }

    private fun parseQuestionFromDb(map: Map<String, kotlinx.serialization.json.JsonElement>): AptitudeQuestion? {
        return try {
            val text = map["question_text"]?.toString()?.removeSurrounding("\"") ?: return null
            val optionsJson = map["options"]?.toString()?.removeSurrounding("\"")
                ?.replace("\\\"", "\"") ?: "[]"
            val options: List<String> = try {
                gson.fromJson(optionsJson, object : TypeToken<List<String>>() {}.type)
            } catch (_: Exception) { emptyList() }
            val correct = map["correct_answer"]?.toString()?.removeSurrounding("\"") ?: ""
            val diff = map["difficulty"]?.toString()?.removeSurrounding("\"") ?: "medium"
            val hints = map["hints"]?.toString()?.removeSurrounding("\"") ?: ""
            AptitudeQuestion(text, options, correct, diff, hints)
        } catch (_: Exception) { null }
    }

    private fun parseQuestionsFromGemini(json: String): List<AptitudeQuestion> {
        return try {
            val type = object : TypeToken<List<Map<String, Any>>>() {}.type
            val list: List<Map<String, Any>> = gson.fromJson(json, type)
            list.map { m ->
                @Suppress("UNCHECKED_CAST")
                AptitudeQuestion(
                    questionText = m["question_text"]?.toString() ?: "",
                    options = (m["options"] as? List<String>) ?: emptyList(),
                    correctAnswer = m["correct_answer"]?.toString() ?: "",
                    difficulty = m["difficulty"]?.toString() ?: "medium",
                    hints = m["hints"]?.toString() ?: ""
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun getFallbackAptitudeQuestions(): List<AptitudeQuestion> {
        return FallbackQuestions.aptitudeQuestions.map {
            AptitudeQuestion(it.question_text, it.options, it.correct_answer, it.difficulty, it.hints)
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.timeRemaining > 0) {
                delay(1000L)
                _uiState.value = _uiState.value.copy(
                    timeRemaining = _uiState.value.timeRemaining - 1
                )
            }
            // Auto advance on timeout
            advanceQuestion()
        }
    }

    fun selectAnswer(answer: String) {
        _uiState.value = _uiState.value.copy(selectedAnswer = answer)
    }

    fun submitAnswer() {
        timerJob?.cancel()
        val state = _uiState.value
        val currentQ = state.questions.getOrNull(state.currentIndex) ?: return

        val newScore = if (state.selectedAnswer == currentQ.correctAnswer) {
            state.score + 1
        } else {
            state.score
        }

        _uiState.value = state.copy(
            score = newScore,
            answeredCount = state.answeredCount + 1
        )

        advanceQuestion()
    }

    private fun advanceQuestion() {
        val state = _uiState.value
        val nextIndex = state.currentIndex + 1

        if (nextIndex >= state.questions.size) {
            // Round complete
            val percentage = if (state.questions.isNotEmpty()) {
                (state.score.toFloat() / state.questions.size) * 100
            } else 0f

            _uiState.value = state.copy(
                isRoundComplete = true,
                scorePercentage = percentage
            )
            timerJob?.cancel()
        } else {
            _uiState.value = state.copy(
                currentIndex = nextIndex,
                selectedAnswer = null,
                timeRemaining = 60
            )
            startTimer()
        }
    }

    fun updateScoreInSupabase(sessionId: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                supabase.postgrest.from("sessions").update(
                    buildJsonObject {
                        put("aptitude_score", _uiState.value.scorePercentage.toDouble())
                    }
                ) { filter { eq("id", sessionId) } }
            } catch (_: Exception) { }
            onComplete()
        }
    }

    fun clearError() { _uiState.value = _uiState.value.copy(error = null) }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}

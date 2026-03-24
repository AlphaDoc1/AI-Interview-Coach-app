package com.example.aiinterviewcoach.ui.coding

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

data class CodingQuestion(
    val questionText: String,
    val difficulty: String,
    val hints: String,
    val expectedAnswer: String,
    val testCases: List<Pair<String, String>>
)

data class TestResult(
    val testNumber: Int,
    val input: String,
    val expectedOutput: String,
    val actualOutput: String,
    val passed: Boolean,
    val reason: String
)

data class CodingUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val questions: List<CodingQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val code: String = "",
    val selectedLanguage: String = "Kotlin",
    val showHints: Boolean = false,
    val timeRemaining: Int = 600, // 10 minutes
    val isEvaluating: Boolean = false,
    val testResults: List<TestResult>? = null,
    val questionScores: MutableList<Int> = mutableListOf(),
    val isRoundComplete: Boolean = false,
    val totalScore: Float = 0f,
    val feedback: String = ""
)

class CodingViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CodingUiState())
    val uiState: StateFlow<CodingUiState> = _uiState.asStateFlow()

    private val supabase = SupabaseClient.client
    private val gson = Gson()
    private var timerJob: Job? = null

    val languages = listOf("Kotlin", "Java", "Python", "C", "C++", "JavaScript")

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
                                eq("round_type", "coding")
                            }
                            limit(3)
                        }
                    val list = response.decodeList<Map<String, kotlinx.serialization.json.JsonElement>>()
                    list.mapNotNull { parseCodingQuestionFromDb(it) }
                } catch (e: Exception) { emptyList() }

                val questions = existing.toMutableList()

                // 2. If fewer than 3, generate via Gemini
                if (questions.size < 3) {
                    val needed = 3 - questions.size
                    try {
                        val jsonResponse = GeminiService.generateCodingQuestions(company, domain, needed)
                        val generated = parseCodingQuestionsFromGemini(jsonResponse)

                        // Insert into Supabase before use
                        for (q in generated) {
                            try {
                                supabase.postgrest.from("questions").insert(
                                    buildJsonObject {
                                        put("company", company)
                                        put("domain", domain)
                                        put("round_type", "coding")
                                        put("question_text", q.questionText)
                                        put("difficulty", q.difficulty)
                                        put("hints", q.hints)
                                        put("expected_answer", q.expectedAnswer)
                                    }
                                )
                            } catch (_: Exception) { }
                        }
                        questions.addAll(generated)
                    } catch (e: Exception) {
                        if (questions.isEmpty()) {
                            questions.addAll(getFallbackCodingQuestions())
                        }
                    }
                }

                if (questions.isEmpty()) {
                    questions.addAll(getFallbackCodingQuestions())
                }

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    questions = questions.take(3)
                )
                startTimer()

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    questions = getFallbackCodingQuestions(),
                    error = "Using offline questions: ${e.message}"
                )
                startTimer()
            }
        }
    }

    private fun parseCodingQuestionFromDb(map: Map<String, kotlinx.serialization.json.JsonElement>): CodingQuestion? {
        return try {
            CodingQuestion(
                questionText = map["question_text"]?.toString()?.removeSurrounding("\"") ?: return null,
                difficulty = map["difficulty"]?.toString()?.removeSurrounding("\"") ?: "medium",
                hints = map["hints"]?.toString()?.removeSurrounding("\"") ?: "",
                expectedAnswer = map["expected_answer"]?.toString()?.removeSurrounding("\"") ?: "",
                testCases = emptyList()
            )
        } catch (_: Exception) { null }
    }

    private fun parseCodingQuestionsFromGemini(json: String): List<CodingQuestion> {
        return try {
            val type = object : TypeToken<List<Map<String, Any>>>() {}.type
            val list: List<Map<String, Any>> = gson.fromJson(json, type)
            list.map { m ->
                @Suppress("UNCHECKED_CAST")
                val testCases = (m["test_cases"] as? List<Map<String, String>>)?.map {
                    Pair(it["input"] ?: "", it["expected_output"] ?: "")
                } ?: emptyList()

                CodingQuestion(
                    questionText = m["question_text"]?.toString() ?: "",
                    difficulty = m["difficulty"]?.toString() ?: "medium",
                    hints = m["hints"]?.toString() ?: "",
                    expectedAnswer = m["expected_answer"]?.toString() ?: "",
                    testCases = testCases
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun getFallbackCodingQuestions(): List<CodingQuestion> {
        return FallbackQuestions.codingQuestions.take(3).map {
            CodingQuestion(it.question_text, it.difficulty, it.hints, it.expected_answer, it.test_cases)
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
            submitCode()
        }
    }

    fun updateCode(code: String) {
        _uiState.value = _uiState.value.copy(code = code)
    }

    fun updateLanguage(lang: String) {
        _uiState.value = _uiState.value.copy(selectedLanguage = lang)
    }

    fun toggleHints() {
        _uiState.value = _uiState.value.copy(showHints = !_uiState.value.showHints)
    }

    fun submitCode() {
        timerJob?.cancel()
        val state = _uiState.value
        val currentQ = state.questions.getOrNull(state.currentIndex) ?: return

        viewModelScope.launch {
            try {
                _uiState.value = state.copy(isEvaluating = true)

                val testCasesJson = gson.toJson(currentQ.testCases.map { (input, output) ->
                    mapOf("input" to input, "expected_output" to output)
                })

                val result = GeminiService.evaluateCode(
                    code = state.code,
                    language = state.selectedLanguage,
                    questionText = currentQ.questionText,
                    testCases = testCasesJson
                )

                val evalResult = try {
                    val map: Map<String, Any> = gson.fromJson(result, object : TypeToken<Map<String, Any>>() {}.type)
                    val score = (map["score"] as? Double)?.toInt() ?: 0
                    @Suppress("UNCHECKED_CAST")
                    val results = (map["results"] as? List<Map<String, Any>>)?.map { r ->
                        TestResult(
                            testNumber = (r["test_number"] as? Double)?.toInt() ?: 0,
                            input = r["input"]?.toString() ?: "",
                            expectedOutput = r["expected_output"]?.toString() ?: "",
                            actualOutput = r["actual_output"]?.toString() ?: "",
                            passed = r["passed"] as? Boolean ?: false,
                            reason = r["reason"]?.toString() ?: ""
                        )
                    } ?: emptyList()
                    val feedback = map["feedback"]?.toString() ?: ""
                    Triple(score, results, feedback)
                } catch (_: Exception) {
                    Triple(50, emptyList<TestResult>(), "Could not parse evaluation results")
                }

                val scores = state.questionScores.toMutableList()
                scores.add(evalResult.first)

                _uiState.value = state.copy(
                    isEvaluating = false,
                    testResults = evalResult.second,
                    questionScores = scores,
                    feedback = evalResult.third
                )

            } catch (e: Exception) {
                val scores = state.questionScores.toMutableList()
                scores.add(0)
                _uiState.value = state.copy(
                    isEvaluating = false,
                    error = "Evaluation failed: ${e.message}",
                    questionScores = scores
                )
            }
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        val nextIndex = state.currentIndex + 1

        if (nextIndex >= state.questions.size) {
            val avgScore = if (state.questionScores.isNotEmpty()) {
                state.questionScores.average().toFloat()
            } else 0f

            _uiState.value = state.copy(
                isRoundComplete = true,
                totalScore = avgScore
            )
        } else {
            _uiState.value = state.copy(
                currentIndex = nextIndex,
                code = "",
                testResults = null,
                timeRemaining = 600,
                showHints = false,
                feedback = ""
            )
            startTimer()
        }
    }

    fun updateScoreInSupabase(sessionId: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                supabase.postgrest.from("sessions").update(
                    buildJsonObject {
                        put("coding_score", _uiState.value.totalScore.toDouble())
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

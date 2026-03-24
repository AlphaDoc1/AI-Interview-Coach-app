package com.example.aiinterviewcoach.ui.interview

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
import java.util.*

data class ChatMessage(
    val role: String, // "interviewer" or "candidate"
    val message: String
)

data class InterviewUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val messages: List<ChatMessage> = emptyList(),
    val currentUserInput: String = "",
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val isProcessing: Boolean = false,
    val timeRemaining: Int = 1200, // 20 minutes
    val isInterviewComplete: Boolean = false,
    val interviewScore: Int = 0,
    val scoreReasoning: String = "",
    val ttsReady: Boolean = false
)

class InterviewViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(InterviewUiState())
    val uiState: StateFlow<InterviewUiState> = _uiState.asStateFlow()

    private val supabase = SupabaseClient.client
    private val gson = Gson()
    private var timerJob: Job? = null

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var company = ""
    private var domain = ""
    private var resumeText = ""

    fun initialize(company: String, domain: String, resumeText: String) {
        this.company = company
        this.domain = domain
        this.resumeText = resumeText
        initTTS()
    }

    private fun initTTS() {
        val app = getApplication<Application>()
        textToSpeech = TextToSpeech(app) { status ->
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech?.language = Locale.US
                textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _uiState.value = _uiState.value.copy(isSpeaking = true)
                    }
                    override fun onDone(utteranceId: String?) {
                        _uiState.value = _uiState.value.copy(isSpeaking = false)
                        // Auto-activate mic after TTS finishes (turn-based loop)
                        if (!_uiState.value.isInterviewComplete) {
                            startListening()
                        }
                    }
                    @Deprecated("Deprecated")
                    override fun onError(utteranceId: String?) {
                        _uiState.value = _uiState.value.copy(isSpeaking = false)
                    }
                })
                _uiState.value = _uiState.value.copy(ttsReady = true, isLoading = false)
                startTimer()
                // Start the interview
                getInterviewerResponse()
            }
        }
    }

    private fun initSpeechRecognizer() {
        val app = getApplication<Application>()
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(app)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _uiState.value = _uiState.value.copy(isListening = true)
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _uiState.value = _uiState.value.copy(isListening = false)
            }
            override fun onError(error: Int) {
                _uiState.value = _uiState.value.copy(isListening = false)
                // If error is no match or no speech input, try again or continue
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    // Silence detected with no speech, wait for manual trigger
                }
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: ""
                if (text.isNotBlank()) {
                    _uiState.value = _uiState.value.copy(
                        isListening = false,
                        currentUserInput = text
                    )
                    // Send user response to Gemini (turn-based: silence detected → send)
                    sendUserResponse(text)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: ""
                _uiState.value = _uiState.value.copy(currentUserInput = text)
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    fun startListening() {
        if (_uiState.value.isInterviewComplete) return
        initSpeechRecognizer()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
        }
        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        _uiState.value = _uiState.value.copy(isListening = false)
    }

    private fun sendUserResponse(text: String) {
        val messages = _uiState.value.messages.toMutableList()
        messages.add(ChatMessage("candidate", text))
        _uiState.value = _uiState.value.copy(
            messages = messages,
            currentUserInput = "",
            isProcessing = true
        )
        getInterviewerResponse()
    }

    private fun getInterviewerResponse() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isProcessing = true)

                val history = _uiState.value.messages.map { Pair(it.role, it.message) }
                val response = GeminiService.chatWithInterviewer(
                    company = company,
                    domain = domain,
                    resumeText = resumeText,
                    conversationHistory = history
                )

                // Strip any JSON wrapping, markdown, or brackets from chat response
                val cleanResponse = response
                    .replace("```json", "")
                    .replace("```", "")
                    .replace(Regex("^\\[|\\]$"), "") // Remove enclosing array brackets
                    .trim()
                    .removeSurrounding("\"")
                    .replace("*", "") // Remove markdown asterisks so TTS doesn't read them
                    .trim()

                val messages = _uiState.value.messages.toMutableList()
                messages.add(ChatMessage("interviewer", cleanResponse))
                _uiState.value = _uiState.value.copy(
                    messages = messages,
                    isProcessing = false
                )

                // TTS speaks the response → mic auto-activates in onDone callback
                speakText(cleanResponse)

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    error = "Interview error: ${e.message}"
                )
            }
        }
    }

    private fun speakText(text: String) {
        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.timeRemaining > 0 && !_uiState.value.isInterviewComplete) {
                delay(1000L)
                _uiState.value = _uiState.value.copy(
                    timeRemaining = _uiState.value.timeRemaining - 1
                )
            }
            if (!_uiState.value.isInterviewComplete) {
                endInterview()
            }
        }
    }

    fun endInterview() {
        timerJob?.cancel()
        speechRecognizer?.stopListening()
        textToSpeech?.stop()

        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isProcessing = true)

                val transcript = _uiState.value.messages.joinToString("\n") {
                    "${it.role}: ${it.message}"
                }

                val scoreJson = GeminiService.scoreInterview(company, domain, transcript)
                val scoreMap: Map<String, Any> = try {
                    gson.fromJson(scoreJson, object : TypeToken<Map<String, Any>>() {}.type)
                } catch (_: Exception) { emptyMap() }

                val score = (scoreMap["score"] as? Double)?.toInt() ?: 50
                val reasoning = scoreMap["reasoning"]?.toString() ?: "Interview completed"

                _uiState.value = _uiState.value.copy(
                    isInterviewComplete = true,
                    isProcessing = false,
                    interviewScore = score,
                    scoreReasoning = reasoning
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isInterviewComplete = true,
                    isProcessing = false,
                    interviewScore = 50,
                    scoreReasoning = "Could not score: ${e.message}"
                )
            }
        }
    }

    fun updateScoreInSupabase(sessionId: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                supabase.postgrest.from("sessions").update(
                    buildJsonObject {
                        put("interview_score", _uiState.value.interviewScore.toDouble())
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
        speechRecognizer?.destroy()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
    }
}

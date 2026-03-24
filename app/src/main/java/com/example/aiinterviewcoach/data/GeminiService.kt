package com.example.aiinterviewcoach.data

import com.example.aiinterviewcoach.BuildConfig
import com.google.gson.Gson
import com.google.gson.JsonParser
import io.ktor.client.*
import io.ktor.client.engine.android.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*

object GeminiService {

    private val httpClient = HttpClient(Android)
    private val gson = Gson()
    private val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/${BuildConfig.GEMINI_MODEL}:generateContent"

    /**
     * Strips markdown code fences (```json, ```) that Gemini sometimes wraps around JSON responses.
     */
    private fun stripMarkdownFences(text: String): String {
        var cleaned = text.trim()
        // Remove leading ```json or ```
        cleaned = cleaned.removePrefix("```json").removePrefix("```")
        // Remove trailing ```
        cleaned = cleaned.removeSuffix("```")
        return cleaned.trim()
    }

    private suspend fun callGemini(prompt: String, isJson: Boolean = true): String {
        val mimeType = if (isJson) "application/json" else "text/plain"
        val requestBody = """
        {
            "contents": [{"parts": [{"text": ${gson.toJson(prompt)}}]}],
            "generationConfig": {
                "responseMimeType": "$mimeType",
                "temperature": 0.7
            }
        }
        """.trimIndent()

        val response = httpClient.post(BASE_URL) {
            parameter("key", BuildConfig.GEMINI_API_KEY)
            contentType(ContentType.Application.Json)
            setBody(requestBody)
        }
        val body = response.bodyAsText()
        val json = JsonParser.parseString(body).asJsonObject
        val candidates = json.getAsJsonArray("candidates")
        if (candidates == null || candidates.size() == 0) {
            throw Exception("No response from Gemini")
        }
        val content = candidates[0].asJsonObject
            .getAsJsonObject("content")
            .getAsJsonArray("parts")[0].asJsonObject
            .get("text").asString
        return stripMarkdownFences(content)
    }

    suspend fun generateAptitudeQuestions(
        company: String,
        domain: String,
        count: Int
    ): String {
        val prompt = """
You are an expert interview question creator. Generate exactly $count aptitude/reasoning MCQ questions 
that are commonly asked in $company interviews for $domain role.

Return ONLY a valid JSON array. Each element must have these exact fields:
{
  "question_text": "the question",
  "options": ["Option A", "Option B", "Option C", "Option D"],
  "correct_answer": "the correct option text",
  "difficulty": "easy|medium|hard",
  "hints": "a helpful hint"
}

Requirements:
- Questions should be based on real $company interview patterns
- Mix of logical reasoning, quantitative aptitude, verbal ability, and domain-specific knowledge
- Vary difficulty levels
- Each question must have exactly 4 options
- correct_answer must exactly match one of the options
- Return ONLY the JSON array, no markdown, no explanation
""".trimIndent()
        return callGemini(prompt)
    }

    suspend fun generateCodingQuestions(
        company: String,
        domain: String,
        count: Int
    ): String {
        val prompt = """
You are an expert coding interview question creator. Generate exactly $count coding/DSA questions 
that are commonly asked in $company interviews for $domain role.

Return ONLY a valid JSON array. Each element must have these exact fields:
{
  "question_text": "detailed problem description",
  "difficulty": "easy|medium|hard",
  "hints": "approach hints",
  "expected_answer": "optimal solution approach description",
  "test_cases": [
    {"input": "test input 1", "expected_output": "expected output 1"},
    {"input": "test input 2", "expected_output": "expected output 2"}
  ]
}

Requirements:
- Questions should be based on real $company coding interview patterns
- Include 10 test cases per question (mix of edge cases and normal cases)
- Problem descriptions should be clear and detailed
- Return ONLY the JSON array, no markdown, no explanation
""".trimIndent()
        return callGemini(prompt)
    }

    suspend fun evaluateCode(
        code: String,
        language: String,
        questionText: String,
        testCases: String
    ): String {
        val prompt = """
You are a strict code evaluator. Evaluate the following $language code against the test cases provided.

QUESTION:
$questionText

CODE:
```$language
$code
```

TEST CASES:
$testCases

Mentally execute the code for each test case. Return ONLY a valid JSON object with:
{
  "overall_pass": true/false,
  "score": 0-100,
  "results": [
    {
      "test_number": 1,
      "input": "the input",
      "expected_output": "expected",
      "actual_output": "what the code would produce",
      "passed": true/false,
      "reason": "explanation"
    }
  ],
  "feedback": "overall code quality feedback"
}

Return ONLY the JSON, no markdown, no explanation.
""".trimIndent()
        return callGemini(prompt)
    }

    suspend fun chatWithInterviewer(
        company: String,
        domain: String,
        resumeText: String,
        conversationHistory: List<Pair<String, String>>
    ): String {
        val historyText = conversationHistory.joinToString("\n") { (role, msg) ->
            "$role: $msg"
        }

        val prompt = """
You are a strict but fair interviewer at $company hiring for $domain role.
You have the candidate's resume:
$resumeText

Conduct a realistic interview. Follow this flow:
1. Start with introduction and basic HR questions (tell me about yourself, strengths, weaknesses)
2. Move to domain-specific technical questions based on their resume projects and skills
3. End with behavioral and situational questions

Rules:
- Ask only ONE question at a time
- Wait for the candidate's answer before asking next
- Keep responses concise and natural like a real interviewer
- Acknowledge answers briefly before moving on
- Be professional but conversational

CONVERSATION SO FAR:
$historyText

Respond with your next interviewer message only. Do not include any role labels or prefixes.
""".trimIndent()
        return callGemini(prompt, isJson = false)
    }

    suspend fun scoreInterview(
        company: String,
        domain: String,
        transcript: String
    ): String {
        val prompt = """
You are an expert interview evaluator. Score this interview transcript for a $domain position at $company.

TRANSCRIPT:
$transcript

Return ONLY a valid JSON object:
{
  "score": 0-100,
  "reasoning": "detailed explanation of the score",
  "strengths": ["strength1", "strength2"],
  "weaknesses": ["weakness1", "weakness2"]
}

Return ONLY the JSON, no markdown, no explanation.
""".trimIndent()
        return callGemini(prompt)
    }

    suspend fun generateFeedbackReport(
        aptitudeScore: Float,
        codingScore: Float,
        interviewScore: Float,
        company: String,
        domain: String,
        transcriptSummary: String
    ): String {
        val prompt = """
You are a career coach providing detailed interview feedback. Generate a comprehensive feedback report.

INTERVIEW DATA:
- Company: $company
- Domain: $domain
- Aptitude Score: $aptitudeScore/100
- Coding Score: $codingScore/100
- Interview Score: $interviewScore/100
- Overall Average: ${(aptitudeScore + codingScore + interviewScore) / 3}/100

INTERVIEW SUMMARY:
$transcriptSummary

Return ONLY a valid JSON object:
{
  "overall_summary": "2-3 paragraph executive summary",
  "performance_breakdown": {
    "aptitude": "detailed aptitude analysis",
    "coding": "detailed coding analysis",
    "interview": "detailed interview analysis"
  },
  "mistakes_identified": ["mistake1", "mistake2", "mistake3"],
  "skill_gaps": ["gap1", "gap2", "gap3"],
  "improvement_suggestions": ["suggestion1", "suggestion2", "suggestion3", "suggestion4", "suggestion5"],
  "readiness_recommendation": "Ready|Partially Ready|Not Ready",
  "confidence_rating": 1-10
}

Return ONLY the JSON, no markdown, no explanation.
""".trimIndent()
        return callGemini(prompt)
    }
}

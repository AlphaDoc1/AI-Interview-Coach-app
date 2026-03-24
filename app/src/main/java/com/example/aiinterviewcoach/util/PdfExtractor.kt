package com.example.aiinterviewcoach.util

import android.content.Context
import android.net.Uri
import io.github.jan.supabase.storage.storage

/**
 * Extracts text from PDF files.
 * Supports both local URIs (content://) and cached files downloaded from Supabase.
 */
object PdfExtractor {

    /**
     * Extract text from a local content:// URI (e.g., from file picker).
     */
    fun extractText(context: Context, uri: Uri): String {
        return try {
            val bytes = getFileBytes(context, uri) ?: return "Resume uploaded (could not read PDF)"
            extractTextFromPdfBytes(bytes)
                .ifBlank { "Resume uploaded (PDF content could not be fully extracted. The document has been uploaded to storage for reference.)" }
        } catch (e: Exception) {
            "Resume uploaded (Error reading PDF: ${e.message})"
        }
    }

    /**
     * Extract text from a local file in cache directory.
     * Use this after downloading from Supabase Storage to cacheDir.
     */
    fun extractTextFromFile(file: java.io.File): String {
        return try {
            if (!file.exists()) return "Resume file not found"
            val bytes = file.readBytes()
            extractTextFromPdfBytes(bytes)
                .ifBlank { "Resume uploaded (PDF content could not be fully extracted)" }
        } catch (e: Exception) {
            "Resume uploaded (Error reading PDF: ${e.message})"
        }
    }

    /**
     * Download a file from Supabase Storage to app's cache directory,
     * then extract text from the cached file.
     */
    suspend fun downloadAndExtract(
        context: Context,
        resumeUrl: String,
        supabaseClient: io.github.jan.supabase.SupabaseClient
    ): String {
        return try {
            // Extract the path from the URL (after /object/public/ or /object/sign/)
            val storagePath = extractStoragePath(resumeUrl)

            // Download bytes from Supabase Storage
            val bytes = supabaseClient.storage
                .from("resumes")
                .downloadAuthenticated(storagePath)

            // Save to cache directory
            val cacheFile = java.io.File(context.cacheDir, "resume_cache.pdf")
            cacheFile.writeBytes(bytes)

            // Extract text from cached file
            extractTextFromFile(cacheFile)
        } catch (e: Exception) {
            "Resume uploaded (Could not download for text extraction: ${e.message})"
        }
    }

    private fun extractStoragePath(url: String): String {
        // The URL format is typically: https://xxx.supabase.co/storage/v1/object/public/resumes/path
        // We need just the path after the bucket name
        val markers = listOf("/resumes/")
        for (marker in markers) {
            val idx = url.indexOf(marker)
            if (idx >= 0) {
                return url.substring(idx + marker.length)
            }
        }
        // Fallback: return the last segment
        return url.substringAfterLast("/")
    }

    private fun extractTextFromPdfBytes(bytes: ByteArray): String {
        val sb = StringBuilder()
        try {
            val content = String(bytes, Charsets.ISO_8859_1)
            // Extract text between parentheses in PDF text objects
            val btPattern = Regex("""\(([^)]*)\)""")
            val matches = btPattern.findAll(content)
            for (match in matches) {
                val text = match.groupValues[1]
                if (text.length > 1 && text.any { it.isLetter() }) {
                    sb.append(text).append(" ")
                }
            }
        } catch (_: Exception) { }
        return sb.toString().trim()
    }

    fun getFileBytes(context: Context, uri: Uri): ByteArray? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (e: Exception) { null }
    }
}

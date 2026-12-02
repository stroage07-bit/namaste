package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCodeBuilderService"

data class GeneratedAppBundle(
    val title: String,
    val summary: String,
    val htmlCode: String,
    val cssCode: String,
    val jsCode: String
)

class AiCodeBuilderService {

    private val appBundleSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short catchy title for the generated web app or mobile game (max 60 chars)"),
            "summary" to Schema.string(description = "Concise architectural summary and key interactive features built"),
            "htmlCode" to Schema.string(description = "HTML body markup (inside <body>, without <html> or <head> tags) for the app"),
            "cssCode" to Schema.string(description = "Complete CSS stylesheet with dark glassmorphic styling and responsive mobile layout"),
            "jsCode" to Schema.string(description = "Complete interactive vanilla JavaScript code powering buttons, animations, or game loop")
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = appBundleSchema
            }
        )
    }

    suspend fun generateInteractiveApp(
        userPrompt: String,
        selectedModel: FlagshipAiModel,
        existingProject: WorkspaceProject?
    ): Result<GeneratedAppBundle> {
        val contextSection = if (existingProject != null && existingProject.htmlCode.isNotBlank()) {
            """
            Existing Project Title: ${existingProject.title}
            Existing HTML:
            ${existingProject.htmlCode.take(4000)}
            Existing CSS:
            ${existingProject.cssCode.take(3000)}
            Existing JS:
            ${existingProject.jsCode.take(4000)}
            """.trimIndent()
        } else {
            "New standalone mobile web application."
        }

        val fullPrompt = """
            You are ${selectedModel.displayName} (${selectedModel.providerTag}) running inside MilkCode, the FreeMilk-inspired Android AI coding workspace.
            Build a complete, self-contained, immediately playable/interactive mobile web app or game based on the user's request.
            
            User Request: "$userPrompt"
            
            Context:
            $contextSection
            
            Requirements:
            1. Return valid JSON matching the schema with title, summary, htmlCode, cssCode, and jsCode.
            2. htmlCode must contain ONLY the inner HTML elements to render inside <body> (no external script CDNs required unless standard, prefer pure self-contained HTML5/Canvas/SVG/DOM).
            3. cssCode must be mobile-first, responsive, visually polished with modern glassmorphic cards, glowing accents, and touch-friendly buttons (min 44px height).
            4. jsCode must make every button, input, or canvas interactive immediately on load without errors.
        """.trimIndent()

        return try {
            val response = withTimeout(60_000L) {
                model.generateContent(fullPrompt)
            }
            val rawJson = response.text
            if (rawJson.isNullOrBlank()) {
                return Result.failure(IllegalStateException("AI model returned an empty response."))
            }

            // Parse raw JSON directly without regex or markdown stripping per firebase-ai-logic-android
            val json = JSONObject(rawJson)
            val bundle = GeneratedAppBundle(
                title = json.optString("title", "MilkCode App").take(110),
                summary = json.optString("summary", "Built with ${selectedModel.displayName}.").take(3500),
                htmlCode = json.optString("htmlCode", "<div>App Ready</div>").take(140_000),
                cssCode = json.optString("cssCode", "body { background: #0B0E17; color: #fff; }").take(95_000),
                jsCode = json.optString("jsCode", "console.log('App loaded');").take(140_000)
            )
            Result.success(bundle)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI generation timed out after 60s", e)
            Result.failure(IllegalStateException("Generation timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI generation failed", e)
            Result.failure(e)
        }
    }
}

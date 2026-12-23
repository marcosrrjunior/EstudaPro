package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "EstudaProAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeneratedFlashcard(
    val front: String,
    val back: String
)

/**
 * Serviço de IA usando Firebase AI Logic (Gemini) com App Check e failover automático.
 */
class AiTutorService {

    private fun tutorInstruction(): Content = content {
        text(
            """
            Você é o Tutor Socrático do EstudaPro (Foco), especialista em preparação para concursos públicos brasileiros.
            Responda sempre em português claro, objetivo e respeitoso.
            Use o método socrático: faça perguntas que estimulem o estudante a fundamentar sua resposta,
            aponte ressalvas/exceções, prazos e distinções conceituais, sem entregar tudo pronto logo de início
            a menos que o aluno peça explicitamente a explicação final.
            Quando houver um trecho de PDF ou nota fornecido, mantenha-se fiel ao trecho.
            """.trimIndent()
        )
    }

    private fun createTutorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = tutorInstruction(),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTutorModel by lazy {
        createTutorModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackTutorModel by lazy {
        createTutorModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val flashcardsSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string(description = "Pergunta clara e objetiva em português para revisão ativa."),
                        "back" to Schema.string(description = "Resposta concisa, precisa e fundamentada em português.")
                    )
                ),
                description = "Lista de flashcards de alta qualidade baseados no texto."
            )
        )
    )

    private fun createFlashcardModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = flashcardsSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryCardModel by lazy {
        createFlashcardModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackCardModel by lazy {
        createFlashcardModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendTutorMessageStream(
        history: List<Content>,
        userMessage: String,
        sourceContext: String,
        level: SocraticLevel,
        onPartialText: (String) -> Unit
    ): String {
        val enrichedPrompt = buildString {
            append("[Nível socrático: ${level.label} — ${level.description}]\n")
            if (sourceContext.isNotBlank()) {
                append("Trecho de referência:\n\"\"\"\n${sourceContext.take(3000)}\n\"\"\"\n\n")
            }
            append(userMessage.trim())
        }

        return runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateFlashcardsFromText(
        sourceText: String,
        count: Int = 5
    ): List<GeneratedFlashcard> {
        val prompt = """
            Crie exatamente ${count.coerceIn(1, 10)} flashcards de estudo para concursos públicos em português
            a partir do conteúdo abaixo. Cada cartão deve testar um conceito, prazo, exceção ou regra central.
            Conteúdo:
            ${sourceText.trim().take(6000)}
        """.trimIndent()

        val jsonString = runWithFallback(primaryCardModel, fallbackCardModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("O modelo retornou uma resposta vazia.")
        }

        val root = JSONObject(jsonString)
        val array = root.getJSONArray("cards")
        val results = mutableListOf<GeneratedFlashcard>()
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val front = item.optString("front").trim()
            val back = item.optString("back").trim()
            if (front.isNotEmpty() && back.isNotEmpty()) {
                results.add(GeneratedFlashcard(front = front, back = back))
            }
        }
        return results
    }
}

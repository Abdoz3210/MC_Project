package com.lafamilia.app.agent

import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * [LlmClient] backed by Gemini through Firebase AI Logic.
 *
 * The app talks to Gemini through the project's Firebase backend, so no API key is stored
 * in the APK. Enable it once in the Firebase console: Build → AI Logic → Get started →
 * Gemini Developer API (free tier).
 */
class FirebaseLlmClient(private val modelName: String = "gemini-3.5-flash-lite") : LlmClient {

    override fun newSession(systemPrompt: String, tools: List<AgentTool>): LlmSession {
        val declarations = tools.map { tool ->
            FunctionDeclaration(
                name = tool.name,
                description = tool.description,
                parameters = tool.parameters.mapValues { (_, description) -> Schema.string(description) },
                optionalParameters = tool.parameters.keys.filter { it == "limit" }
            )
        }
        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPrompt) },
            tools = listOf(Tool.functionDeclarations(declarations))
        )
        return FirebaseSession(model.startChat())
    }

    private class FirebaseSession(private val chat: Chat) : LlmSession {

        override suspend fun send(userText: String): LlmTurn = chat.sendMessage(userText).toTurn()

        override suspend fun sendToolResults(results: List<ToolResult>): LlmTurn {
            // Tool results go back as a "user" turn; newer models reject the old "function" role.
            val reply = content("user") {
                results.forEach { part(FunctionResponsePart(it.name, JsonObject(mapOf("result" to JsonPrimitive(it.output))))) }
            }
            return chat.sendMessage(reply).toTurn()
        }

        private fun GenerateContentResponse.toTurn(): LlmTurn {
            val calls = functionCalls
            return if (calls.isNotEmpty()) {
                LlmTurn.ToolCalls(calls.map { call ->
                    ToolCall(call.name, call.args.mapValues { (_, v) -> v.jsonPrimitive.contentOrNull.orEmpty() })
                })
            } else {
                LlmTurn.Answer(text.orEmpty().trim())
            }
        }
    }
}

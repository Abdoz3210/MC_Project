package com.lafamilia.app.agent

/**
 * The only thing the agent needs from a language model. The real app uses
 * [FirebaseLlmClient] (Gemini through Firebase AI Logic); unit tests use a scripted fake.
 * Keeping the SDK behind this interface means the agent loop can be tested without a network.
 */
interface LlmClient {
    /** Starts a fresh conversation with the model that knows [systemPrompt] and may call [tools]. */
    fun newSession(systemPrompt: String, tools: List<AgentTool>): LlmSession
}

interface LlmSession {
    /** Sends what the user typed and returns the model's next turn. */
    suspend fun send(userText: String): LlmTurn

    /** Sends the results of the tool calls the model asked for and returns its next turn. */
    suspend fun sendToolResults(results: List<ToolResult>): LlmTurn
}

/** One turn from the model: either a final answer or a request to run tools. */
sealed interface LlmTurn {
    data class Answer(val text: String) : LlmTurn
    data class ToolCalls(val calls: List<ToolCall>) : LlmTurn
}

data class ToolCall(val name: String, val args: Map<String, String>)

data class ToolResult(val name: String, val output: String)

/** A tool the model is allowed to call. All parameters are strings to keep the schema simple. */
data class AgentTool(
    val name: String,
    val description: String,
    val parameters: Map<String, String> = emptyMap(),
    /** True when running the tool sends or changes data, so the user must confirm it first. */
    val needsConfirmation: Boolean = false
)

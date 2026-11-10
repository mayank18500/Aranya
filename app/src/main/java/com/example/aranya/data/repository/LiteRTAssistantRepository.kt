package com.example.aranya.data.repository

import android.content.Context
import com.example.aranya.data.model.ChatMessage
import com.example.aranya.data.model.CitationChunk
import com.example.aranya.data.model.MessageSender
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

class LiteRTAssistantRepository(
    private val context: Context,
    private val fallbackRepository: AssistantRepository = MockAssistantRepository()
) : AssistantRepository {

    private val executor = Executors.newSingleThreadExecutor()
    private val singleThreadDispatcher = executor.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + singleThreadDispatcher)
    private val mutex = Mutex()

    private var engine: Engine? = null
    private var conversationEngine: Conversation? = null

    private val _conversation = MutableStateFlow<List<ChatMessage>>(emptyList())
    override val conversation: StateFlow<List<ChatMessage>> = _conversation.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    override val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _isModelLoaded = MutableStateFlow(false)
    val isModelLoaded: StateFlow<Boolean> = _isModelLoaded.asStateFlow()

    init {
        // Asynchronously check for model and initialize off the main thread
        scope.launch {
            initEngineIfAvailable()
        }
    }

    private suspend fun initEngineIfAvailable() = mutex.withLock {
        val modelFile = findModelFile()
        if (modelFile == null || !modelFile.exists()) {
            _isModelLoaded.value = false
            return@withLock
        }

        // Try GPU backend first, fallback to CPU if OpenCL is not supported on device
        val loaded = tryInitWithBackend(modelFile.absolutePath, Backend.GPU()) ||
                tryInitWithBackend(modelFile.absolutePath, Backend.CPU())

        _isModelLoaded.value = loaded
    }

    private fun tryInitWithBackend(modelPath: String, backend: Backend): Boolean {
        return try {
            val config = EngineConfig(
                modelPath = modelPath,
                backend = backend,
                cacheDir = context.cacheDir.path
            )
            val newEngine = Engine(config).also { it.initialize() }
            val newConv = newEngine.createConversation(
                ConversationConfig(
                    systemInstruction = Contents.of(
                        "You are Aranya, an expert on-device offline travel and wilderness assistant. " +
                                "Provide concise, accurate, and safety-first travel guidance."
                    ),
                    samplerConfig = SamplerConfig(
                        topK = 10,
                        topP = 0.95,
                        temperature = 0.7
                    )
                )
            )
            engine = newEngine
            conversationEngine = newConv
            true
        } catch (e: Exception) {
            safeRelease()
            false
        }
    }

    private fun findModelFile(): File? {
        val candidates = listOf(
            File(context.filesDir, "model.litertlm"),
            File(context.filesDir, "Qwen3-0.6B.litertlm"),
            File(context.filesDir, "gemma-4-E2B-it.litertlm"),
            File(context.getExternalFilesDir(null), "model.litertlm")
        )
        return candidates.firstOrNull { it.exists() && it.length() > 0 }
            ?: context.filesDir.listFiles { file -> file.name.endsWith(".litertlm") }?.firstOrNull()
    }

    override fun getSuggestedPrompts(regionId: String): List<String> {
        return fallbackRepository.getSuggestedPrompts(regionId)
    }

    override suspend fun sendUserMessage(text: String, regionId: String) {
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            sender = MessageSender.USER,
            text = text
        )
        _conversation.update { it + userMsg }

        _isProcessing.value = true

        val activeConv = conversationEngine
        if (activeConv != null && _isModelLoaded.value) {
            // Stream response from on-device LiteRT-LM engine
            val assistantMsgId = UUID.randomUUID().toString()
            val initialAssistantMsg = ChatMessage(
                id = assistantMsgId,
                sender = MessageSender.ASSISTANT,
                text = "",
                citations = listOf(
                    CitationChunk(
                        section = "On-Device Neural Model (Offline)",
                        snippet = "Generated on-device with LiteRT-LM",
                        packRef = "$regionId Neural Engine"
                    )
                )
            )
            _conversation.update { it + initialAssistantMsg }

            withContext(singleThreadDispatcher) {
                try {
                    val stream = activeConv.sendMessageAsync(text)
                    val fullText = StringBuilder()
                    stream.collect { chunk ->
                        fullText.append(chunk.toString())
                        val currentText = fullText.toString()
                        _conversation.update { list ->
                            list.map { msg ->
                                if (msg.id == assistantMsgId) msg.copy(text = currentText) else msg
                            }
                        }
                    }
                } catch (e: Exception) {
                    _conversation.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(text = "Error during inference: ${e.message}")
                            } else msg
                        }
                    }
                } finally {
                    _isProcessing.value = false
                }
            }
        } else {
            // Model file not yet installed on device: use informative message + extractive fallback
            val fallbackMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                sender = MessageSender.ASSISTANT,
                text = getModelNotLoadedNotice(text, regionId),
                citations = listOf(
                    CitationChunk(
                        section = "Offline Regional Field Guide",
                        snippet = "Extractive backup active until .litertlm weights are pushed to device",
                        packRef = "$regionId v1.4"
                    )
                )
            )
            delay(500)
            _conversation.update { it + fallbackMsg }
            _isProcessing.value = false
        }
    }

    private fun getModelNotLoadedNotice(query: String, region: String): String {
        val mockAnswer = (fallbackRepository as? MockAssistantRepository)
        // Check if query matches mock topics
        return "💡 [On-Device Model Notice]: LiteRT-LM engine is integrated!\n" +
                "To run LLM inference fully offline, push a `.litertlm` model (e.g. Qwen 0.6B) to the app:\n" +
                "• `adb push <model>.litertlm /data/local/tmp/model.litertlm`\n" +
                "• `adb shell run-as com.example.aranya cp /data/local/tmp/model.litertlm files/`\n\n" +
                "--- Fallback Regional Knowledge ---\n" +
                "Query: \"$query\" ($region)\n" +
                "Tip: Always carry emergency hydration tablets and confirm route checkpoints before setting off."
    }

    override fun clearChat() {
        _conversation.value = emptyList()
        scope.launch {
            mutex.withLock {
                conversationEngine?.close()
                conversationEngine = engine?.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(
                            "You are Aranya, an expert on-device offline travel and wilderness assistant."
                        ),
                        samplerConfig = SamplerConfig(topK = 10, topP = 0.95, temperature = 0.7)
                    )
                )
            }
        }
    }

    private fun safeRelease() {
        try {
            conversationEngine?.close()
        } catch (_: Exception) {}
        conversationEngine = null

        try {
            engine?.close()
        } catch (_: Exception) {}
        engine = null
        _isModelLoaded.value = false
    }

    fun close() {
        scope.launch {
            mutex.withLock {
                safeRelease()
            }
            executor.shutdown()
        }
    }
}

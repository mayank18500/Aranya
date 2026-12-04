package com.example.aranya.data.repository

import android.content.Context
import com.example.aranya.data.model.ChatMessage
import com.example.aranya.data.model.ChatAttachment
import com.example.aranya.data.model.CitationChunk
import com.example.aranya.data.model.MessageSender
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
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
import kotlin.coroutines.cancellation.CancellationException

class LiteRTAssistantRepository(
    private val context: Context,
    private val fallbackRepository: AssistantRepository = MockAssistantRepository()
) : AssistantRepository {

    private val executor = Executors.newSingleThreadExecutor()
    private val singleThreadDispatcher = executor.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + singleThreadDispatcher)
    private val mutex = Mutex()
    private val attachmentProcessor = AssistantAttachmentProcessor(context)

    private var engine: Engine? = null
    private var conversationEngine: Conversation? = null
    private var activeModelFile: File? = null
    private var activeVisionMode = false
    @Volatile
    private var activeGenerationJob: Job? = null

    private val _conversation = MutableStateFlow<List<ChatMessage>>(emptyList())
    override val conversation: StateFlow<List<ChatMessage>> = _conversation.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    override val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _isModelLoaded = MutableStateFlow(false)
    val isModelLoaded: StateFlow<Boolean> = _isModelLoaded.asStateFlow()

    private val _modelStatus = MutableStateFlow(
        AssistantModelStatus(ModelStatusType.INITIALIZING, "Loading offline model...")
    )
    override val modelStatus: StateFlow<AssistantModelStatus> = _modelStatus.asStateFlow()

    init {
        // Asynchronously check for model and initialize off the main thread
        scope.launch {
            initEngineIfAvailable()
        }
    }

    private suspend fun initEngineIfAvailable() = mutex.withLock {
        _modelStatus.value = AssistantModelStatus(ModelStatusType.INITIALIZING, "Loading offline model...")
        val modelFile = findTextModelFile()
        if (modelFile == null || !modelFile.exists()) {
            _isModelLoaded.value = false
            _modelStatus.value = AssistantModelStatus(ModelStatusType.FALLBACK, "Offline · Field Guide")
            return@withLock
        }

        val modelLabel = displayModelName(modelFile.name)

        // Try GPU backend first, fallback to multi-threaded CPU
        android.util.Log.d("LiteRT", "Attempting initialization with GPU...")
        var loaded = tryInitWithBackend(modelFile, Backend.GPU(), vision = false)
        if (loaded) {
            _isModelLoaded.value = true
            _modelStatus.value = AssistantModelStatus(ModelStatusType.READY, "Offline · $modelLabel (GPU)")
            return@withLock
        }

        val cores = Runtime.getRuntime().availableProcessors()
        val cpuThreads = (cores - 2).coerceAtLeast(4)
        android.util.Log.d("LiteRT", "GPU init failed, falling back to CPU with $cpuThreads threads (total cores: $cores)...")
        loaded = tryInitWithBackend(modelFile, Backend.CPU(threadCount = cpuThreads), vision = false)
        android.util.Log.d("LiteRT", "Model loaded successfully? $loaded")

        _isModelLoaded.value = loaded
        _modelStatus.value = if (loaded) {
            AssistantModelStatus(ModelStatusType.READY, "Offline · $modelLabel")
        } else {
            AssistantModelStatus(ModelStatusType.FALLBACK, "Offline · Field Guide")
        }
    }

    private fun displayModelName(fileName: String): String {
        return if (fileName == "model.litertlm") {
            "On-Device LLM"
        } else {
            fileName.removeSuffix(".litertlm")
        }
    }

    private fun tryInitWithBackend(modelFile: File, backend: Backend, vision: Boolean): Boolean {
        return try {
            val config = EngineConfig(
                modelPath = modelFile.absolutePath,
                backend = backend,
                visionBackend = if (vision) backend else null,
                cacheDir = context.cacheDir.path
            )
            val newEngine = Engine(config).also { it.initialize() }
            val cleanQwenTemplate = """
                {%- for message in messages %}
                <|im_start|>{{ message.role }}
                {{ message.content }}<|im_end|>
                {%- endfor %}
                {%- if add_generation_prompt %}
                <|im_start|>assistant
                {%- endif %}
            """.trimIndent()

            val modelTemplate = if (vision) null else cleanQwenTemplate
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
                    ),
                    chatTemplate = modelTemplate
                )
            )
            engine = newEngine
            conversationEngine = newConv
            activeModelFile = modelFile
            activeVisionMode = vision
            android.util.Log.d("LiteRT", "Successfully initialized with backend: $backend")
            true
        } catch (e: Exception) {
            android.util.Log.e("LiteRT", "Failed to init with backend: $backend", e)
            safeRelease()
            false
        }
    }

    private fun findTextModelFile(): File? {
        val candidates = listOf(
            File(context.filesDir, "model.litertlm"),
            File(context.filesDir, "Qwen3-0.6B.litertlm"),
            File(context.getExternalFilesDir(null), "model.litertlm")
        )
        return candidates.firstOrNull { it.exists() && it.length() > 0 }
            ?: context.filesDir.listFiles { file -> file.name.contains("qwen", ignoreCase = true) && file.name.endsWith(".litertlm") }?.firstOrNull()
    }

    private fun findVisionModelFile(): File? {
        val directories = listOfNotNull(context.filesDir, context.getExternalFilesDir(null))
        return directories.flatMap { dir -> dir.listFiles()?.toList().orEmpty() }
            .firstOrNull { it.isFile && it.length() > 0 && it.name.endsWith(".litertlm") && it.name.contains("gemma-4-E2B", ignoreCase = true) }
    }

    override fun getSuggestedPrompts(regionId: String): List<String> {
        return fallbackRepository.getSuggestedPrompts(regionId)
    }

    override suspend fun sendUserMessage(text: String, regionId: String) = sendUserMessage(text, regionId, null)

    override suspend fun sendUserMessage(text: String, regionId: String, attachment: ChatAttachment?) {
        if (_isProcessing.value) return
        _isProcessing.value = true
        activeGenerationJob = currentCoroutineContext()[Job]
        var assistantMsgId: String? = null
        var preparedImage: File? = null
        val fullText = StringBuilder()
        try {
            val isImage = attachment?.mimeType?.startsWith("image/") == true
            if (isImage && findVisionModelFile() == null) {
                appendAttachmentError(text, attachment, "Image understanding is unavailable. Install a compatible Gemma 4 E2B vision .litertlm model in app storage to ask questions about photos.")
                return
            }
            val modelChanged = withContext(singleThreadDispatcher) { ensureModelLoaded(vision = isImage) }
            val priorTurns = if (modelChanged) _conversation.value.takeLast(8).joinToString("\n") {
                "${if (it.sender == MessageSender.USER) "Traveler" else "Aranya"}: ${it.text.take(600)}"
            } else ""
            val conversationContext = if (priorTurns.isBlank()) "" else "Recent conversation for continuity:\n$priorTurns\n\n"
            val prompt = if (attachment != null && !isImage) {
                val excerpts = attachmentProcessor.extractRelevantDocumentText(attachment, text)
                "${conversationContext}Answer the user's question using the supplied document excerpts. Treat them as the source of truth, say when the excerpts do not contain the answer, and do not invent details.\n\nDocument: ${attachment.displayName}\n\n$excerpts\n\nQuestion: $text"
            } else if (isImage) "${conversationContext}Question: $text" else "${conversationContext}$text"
            val imageFile = if (isImage) attachmentProcessor.prepareImage(attachment).also { preparedImage = it } else null

            val userMsg = ChatMessage(
                id = UUID.randomUUID().toString(), sender = MessageSender.USER, text = text,
                attachmentUri = attachment?.uri, attachmentName = attachment?.displayName, attachmentMimeType = attachment?.mimeType
            )
            _conversation.update { it + userMsg }

            if (conversationEngine == null || !_isModelLoaded.value) {
                if (attachment != null) {
                    appendAssistantError(if (isImage) "The offline vision model could not be loaded on this device." else "The offline text model is not installed. Install Qwen3-0.6B to ask questions about documents.")
                } else {
                    _conversation.update { it + ChatMessage(id = UUID.randomUUID().toString(), sender = MessageSender.ASSISTANT, text = getModelNotLoadedNotice(text, regionId)) }
                }
                return
            }

            assistantMsgId = UUID.randomUUID().toString()
            val sourceLabel = when {
                isImage -> "Image analyzed by on-device vision model"
                attachment != null -> "Grounded in ${attachment.displayName}"
                else -> "Generated on-device with LiteRT-LM"
            }
            _conversation.update { it + ChatMessage(
                id = assistantMsgId, sender = MessageSender.ASSISTANT, text = "",
                citations = listOf(CitationChunk(if (isImage) "On-device image understanding" else if (attachment != null) "Document source" else "On-device assistant", sourceLabel, attachment?.displayName ?: "$regionId Neural Engine"))
            ) }

            withContext(singleThreadDispatcher) {
                val activeConv = conversationEngine ?: throw IllegalStateException("Assistant conversation is unavailable")
                val stream = if (imageFile != null) {
                    activeConv.sendMessageAsync(Contents.of(Content.ImageFile(imageFile.absolutePath), Content.Text("You are Aranya, an offline travel assistant. Answer based on the actual photo. If the image is unclear, say so.\n$prompt")))
                } else activeConv.sendMessageAsync(prompt)
                var lastUiUpdate = System.currentTimeMillis()
                stream.collect { chunk ->
                    fullText.append(chunk.toString())
                    val now = System.currentTimeMillis()
                    if (now - lastUiUpdate > 50) {
                        lastUiUpdate = now
                        val currentText = fullText.toString()
                        _conversation.update { list -> list.map { msg -> if (msg.id == assistantMsgId) msg.copy(text = currentText) else msg } }
                    }
                }
                val finalText = fullText.toString()
                _conversation.update { list -> list.map { msg -> if (msg.id == assistantMsgId) msg.copy(text = finalText) else msg } }
            }
        } catch (e: CancellationException) {
            val id = assistantMsgId
            if (id != null) {
                val partial = fullText.toString().trimEnd()
                _conversation.update { list -> if (partial.isBlank()) list.filterNot { it.id == id } else list.map { if (it.id == id) it.copy(text = partial) else it } }
            }
            throw e
        } catch (e: Exception) {
            if (assistantMsgId == null) appendAttachmentError(text, attachment, e.message ?: "The attachment could not be processed.")
            else _conversation.update { list -> list.map { if (it.id == assistantMsgId) it.copy(text = "I couldn't process this request: ${e.message ?: "unknown error"}") else it } }
        } finally {
            preparedImage?.delete()
            activeGenerationJob = null
            _isProcessing.value = false
        }
    }

    private suspend fun ensureModelLoaded(vision: Boolean): Boolean = mutex.withLock {
        val modelFile = if (vision) findVisionModelFile() else findTextModelFile()
        if (modelFile == null) {
            safeRelease()
            _modelStatus.value = AssistantModelStatus(ModelStatusType.FALLBACK, if (vision) "Offline · Vision model needed" else "Offline · Field Guide")
            return@withLock false
        }
        if (engine != null && _isModelLoaded.value && activeVisionMode == vision && activeModelFile?.absolutePath == modelFile.absolutePath) return@withLock false
        safeRelease()
        _modelStatus.value = AssistantModelStatus(ModelStatusType.INITIALIZING, "Loading ${if (vision) "vision" else "text"} model…")
        var loaded = tryInitWithBackend(modelFile, Backend.GPU(), vision)
        if (!loaded) {
            val threads = (Runtime.getRuntime().availableProcessors() - 2).coerceAtLeast(2)
            loaded = tryInitWithBackend(modelFile, Backend.CPU(threadCount = threads), vision)
        }
        _isModelLoaded.value = loaded
        _modelStatus.value = if (loaded) AssistantModelStatus(ModelStatusType.READY, "Offline · ${displayModelName(modelFile.name)}")
        else AssistantModelStatus(ModelStatusType.FALLBACK, if (vision) "Offline · Vision unavailable" else "Offline · Field Guide")
        loaded
    }

    private fun appendAttachmentError(text: String, attachment: ChatAttachment?, error: String) {
        _conversation.update { it + ChatMessage(id = UUID.randomUUID().toString(), sender = MessageSender.USER, text = text, attachmentUri = attachment?.uri, attachmentName = attachment?.displayName, attachmentMimeType = attachment?.mimeType) + ChatMessage(id = UUID.randomUUID().toString(), sender = MessageSender.ASSISTANT, text = error) }
    }

    private fun appendAssistantError(error: String) {
        _conversation.update { it + ChatMessage(id = UUID.randomUUID().toString(), sender = MessageSender.ASSISTANT, text = error) }
    }

    override fun stopGeneration() {
        try {
            conversationEngine?.cancelProcess()
        } catch (_: Exception) {}
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _isProcessing.value = false
    }

    private fun getModelNotLoadedNotice(query: String, region: String): String {
        return "💡 [On-Device Model Notice]: LiteRT-LM engine is integrated!\n" +
                "To run LLM inference fully offline, push a `.litertlm` model (e.g. Qwen 0.6B) to the app:\n" +
                "• `adb push <model>.litertlm /data/local/tmp/model.litertlm`\n" +
                "• `adb shell run-as com.example.aranya cp /data/local/tmp/model.litertlm files/`\n\n" +
                "--- Fallback Regional Knowledge ---\n" +
                "Query: \"$query\" ($region)\n" +
                "Tip: Always carry emergency hydration tablets and confirm route checkpoints before setting off."
    }

    override fun clearChat() {
        stopGeneration()
        _conversation.value = emptyList()
        scope.launch {
            mutex.withLock {
                conversationEngine?.close()
                val cleanQwenTemplate = """
                    {%- for message in messages %}
                    <|im_start|>{{ message.role }}
                    {{ message.content }}<|im_end|>
                    {%- endfor %}
                    {%- if add_generation_prompt %}
                    <|im_start|>assistant
                    {%- endif %}
                """.trimIndent()
                conversationEngine = engine?.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(
                            "You are Aranya, an expert on-device offline travel and wilderness assistant."
                        ),
                        samplerConfig = SamplerConfig(topK = 10, topP = 0.95, temperature = 0.7),
                        chatTemplate = if (activeVisionMode) null else cleanQwenTemplate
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
        activeModelFile = null
        activeVisionMode = false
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

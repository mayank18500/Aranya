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
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors
import kotlin.coroutines.cancellation.CancellationException

class LiteRTAssistantRepository(
    private val context: Context,
    private val fallbackRepository: AssistantRepository = MockAssistantRepository(),
    private val settingsRepository: SettingsRepository? = null,
    private val onboardingRepository: OnboardingRepository? = null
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
        initEngineIfAvailableLocked()
    }

    private fun initEngineIfAvailableLocked() {
        _modelStatus.value = AssistantModelStatus(ModelStatusType.INITIALIZING, "Loading offline model...")
        val modelFile = findTextModelFile()
        if (modelFile == null || !modelFile.exists()) {
            _isModelLoaded.value = false
            _modelStatus.value = AssistantModelStatus(ModelStatusType.FALLBACK, "Offline · Field Guide")
            return
        }

        val modelLabel = displayModelName(modelFile.name)

        // Try GPU backend first, fallback to multi-threaded CPU
        android.util.Log.d("LiteRT", "Attempting initialization with GPU...")
        var loaded = tryInitWithBackend(modelFile, Backend.GPU(), vision = false)
        if (loaded) {
            _isModelLoaded.value = true
            _modelStatus.value = AssistantModelStatus(ModelStatusType.READY, "Offline · $modelLabel (GPU)")
            return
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

    private fun buildSystemInstruction(): String {
        val language = settingsRepository?.settings?.value?.selectedLanguage
            ?: onboardingRepository?.state?.value?.selectedLanguage
            ?: "English"
        val prefs = onboardingRepository?.state?.value?.travellerPreferences
        val parts = mutableListOf(
            "You are Aranya, an expert on-device offline travel and wilderness assistant. " +
                "Provide concise, accurate, and safety-first travel guidance.",
            "Default response language: $language. Respond naturally in $language unless the traveler asks in another language."
        )
        if (prefs != null && !prefs.skipped && prefs.hasAnyPreference) {
            val profileHints = buildList {
                prefs.travellerType?.let { add("Traveller type: ${it.label}") }
                if (prefs.interests.isNotEmpty()) {
                    add("Interests: ${prefs.interests.joinToString(", ") { it.label }}")
                }
                prefs.travelStyle?.let { add("Travel style: ${it.label}") }
                prefs.travelPace?.let { add("Pace: ${it.label}") }
            }
            if (profileHints.isNotEmpty()) {
                parts += "Personalize suggestions for this traveler (${profileHints.joinToString("; ")})."
            }
        }
        return parts.joinToString("\n")
    }

    private fun createConversationConfig(vision: Boolean): ConversationConfig {
        return ConversationConfig(
            systemInstruction = Contents.of(buildSystemInstruction() + "\nIf you lack reliable information about a place, say so and ask for a nearby town or district. Do not invent local details."),
            samplerConfig = SamplerConfig(
                topK = 20,
                topP = 0.9,
                temperature = 0.7
            ),
            thinkingConfig = ThinkingConfig(enableThinking = false),
            chatTemplate = if (vision) null else CLEAN_QWEN_TEMPLATE
        )
    }

    private fun tryInitWithBackend(modelFile: File, backend: Backend, vision: Boolean): Boolean {
        return try {
            val config = EngineConfig(
                modelPath = modelFile.absolutePath,
                backend = backend,
                visionBackend = if (vision) backend else null,
                cacheDir = context.cacheDir.path
            )
            val newEngine = Engine(config)
            engine = newEngine
            newEngine.initialize()
            conversationEngine = newEngine.createConversation(createConversationConfig(vision))
            activeModelFile = modelFile
            activeVisionMode = vision
            android.util.Log.d("LiteRT", "Successfully initialized ${modelFile.name} (vision=$vision) with backend: $backend")
            true
        } catch (e: Exception) {
            android.util.Log.e("LiteRT", "Failed to init ${modelFile.name} (vision=$vision) with backend: $backend", e)
            safeRelease()
            false
        }
    }

    private fun findTextModelFile(): File? {
        val externalDir = context.getExternalFilesDir(null)
        val candidates = listOfNotNull(
            File(context.filesDir, "model.litertlm"),
            File(context.filesDir, "Qwen3-0.6B.litertlm"),
            externalDir?.let { File(it, "model.litertlm") },
            externalDir?.let { File(it, "Qwen3-0.6B.litertlm") }
        )
        candidates.firstOrNull { it.isFile && it.length() > 0 }?.let { return it }

        val directories = listOfNotNull(context.filesDir, externalDir)
        return directories.flatMap { dir -> dir.listFiles()?.toList().orEmpty() }
            .firstOrNull {
                it.isFile &&
                    it.length() > 0 &&
                    it.name.contains("qwen", ignoreCase = true) &&
                    it.name.endsWith(".litertlm", ignoreCase = true)
            }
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
        if (!_isProcessing.compareAndSet(expect = false, update = true)) return
        activeGenerationJob = currentCoroutineContext()[Job]
        var assistantMsgId: String? = null
        var preparedImage: File? = null
        val fullText = StringBuffer()
        try {
            val isImage = attachment?.mimeType?.startsWith("image/") == true
            if (isImage && findVisionModelFile() == null) {
                appendAttachmentError(text, attachment, "Image understanding is unavailable. Install a compatible Gemma 4 E2B vision .litertlm model in app storage to ask questions about photos.")
                return
            }
            // Native model initialization may block its dispatcher. Bound the UI's wait separately.
            val startup = scope.async { ensureModelLoaded(vision = isImage) }
            val modelChanged = try {
                withTimeout(90_000L) { startup.await() }
            } finally {
                startup.cancel()
            }
            val priorTurns = if (modelChanged) {
                _conversation.value
                    .filter { it.text.isNotBlank() && !it.text.startsWith("This image could not") && !it.text.startsWith("I couldn't process") }
                    .takeLast(8)
                    .joinToString("\n") {
                        "${if (it.sender == MessageSender.USER) "Traveler" else "Aranya"}: ${it.text.take(600)}"
                    }
            } else ""
            val conversationContext = if (priorTurns.isBlank()) "" else "Recent conversation for continuity:\n$priorTurns\n\n"
            val prompt = if (attachment != null && !isImage) {
                val excerpts = attachmentProcessor.extractRelevantDocumentText(attachment, text)
                "${conversationContext}Answer the user's question using the supplied document excerpts. Treat them as the source of truth, say when the excerpts do not contain the answer, and do not invent details.\n\nDocument: ${attachment.displayName}\n\n$excerpts\n\nQuestion: $text"
            } else if (isImage) "${conversationContext}Look closely at this photo and answer clearly based only on what you see. If something is unclear, say so.\n\nQuestion: $text" else "$conversationContext$text"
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

            val replyId = UUID.randomUUID().toString()
            assistantMsgId = replyId
            val sourceLabel = when {
                isImage -> "Image analyzed by on-device vision model"
                attachment != null -> "Grounded in ${attachment.displayName}"
                else -> "Generated on-device with LiteRT-LM"
            }
            _conversation.update { it + ChatMessage(
                id = replyId, sender = MessageSender.ASSISTANT, text = "",
                citations = listOf(CitationChunk(if (isImage) "On-device image understanding" else if (attachment != null) "Document source" else "On-device assistant", sourceLabel, attachment?.displayName ?: "$regionId Neural Engine"))
            ) }

            val generation = scope.async {
                val activeConv = conversationEngine ?: throw IllegalStateException("Assistant conversation is unavailable")
                val stream = if (imageFile != null) {
                    android.util.Log.d("LiteRT", "Sending multimodal message with image ${imageFile.name} (${imageFile.length()} bytes)")
                    activeConv.sendMessageAsync(Contents.of(Content.ImageFile(imageFile.absolutePath), Content.Text(prompt)))
                } else {
                    android.util.Log.d("LiteRT", "Sending text message (visionMode=$activeVisionMode)")
                    activeConv.sendMessageAsync(prompt)
                }
                var lastUiUpdate = System.currentTimeMillis()
                stream.collect { chunk ->
                    currentCoroutineContext().ensureActive()
                    val chunkText = extractChunkText(chunk)
                    if (chunkText.isNotEmpty()) {
                        fullText.append(chunkText)
                        val now = System.currentTimeMillis()
                        if (now - lastUiUpdate > 50) {
                            lastUiUpdate = now
                            val currentText = fullText.toString().trimStart()
                            _conversation.update { list -> list.map { msg -> if (msg.id == replyId && msg.citations.isNotEmpty()) msg.copy(text = currentText) else msg } }
                        }
                    }
                }
                fullText.toString().trim()
            }
            // Keep the attachment until the native stream has finished unwinding.
            generation.invokeOnCompletion { imageFile?.delete() }
            preparedImage = null
            val finalText = try {
                withTimeout(120_000L) { generation.await() }
            } finally {
                generation.cancel()
            }
            if (finalText.isBlank()) {
                showTurnFailure(replyId, "I couldn't produce an answer. Try rephrasing or ask another question.")
                recoverConversation()
            } else {
                _conversation.update { turns -> turns.map { if (it.id == replyId) it.copy(text = finalText) else it } }
            }
        } catch (_: TimeoutCancellationException) {
            val message = "The offline model took too long to respond. Try again in a moment."
            val id = assistantMsgId
            if (id == null) appendAttachmentError(text, attachment, message)
            else showTurnFailure(id, message)
            recoverConversation()
        } catch (e: CancellationException) {
            val id = assistantMsgId
            if (id != null) {
                val partial = fullText.toString().trim()
                _conversation.update { list -> if (partial.isBlank()) list.filterNot { it.id == id } else list.map { if (it.id == id) it.copy(text = partial) else it } }
            }
            recoverConversation()
            throw e
        } catch (e: Exception) {
            android.util.Log.e("LiteRT", "Error generating response", e)
            recoverConversation()
            val id = assistantMsgId
            val message = "I couldn't process that request. Try again or ask another question."
            if (id == null) appendAttachmentError(text, attachment, message)
            else showTurnFailure(id, message)
        } finally {
            preparedImage?.delete()
            activeGenerationJob = null
            _isProcessing.value = false
        }
    }

    private fun showTurnFailure(id: String, message: String) {
        _conversation.update { turns ->
            turns.map { if (it.id == id) it.copy(text = message, citations = emptyList()) else it }
        }
    }

    private fun recoverConversation() {
        scope.launch {
            mutex.withLock {
                runCatching { conversationEngine?.cancelProcess() }
                safeRelease()
            }
        }
    }

    private fun extractChunkText(chunk: Message): String {
        if (chunk.contents.contents.isNotEmpty()) {
            return chunk.contents.contents
                .filterIsInstance<Content.Text>()
                .joinToString("") { it.text }
        }
        return if (chunk.channels.isEmpty()) chunk.toString() else ""
    }

    private suspend fun ensureModelLoaded(vision: Boolean): Boolean = mutex.withLock {
        val hasImageInConversation = _conversation.value.any { it.attachmentMimeType?.startsWith("image/") == true }
        if (!vision && activeVisionMode && hasImageInConversation && engine != null && _isModelLoaded.value) {
            return@withLock false
        }
        val modelFile = if (vision) findVisionModelFile() else (findTextModelFile() ?: findVisionModelFile())
        val effectiveVision = vision || (modelFile != null && modelFile.name.contains("gemma-4-E2B", ignoreCase = true))
        if (modelFile == null) {
            safeRelease()
            _modelStatus.value = AssistantModelStatus(ModelStatusType.FALLBACK, if (vision) "Offline · Vision model needed" else "Offline · Field Guide")
            return@withLock false
        }
        if (engine != null && _isModelLoaded.value && activeVisionMode == effectiveVision && activeModelFile?.absolutePath == modelFile.absolutePath) return@withLock false
        safeRelease()
        _modelStatus.value = AssistantModelStatus(ModelStatusType.INITIALIZING, "Loading ${if (effectiveVision) "vision" else "text"} model…")
        var loaded = tryInitWithBackend(modelFile, Backend.GPU(), effectiveVision)
        if (!loaded) {
            val threads = (Runtime.getRuntime().availableProcessors() - 2).coerceAtLeast(2)
            loaded = tryInitWithBackend(modelFile, Backend.CPU(threadCount = threads), effectiveVision)
        }
        _isModelLoaded.value = loaded
        _modelStatus.value = if (loaded) AssistantModelStatus(ModelStatusType.READY, "Offline · ${displayModelName(modelFile.name)}")
        else AssistantModelStatus(ModelStatusType.FALLBACK, if (effectiveVision) "Offline · Vision unavailable" else "Offline · Field Guide")
        loaded
    }

    private fun appendAttachmentError(text: String, attachment: ChatAttachment?, error: String) {
        _conversation.update { it + ChatMessage(id = UUID.randomUUID().toString(), sender = MessageSender.USER, text = text, attachmentUri = attachment?.uri, attachmentName = attachment?.displayName, attachmentMimeType = attachment?.mimeType) + ChatMessage(id = UUID.randomUUID().toString(), sender = MessageSender.ASSISTANT, text = error) }
    }

    private fun appendAssistantError(error: String) {
        _conversation.update { it + ChatMessage(id = UUID.randomUUID().toString(), sender = MessageSender.ASSISTANT, text = error) }
    }

    override fun stopGeneration() {
        activeGenerationJob?.cancel()
    }

    private fun getModelNotLoadedNotice(query: String, region: String): String {
        return "The on-device AI model is not installed yet.\n\n" +
                "Download Qwen3 0.6B (~585 MB) directly from the Assistant or Offline Regions screen to enable offline AI answers and document reading.\n\n" +
                "--- Fallback Regional Knowledge ---\n" +
                "Query: \"$query\" ($region)\n" +
                "Tip: Always carry emergency hydration tablets and confirm route checkpoints before setting off."
    }

    override suspend fun reloadModels(): Boolean {
        return withContext(singleThreadDispatcher) {
            mutex.withLock {
                if (engine == null || !_isModelLoaded.value) {
                    initEngineIfAvailableLocked()
                }
                _isModelLoaded.value
            }
        }
    }

    override suspend fun verifyAndLoadModel(isVision: Boolean): Boolean {
        return withContext(singleThreadDispatcher) {
            mutex.withLock {
                val modelFile = if (isVision) findVisionModelFile() else findTextModelFile()
                if (modelFile == null) return@withLock false
                if (engine != null && _isModelLoaded.value && activeVisionMode == isVision && activeModelFile?.absolutePath == modelFile.absolutePath) {
                    return@withLock true
                }
                safeRelease()
                _modelStatus.value = AssistantModelStatus(
                    ModelStatusType.INITIALIZING,
                    "Verifying ${displayModelName(modelFile.name)}..."
                )
                var loaded = tryInitWithBackend(modelFile, Backend.GPU(), isVision)
                if (!loaded) {
                    val threads = (Runtime.getRuntime().availableProcessors() - 2).coerceAtLeast(2)
                    loaded = tryInitWithBackend(modelFile, Backend.CPU(threadCount = threads), isVision)
                }
                _isModelLoaded.value = loaded
                _modelStatus.value = if (loaded) {
                    AssistantModelStatus(ModelStatusType.READY, "Offline · ${displayModelName(modelFile.name)}")
                } else {
                    AssistantModelStatus(ModelStatusType.FALLBACK, "Offline · Field Guide")
                }
                loaded
            }
        }
    }

    override suspend fun releaseModelForDeletion(isVision: Boolean) {
        if (_isProcessing.value) {
            stopGeneration()
        }
        withContext(singleThreadDispatcher) {
            mutex.withLock {
                if (engine != null && activeVisionMode == isVision) {
                    safeRelease()
                    if (isVision && findTextModelFile() != null) {
                        initEngineIfAvailableLocked()
                    } else {
                        _modelStatus.value = AssistantModelStatus(
                            ModelStatusType.FALLBACK,
                            "Offline · Field Guide"
                        )
                    }
                }
            }
        }
    }

    override fun clearChat() {
        stopGeneration()
        _conversation.value = emptyList()
        scope.launch {
            mutex.withLock {
                conversationEngine?.close()
                conversationEngine = engine?.createConversation(createConversationConfig(activeVisionMode))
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

    private companion object {
        const val CLEAN_QWEN_TEMPLATE =
            "{% for message in messages %}" +
                "<|im_start|>{{ message.role }}\n" +
                "{{ message.content }}<|im_end|>\n" +
                "{% endfor %}" +
                "{% if add_generation_prompt %}" +
                "<|im_start|>assistant\n" +
                "<think>\n\n</think>\n\n" +
                "{% endif %}"
    }
}

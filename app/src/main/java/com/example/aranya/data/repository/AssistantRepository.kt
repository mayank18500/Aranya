package com.example.aranya.data.repository

import com.example.aranya.data.model.ChatMessage
import com.example.aranya.data.model.ChatAttachment
import com.example.aranya.data.model.CitationChunk
import com.example.aranya.data.model.MessageSender
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

enum class ModelStatusType {
    INITIALIZING,
    READY,
    FALLBACK
}

data class AssistantModelStatus(
    val type: ModelStatusType = ModelStatusType.INITIALIZING,
    val label: String = "Checking model..."
)

interface AssistantRepository {
    val conversation: StateFlow<List<ChatMessage>>
    val isProcessing: StateFlow<Boolean>
    val modelStatus: StateFlow<AssistantModelStatus>
    fun getSuggestedPrompts(regionId: String): List<String>
    suspend fun sendUserMessage(text: String, regionId: String)
    suspend fun sendUserMessage(text: String, regionId: String, attachment: ChatAttachment?) {
        if (attachment == null) sendUserMessage(text, regionId)
        else throw UnsupportedOperationException("Attachments are not supported by this assistant")
    }
    fun stopGeneration()
    fun clearChat()
    suspend fun reloadModels(): Boolean = true
    suspend fun verifyAndLoadModel(isVision: Boolean): Boolean = reloadModels()
    suspend fun releaseModelForDeletion(isVision: Boolean) {}
}

class MockAssistantRepository : AssistantRepository {

    private val _conversation = MutableStateFlow<List<ChatMessage>>(emptyList())
    override val conversation: StateFlow<List<ChatMessage>> = _conversation.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    override val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _modelStatus = MutableStateFlow(
        AssistantModelStatus(ModelStatusType.FALLBACK, "Offline · Field Guide")
    )
    override val modelStatus: StateFlow<AssistantModelStatus> = _modelStatus.asStateFlow()

    private var activeJob: Job? = null

    override fun getSuggestedPrompts(regionId: String): List<String> {
        return listOf(
            "What should I know before this hike?",
            "Teach me five useful local phrases.",
            "What wildlife might I encounter here?",
            "Explain the local customs.",
            "What should I pack for this trip?"
        )
    }

    override suspend fun sendUserMessage(text: String, regionId: String) {
        if (_isProcessing.value) return
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            sender = MessageSender.USER,
            text = text
        )
        _conversation.update { it + userMsg }

        _isProcessing.value = true
        activeJob = currentCoroutineContext()[Job]
        try {
            // Simulate local on-device neural inference delay (llama.cpp JNI extractive summarizer)
            delay(700)

            // TODO: In production, query SQLite FTS5 index on .aranya pack with BM25 ranking
            // TODO: Pass top 3 context chunks into on-device Qwen2.5-1.5B (GGUF Q4_K_M) via C++ JNI with temp=0.0
            // TODO: If online, optionally augment with backend cloud LLM endpoint
            val assistantResponse = generateExtractiveAnswer(text, regionId)

            _conversation.update { it + assistantResponse }
        } catch (e: CancellationException) {
            throw e
        } finally {
            activeJob = null
            _isProcessing.value = false
        }
    }

    override fun stopGeneration() {
        activeJob?.cancel()
        activeJob = null
        _isProcessing.value = false
    }

    override fun clearChat() {
        stopGeneration()
        _conversation.value = emptyList()
    }

    private fun generateExtractiveAnswer(query: String, region: String): ChatMessage {
        val q = query.lowercase()
        return when {
            q.contains("hike") || q.contains("know") || q.contains("trail") -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    sender = MessageSender.ASSISTANT,
                    text = "Before beginning your mountain hike in the $region:\n\n" +
                            "1. Elevation & Acclimatization: Plan for rest intervals every 300m gained above 2,500m. Never push through throbbing headaches or dizziness.\n" +
                            "2. Water Potability: All open glacial stream water requires filtration down to 0.1 microns plus 3 minutes rolling boil due to livestock presence upstream.\n" +
                            "3. Daylight: Sunset occurs abruptly behind alpine ridges. Aim to reach your shelter or campsite by 16:30 hrs.",
                    citations = listOf(
                        CitationChunk(
                            section = "Alpine Hiking Protocol §3.1",
                            snippet = "Trek safety guidelines: Acclimatization pace and high altitude water boiling parameters.",
                            packRef = "Himalayas v1.4"
                        )
                    )
                )
            }
            q.contains("phrase") || q.contains("language") -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    sender = MessageSender.ASSISTANT,
                    text = "Here are five essential phrases for the $region:\n\n" +
                            "1. 'Namaste' (नमस्ते) — Respectful universal greeting and thank you.\n" +
                            "2. 'Dhanyavaad' (धन्यवाद) — Thank you very much.\n" +
                            "3. 'Yeh raasta kahan jaata hai?' (यह रास्ता कहाँ जाता है?) — Where does this path lead?\n" +
                            "4. 'Mujhe paani chahiye' (मुझे पानी चाहिए) — I need drinking water.\n" +
                            "5. 'Madad chahiye' (मदद चाहिए) — I need assistance/help.",
                    citations = listOf(
                        CitationChunk(
                            section = "Regional Linguistic Field Guide",
                            snippet = "Standard conversational Hindi/Garhwali phrases for mountain interaction.",
                            packRef = "Himalayas v1.4"
                        )
                    )
                )
            }
            q.contains("wildlife") || q.contains("animal") -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    sender = MessageSender.ASSISTANT,
                    text = "Key wildlife recorded in this sector:\n\n" +
                            "• Himalayan Brown Bear & Asiatic Black Bear: Active at dusk along sub-alpine tree lines. Maintain vocal presence while trekking. Never sleep with scented food in tents.\n" +
                            "• Snow Leopard: Extremely elusive above 3,500m; non-aggressive toward humans.\n" +
                            "• Himalayan Monal & Blue Sheep (Bharal): Often spotted grazing along high scree slopes.",
                    citations = listOf(
                        CitationChunk(
                            section = "Fauna Ecology & Encounter Protocols",
                            snippet = "Mammal distribution tables and camp perimeter precautions.",
                            packRef = "Himalayas v1.4"
                        )
                    )
                )
            }
            q.contains("custom") || q.contains("tradition") -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    sender = MessageSender.ASSISTANT,
                    text = "Local cultural customs to observe:\n\n" +
                            "• Sacred Sites & Chortens: Always circumambulate sacred shrines, stupas, and mani stone walls in a clockwise direction.\n" +
                            "• Footwear: Remove shoes before entering sacred forest groves (Deovanas) and village temples.\n" +
                            "• Photography: Always ask for permission before photographing local elders, ceremonies, or monastery interiors.",
                    citations = listOf(
                        CitationChunk(
                            section = "Cultural Heritage & Sacred Sites",
                            snippet = "Community etiquette and religious sanctuary protocol.",
                            packRef = "Himalayas v1.4"
                        )
                    )
                )
            }
            q.contains("pack") || q.contains("gear") -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    sender = MessageSender.ASSISTANT,
                    text = "Essential gear list for high-altitude mountain expeditions:\n\n" +
                            "• Base layer: Merino wool thermal top and bottoms\n" +
                            "• Insulation: 800+ fill down jacket + fleece mid-layer\n" +
                            "• Shell: 3-layer Gore-Tex or DWR wind/waterproof jacket\n" +
                            "• Health: High SPF lip balm, UV400 glacier sunglasses, Diamox, oral rehydration salts\n" +
                            "• Navigation: Aranya offline offline maps cached, satellite communicator or whistle, physical compass.",
                    citations = listOf(
                        CitationChunk(
                            section = "Expedition Preparation Checklist §1.2",
                            snippet = "Sub-zero gear requirements and safety equipment matrix.",
                            packRef = "Himalayas v1.4"
                        )
                    )
                )
            }
            else -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    sender = MessageSender.ASSISTANT,
                    text = "Grounded response for '$query':\n\nBased on your installed regional pack for $region, this area features varied elevations from 1,800m up to 4,200m. Ensure trail waypoints are verified and maintain strict environmental Leave No Trace discipline.",
                    citations = listOf(
                        CitationChunk(
                            section = "Regional Overview & Field Summary",
                            snippet = "Offline extraction from installed .aranya container.",
                            packRef = "Himalayas v1.4"
                        )
                    )
                )
            }
        }
    }
}

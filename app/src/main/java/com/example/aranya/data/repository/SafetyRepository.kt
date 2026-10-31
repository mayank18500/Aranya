package com.example.aranya.data.repository

import com.example.aranya.data.model.ChecklistItem
import com.example.aranya.data.model.EmergencyContact
import com.example.aranya.data.model.SafetyTopic
import com.example.aranya.data.model.UsefulPhrase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface SafetyRepository {
    val checklist: StateFlow<List<ChecklistItem>>
    fun toggleChecklist(id: String)
    fun getEmergencyContacts(regionId: String): List<EmergencyContact>
    fun getSafetyTopics(regionId: String): List<SafetyTopic>
    fun getEmergencyPhrases(regionId: String): List<UsefulPhrase>
}

class MockSafetyRepository : SafetyRepository {

    private val initialChecklist = listOf(
        ChecklistItem("c1", "Download Offline Region Pack", "Cache vector tiles and emergency POIs onto device storage", "Preparation", true),
        ChecklistItem("c2", "Charge Auxiliary Battery Bank", "Cold alpine temperatures reduce lithium battery capacity by up to 40%", "Gear", true),
        ChecklistItem("c3", "Share Route Itinerary", "Leave your planned trail waypoint schedule with basecamp or a reliable contact", "Preparation", true),
        ChecklistItem("c4", "Pack Water Filtration & Iodine", "Verify boil water time (3 mins above 2,500m elevation) or 0.1-micron filtration", "Health", false),
        ChecklistItem("c5", "High-Altitude Medical Kit", "Include Acetazolamide (Diamox), Ibuprofen, and sterile blister dressings", "Medical", true),
        ChecklistItem("c6", "Physical Topo Backup & Compass", "Always carry an analog backup in case of device water damage or zero battery", "Navigation", false)
    )

    private val _checklist = MutableStateFlow(initialChecklist)
    override val checklist: StateFlow<List<ChecklistItem>> = _checklist.asStateFlow()

    override fun toggleChecklist(id: String) {
        _checklist.update { items ->
            items.map { if (it.id == id) it.copy(isCompleted = !it.isCompleted) else it }
        }
    }

    override fun getEmergencyContacts(regionId: String): List<EmergencyContact> {
        // TODO: Connect to backend API to pull dynamic regional emergency responder directories
        return listOf(
            EmergencyContact(
                title = "National Emergency Number",
                number = "112",
                description = "Standard emergency dispatch (Police, Fire, Ambulance)",
                instructions = "Works on any available carrier network even with no SIM card."
            ),
            EmergencyContact(
                title = "Indo-Tibetan Border Police (ITBP) Search & Rescue",
                number = "+91-11-2436-3940",
                description = "High altitude mountain rescue coordination unit",
                instructions = "Provide exact GPS coordinates (Latitude/Longitude) and elevation."
            ),
            EmergencyContact(
                title = "State Disaster Response Force (SDRF)",
                number = "1070 / 1077",
                description = "Regional natural hazard and landslide emergency response",
                instructions = "Report road blockages, avalanche conditions, and flash flood sightings."
            ),
            EmergencyContact(
                title = "Himalayan Rescue Association (HRA)",
                number = "+977-1-4440292",
                description = "Specialized mountain medicine and aeromedical evacuation",
                instructions = "Coordinate helicopter air ambulance clearance."
            )
        )
    }

    override fun getSafetyTopics(regionId: String): List<SafetyTopic> {
        return listOf(
            SafetyTopic(
                id = "topic_trail",
                title = "Trail & Terrain Safety",
                subtitle = "Mountain precautions and preparedness",
                summary = "Key procedures when navigating unstable scree, river crossings, and high-altitude ridge lines.",
                guidelines = listOf(
                    "Pacing: Maintain a conversation pace. Step rhythmically to conserve oxygen above 3,000 meters.",
                    "River Crossings: Ford glacial streams early in the morning before snowmelt peaks in the afternoon.",
                    "Scree Traversal: Keep knees soft and weight centered. Watch for loose rocks dislodged by trekkers above.",
                    "Weather Changes: Alpine storms develop within 20 minutes. Descend from ridges immediately if barometric pressure drops."
                )
            ),
            SafetyTopic(
                id = "topic_hazards",
                title = "Local Hazards",
                subtitle = "Reviewed information for Himalayas",
                summary = "Wildlife protocols, acute mountain sickness (AMS) warnings, and weather risks.",
                guidelines = listOf(
                    "Acute Mountain Sickness (AMS): Headache, nausea, insomnia. Never ascend with AMS symptoms. Descend at least 500m.",
                    "Wildlife: Himalayan Brown Bear and Snow Leopard. Store all food in airtight odor-proof dry bags away from camp.",
                    "Landslides & Rockfalls: High vulnerability during July-September monsoons. Pass hazard zones briskly without stopping.",
                    "Hypothermia: Dress in moisture-wicking layers. Cotton is dangerous when wet—use merino wool and synthetic shells."
                )
            )
        )
    }

    override fun getEmergencyPhrases(regionId: String): List<UsefulPhrase> {
        return listOf(
            UsefulPhrase("p1", "I need emergency medical help", "मुझे आपातकालीन चिकित्सा सहायता चाहिए", "Mujhe aapaatkaleen chikitsa sahayata chahiye", "Life-threatening injuries", "Emergency"),
            UsefulPhrase("p2", "Where is the nearest doctor or clinic?", "नज़दीकी डॉक्टर या अस्पताल कहाँ है?", "Nazdeeki doctor ya aspataal kahan hai?", "Seeking healthcare facility", "Medical"),
            UsefulPhrase("p3", "Can you help me call mountain rescue?", "क्या आप पर्वतीय बचाव दल को बुलाने में मदद कर सकते हैं?", "Kya aap parvatiya bachaav dal ko bulaane mein madad kar sakte hain?", "Rescue coordination", "Rescue"),
            UsefulPhrase("p4", "Is this water safe to drink?", "क्या यह पानी पीने के लिए सुरक्षित है?", "Kya yeh paani peene ke liye surakshit hai?", "Water safety verification", "Health"),
            UsefulPhrase("p5", "I am lost. Where does this path lead?", "मैं रास्ता भटक गया हूँ। यह रास्ता कहाँ जाता है?", "Main raasta bhatak gaya hoon. Yeh raasta kahan jaata hai?", "Orientation & navigation", "Navigation")
        )
    }
}

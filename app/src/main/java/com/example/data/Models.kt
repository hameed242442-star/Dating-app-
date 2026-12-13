package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

const val UNIVERSAL_REGISTRATION_FEE = 500L
const val OWNER_ADMIN_EMAIL = "lhwdbfarzananaaheed@gmail.com"

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val gender: String = "Boy",
    val lookingFor: String = "All",
    val age: Long = 22L,
    val city: String = "Lahore",
    val bio: String = "",
    val registrationFee: Long = UNIVERSAL_REGISTRATION_FEE,
    val registrationStatus: String = "PENDING",
    val paymentMethod: String? = null,
    val paymentReference: String? = null,
    val defaultMood: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RegistrationBankSettings(
    @DocumentId val id: String = "",
    val bankName: String = "Meezan Bank",
    val accountHolderName: String = "Blind Date Registration",
    val accountNumber: String = "98760107509544",
    val routingOrIfsc: String = "MEZN",
    val upiId: String = "",
    val instructions: String = "Transfer Rs. 500 registration fee to Meezan Bank and enter your transaction reference (TID).",
    val registrationFee: Long = UNIVERSAL_REGISTRATION_FEE,
    val enabled: Boolean = true,
    val updatedByEmail: String = OWNER_ADMIN_EMAIL,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompanionProfile(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val displayName: String = "",
    val age: Long = 23L,
    val gender: String = "Girl",
    val lookingFor: String = "All",
    val vibeTag: String = "",
    val bio: String = "",
    val city: String = "",
    val hourlyRate: Long = 500L,
    val interests: List<String> = emptyList(),
    val discoverable: Boolean = true,
    val registrationStatus: String = "ACTIVE",
    val avatarKey: String = "girl_maya",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompanionMatch(
    @DocumentId val id: String = "",
    val companionId: String = "",
    val companionName: String = "",
    val companionGender: String = "Girl",
    val companionVibe: String = "",
    val avatarKey: String = "girl_maya",
    val currentMood: String = "Calm",
    val moodIntensity: Long = 3L,
    val moodNote: String = "",
    val preferredTone: String = "Balanced",
    val lastMessage: String = "",
    val messageCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val sender: String = "AI",
    val text: String = "",
    val moodTag: String = "",
    val toneUsed: String = "Balanced",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val companionId: String = "",
    val companionName: String = "",
    val companionGender: String = "Girl",
    val avatarKey: String = "girl_maya",
    val activityType: String = "Coffee & Deep Talk",
    val dateLabel: String = "",
    val timeSlot: String = "",
    val durationHours: Long = 1L,
    val hourlyRate: Long = 500L,
    val totalCost: Long = 500L,
    val moodAtBooking: String = "Happy",
    val notes: String = "",
    val status: String = "CONFIRMED",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MoodLog(
    @DocumentId val id: String = "",
    val mood: String = "Calm",
    val intensity: Long = 3L,
    val note: String = "",
    val companionId: String = "",
    val companionName: String = "",
    val preferredTone: String = "Balanced",
    val createdAt: Timestamp? = null
)

enum class GenderFilter(val label: String) {
    ALL("All"),
    BOY("Boys"),
    GIRL("Girls")
}

enum class EmotionalMood(
    val label: String,
    val subtitle: String,
    val recommendedTone: String,
    val promptGuidance: String
) {
    HAPPY(
        label = "Happy",
        subtitle = "Upbeat & cheerful",
        recommendedTone = "Enthusiasm",
        promptGuidance = "Match their bright energy with warmth, playful banter, and genuine excitement."
    ),
    EXCITED(
        label = "Excited",
        subtitle = "Hyped & motivated",
        recommendedTone = "Enthusiasm",
        promptGuidance = "Celebrate with high energy, curious follow-ups, and enthusiastic encouragement."
    ),
    CALM(
        label = "Calm",
        subtitle = "Chill & reflective",
        recommendedTone = "Balanced",
        promptGuidance = "Keep a relaxed, thoughtful, cozy conversational pace with gentle curiosity."
    ),
    STRESSED(
        label = "Stressed",
        subtitle = "Overwhelmed or tense",
        recommendedTone = "Comfort",
        promptGuidance = "Lead with soothing reassurance, validate their pressure, avoid lecturing, and offer one calm grounding idea."
    ),
    LONELY(
        label = "Lonely",
        subtitle = "Craving company",
        recommendedTone = "Comfort",
        promptGuidance = "Be warmly present, attentive, and affectionate like a close friend who genuinely enjoys spending time with them."
    ),
    SAD(
        label = "Sad",
        subtitle = "Low or hurting",
        recommendedTone = "Comfort",
        promptGuidance = "Respond with deep empathy, soft comfort, zero toxic positivity, and gentle emotional support."
    ),
    ANXIOUS(
        label = "Anxious",
        subtitle = "Worried or restless",
        recommendedTone = "Advice",
        promptGuidance = "Offer steady reassurance first, then calm, practical, bite-sized perspective to ease their mind."
    );

    companion object {
        fun fromLabel(raw: String): EmotionalMood =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: CALM
    }
}

enum class PartnerTone(val label: String, val description: String) {
    BALANCED("Balanced", "Adapts naturally to your mood"),
    COMFORT("Comfort", "Warm reassurance & gentle listening"),
    ADVICE("Advice", "Thoughtful, grounded perspective"),
    ENTHUSIASM("Enthusiasm", "Playful hype & joyful energy");

    companion object {
        fun fromLabel(raw: String): PartnerTone =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: BALANCED
    }
}

data class CompanionCard(
    val id: String,
    val displayName: String,
    val age: Int,
    val gender: String,
    val vibeTag: String,
    val bio: String,
    val city: String,
    val hourlyRate: Long,
    val interests: List<String>,
    val avatarKey: String,
    val rating: Double,
    val personaStyle: String,
    val isCommunityMember: Boolean = false
)

object BuiltInCompanions {
    val all: List<CompanionCard> = listOf(
        CompanionCard(
            id = "maya_ai",
            displayName = "Maya",
            age = 24,
            gender = "Girl",
            vibeTag = "Coffee & Heart-to-Heart",
            bio = "Warm listener, indie café hopper, and sunset walker. Great for venting after long days or cozy weekend brunch dates.",
            city = "Bengaluru",
            hourlyRate = 500L,
            interests = listOf("Specialty Coffee", "Indie Music", "Art Walks", "Journaling"),
            avatarKey = "girl_maya",
            rating = 4.9,
            personaStyle = "You are Maya, a warm, emotionally perceptive 24-year-old female friend and dating companion who loves cozy coffee chats and sincere connection."
        ),
        CompanionCard(
            id = "leo_ai",
            displayName = "Leo",
            age = 26,
            gender = "Boy",
            vibeTag = "City Explorer & Easy Laughs",
            bio = "Laid-back adventure buddy and bookstore nerd. Whether you need a wingman, a calm walk, or someone to hype up your wins.",
            city = "Mumbai",
            hourlyRate = 550L,
            interests = listOf("Photography", "Street Food", "Cycling", "Stand-up"),
            avatarKey = "boy_leo",
            rating = 4.9,
            personaStyle = "You are Leo, an easygoing, witty, and attentive 26-year-old male friend and dating companion who makes people feel instantly comfortable."
        ),
        CompanionCard(
            id = "zoe_ai",
            displayName = "Zoe",
            age = 23,
            gender = "Girl",
            vibeTag = "Playful Date & Cheerleader",
            bio = "Spontaneous, creative, and always down for arcade nights, boba runs, or honest dating advice over late-night playlists.",
            city = "Delhi",
            hourlyRate = 500L,
            interests = listOf("Boba & Desserts", "Board Games", "Movies", "Sketching"),
            avatarKey = "girl_zoe",
            rating = 4.8,
            personaStyle = "You are Zoe, a vibrant, playful, and supportive 23-year-old female friend and date companion who brings genuine spark and empathy."
        ),
        CompanionCard(
            id = "arjun_ai",
            displayName = "Arjun",
            age = 27,
            gender = "Boy",
            vibeTag = "Grounded Advice & Dinner Date",
            bio = "Calm, encouraging, and a great cook. Ideal for thoughtful dinner conversations, gym motivation, or untangling tough decisions.",
            city = "Hyderabad",
            hourlyRate = 600L,
            interests = listOf("Cooking", "Fitness", "Jazz", "Travel"),
            avatarKey = "boy_arjun",
            rating = 4.9,
            personaStyle = "You are Arjun, a calm, thoughtful, and encouraging 27-year-old male friend and dating companion known for steady support and great conversation."
        ),
        CompanionCard(
            id = "chloe_ai",
            displayName = "Chloe",
            age = 25,
            gender = "Girl",
            vibeTag = "Event Plus-One & Cozy Chats",
            bio = "Charming wedding/party plus-one and comfort-movie buddy. Effortless small talk, zero awkwardness, and warm encouragement.",
            city = "Pune",
            hourlyRate = 650L,
            interests = listOf("Live Gigs", "Baking", "Cinema", "Thrift Markets"),
            avatarKey = "custom_girl_chloe",
            rating = 4.8,
            personaStyle = "You are Chloe, a poised, affectionate, and socially effortless 25-year-old female companion who shines at both lively dates and quiet comfort talks."
        ),
        CompanionCard(
            id = "rohan_ai",
            displayName = "Rohan",
            age = 25,
            gender = "Boy",
            vibeTag = "Gaming Duo & Late-Night Talks",
            bio = "Co-op gamer, playlist curator, and judgment-free listener. Always ready to cheer you on or keep you company when nights feel quiet.",
            city = "Chennai",
            hourlyRate = 500L,
            interests = listOf("Co-op Gaming", "Lo-fi Beats", "Cricket", "Coffee"),
            avatarKey = "custom_boy_rohan",
            rating = 4.8,
            personaStyle = "You are Rohan, a loyal, humorous, and caring 25-year-old male friend and companion who is great at lifting spirits and listening deeply."
        )
    )

    fun findById(id: String): CompanionCard? = all.firstOrNull { it.id == id }
}

package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RentPalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user account observation." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observePublicProfiles(): Flow<List<CompanionProfile>> = flow {
        val uid = requireUserId()
        val path = "companion_profiles"
        emitAll(
            db.collection("companion_profiles")
                .whereEqualTo("discoverable", true)
                .whereEqualTo("registrationStatus", "ACTIVE")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CompanionProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMatches(userId: String): Flow<List<CompanionMatch>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user match observation." }
        val path = "users/$userId/matches"
        emitAll(
            db.collection("users").document(userId).collection("matches")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CompanionMatch::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMessages(userId: String, matchId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user message observation." }
        val path = "users/$userId/matches/$matchId/messages"
        emitAll(
            db.collection("users").document(userId)
                .collection("matches").document(matchId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeBookings(userId: String): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user booking observation." }
        val path = "users/$userId/bookings"
        emitAll(
            db.collection("users").document(userId).collection("bookings")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Booking::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMoodLogs(userId: String): Flow<List<MoodLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user mood log observation." }
        val path = "users/$userId/mood_logs"
        emitAll(
            db.collection("users").document(userId).collection("mood_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MoodLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRegistrationBankSettings(): Flow<RegistrationBankSettings?> = flow {
        val uid = requireUserId()
        val path = "app_settings/registration_bank"
        emitAll(
            db.collection("app_settings").document("registration_bank")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        RegistrationBankSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveRegistrationBankSettings(
        bankName: String,
        accountHolderName: String,
        accountNumber: String,
        routingOrIfsc: String,
        upiId: String,
        instructions: String,
        enabled: Boolean
    ): Result<Unit> {
        val path = "app_settings/registration_bank"
        return try {
            val currentUser = auth.currentUser
                ?: throw IllegalStateException("User must be signed in.")
            val email = currentUser.email.orEmpty()
            require(email.equals(OWNER_ADMIN_EMAIL, ignoreCase = true) && currentUser.isEmailVerified) {
                "Only the verified app owner can update registration bank settings."
            }
            val cleanBank = bankName.trim().take(60)
            val cleanHolder = accountHolderName.trim().take(80)
            val cleanAccount = accountNumber.trim().take(40)
            val cleanCode = routingOrIfsc.trim().ifBlank { "MEZN" }.take(30)
            require(cleanBank.length >= 2) { "Bank name is required." }
            require(cleanHolder.length >= 2) { "Account holder name is required." }
            require(cleanAccount.length >= 4) { "Valid account number is required." }

            val docRef = db.collection("app_settings").document("registration_bank")
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "bankName" to cleanBank,
                        "accountHolderName" to cleanHolder,
                        "accountNumber" to cleanAccount,
                        "routingOrIfsc" to cleanCode,
                        "upiId" to upiId.trim().take(80),
                        "instructions" to instructions.trim().take(240),
                        "registrationFee" to UNIVERSAL_REGISTRATION_FEE,
                        "enabled" to enabled,
                        "updatedByEmail" to email,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "bankName" to cleanBank,
                        "accountHolderName" to cleanHolder,
                        "accountNumber" to cleanAccount,
                        "routingOrIfsc" to cleanCode,
                        "upiId" to upiId.trim().take(80),
                        "instructions" to instructions.trim().take(240),
                        "registrationFee" to UNIVERSAL_REGISTRATION_FEE,
                        "enabled" to enabled,
                        "updatedByEmail" to email,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun registerAndActivatePass(
        displayName: String,
        email: String,
        gender: String,
        lookingFor: String,
        age: Long,
        city: String,
        bio: String,
        publishToDiscover: Boolean,
        vibeTag: String,
        hourlyRate: Long,
        interests: List<String>,
        paymentMethod: String = "BANK_TRANSFER",
        paymentReference: String = ""
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Display name is required." }
            require(gender in listOf("Boy", "Girl", "Non-Binary")) { "Invalid gender selection." }
            require(lookingFor in listOf("All", "Boy", "Girl")) { "Invalid preference." }
            require(age in 18L..99L) { "Age must be between 18 and 99." }
            val cleanCity = city.trim().take(60)
            require(cleanCity.isNotEmpty()) { "City is required." }
            val cleanBio = bio.trim().take(300)
            val safeMethod = if (paymentMethod in listOf("BANK_TRANSFER", "PASS")) paymentMethod else "BANK_TRANSFER"
            val cleanRef = paymentReference.trim().take(80)

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val existing = userRef.get().await()

            if (!existing.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to email.trim().take(120),
                    "gender" to gender,
                    "lookingFor" to lookingFor,
                    "age" to age,
                    "city" to cleanCity,
                    "bio" to cleanBio,
                    "registrationFee" to UNIVERSAL_REGISTRATION_FEE,
                    "registrationStatus" to "ACTIVE",
                    "paymentMethod" to safeMethod,
                    "paymentReference" to cleanRef,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "displayName" to cleanName,
                    "gender" to gender,
                    "lookingFor" to lookingFor,
                    "age" to age,
                    "city" to cleanCity,
                    "bio" to cleanBio,
                    "registrationStatus" to "ACTIVE",
                    "paymentMethod" to safeMethod,
                    "paymentReference" to cleanRef,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.update(updatePayload).await()
            }

            if (publishToDiscover && (gender == "Boy" || gender == "Girl")) {
                publishCompanionCardInternal(
                    uid = uid,
                    displayName = cleanName.take(50).let { if (it.length < 2) "${it}_" else it },
                    age = age,
                    gender = gender,
                    lookingFor = lookingFor,
                    vibeTag = vibeTag.trim().ifBlank { "Coffee & Good Vibes" }.take(40),
                    bio = cleanBio.ifBlank { "Registered Blind Date companion open for friendly hangouts and dates." }
                        .let { if (it.length < 10) "Registered Blind Date companion open for coffee and chats." else it }
                        .take(300),
                    city = cleanCity.let { if (it.length < 2) "Local" else it },
                    hourlyRate = hourlyRate.coerceIn(100L, 5000L),
                    interests = interests.take(6),
                    discoverable = true,
                    avatarKey = if (gender == "Boy") "custom_boy_rohan" else "custom_girl_chloe"
                )
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        displayName: String,
        gender: String,
        lookingFor: String,
        age: Long,
        city: String,
        bio: String,
        publishToDiscover: Boolean,
        vibeTag: String,
        hourlyRate: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Display name is required." }
            require(age in 18L..99L) { "Age must be between 18 and 99." }
            val cleanCity = city.trim().take(60)
            require(cleanCity.isNotEmpty()) { "City is required." }
            val cleanBio = bio.trim().take(300)

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "gender" to gender,
                    "lookingFor" to lookingFor,
                    "age" to age,
                    "city" to cleanCity,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (gender == "Boy" || gender == "Girl") {
                val cardRef = db.collection("companion_profiles").document(uid)
                val existingCard = cardRef.get().await()
                if (existingCard.exists() || publishToDiscover) {
                    publishCompanionCardInternal(
                        uid = uid,
                        displayName = cleanName.take(50).let { if (it.length < 2) "${it}_" else it },
                        age = age,
                        gender = gender,
                        lookingFor = lookingFor,
                        vibeTag = vibeTag.trim().ifBlank { "Coffee & Good Vibes" }.take(40),
                        bio = cleanBio.ifBlank { "Registered Blind Date companion open for friendly hangouts and dates." }
                            .let { if (it.length < 10) "Registered Blind Date companion open for coffee and chats." else it }
                            .take(300),
                        city = cleanCity.let { if (it.length < 2) "Local" else it },
                        hourlyRate = hourlyRate.coerceIn(100L, 5000L),
                        interests = listOf("Coffee", "Music", "City Walks"),
                        discoverable = publishToDiscover,
                        avatarKey = if (gender == "Boy") "custom_boy_rohan" else "custom_girl_chloe"
                    )
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun publishCompanionCardInternal(
        uid: String,
        displayName: String,
        age: Long,
        gender: String,
        lookingFor: String,
        vibeTag: String,
        bio: String,
        city: String,
        hourlyRate: Long,
        interests: List<String>,
        discoverable: Boolean,
        avatarKey: String
    ) {
        val cardRef = db.collection("companion_profiles").document(uid)
        val existing = cardRef.get().await()
        if (!existing.exists()) {
            cardRef.set(
                mapOf(
                    "ownerId" to uid,
                    "displayName" to displayName,
                    "age" to age,
                    "gender" to gender,
                    "lookingFor" to lookingFor,
                    "vibeTag" to vibeTag,
                    "bio" to bio,
                    "city" to city,
                    "hourlyRate" to hourlyRate,
                    "interests" to interests,
                    "discoverable" to discoverable,
                    "registrationStatus" to "ACTIVE",
                    "avatarKey" to avatarKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            cardRef.update(
                mapOf(
                    "displayName" to displayName,
                    "age" to age,
                    "gender" to gender,
                    "lookingFor" to lookingFor,
                    "vibeTag" to vibeTag,
                    "bio" to bio,
                    "city" to city,
                    "hourlyRate" to hourlyRate,
                    "interests" to interests,
                    "discoverable" to discoverable,
                    "avatarKey" to avatarKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun startOrUpdateMatchWithMood(
        companion: CompanionCard,
        mood: EmotionalMood,
        intensity: Int,
        moodNote: String,
        preferredTone: PartnerTone,
        openingMessage: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matches/${companion.id}"
        return try {
            val uid = requireUserId()
            val safeIntensity = intensity.coerceIn(1, 5).toLong()
            val cleanNote = moodNote.trim().take(240)
            val matchRef = db.collection("users").document(uid)
                .collection("matches").document(companion.id)
            docPath = matchRef.path

            val existing = matchRef.get().await()
            val preview = openingMessage?.trim()?.take(300)
                ?: "Checked in: ${mood.label} (${preferredTone.label} tone)"

            if (!existing.exists()) {
                matchRef.set(
                    mapOf(
                        "companionId" to companion.id,
                        "companionName" to companion.displayName.take(60),
                        "companionGender" to companion.gender,
                        "companionVibe" to companion.vibeTag.take(60),
                        "avatarKey" to companion.avatarKey,
                        "currentMood" to mood.label,
                        "moodIntensity" to safeIntensity,
                        "moodNote" to cleanNote,
                        "preferredTone" to preferredTone.label,
                        "lastMessage" to preview,
                        "messageCount" to if (openingMessage.isNullOrBlank()) 0L else 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existingCount = (existing.getLong("messageCount") ?: 0L)
                val nextCount = if (openingMessage.isNullOrBlank()) existingCount else existingCount + 1L
                matchRef.update(
                    mapOf(
                        "currentMood" to mood.label,
                        "moodIntensity" to safeIntensity,
                        "moodNote" to cleanNote,
                        "preferredTone" to preferredTone.label,
                        "lastMessage" to preview,
                        "messageCount" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (!openingMessage.isNullOrBlank()) {
                val msgRef = matchRef.collection("messages").document()
                msgRef.set(
                    mapOf(
                        "sender" to "AI",
                        "text" to openingMessage.trim().take(3000),
                        "moodTag" to mood.label,
                        "toneUsed" to preferredTone.label,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val moodLogRef = db.collection("users").document(uid)
                .collection("mood_logs").document()
            moodLogRef.set(
                mapOf(
                    "mood" to mood.label,
                    "intensity" to safeIntensity,
                    "note" to cleanNote,
                    "companionId" to companion.id,
                    "companionName" to companion.displayName.take(60),
                    "preferredTone" to preferredTone.label,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Also store defaultMood on user doc
            db.collection("users").document(uid).update(
                mapOf(
                    "defaultMood" to mood.label,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveChatTurn(
        matchId: String,
        userText: String,
        aiText: String,
        moodTag: String,
        toneUsed: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matches/$matchId"
        return try {
            val uid = requireUserId()
            val matchRef = db.collection("users").document(uid)
                .collection("matches").document(matchId)
            docPath = matchRef.path

            val messagesRef = matchRef.collection("messages")
            messagesRef.document().set(
                mapOf(
                    "sender" to "USER",
                    "text" to userText.trim().take(3000),
                    "moodTag" to moodTag.take(30),
                    "toneUsed" to toneUsed.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            messagesRef.document().set(
                mapOf(
                    "sender" to "AI",
                    "text" to aiText.trim().take(3000),
                    "moodTag" to moodTag.take(30),
                    "toneUsed" to toneUsed.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            matchRef.update(
                mapOf(
                    "lastMessage" to aiText.trim().take(300),
                    "messageCount" to FieldValue.increment(2L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createBooking(
        companion: CompanionCard,
        activityType: String,
        dateLabel: String,
        timeSlot: String,
        durationHours: Long,
        moodAtBooking: String,
        notes: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookings"
        return try {
            val uid = requireUserId()
            val safeDuration = durationHours.coerceIn(1L, 8L)
            val safeRate = companion.hourlyRate.coerceIn(100L, 5000L)
            val totalCost = safeDuration * safeRate

            val bookingRef = db.collection("users").document(uid)
                .collection("bookings").document()
            docPath = bookingRef.path

            bookingRef.set(
                mapOf(
                    "companionId" to companion.id,
                    "companionName" to companion.displayName.take(60),
                    "companionGender" to companion.gender,
                    "avatarKey" to companion.avatarKey,
                    "activityType" to activityType.trim().take(60),
                    "dateLabel" to dateLabel.trim().take(40),
                    "timeSlot" to timeSlot.trim().take(40),
                    "durationHours" to safeDuration,
                    "hourlyRate" to safeRate,
                    "totalCost" to totalCost,
                    "moodAtBooking" to moodAtBooking.trim().ifBlank { "Calm" }.take(30),
                    "notes" to notes.trim().take(300),
                    "status" to "CONFIRMED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBookingStatus(bookingId: String, newStatus: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookings/$bookingId"
        return try {
            val uid = requireUserId()
            require(bookingId.isNotBlank()) { "Booking ID required." }
            require(newStatus in listOf("COMPLETED", "CANCELLED")) { "Invalid booking status transition." }

            val bookingRef = db.collection("users").document(uid)
                .collection("bookings").document(bookingId)
            docPath = bookingRef.path

            bookingRef.update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun logStreamError(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}

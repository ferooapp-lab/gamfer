package com.example.data

import android.content.Context
import com.example.data.local.BucketItemEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CountdownEventEntity
import com.example.data.local.CoupleMemoryEntity
import com.example.data.local.CoupleQuestionEntity
import com.example.data.local.CoupleSpaceEntity
import com.example.data.local.GamferDao
import com.example.data.local.GamferDatabase
import com.example.data.local.LocationLogEntity
import com.example.data.local.LoveJarNoteEntity
import com.example.data.local.LoveNoteEntity
import com.example.data.local.SpinHistoryEntity
import com.example.data.local.StepLogEntity
import com.example.data.local.StepMinuteLogEntity
import com.example.data.local.WheelSliceEntity
import com.example.data.local.decodePhotoPaths
import com.example.data.local.encodePhotoPaths
import com.example.data.local.toDomain
import com.example.location.CapturedLocation
import com.example.steps.StepDeltaUpdate
import com.example.widget.LoveCounterWidgetProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

class GamferRepository(
    private val dao: GamferDao,
    private val appContext: Context? = null
) {
    constructor(context: Context) : this(
        dao = GamferDatabase.getInstance(context).gamferDao(),
        appContext = context.applicationContext
    )

    private fun newId(): String = UUID.randomUUID().toString()

    private fun createPasswordPair(rawPassword: String): Pair<String, String> {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPin(rawPassword, salt)
        return hash to salt
    }

    suspend fun ensureSeeded() {
        val existing = dao.getCoupleOnce()
        val now = System.currentTimeMillis()
        if (existing == null) {
            val (ownerHash, ownerSalt) = createPasswordPair(DEFAULT_OWNER_PASSWORD)
            val (partnerHash, partnerSalt) = createPasswordPair(DEFAULT_PARTNER_PASSWORD)
            dao.upsertCouple(
                CoupleSpaceEntity(
                    id = "gamfer_couple",
                    coupleName = "Gamfer Aşkımız",
                    ownerName = "Ferhat",
                    partnerName = "Gamze",
                    startDateMillis = now - 86_400_000L * 120,
                    activeRole = "OWNER",
                    ownerMood = "Aşık 😍",
                    ownerStatus = "Seni çok seviyorum",
                    partnerMood = "Mutlu 😊",
                    partnerStatus = "Hep aklımdasın",
                    pulseCount = 1L,
                    lastPulseByName = "Ferhat",
                    adminPin = "1402",
                    lastTouchEmoji = "💓",
                    lastTouchLabel = "Seni Özledim",
                    lastTouchAtMillis = now,
                    spicyWheelPinLocked = false,
                    v2Seeded = true,
                    appLockEnabled = false,
                    appLockPinHash = "",
                    appLockSalt = "",
                    ownerPasswordHash = ownerHash,
                    ownerPasswordSalt = ownerSalt,
                    partnerPasswordHash = partnerHash,
                    partnerPasswordSalt = partnerSalt,
                    loggedInRole = ""
                )
            )
            seedDefaultContent()
            seedV2Content()
            seedChatWelcome()
        } else {
            var updated = existing
            var changed = false
            if (!updated.v2Seeded) {
                seedV2Content()
                updated = updated.copy(v2Seeded = true)
                changed = true
            }
            if (updated.ownerName == "Ben" && updated.partnerName == "Sevgilim") {
                updated = updated.copy(ownerName = "Ferhat", partnerName = "Gamze")
                changed = true
            }
            if (updated.ownerPasswordHash.isBlank() || updated.ownerPasswordSalt.isBlank()) {
                val (ownerHash, ownerSalt) = createPasswordPair(DEFAULT_OWNER_PASSWORD)
                updated = updated.copy(ownerPasswordHash = ownerHash, ownerPasswordSalt = ownerSalt)
                changed = true
            }
            if (updated.partnerPasswordHash.isBlank() || updated.partnerPasswordSalt.isBlank()) {
                val (partnerHash, partnerSalt) = createPasswordPair(DEFAULT_PARTNER_PASSWORD)
                updated = updated.copy(partnerPasswordHash = partnerHash, partnerPasswordSalt = partnerSalt)
                changed = true
            }
            if (changed) {
                dao.upsertCouple(updated)
            }
        }
    }

    suspend fun seedDefaultContent() {
        val now = System.currentTimeMillis()
        val defaultSlices = listOf(
            Triple("Pizza & Film", "Ne Yiyelim?", "#E11D48") to "🍕",
            Triple("Evde Makarna", "Ne Yiyelim?", "#F59E0B") to "🍝",
            Triple("Sushi / Uzakdoğu", "Ne Yiyelim?", "#7C3AED") to "🍣",
            Triple("Sahilde Kahve & Tatlı", "Ne Yiyelim?", "#0EA5E9") to "☕",
            Triple("Romantik Akşam Yürüyüşü", "Ne Yapalım?", "#EC4899") to "🌙",
            Triple("Birlikte Fotoğraf Çekimi", "Ne Yapalım?", "#10B981") to "📸",
            Triple("10 Dk Omuz Masajı", "Ödül & Ceza", "#F97316") to "💆",
            Triple("Sürpriz Tatlı Ismarla", "Ödül & Ceza", "#8B5CF6") to "🍰"
        ).mapIndexed { index, (triple, emoji) ->
            WheelSliceEntity(
                id = newId(),
                title = triple.first,
                category = triple.second,
                colorHex = triple.third,
                emoji = emoji,
                weight = 1L,
                wheelMode = WHEEL_MODE_CLASSIC,
                createdAtMillis = now + index
            )
        }
        dao.insertWheelSlices(defaultSlices)

        dao.upsertNote(
            LoveNoteEntity(
                id = newId(),
                authorName = "Gamfer",
                title = "Gamfer'e Hoş Geldiniz 💕",
                content = "Aşk sayacınızı takip edebilir, anılarınızı fotoğraflarla biriktirebilir, sohbet edebilir, ortak ve +18 tutku çarklarını çevirebilirsiniz.",
                colorTag = "rose",
                pinned = true,
                heartCount = 1L,
                createdAtMillis = now
            )
        )

        dao.insertBucketItems(
            listOf(
                "Birlikte gün batımı izlemek" to "Romantik",
                "Sürpriz hafta sonu kaçamağı" to "Gezi"
            ).mapIndexed { idx, (t, cat) ->
                BucketItemEntity(
                    id = newId(),
                    title = t,
                    category = cat,
                    completed = false,
                    completedByName = "",
                    createdAtMillis = now + idx
                )
            }
        )

        dao.upsertCountdown(
            CountdownEventEntity(
                id = newId(),
                title = "Yıl Dönümümüz",
                targetDateMillis = now + 86_400_000L * 245,
                emoji = "💍",
                createdAtMillis = now
            )
        )
    }

    suspend fun seedV2Content() {
        val now = System.currentTimeMillis()
        val spicySlices = listOf(
            Triple("5 Dk Tutkulu Ön Sevişme", "Ön Sevişme", "#9F1239") to "🔥",
            Triple("Gözler Bağlı Keşif", "Fantezi & Rol", "#6D28D9") to "🖤",
            Triple("Buz & Sıcak Dudak Oyunu", "Ön Sevişme", "#BE123C") to "🧊",
            Triple("Kontrol Partnerde (10 Dk)", "Cesur Görev", "#B45309") to "⛓️",
            Triple("Yeni Pozisyon Deneyin", "Pozisyon", "#DC2626") to "🌶️",
            Triple("Yavaş & Derin Tempo", "Pozisyon", "#881337") to "💋",
            Triple("Tüm Vücut Yağlı Masaj", "Ön Sevişme", "#9D174D") to "✨",
            Triple("Fantezi Rol Yapma", "Fantezi & Rol", "#7E22CE") to "🎭",
            Triple("Kulağa Gizli Arzunu Fısılda", "Cesur Görev", "#A21CAF") to "😈",
            Triple("Duşta Sıcak Buluşma", "Pozisyon", "#E11D48") to "🚿"
        ).mapIndexed { index, (triple, emoji) ->
            WheelSliceEntity(
                id = newId(),
                title = triple.first,
                category = triple.second,
                colorHex = triple.third,
                emoji = emoji,
                weight = 1L,
                wheelMode = WHEEL_MODE_SPICY_18,
                createdAtMillis = now + 100 + index
            )
        }
        dao.insertWheelSlices(spicySlices)

        val defaultQuestions = listOf(
            "İlk buluşmamızda benimle ilgili aklından ilk geçen şey neydi?",
            "Birlikte geçirdiğimiz en unutulmaz akşam hangisiydi?",
            "Bende seni en çok etkileyen ve başını döndüren detay nedir?",
            "Bu hafta sonu baş başa kaçabilsek nereye gitmemizi isterdin?",
            "İkimizin arasındaki en özel ritüel veya gizli şaka nedir?",
            "Yatak odasında benimle denemek istediğin yeni bir hayal var mı?",
            "Bana hiç söylemeye çekindiğin en tatlı itirafın nedir?",
            "10 yıl sonra bizi nerede ve nasıl bir akşamda hayal ediyorsun?"
        ).mapIndexed { index, q ->
            CoupleQuestionEntity(
                id = newId(),
                question = q,
                ownerAnswer = "",
                partnerAnswer = "",
                createdAtMillis = now + index
            )
        }
        dao.insertQuestions(defaultQuestions)

        val defaultJarNotes = listOf(
            Triple("Senin yanında zaman hep güzel akıyor, iyi ki varsın.", "İltifat", "Ben"),
            Triple("Bu akşam telefonları bırakıp sadece birbirimize odaklanalım.", "Sürpriz", "Sevgilim"),
            Triple("Kokun hâlâ aklımda, ilk fırsatta boynundan öpeceğim.", "Tutku", "Ben"),
            Triple("Gülüşün benim en sevdiğim manzara.", "İltifat", "Sevgilim"),
            Triple("Bu hafta sana kendi ellerimle sürpriz bir akşam yemeği borcum var.", "Sürpriz", "Ben"),
            Triple("Seninle her dokunuş ilk günkü gibi heyecanlı.", "Tutku", "Sevgilim")
        ).mapIndexed { index, (msg, cat, author) ->
            LoveJarNoteEntity(
                id = newId(),
                authorName = author,
                message = msg,
                category = cat,
                openedCount = 0L,
                createdAtMillis = now + index
            )
        }
        dao.insertJarNotes(defaultJarNotes)
    }

    private suspend fun seedChatWelcome() {
        val now = System.currentTimeMillis()
        dao.insertChatMessages(
            listOf(
                ChatMessageEntity(
                    id = newId(),
                    senderRole = "PARTNER",
                    senderName = "Gamze",
                    text = "Gamfer'de artık sadece ikimize özel sohbet alanımız var 💕",
                    photoPath = "",
                    liked = true,
                    createdAtMillis = now - 60_000L
                ),
                ChatMessageEntity(
                    id = newId(),
                    senderRole = "OWNER",
                    senderName = "Ferhat",
                    text = "Seni çok seviyorum, günün nasıl geçiyor? ✨",
                    photoPath = "",
                    liked = true,
                    createdAtMillis = now
                )
            )
        )
    }

    fun observeBundle(): Flow<CoupleBundle> {
        val part1 = combine(
            dao.observeCouple().map { it?.toDomain() },
            dao.observeWheelSlices().map { list -> list.map { it.toDomain() } },
            dao.observeSpinHistory().map { list -> list.map { it.toDomain() } },
            dao.observeNotes().map { list -> list.map { it.toDomain() } },
            dao.observeMemories().map { list -> list.map { it.toDomain() } }
        ) { couple, slices, spins, notes, memories ->
            Part1(couple, slices, spins, notes, memories)
        }
        val part2 = combine(
            dao.observeBucketItems().map { list -> list.map { it.toDomain() } },
            dao.observeCountdowns().map { list -> list.map { it.toDomain() } },
            dao.observeQuestions().map { list -> list.map { it.toDomain() } },
            dao.observeJarNotes().map { list -> list.map { it.toDomain() } }
        ) { bucket, countdowns, questions, jarNotes ->
            Part2(bucket, countdowns, questions, jarNotes)
        }
        val part3 = combine(
            dao.observeChatMessages().map { list -> list.map { it.toDomain() } },
            dao.observeLocationLogs().map { list -> list.map { it.toDomain() } },
            dao.observeStepLogs().map { list -> list.map { it.toDomain() } },
            dao.observeStepMinuteLogs().map { list -> list.map { it.toDomain() } }
        ) { chatMessages, locationLogs, stepLogs, stepMinuteLogs ->
            Part3(chatMessages, locationLogs, stepLogs, stepMinuteLogs)
        }
        return combine(part1, part2, part3) { p1, p2, p3 ->
            CoupleBundle(
                couple = p1.couple,
                wheelSlices = p1.slices,
                spinHistory = p1.spins,
                notes = p1.notes,
                memories = p1.memories,
                bucketItems = p2.bucket,
                countdowns = p2.countdowns,
                questions = p2.questions,
                jarNotes = p2.jarNotes,
                chatMessages = p3.chatMessages,
                locationLogs = p3.locationLogs,
                stepLogs = p3.stepLogs,
                stepMinuteLogs = p3.stepMinuteLogs
            )
        }
    }

    private data class Part1(
        val couple: CoupleSpace?,
        val slices: List<WheelSlice>,
        val spins: List<SpinHistoryEntry>,
        val notes: List<LoveNote>,
        val memories: List<CoupleMemory>
    )

    private data class Part2(
        val bucket: List<BucketItem>,
        val countdowns: List<CountdownEvent>,
        val questions: List<CoupleQuestion>,
        val jarNotes: List<LoveJarNote>
    )

    private data class Part3(
        val chatMessages: List<ChatMessage>,
        val locationLogs: List<LocationLog>,
        val stepLogs: List<StepLog>,
        val stepMinuteLogs: List<StepMinuteLog>
    )

    // --- User Accounts, Login & Auto-Login ---
    fun authenticateUser(couple: CoupleSpace, username: String, password: String): String? {
        val tr = java.util.Locale("tr", "TR")
        val normalized = username.trim().lowercase(tr)
        val ownerNorm = couple.ownerName.trim().lowercase(tr)
        val partnerNorm = couple.partnerName.trim().lowercase(tr)
        val targetRole = when {
            normalized == ownerNorm || normalized == "ferhat" -> "OWNER"
            normalized == partnerNorm || normalized == "gamze" -> "PARTNER"
            else -> return null
        }
        return if (verifyUserPassword(couple, targetRole, password)) targetRole else null
    }

    fun verifyUserPassword(couple: CoupleSpace, role: String, password: String): Boolean {
        return if (role == "OWNER") {
            SecurityUtils.verifyPin(password.trim(), couple.ownerPasswordSalt, couple.ownerPasswordHash)
        } else {
            SecurityUtils.verifyPin(password.trim(), couple.partnerPasswordSalt, couple.partnerPasswordHash)
        }
    }

    suspend fun loginAsRole(couple: CoupleSpace, role: String, rememberMe: Boolean) {
        saveCouple(
            couple.copy(
                activeRole = role,
                loggedInRole = if (rememberMe) role else ""
            )
        )
    }

    suspend fun logout(couple: CoupleSpace) {
        saveCouple(couple.copy(loggedInRole = ""))
    }

    suspend fun updateUserPassword(couple: CoupleSpace, role: String, newPassword: String) {
        val (hash, salt) = createPasswordPair(newPassword.trim())
        val updated = if (role == "OWNER") {
            couple.copy(ownerPasswordHash = hash, ownerPasswordSalt = salt)
        } else {
            couple.copy(partnerPasswordHash = hash, partnerPasswordSalt = salt)
        }
        saveCouple(updated)
    }

    suspend fun setAppLockPin(couple: CoupleSpace, pin: String) {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPin(pin, salt)
        saveCouple(
            couple.copy(
                appLockEnabled = true,
                appLockPinHash = hash,
                appLockSalt = salt
            )
        )
    }

    suspend fun disableAppLock(couple: CoupleSpace) {
        saveCouple(
            couple.copy(
                appLockEnabled = false,
                appLockPinHash = "",
                appLockSalt = ""
            )
        )
    }

    fun verifyAppLockPin(couple: CoupleSpace, pin: String): Boolean {
        if (!couple.appLockEnabled) return true
        return SecurityUtils.verifyPin(pin, couple.appLockSalt, couple.appLockPinHash)
    }

    suspend fun updateMyMoodAndStatus(couple: CoupleSpace, mood: String, status: String) {
        val updated = if (couple.activeRole == "OWNER") {
            couple.copy(ownerMood = mood.trim().take(40), ownerStatus = status.trim().take(120))
        } else {
            couple.copy(partnerMood = mood.trim().take(40), partnerStatus = status.trim().take(120))
        }
        saveCouple(updated)
    }

    suspend fun sendLovePulse(couple: CoupleSpace) {
        sendLoveTouch(couple, emoji = "💓", label = "Seni Özledim")
    }

    suspend fun sendLoveTouch(couple: CoupleSpace, emoji: String, label: String) {
        val sender = if (couple.activeRole == "OWNER") couple.ownerName else couple.partnerName
        saveCouple(
            couple.copy(
                pulseCount = couple.pulseCount + 1L,
                lastPulseByName = sender.take(40),
                lastTouchEmoji = emoji.take(12),
                lastTouchLabel = label.trim().take(40),
                lastTouchAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun setSpicyWheelPinLocked(couple: CoupleSpace, locked: Boolean) {
        saveCouple(couple.copy(spicyWheelPinLocked = locked))
    }

    suspend fun updateStartDateMillis(couple: CoupleSpace, startDateMillis: Long) {
        saveCouple(couple.copy(startDateMillis = startDateMillis))
    }

    suspend fun adminUpdateCoupleSettings(
        couple: CoupleSpace,
        coupleName: String,
        ownerName: String,
        partnerName: String,
        startDateMillis: Long,
        adminPin: String
    ) {
        saveCouple(
            couple.copy(
                coupleName = coupleName.trim().take(60),
                ownerName = ownerName.trim().take(40),
                partnerName = partnerName.trim().take(40),
                startDateMillis = startDateMillis,
                adminPin = adminPin.trim().take(12)
            )
        )
    }

    suspend fun adminResetPulseCounter(couple: CoupleSpace) {
        saveCouple(
            couple.copy(
                pulseCount = 0L,
                lastPulseByName = "",
                lastTouchEmoji = "💓",
                lastTouchLabel = "",
                lastTouchAtMillis = 0L
            )
        )
    }

    private suspend fun saveCouple(c: CoupleSpace) {
        dao.upsertCouple(
            CoupleSpaceEntity(
                id = c.id,
                coupleName = c.coupleName,
                ownerName = c.ownerName,
                partnerName = c.partnerName,
                startDateMillis = c.startDateMillis,
                activeRole = c.activeRole,
                ownerMood = c.ownerMood,
                ownerStatus = c.ownerStatus,
                partnerMood = c.partnerMood,
                partnerStatus = c.partnerStatus,
                pulseCount = c.pulseCount,
                lastPulseByName = c.lastPulseByName,
                adminPin = c.adminPin,
                lastTouchEmoji = c.lastTouchEmoji,
                lastTouchLabel = c.lastTouchLabel,
                lastTouchAtMillis = c.lastTouchAtMillis,
                spicyWheelPinLocked = c.spicyWheelPinLocked,
                v2Seeded = c.v2Seeded,
                appLockEnabled = c.appLockEnabled,
                appLockPinHash = c.appLockPinHash,
                appLockSalt = c.appLockSalt,
                ownerPasswordHash = c.ownerPasswordHash,
                ownerPasswordSalt = c.ownerPasswordSalt,
                partnerPasswordHash = c.partnerPasswordHash,
                partnerPasswordSalt = c.partnerPasswordSalt,
                loggedInRole = c.loggedInRole
            )
        )
        appContext?.let { LoveCounterWidgetProvider.refreshAllWidgets(it) }
    }

    // --- Wheel ---
    suspend fun addWheelSlice(
        title: String,
        category: String,
        colorHex: String,
        emoji: String,
        wheelMode: String = WHEEL_MODE_CLASSIC
    ) {
        dao.upsertWheelSlice(
            WheelSliceEntity(
                id = newId(),
                title = title.trim().take(50),
                category = category.trim().take(30).ifEmpty { "Özel" },
                colorHex = colorHex.take(9),
                emoji = emoji.take(12),
                weight = 1L,
                wheelMode = wheelMode,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateWheelSlice(slice: WheelSlice, title: String, category: String, colorHex: String, emoji: String) {
        dao.upsertWheelSlice(
            WheelSliceEntity(
                id = slice.id,
                title = title.trim().take(50),
                category = category.trim().take(30).ifEmpty { "Özel" },
                colorHex = colorHex.take(9),
                emoji = emoji.take(12),
                weight = slice.weight,
                wheelMode = slice.wheelMode,
                createdAtMillis = slice.createdAtMillis
            )
        )
    }

    suspend fun deleteWheelSlice(sliceId: String) = dao.deleteWheelSlice(sliceId)

    suspend fun recordSpinResult(
        spunByName: String,
        category: String,
        resultTitle: String,
        resultEmoji: String,
        wheelMode: String = WHEEL_MODE_CLASSIC
    ) {
        dao.insertSpinHistory(
            SpinHistoryEntity(
                id = newId(),
                spunByName = spunByName.trim().take(40).ifEmpty { "Ben" },
                category = category.trim().take(30).ifEmpty { "Tümü" },
                resultTitle = resultTitle.trim().take(50),
                resultEmoji = resultEmoji.take(12),
                wheelMode = wheelMode,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSpinHistory(spinId: String) = dao.deleteSpinHistory(spinId)

    // --- Notes ---
    suspend fun addNote(authorName: String, title: String, content: String, colorTag: String) {
        dao.upsertNote(
            LoveNoteEntity(
                id = newId(),
                authorName = authorName.trim().take(40),
                title = title.trim().take(80),
                content = content.trim().take(1000),
                colorTag = colorTag.take(20),
                pinned = false,
                heartCount = 0L,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateNote(note: LoveNote, title: String, content: String, colorTag: String, pinned: Boolean) {
        dao.upsertNote(
            LoveNoteEntity(
                id = note.id,
                authorName = note.authorName,
                title = title.trim().take(80),
                content = content.trim().take(1000),
                colorTag = colorTag.take(20),
                pinned = pinned,
                heartCount = note.heartCount,
                createdAtMillis = note.createdAtMillis
            )
        )
    }

    suspend fun heartNote(noteId: String) = dao.incrementNoteHeart(noteId)
    suspend fun togglePinNote(noteId: String, pinned: Boolean) = dao.setNotePinned(noteId, pinned)
    suspend fun deleteNote(noteId: String) = dao.deleteNote(noteId)

    // --- Memories ---
    suspend fun addMemory(
        authorName: String,
        title: String,
        story: String,
        location: String,
        dateMillis: Long,
        moodTag: String,
        photoPaths: List<String> = emptyList()
    ) {
        dao.upsertMemory(
            CoupleMemoryEntity(
                id = newId(),
                authorName = authorName.trim().take(40),
                title = title.trim().take(80),
                story = story.trim().take(1500),
                location = location.trim().take(80),
                memoryDateMillis = dateMillis,
                moodTag = moodTag.trim().take(30).ifEmpty { "Romantik" },
                favorite = false,
                photoPathsRaw = encodePhotoPaths(photoPaths),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateMemory(
        memory: CoupleMemory,
        title: String,
        story: String,
        location: String,
        dateMillis: Long,
        moodTag: String,
        favorite: Boolean,
        photoPaths: List<String> = memory.photoPaths
    ) {
        dao.upsertMemory(
            CoupleMemoryEntity(
                id = memory.id,
                authorName = memory.authorName,
                title = title.trim().take(80),
                story = story.trim().take(1500),
                location = location.trim().take(80),
                memoryDateMillis = dateMillis,
                moodTag = moodTag.trim().take(30).ifEmpty { "Romantik" },
                favorite = favorite,
                photoPathsRaw = encodePhotoPaths(photoPaths),
                createdAtMillis = memory.createdAtMillis
            )
        )
    }

    suspend fun toggleMemoryFavorite(memoryId: String, favorite: Boolean) = dao.setMemoryFavorite(memoryId, favorite)

    suspend fun deleteMemory(memoryId: String) {
        val existing = dao.getMemoryOnce(memoryId)
        existing?.let {
            MediaStorageHelper.deleteMediaFiles(decodePhotoPaths(it.photoPathsRaw))
        }
        dao.deleteMemory(memoryId)
    }

    // --- Bucket List ---
    suspend fun addBucketItem(title: String, category: String) {
        dao.upsertBucketItem(
            BucketItemEntity(
                id = newId(),
                title = title.trim().take(100),
                category = category.trim().take(30).ifEmpty { "Gezi" },
                completed = false,
                completedByName = "",
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleBucketItem(item: BucketItem, completedByName: String) {
        val next = !item.completed
        dao.setBucketItemCompleted(item.id, next, if (next) completedByName.take(40) else "")
    }

    suspend fun updateBucketItem(item: BucketItem, title: String, category: String, completed: Boolean, completedByName: String) {
        dao.upsertBucketItem(
            BucketItemEntity(
                id = item.id,
                title = title.trim().take(100),
                category = category.trim().take(30).ifEmpty { "Gezi" },
                completed = completed,
                completedByName = if (completed) completedByName.take(40) else "",
                createdAtMillis = item.createdAtMillis
            )
        )
    }

    suspend fun deleteBucketItem(itemId: String) = dao.deleteBucketItem(itemId)

    // --- Countdowns ---
    suspend fun addCountdown(title: String, targetDateMillis: Long, emoji: String) {
        dao.upsertCountdown(
            CountdownEventEntity(
                id = newId(),
                title = title.trim().take(60),
                targetDateMillis = targetDateMillis,
                emoji = emoji.take(12),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateCountdown(event: CountdownEvent, title: String, targetDateMillis: Long, emoji: String) {
        dao.upsertCountdown(
            CountdownEventEntity(
                id = event.id,
                title = title.trim().take(60),
                targetDateMillis = targetDateMillis,
                emoji = emoji.take(12),
                createdAtMillis = event.createdAtMillis
            )
        )
    }

    suspend fun deleteCountdown(countdownId: String) = dao.deleteCountdown(countdownId)

    // --- Couple Questions ---
    suspend fun addCoupleQuestion(questionText: String) {
        dao.upsertQuestion(
            CoupleQuestionEntity(
                id = newId(),
                question = questionText.trim().take(200),
                ownerAnswer = "",
                partnerAnswer = "",
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun answerCoupleQuestion(couple: CoupleSpace, question: CoupleQuestion, answerText: String) {
        val clean = answerText.trim().take(400)
        val updated = if (couple.activeRole == "OWNER") {
            CoupleQuestionEntity(
                id = question.id,
                question = question.question,
                ownerAnswer = clean,
                partnerAnswer = question.partnerAnswer,
                createdAtMillis = question.createdAtMillis
            )
        } else {
            CoupleQuestionEntity(
                id = question.id,
                question = question.question,
                ownerAnswer = question.ownerAnswer,
                partnerAnswer = clean,
                createdAtMillis = question.createdAtMillis
            )
        }
        dao.upsertQuestion(updated)
    }

    suspend fun updateCoupleQuestion(
        question: CoupleQuestion,
        questionText: String,
        ownerAnswer: String,
        partnerAnswer: String
    ) {
        dao.upsertQuestion(
            CoupleQuestionEntity(
                id = question.id,
                question = questionText.trim().take(200),
                ownerAnswer = ownerAnswer.trim().take(400),
                partnerAnswer = partnerAnswer.trim().take(400),
                createdAtMillis = question.createdAtMillis
            )
        )
    }

    suspend fun deleteCoupleQuestion(questionId: String) = dao.deleteQuestion(questionId)

    // --- Love Jar Notes ---
    suspend fun addLoveJarNote(authorName: String, message: String, category: String) {
        dao.upsertJarNote(
            LoveJarNoteEntity(
                id = newId(),
                authorName = authorName.trim().take(40),
                message = message.trim().take(300),
                category = category.trim().take(24).ifEmpty { "İltifat" },
                openedCount = 0L,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun markJarNoteOpened(noteId: String) = dao.incrementJarNoteOpened(noteId)

    suspend fun updateLoveJarNote(note: LoveJarNote, message: String, category: String) {
        dao.upsertJarNote(
            LoveJarNoteEntity(
                id = note.id,
                authorName = note.authorName,
                message = message.trim().take(300),
                category = category.trim().take(24).ifEmpty { "İltifat" },
                openedCount = note.openedCount,
                createdAtMillis = note.createdAtMillis
            )
        )
    }

    suspend fun deleteLoveJarNote(noteId: String) = dao.deleteJarNote(noteId)

    // --- Couple Chat ---
    suspend fun sendChatMessage(couple: CoupleSpace, text: String, photoPath: String = "") {
        val senderName = if (couple.activeRole == "OWNER") couple.ownerName else couple.partnerName
        dao.insertChatMessage(
            ChatMessageEntity(
                id = newId(),
                senderRole = couple.activeRole,
                senderName = senderName.trim().take(40),
                text = text.trim().take(1000),
                photoPath = photoPath,
                liked = false,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleChatLiked(messageId: String) = dao.toggleChatLiked(messageId)

    suspend fun deleteChatMessage(messageId: String) {
        val existing = dao.getChatMessageOnce(messageId)
        existing?.let {
            if (it.photoPath.isNotBlank()) MediaStorageHelper.deleteMediaFile(it.photoPath)
        }
        dao.deleteChatMessage(messageId)
    }

    // --- Admin Live Location Tracking ---
    suspend fun recordLocation(couple: CoupleSpace, captured: CapturedLocation) {
        val userName = if (couple.activeRole == "OWNER") couple.ownerName else couple.partnerName
        dao.insertLocationLog(
            LocationLogEntity(
                id = newId(),
                userName = userName.trim().take(40),
                activeRole = couple.activeRole,
                latitude = captured.latitude,
                longitude = captured.longitude,
                accuracyMeters = captured.accuracyMeters,
                provider = captured.provider.take(30),
                addressLabel = captured.addressLabel.take(140),
                recordedAtMillis = captured.recordedAtMillis,
                speedMps = captured.speedMps,
                bearingDeg = captured.bearingDeg
            )
        )
    }

    suspend fun deleteLocationLog(id: String) = dao.deleteLocationLog(id)

    // --- Admin Step Counter Tracking ---
    suspend fun recordStepDelta(couple: CoupleSpace, update: StepDeltaUpdate) {
        val userName = (if (couple.activeRole == "OWNER") couple.ownerName else couple.partnerName)
            .trim()
            .take(40)
        val delta = update.addedSteps.coerceAtLeast(0L)
        val id = "${update.dateKey}_${couple.activeRole}"
        val existing = dao.getStepLogOnce(id)
        val totalSteps = (existing?.stepCount ?: 0L) + delta
        dao.upsertStepLog(
            StepLogEntity(
                id = id,
                dateKey = update.dateKey,
                userName = userName,
                activeRole = couple.activeRole,
                stepCount = totalSteps,
                sensorType = update.sensorType.take(24),
                updatedAtMillis = update.updatedAtMillis
            )
        )

        if (delta > 0L) {
            val minuteId = "${update.dateKey}_${update.minuteKey}_${couple.activeRole}"
            val existingMinute = dao.getStepMinuteLogOnce(minuteId)
            val minuteSteps = (existingMinute?.stepCount ?: 0L) + delta
            dao.upsertStepMinuteLog(
                StepMinuteLogEntity(
                    id = minuteId,
                    dateKey = update.dateKey,
                    minuteKey = update.minuteKey,
                    minuteStartMillis = update.minuteStartMillis,
                    userName = userName,
                    activeRole = couple.activeRole,
                    stepCount = minuteSteps,
                    updatedAtMillis = update.updatedAtMillis
                )
            )
        }
    }

    suspend fun deleteStepLog(id: String) = dao.deleteStepLog(id)

    suspend fun deleteStepMinuteLog(id: String) = dao.deleteStepMinuteLog(id)

    // --- Admin Bulk Clear / Reset ---
    suspend fun adminClearCollection(key: String) {
        when (key) {
            "wheelSlices" -> dao.clearWheelSlices()
            "wheelSlicesClassic" -> dao.clearWheelSlicesByMode(WHEEL_MODE_CLASSIC)
            "wheelSlicesSpicy" -> dao.clearWheelSlicesByMode(WHEEL_MODE_SPICY_18)
            "spinHistory" -> dao.clearSpinHistory()
            "spinHistoryClassic" -> dao.clearSpinHistoryByMode(WHEEL_MODE_CLASSIC)
            "spinHistorySpicy" -> dao.clearSpinHistoryByMode(WHEEL_MODE_SPICY_18)
            "notes" -> dao.clearNotes()
            "memories" -> dao.clearMemories()
            "bucketItems" -> dao.clearBucketItems()
            "countdowns" -> dao.clearCountdowns()
            "questions" -> dao.clearQuestions()
            "jarNotes" -> dao.clearJarNotes()
            "chatMessages" -> dao.clearChatMessages()
            "locationLogs" -> dao.clearLocationLogs()
            "stepLogs" -> {
                dao.clearStepLogs()
                dao.clearStepMinuteLogs()
            }
            "stepMinuteLogs" -> dao.clearStepMinuteLogs()
        }
    }

    suspend fun adminResetAllToDefaults() {
        dao.clearWheelSlices()
        dao.clearSpinHistory()
        dao.clearNotes()
        dao.clearMemories()
        dao.clearBucketItems()
        dao.clearCountdowns()
        dao.clearQuestions()
        dao.clearJarNotes()
        dao.clearChatMessages()
        dao.clearLocationLogs()
        dao.clearStepLogs()
        dao.clearStepMinuteLogs()
        val now = System.currentTimeMillis()
        val (ownerHash, ownerSalt) = createPasswordPair(DEFAULT_OWNER_PASSWORD)
        val (partnerHash, partnerSalt) = createPasswordPair(DEFAULT_PARTNER_PASSWORD)
        dao.upsertCouple(
            CoupleSpaceEntity(
                id = "gamfer_couple",
                coupleName = "Gamfer Aşkımız",
                ownerName = "Ferhat",
                partnerName = "Gamze",
                startDateMillis = now - 86_400_000L * 120,
                activeRole = "OWNER",
                ownerMood = "Aşık 😍",
                ownerStatus = "Seni çok seviyorum",
                partnerMood = "Mutlu 😊",
                partnerStatus = "Hep aklımdasın",
                pulseCount = 0L,
                lastPulseByName = "",
                adminPin = "1402",
                lastTouchEmoji = "💓",
                lastTouchLabel = "",
                lastTouchAtMillis = 0L,
                spicyWheelPinLocked = false,
                v2Seeded = true,
                appLockEnabled = false,
                appLockPinHash = "",
                appLockSalt = "",
                ownerPasswordHash = ownerHash,
                ownerPasswordSalt = ownerSalt,
                partnerPasswordHash = partnerHash,
                partnerPasswordSalt = partnerSalt,
                loggedInRole = ""
            )
        )
        seedDefaultContent()
        seedV2Content()
        seedChatWelcome()
        appContext?.let { LoveCounterWidgetProvider.refreshAllWidgets(it) }
    }

    companion object {
        const val DEFAULT_OWNER_PASSWORD = "ferhat123"
        const val DEFAULT_PARTNER_PASSWORD = "gamze123"
    }
}

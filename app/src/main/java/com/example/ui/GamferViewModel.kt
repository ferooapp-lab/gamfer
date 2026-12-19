package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BucketItem
import com.example.data.CountdownEvent
import com.example.data.CoupleBundle
import com.example.data.CoupleMemory
import com.example.data.CoupleQuestion
import com.example.data.CoupleSpace
import com.example.data.GamferRepository
import com.example.data.LoveJarNote
import com.example.data.LoveNote
import com.example.data.UiState
import com.example.data.WHEEL_MODE_CLASSIC
import com.example.data.WheelSlice
import com.example.location.CapturedLocation
import com.example.steps.StepDeltaUpdate
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GamferViewModel(
    private val repository: GamferRepository
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val bundleState: StateFlow<UiState<CoupleBundle>> = repository.observeBundle()
        .map<CoupleBundle, UiState<CoupleBundle>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(error.localizedMessage ?: "Veriler yüklenemedi"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun myDisplayName(couple: CoupleSpace): String {
        return if (couple.activeRole == "OWNER") couple.ownerName else couple.partnerName
    }

    private fun runAction(successMsg: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess {
                    if (!successMsg.isNullOrBlank()) _toastEvents.tryEmit(successMsg)
                }
                .onFailure { err ->
                    _toastEvents.tryEmit(err.localizedMessage ?: "İşlem tamamlanamadı")
                }
        }
    }

    fun authenticateUser(couple: CoupleSpace, username: String, password: String): String? {
        return repository.authenticateUser(couple, username, password)
    }

    fun verifyUserPassword(couple: CoupleSpace, role: String, password: String): Boolean {
        return repository.verifyUserPassword(couple, role, password)
    }

    fun loginAsRole(couple: CoupleSpace, role: String, rememberMe: Boolean) = runAction {
        repository.loginAsRole(couple, role, rememberMe)
        val displayName = if (role == "OWNER") couple.ownerName else couple.partnerName
        _toastEvents.tryEmit("Hoş geldin $displayName 💕")
    }

    fun logout(couple: CoupleSpace) = runAction("Çıkış yapıldı") {
        repository.logout(couple)
    }

    fun updateUserPassword(couple: CoupleSpace, role: String, newPassword: String) =
        runAction("Kullanıcı şifresi güncellendi 🔒") {
            repository.updateUserPassword(couple, role, newPassword)
        }

    fun setAppLockPin(couple: CoupleSpace, pin: String) =
        runAction("Uygulama şifresi kaydedildi 🔒") {
            repository.setAppLockPin(couple, pin)
        }

    fun disableAppLock(couple: CoupleSpace) =
        runAction("Uygulama şifresi kaldırıldı 🔓") {
            repository.disableAppLock(couple)
        }

    fun verifyAppLockPin(couple: CoupleSpace, pin: String): Boolean {
        return repository.verifyAppLockPin(couple, pin)
    }

    fun updateMoodAndStatus(couple: CoupleSpace, mood: String, status: String) =
        runAction("Durum güncellendi ✨") {
            repository.updateMyMoodAndStatus(couple, mood, status)
        }

    fun sendLovePulse(couple: CoupleSpace) = runAction("Seni Özledim kalbi gönderildi 💓") {
        repository.sendLovePulse(couple)
    }

    fun sendLoveTouch(couple: CoupleSpace, emoji: String, label: String) =
        runAction("$emoji $label gönderildi!") {
            repository.sendLoveTouch(couple, emoji, label)
        }

    fun setSpicyWheelPinLocked(couple: CoupleSpace, locked: Boolean) =
        runAction(if (locked) "+18 çark PIN ile kilitlendi 🔒" else "+18 çark PIN kilidi kaldırıldı") {
            repository.setSpicyWheelPinLocked(couple, locked)
        }

    fun updateStartDateMillis(couple: CoupleSpace, startDateMillis: Long) =
        runAction("Aşk sayacı tarihi güncellendi 💕") {
            repository.updateStartDateMillis(couple, startDateMillis)
        }

    // --- Admin-only Wheel Slice CRUD ---
    fun addWheelSlice(
        title: String,
        category: String,
        colorHex: String,
        emoji: String,
        wheelMode: String = WHEEL_MODE_CLASSIC
    ) = runAction("Çarka yeni dilim eklendi 🎡") {
        repository.addWheelSlice(title, category, colorHex, emoji, wheelMode)
    }

    fun updateWheelSlice(slice: WheelSlice, title: String, category: String, colorHex: String, emoji: String) =
        runAction("Çark dilimi güncellendi") {
            repository.updateWheelSlice(slice, title, category, colorHex, emoji)
        }

    fun deleteWheelSlice(sliceId: String) = runAction("Dilim silindi") {
        repository.deleteWheelSlice(sliceId)
    }

    fun recordSpinResult(
        couple: CoupleSpace,
        category: String,
        title: String,
        emoji: String,
        wheelMode: String = WHEEL_MODE_CLASSIC
    ) {
        viewModelScope.launch {
            repository.recordSpinResult(myDisplayName(couple), category, title, emoji, wheelMode)
        }
    }

    fun deleteSpinHistory(spinId: String) = runAction("Çevirme kaydı silindi") {
        repository.deleteSpinHistory(spinId)
    }

    // --- Notes ---
    fun addNote(couple: CoupleSpace, title: String, content: String, colorTag: String) =
        runAction("Aşk notu eklendi 💌") {
            repository.addNote(myDisplayName(couple), title, content, colorTag)
        }

    fun updateNote(note: LoveNote, title: String, content: String, colorTag: String, pinned: Boolean) =
        runAction("Not güncellendi") {
            repository.updateNote(note, title, content, colorTag, pinned)
        }

    fun heartNote(noteId: String) = runAction {
        repository.heartNote(noteId)
    }

    fun togglePinNote(noteId: String, pinned: Boolean) = runAction {
        repository.togglePinNote(noteId, pinned)
    }

    fun deleteNote(noteId: String) = runAction("Not silindi") {
        repository.deleteNote(noteId)
    }

    // --- Memories & Gallery ---
    fun addMemory(
        couple: CoupleSpace,
        title: String,
        story: String,
        location: String,
        dateMillis: Long,
        moodTag: String,
        photoPaths: List<String> = emptyList()
    ) = runAction("Anı ve fotoğraflar kaydedildi 📸") {
        repository.addMemory(myDisplayName(couple), title, story, location, dateMillis, moodTag, photoPaths)
    }

    fun updateMemory(
        memory: CoupleMemory,
        title: String,
        story: String,
        location: String,
        dateMillis: Long,
        moodTag: String,
        favorite: Boolean,
        photoPaths: List<String> = memory.photoPaths
    ) = runAction("Anı güncellendi") {
        repository.updateMemory(memory, title, story, location, dateMillis, moodTag, favorite, photoPaths)
    }

    fun toggleMemoryFavorite(memoryId: String, favorite: Boolean) = runAction {
        repository.toggleMemoryFavorite(memoryId, favorite)
    }

    fun deleteMemory(memoryId: String) = runAction("Anı silindi") {
        repository.deleteMemory(memoryId)
    }

    // --- Bucket List ---
    fun addBucketItem(title: String, category: String) = runAction("Hayal listesine eklendi 🌟") {
        repository.addBucketItem(title, category)
    }

    fun toggleBucketItem(couple: CoupleSpace, item: BucketItem) = runAction {
        repository.toggleBucketItem(item, myDisplayName(couple))
    }

    fun updateBucketItem(
        item: BucketItem,
        title: String,
        category: String,
        completed: Boolean,
        completedByName: String
    ) = runAction("Hedef güncellendi") {
        repository.updateBucketItem(item, title, category, completed, completedByName)
    }

    fun deleteBucketItem(itemId: String) = runAction("Hedef silindi") {
        repository.deleteBucketItem(itemId)
    }

    // --- Countdowns ---
    fun addCountdown(title: String, targetDateMillis: Long, emoji: String) =
        runAction("Özel gün sayacı eklendi 📅") {
            repository.addCountdown(title, targetDateMillis, emoji)
        }

    fun updateCountdown(event: CountdownEvent, title: String, targetDateMillis: Long, emoji: String) =
        runAction("Özel gün güncellendi") {
            repository.updateCountdown(event, title, targetDateMillis, emoji)
        }

    fun deleteCountdown(countdownId: String) = runAction("Özel gün silindi") {
        repository.deleteCountdown(countdownId)
    }

    // --- Couple Questions ---
    fun addCoupleQuestion(questionText: String) = runAction("Yeni çift sorusu eklendi 💬") {
        repository.addCoupleQuestion(questionText)
    }

    fun answerCoupleQuestion(couple: CoupleSpace, question: CoupleQuestion, answerText: String) =
        runAction("Cevabın kaydedildi 💕") {
            repository.answerCoupleQuestion(couple, question, answerText)
        }

    fun updateCoupleQuestion(
        question: CoupleQuestion,
        questionText: String,
        ownerAnswer: String,
        partnerAnswer: String
    ) = runAction("Soru güncellendi") {
        repository.updateCoupleQuestion(question, questionText, ownerAnswer, partnerAnswer)
    }

    fun deleteCoupleQuestion(questionId: String) = runAction("Soru silindi") {
        repository.deleteCoupleQuestion(questionId)
    }

    // --- Love Jar ---
    fun addLoveJarNote(couple: CoupleSpace, message: String, category: String) =
        runAction("Kavanoza yeni not bırakıldı 🫙") {
            repository.addLoveJarNote(myDisplayName(couple), message, category)
        }

    fun markJarNoteOpened(noteId: String) {
        viewModelScope.launch {
            repository.markJarNoteOpened(noteId)
        }
    }

    fun updateLoveJarNote(note: LoveJarNote, message: String, category: String) =
        runAction("Kavanoz notu güncellendi") {
            repository.updateLoveJarNote(note, message, category)
        }

    fun deleteLoveJarNote(noteId: String) = runAction("Kavanoz notu silindi") {
        repository.deleteLoveJarNote(noteId)
    }

    // --- Couple Chat ---
    fun sendChatMessage(couple: CoupleSpace, text: String, photoPath: String = "") {
        if (text.isBlank() && photoPath.isBlank()) return
        viewModelScope.launch {
            runCatching {
                repository.sendChatMessage(couple, text, photoPath)
            }.onFailure { err ->
                _toastEvents.tryEmit(err.localizedMessage ?: "Mesaj gönderilemedi")
            }
        }
    }

    fun toggleChatLiked(messageId: String) {
        viewModelScope.launch {
            repository.toggleChatLiked(messageId)
        }
    }

    fun deleteChatMessage(messageId: String) = runAction("Mesaj silindi") {
        repository.deleteChatMessage(messageId)
    }

    // --- Admin Live Location Tracking (Silent outside Admin) ---
    fun recordLocationSilently(couple: CoupleSpace, captured: CapturedLocation) {
        viewModelScope.launch {
            runCatching {
                repository.recordLocation(couple, captured)
            }
        }
    }

    fun deleteLocationLog(id: String) = runAction("Konum kaydı silindi") {
        repository.deleteLocationLog(id)
    }

    // --- Admin Step Counter Tracking (Silent outside Admin) ---
    fun recordStepSilently(couple: CoupleSpace, update: StepDeltaUpdate) {
        viewModelScope.launch {
            runCatching {
                repository.recordStepDelta(couple, update)
            }
        }
    }

    fun deleteStepLog(id: String) = runAction("Adım kaydı silindi") {
        repository.deleteStepLog(id)
    }

    fun deleteStepMinuteLog(id: String) = runAction("Dakika kaydı silindi") {
        repository.deleteStepMinuteLog(id)
    }

    // --- Secret Admin Panel Actions ---
    fun adminUpdateCoupleSettings(
        couple: CoupleSpace,
        coupleName: String,
        ownerName: String,
        partnerName: String,
        startDateMillis: Long,
        adminPin: String
    ) = runAction("İlişki ve sayaç ayarları güncellendi ✅") {
        repository.adminUpdateCoupleSettings(couple, coupleName, ownerName, partnerName, startDateMillis, adminPin)
    }

    fun adminResetPulseCounter(couple: CoupleSpace) = runAction("Özlem kalp sayacı sıfırlandı") {
        repository.adminResetPulseCounter(couple)
    }

    fun adminClearCollection(key: String, label: String) = runAction("$label tamamen temizlendi") {
        repository.adminClearCollection(key)
    }

    fun adminResetAllToDefaults() = runAction("Tüm uygulama varsayılanlara sıfırlandı") {
        repository.adminResetAllToDefaults()
    }
}

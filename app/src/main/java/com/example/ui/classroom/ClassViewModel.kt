package com.example.ui.classroom

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.classroom.ChatMediaParser
import com.example.data.classroom.ClassStateBundle
import com.example.data.classroom.ClassroomRepository
import com.example.data.classroom.FirestoreCallParticipant
import com.example.data.classroom.FirestoreCallRoom
import com.example.data.classroom.FirestoreClassIdea
import com.example.data.classroom.FirestoreClassMember
import com.example.data.classroom.FirestoreClassMeme
import com.example.data.classroom.FirestoreClassMessage
import com.example.data.classroom.FirestoreClassroom
import com.example.data.classroom.FirestoreMemeComment
import com.example.data.classroom.GroupWebRtcMeshManager
import com.example.data.classroom.IdeaStatus
import com.example.data.classroom.MemeImageHelper
import com.example.data.classroom.PassportClassBinding
import com.example.data.classroom.ServerClock
import com.example.ui.localization.AppL10nClass
import com.example.ui.localization.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.webrtc.EglBase
import org.webrtc.VideoTrack
import java.util.Collections
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class ClassViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = ClassroomRepository(application)

    private val _passportCardId = MutableStateFlow("")
    val passportCardId: StateFlow<String> = _passportCardId.asStateFlow()

    private var currentDisplayName: String = "Student"
    private var currentRoleLabel: String = "STUDENT"

    private val _activeCallRoomId = MutableStateFlow<String?>(null)
    val activeCallRoomId: StateFlow<String?> = _activeCallRoomId.asStateFlow()

    private val _activeCallRoomTitle = MutableStateFlow("")
    val activeCallRoomTitle: StateFlow<String> = _activeCallRoomTitle.asStateFlow()

    private val _isCallMinimized = MutableStateFlow(false)
    val isCallMinimized: StateFlow<Boolean> = _isCallMinimized.asStateFlow()

    private val _isMicOn = MutableStateFlow(true)
    val isMicOn: StateFlow<Boolean> = _isMicOn.asStateFlow()

    private val _isCameraOn = MutableStateFlow(true)
    val isCameraOn: StateFlow<Boolean> = _isCameraOn.asStateFlow()

    private val _isDeafened = MutableStateFlow(false)
    val isDeafened: StateFlow<Boolean> = _isDeafened.asStateFlow()

    private val _focusedParticipantUid = MutableStateFlow<String?>(null)
    val focusedParticipantUid: StateFlow<String?> = _focusedParticipantUid.asStateFlow()

    private val _isLoadingAction = MutableStateFlow(false)
    val isLoadingAction: StateFlow<Boolean> = _isLoadingAction.asStateFlow()

    private val _classError = MutableStateFlow<String?>(null)
    val classError: StateFlow<String?> = _classError.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private data class ActiveClassRef(
        val classId: String = "",
        val restObjectId: String = ""
    )

    private val activeBinding: StateFlow<PassportClassBinding?> = repo.activeBinding
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val activeClassRef: StateFlow<ActiveClassRef> = combine(passportCardId, activeBinding) { pid, binding ->
        if (pid.isNotBlank() && binding != null && binding.cardId == pid && binding.classId.isNotBlank()) {
            ActiveClassRef(classId = binding.classId, restObjectId = binding.restObjectId)
        } else {
            ActiveClassRef()
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ActiveClassRef())

    val activeClassId: StateFlow<String> = activeClassRef
        .map { it.classId }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    private val activeRestObjectId: StateFlow<String> = activeClassRef
        .map { it.restObjectId }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    private val _pendingMessages = MutableStateFlow<List<FirestoreClassMessage>>(emptyList())
    private val _pendingDeletedMessageIds = MutableStateFlow<Set<String>>(emptySet())

    private val classState: StateFlow<ClassStateBundle> = activeClassRef
        .flatMapLatest { ref ->
            _pendingMessages.value = emptyList()
            _pendingDeletedMessageIds.value = emptySet()
            if (ref.classId.isBlank()) {
                flowOf(ClassStateBundle())
            } else {
                repo.observeClassState(ref.classId, ref.restObjectId).catch { e ->
                    _classError.value = e.localizedMessage ?: "Connection error"
                    emit(ClassStateBundle())
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClassStateBundle())

    val classroom: StateFlow<FirestoreClassroom?> = classState
        .map { it.classroom }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val members: StateFlow<List<FirestoreClassMember>> = classState
        .map { it.members }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val messages: StateFlow<List<FirestoreClassMessage>> = combine(
        classState,
        _pendingMessages,
        _pendingDeletedMessageIds
    ) { bundle, pending, deletedIds ->
        val serverMsgs = bundle.messages.filterNot { it.id in deletedIds }
        val serverIds = serverMsgs.mapTo(HashSet(serverMsgs.size)) { it.id }
        val unsynced = pending.filter { it.id !in serverIds && it.id !in deletedIds }
        if (unsynced.isEmpty()) serverMsgs
        else (serverMsgs + unsynced).sortedBy { it.createdAtMs }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val ideas: StateFlow<List<FirestoreClassIdea>> = classState
        .map { it.ideas }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val memes: StateFlow<List<FirestoreClassMeme>> = classState
        .map { it.memes }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val callRooms: StateFlow<List<FirestoreCallRoom>> = classState
        .map { it.callRooms }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val roomParticipantsMap: StateFlow<Map<String, List<FirestoreCallParticipant>>> = classState
        .map { it.roomParticipants }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val callParticipants: StateFlow<List<FirestoreCallParticipant>> = combine(
        classState,
        _activeCallRoomId
    ) { bundle, rid ->
        if (rid.isNullOrBlank()) emptyList() else bundle.roomParticipants[rid].orEmpty()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val votedIdeaIds: StateFlow<Set<String>> = combine(ideas, passportCardId) { list, pid ->
        if (pid.isBlank()) emptySet()
        else list.filter { pid in it.voterIds }.map { it.id }.toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val likedMemeIds: StateFlow<Set<String>> = combine(memes, passportCardId) { list, pid ->
        if (pid.isBlank()) emptySet()
        else list.filter { pid in it.likerIds }.map { it.id }.toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _commentsMemeId = MutableStateFlow<String?>(null)
    val memeComments: StateFlow<List<FirestoreMemeComment>> = combine(
        memes,
        _commentsMemeId
    ) { list, mid ->
        if (mid.isNullOrBlank()) emptyList()
        else list.firstOrNull { it.id == mid }?.comments.orEmpty()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var currentCallClassId: String = ""
    private var currentCallCardId: String = ""
    private var currentCallSessionId: String = ""
    private var currentCallDisplayName: String = "Student"

    private val webRtcManager = GroupWebRtcMeshManager(application) { toUid, toSessionId, type, payloadJson ->
        val cid = currentCallClassId
        val rid = _activeCallRoomId.value
        val fromId = currentCallCardId
        val fromSid = currentCallSessionId
        if (cid.isNotBlank() && !rid.isNullOrBlank() && fromId.isNotBlank()) {
            viewModelScope.launch {
                repo.sendCallSignal(
                    classId = cid,
                    roomId = rid,
                    fromCardId = fromId,
                    toUid = toUid,
                    type = type,
                    payload = payloadJson,
                    fromSessionId = fromSid,
                    toSessionId = toSessionId
                )
            }
        }
    }

    val eglContext: EglBase.Context get() = webRtcManager.eglContext
    val localVideoTrack: StateFlow<VideoTrack?> get() = webRtcManager.localVideoTrack
    val remoteVideoTracks: StateFlow<Map<String, VideoTrack>> get() = webRtcManager.remoteVideoTracks
    val isFrontCamera: StateFlow<Boolean> get() = webRtcManager.isFrontCamera

    private var callSignalsJob: Job? = null
    private var callPeersSyncJob: Job? = null
    private var callHeartbeatJob: Job? = null
    private val processedSignalIds = Collections.synchronizedSet(HashSet<String>())

    fun setPassportIdentity(cardId: String, displayName: String, roleLabel: String) {
        val cleanId = ClassroomRepository.normalizeCardId(cardId)
        currentDisplayName = displayName.trim().ifBlank { "Student" }
        currentRoleLabel = roleLabel.trim().ifBlank { "STUDENT" }
        if (cleanId == _passportCardId.value) return

        if (_activeCallRoomId.value != null) {
            leaveCall()
        }
        _passportCardId.value = cleanId
        _classError.value = null
        viewModelScope.launch {
            repo.syncBindingForPassport(cleanId)
        }
    }

    fun clearError() {
        _classError.value = null
    }

    fun createClass(
        name: String,
        description: String,
        displayName: String,
        roleLabel: String,
        language: AppLanguage
    ) {
        val cardId = _passportCardId.value
        if (cardId.isBlank()) return
        viewModelScope.launch {
            if (_activeCallRoomId.value != null) leaveCall()
            _isLoadingAction.value = true
            _classError.value = null
            val res = repo.createClass(cardId, name, description, displayName, roleLabel, language)
            _isLoadingAction.value = false
            res.onSuccess { (_, code) ->
                _toastEvents.tryEmit(AppL10nClass.classCreatedToast(code, language))
            }.onFailure { err ->
                _classError.value = err.localizedMessage
            }
        }
    }

    fun joinClassByCode(
        code: String,
        displayName: String,
        roleLabel: String,
        language: AppLanguage
    ) {
        val cardId = _passportCardId.value
        if (cardId.isBlank()) return
        viewModelScope.launch {
            if (_activeCallRoomId.value != null) leaveCall()
            _isLoadingAction.value = true
            _classError.value = null
            val res = repo.joinClassByCode(cardId, code, displayName, roleLabel, language)
            _isLoadingAction.value = false
            res.onSuccess { joinedName ->
                _toastEvents.tryEmit(AppL10nClass.joinedClassToast(joinedName, language))
            }.onFailure { err ->
                _classError.value = err.localizedMessage
            }
        }
    }

    fun leaveCurrentClass() {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        val restObjId = activeRestObjectId.value
        if (cid.isBlank() || cardId.isBlank()) return
        viewModelScope.launch {
            if (_activeCallRoomId.value != null) leaveCall()
            _isLoadingAction.value = true
            _classError.value = null
            val res = repo.leaveClass(cid, cardId, restObjId)
            _isLoadingAction.value = false
            res.onFailure { err ->
                _classError.value = err.localizedMessage
            }
        }
    }

    fun changeClassCode(
        requestedCustomCode: String?,
        language: AppLanguage,
        onSuccess: () -> Unit = {}
    ) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        if (cid.isBlank() || cardId.isBlank()) return
        viewModelScope.launch {
            _isLoadingAction.value = true
            _classError.value = null
            val res = repo.changeClassCode(cid, cardId, requestedCustomCode, language)
            _isLoadingAction.value = false
            res.onSuccess { newCode ->
                _toastEvents.tryEmit(AppL10nClass.codeChangedToast(newCode, language))
                onSuccess()
            }.onFailure { err ->
                _classError.value = err.localizedMessage
            }
        }
    }

    // --- CHAT ---

    fun sendMessage(
        authorName: String,
        authorIsOwner: Boolean,
        text: String,
        replyTo: FirestoreClassMessage? = null
    ) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        val cleanText = text.trim().take(2000)
        if (cid.isBlank() || cardId.isBlank() || cleanText.isEmpty()) return
        val msgId = UUID.randomUUID().toString().take(16)
        val now = ServerClock.nowMs()
        val optimistic = FirestoreClassMessage(
            id = msgId,
            authorId = cardId,
            authorName = authorName.trim().ifBlank { "Student" }.take(100),
            authorIsOwner = authorIsOwner,
            text = cleanText,
            replyToId = replyTo?.id?.take(128),
            replyToAuthor = replyTo?.authorName?.take(100),
            replyToPreview = replyTo?.let { ChatMediaParser.previewText(it.text).take(200) },
            createdAtMs = now,
            updatedAtMs = now
        )
        _pendingMessages.value = (_pendingMessages.value + optimistic).takeLast(50)
        viewModelScope.launch {
            repo.sendMessage(
                classId = cid,
                cardId = cardId,
                authorName = authorName,
                authorIsOwner = authorIsOwner,
                text = cleanText,
                replyTo = replyTo,
                messageId = msgId,
                createdAtMs = now
            ).onFailure { err ->
                _pendingMessages.value = _pendingMessages.value.filterNot { it.id == msgId }
                _classError.value = err.localizedMessage
            }
        }
    }

    fun sendVoiceMessage(
        authorName: String,
        authorIsOwner: Boolean,
        result: com.example.data.classroom.ClassVoiceRecorder.RecordingResult,
        replyTo: FirestoreClassMessage? = null,
        language: AppLanguage
    ) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        if (cid.isBlank() || cardId.isBlank()) {
            result.file.delete()
            return
        }
        viewModelScope.launch {
            val objId = repo.uploadChatVoiceObject(result.base64)
            if (objId.isNullOrBlank()) {
                result.file.delete()
                _toastEvents.emit(AppL10nClass.voiceUploadFailed(language))
                return@launch
            }
            try {
                com.example.data.classroom.ClassVoiceStorage.cacheAudioLocally(
                    getApplication(),
                    objId,
                    result.file.readBytes()
                )
            } catch (_: Exception) {
            } finally {
                result.file.delete()
            }
            val marker = com.example.data.classroom.ChatMediaParser.encodeVoice(
                objectId = objId,
                durationSec = result.durationSec,
                bars = result.bars
            )
            repo.sendMessage(cid, cardId, authorName, authorIsOwner, marker, replyTo)
                .onFailure { _classError.value = it.localizedMessage }
        }
    }

    fun sendChatPhoto(
        authorName: String,
        authorIsOwner: Boolean,
        imageUri: Uri,
        caption: String,
        replyTo: FirestoreClassMessage? = null,
        language: AppLanguage
    ) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        if (cid.isBlank() || cardId.isBlank()) return
        viewModelScope.launch {
            val b64 = MemeImageHelper.compressUriToBase64(getApplication(), imageUri)
            if (b64.isNullOrBlank()) {
                _toastEvents.emit(AppL10nClass.imageTooLargeToast(language))
                return@launch
            }
            val objId = repo.uploadChatImageObject(b64)
            if (objId.isNullOrBlank()) {
                _toastEvents.emit(AppL10nClass.imageTooLargeToast(language))
                return@launch
            }
            MemeImageHelper.cacheBase64Locally(getApplication(), "chat_img_$objId", b64)
            val marker = com.example.data.classroom.ChatMediaParser.encodeImage(objId, caption)
            repo.sendMessage(cid, cardId, authorName, authorIsOwner, marker, replyTo)
                .onFailure { _classError.value = it.localizedMessage }
        }
    }

    fun deleteMessage(messageId: String) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        if (cid.isBlank() || cardId.isBlank()) return
        _pendingDeletedMessageIds.value = _pendingDeletedMessageIds.value + messageId
        _pendingMessages.value = _pendingMessages.value.filterNot { it.id == messageId }
        viewModelScope.launch {
            repo.deleteMessage(cid, cardId, messageId)
                .onFailure { err ->
                    _pendingDeletedMessageIds.value = _pendingDeletedMessageIds.value - messageId
                    _classError.value = err.localizedMessage
                }
        }
    }

    // --- IDEAS ---

    fun createIdea(authorName: String, title: String, description: String) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        val restObjId = activeRestObjectId.value
        if (cid.isBlank() || cardId.isBlank() || title.isBlank()) return
        viewModelScope.launch {
            _isLoadingAction.value = true
            val res = repo.createIdea(cid, restObjId, cardId, authorName, title, description)
            _isLoadingAction.value = false
            res.onFailure { _classError.value = it.localizedMessage }
        }
    }

    fun toggleIdeaVote(ideaId: String) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        if (cid.isBlank() || cardId.isBlank()) return
        viewModelScope.launch {
            repo.toggleIdeaVote(cid, cardId, ideaId)
                .onFailure { _classError.value = it.localizedMessage }
        }
    }

    fun updateIdeaStatus(ideaId: String, status: IdeaStatus) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        if (cid.isBlank() || cardId.isBlank()) return
        viewModelScope.launch {
            repo.updateIdeaStatus(cid, cardId, ideaId, status)
                .onFailure { _classError.value = it.localizedMessage }
        }
    }

    fun deleteIdea(ideaId: String) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        if (cid.isBlank() || cardId.isBlank()) return
        viewModelScope.launch {
            repo.deleteIdea(cid, cardId, ideaId)
                .onFailure { _classError.value = it.localizedMessage }
        }
    }

    // --- MEMOGRAM ---

    fun createMeme(
        authorName: String,
        authorRole: String,
        caption: String,
        imageUri: Uri?,
        language: AppLanguage,
        onComplete: (Boolean) -> Unit
    ) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        val restObjId = activeRestObjectId.value
        if (cid.isBlank() || cardId.isBlank()) {
            onComplete(false)
            return
        }
        viewModelScope.launch {
            _isLoadingAction.value = true
            var base64: String? = null
            if (imageUri != null) {
                base64 = MemeImageHelper.compressUriToBase64(getApplication(), imageUri)
                if (base64 == null) {
                    _isLoadingAction.value = false
                    _toastEvents.tryEmit(AppL10nClass.imageTooLargeToast(language))
                    onComplete(false)
                    return@launch
                }
            }
            val res = repo.createMeme(cid, restObjId, cardId, authorName, authorRole, caption, base64)
            _isLoadingAction.value = false
            res.onSuccess {
                onComplete(true)
            }.onFailure { err ->
                _classError.value = err.localizedMessage
                onComplete(false)
            }
        }
    }

    fun toggleMemeLike(memeId: String) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        if (cid.isBlank() || cardId.isBlank()) return
        viewModelScope.launch {
            repo.toggleMemeLike(cid, cardId, memeId)
                .onFailure { _classError.value = it.localizedMessage }
        }
    }

    fun deleteMeme(memeId: String) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        if (cid.isBlank() || cardId.isBlank()) return
        viewModelScope.launch {
            repo.deleteMeme(cid, cardId, memeId)
                .onFailure { _classError.value = it.localizedMessage }
        }
    }

    fun openMemeComments(memeId: String?) {
        _commentsMemeId.value = memeId
    }

    fun addMemeComment(memeId: String, authorName: String, text: String) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        if (cid.isBlank() || cardId.isBlank() || text.isBlank()) return
        viewModelScope.launch {
            repo.addMemeComment(cid, cardId, memeId, authorName, text)
                .onFailure { _classError.value = it.localizedMessage }
        }
    }

    // --- DISCORD-STYLE GROUP VIDEO CALLS ---

    fun createCallRoom(title: String) {
        val cid = activeClassId.value
        val cardId = _passportCardId.value
        if (cid.isBlank() || cardId.isBlank() || title.isBlank()) return
        viewModelScope.launch {
            repo.createCallRoom(cid, cardId, title)
                .onFailure { _classError.value = it.localizedMessage }
        }
    }

    fun joinCall(room: FirestoreCallRoom, displayName: String) {
        val cid = activeClassId.value
        val localCardId = _passportCardId.value
        if (cid.isBlank() || localCardId.isBlank()) return

        if (_activeCallRoomId.value != null) {
            leaveCall()
        }

        val app = getApplication<Application>()
        val audioGranted = ContextCompat.checkSelfPermission(
            app,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val cameraGranted = ContextCompat.checkSelfPermission(
            app,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        val joinedAtMs = System.currentTimeMillis()
        val sessionId = UUID.randomUUID().toString().replace("-", "").take(10)
        currentCallClassId = cid
        currentCallCardId = localCardId
        currentCallSessionId = sessionId
        currentCallDisplayName = displayName.trim().ifBlank { currentDisplayName }
        processedSignalIds.clear()

        _activeCallRoomId.value = room.id
        _activeCallRoomTitle.value = room.title
        _isCallMinimized.value = false
        _isMicOn.value = audioGranted
        _isCameraOn.value = cameraGranted
        _isDeafened.value = false
        _focusedParticipantUid.value = null

        webRtcManager.startLocalMedia(
            micEnabled = audioGranted,
            cameraEnabled = cameraGranted,
            deafened = false
        )

        callSignalsJob = viewModelScope.launch {
            repo.observeIncomingSignals(cid, room.id, localCardId, sessionId, joinedAtMs)
                .catch { /* ignored if room left */ }
                .collect { sig ->
                    if (sig.id.isNotBlank() && processedSignalIds.add(sig.id)) {
                        webRtcManager.handleIncomingSignal(
                            localUid = localCardId,
                            fromUid = sig.fromUid,
                            fromSessionId = sig.fromSessionId,
                            type = sig.type,
                            payloadJson = sig.payload
                        )
                    }
                }
        }

        callPeersSyncJob = viewModelScope.launch {
            callParticipants.collect { participants ->
                val remoteSessions = participants
                    .filter { it.userId.isNotBlank() && it.userId != localCardId }
                    .associate { it.userId to it.sessionId }
                webRtcManager.syncPeers(localCardId, remoteSessions)
            }
        }

        viewModelScope.launch {
            delay(200L)
            if (_activeCallRoomId.value != room.id || currentCallSessionId != sessionId) return@launch
            repo.upsertCallParticipant(
                classId = cid,
                roomId = room.id,
                cardId = localCardId,
                sessionId = sessionId,
                displayName = currentCallDisplayName,
                micOn = _isMicOn.value,
                cameraOn = _isCameraOn.value,
                deafened = _isDeafened.value,
                speaking = false
            ).onFailure { _classError.value = it.localizedMessage }
        }

        callHeartbeatJob = viewModelScope.launch {
            var pulse = false
            while (isActive) {
                delay(8_000L)
                val activeRid = _activeCallRoomId.value ?: break
                pulse = !pulse && _isMicOn.value && !_isDeafened.value
                try {
                    repo.upsertCallParticipant(
                        classId = cid,
                        roomId = activeRid,
                        cardId = localCardId,
                        sessionId = sessionId,
                        displayName = currentCallDisplayName,
                        micOn = _isMicOn.value,
                        cameraOn = _isCameraOn.value,
                        deafened = _isDeafened.value,
                        speaking = pulse
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
        }
    }

    fun toggleMic() {
        val next = !_isMicOn.value
        _isMicOn.value = next
        if (next && _isDeafened.value) {
            _isDeafened.value = false
            webRtcManager.setDeafened(false)
        }
        webRtcManager.setMicEnabled(next)
        pushParticipantState()
    }

    fun toggleCamera() {
        val next = !_isCameraOn.value
        if (next && ContextCompat.checkSelfPermission(
                getApplication(),
                Manifest.permission.CAMERA
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        _isCameraOn.value = next
        webRtcManager.setCameraEnabled(next)
        pushParticipantState()
    }

    fun toggleDeafen() {
        val next = !_isDeafened.value
        _isDeafened.value = next
        if (next) {
            _isMicOn.value = false
            webRtcManager.setMicEnabled(false)
        }
        webRtcManager.setDeafened(next)
        pushParticipantState()
    }

    fun switchCamera() {
        if (ContextCompat.checkSelfPermission(
                getApplication(),
                Manifest.permission.CAMERA
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        webRtcManager.switchCamera()
        if (!_isCameraOn.value) {
            _isCameraOn.value = true
            pushParticipantState()
        }
    }

    fun toggleFocusParticipant(uid: String) {
        _focusedParticipantUid.value = if (_focusedParticipantUid.value == uid) null else uid
    }

    fun setCallMinimized(minimized: Boolean) {
        _isCallMinimized.value = minimized
    }

    private fun pushParticipantState() {
        val cid = currentCallClassId
        val cardId = currentCallCardId
        val sid = currentCallSessionId
        val rid = _activeCallRoomId.value ?: return
        if (cid.isBlank() || cardId.isBlank()) return
        viewModelScope.launch {
            repo.upsertCallParticipant(
                classId = cid,
                roomId = rid,
                cardId = cardId,
                sessionId = sid,
                displayName = currentCallDisplayName,
                micOn = _isMicOn.value,
                cameraOn = _isCameraOn.value,
                deafened = _isDeafened.value,
                speaking = false
            )
        }
    }

    fun leaveCall() {
        val cid = currentCallClassId
        val cardId = currentCallCardId
        val sid = currentCallSessionId
        val rid = _activeCallRoomId.value

        callSignalsJob?.cancel()
        callPeersSyncJob?.cancel()
        callHeartbeatJob?.cancel()
        callSignalsJob = null
        callPeersSyncJob = null
        callHeartbeatJob = null
        currentCallSessionId = ""

        _activeCallRoomId.value = null
        _activeCallRoomTitle.value = ""
        _isCallMinimized.value = false
        _focusedParticipantUid.value = null
        processedSignalIds.clear()

        webRtcManager.releaseAll()

        if (cid.isNotBlank() && cardId.isNotBlank() && !rid.isNullOrBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                repo.removeCallParticipant(cid, rid, cardId, sid)
            }
        }
    }

    override fun onCleared() {
        val cid = currentCallClassId
        val cardId = currentCallCardId
        val sid = currentCallSessionId
        val rid = _activeCallRoomId.value
        callSignalsJob?.cancel()
        callPeersSyncJob?.cancel()
        callHeartbeatJob?.cancel()
        webRtcManager.destroyCompletely()
        if (cid.isNotBlank() && cardId.isNotBlank() && !rid.isNullOrBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                repo.removeCallParticipant(cid, rid, cardId, sid)
            }
        }
        super.onCleared()
    }
}

package com.example.data.classroom

import android.content.Context
import android.util.Base64
import android.util.Log
import com.example.ui.localization.AppL10nClass
import com.example.ui.localization.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class PassportClassBinding(
    val cardId: String = "",
    val classId: String = "",
    val inviteCode: String = "",
    val inviteSecret: String = "",
    val restObjectId: String = "",
    val updatedAtMs: Long = 0L
)

data class ClassStateBundle(
    val classroom: FirestoreClassroom? = null,
    val members: List<FirestoreClassMember> = emptyList(),
    val messages: List<FirestoreClassMessage> = emptyList(),
    val ideas: List<FirestoreClassIdea> = emptyList(),
    val memes: List<FirestoreClassMeme> = emptyList(),
    val callRooms: List<FirestoreCallRoom> = emptyList(),
    val roomParticipants: Map<String, List<FirestoreCallParticipant>> = emptyMap(),
    val memberTombstones: Map<String, Long> = emptyMap()
)

class ClassroomRepository(private val context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient = PersistentServerConfig.createResilientClient()
    private val sseClient = PersistentServerConfig.createSseClient()

    private val _activeBinding = MutableStateFlow<PassportClassBinding?>(null)
    val activeBinding: Flow<PassportClassBinding?> = _activeBinding.asStateFlow()

    private val bindingEpoch = AtomicLong(0L)
    private val membershipMutex = Mutex()
    private val directoryMutex = Mutex()
    private val snapshotMutex = Mutex()

    private sealed class CodeLookupResult {
        data class Found(val info: JSONObject) : CodeLookupResult()
        data object Expired : CodeLookupResult()
        data object NotFound : CodeLookupResult()
    }

    suspend fun syncBindingForPassport(rawCardId: String): PassportClassBinding? {
        val cardId = normalizeCardId(rawCardId)
        if (cardId.isBlank()) {
            bindingEpoch.incrementAndGet()
            _activeBinding.value = null
            return null
        }

        val startEpoch = bindingEpoch.get()
        val local = readLocalBinding(cardId)
        if (bindingEpoch.get() == startEpoch) {
            _activeBinding.value = local
        }

        val remote = withContext(Dispatchers.IO) { fetchRemoteBinding(cardId) }
        if (bindingEpoch.get() != startEpoch) {
            return _activeBinding.value
        }

        val currentLocal = readLocalBinding(cardId)
        val chosen = when {
            remote == null -> currentLocal
            currentLocal == null -> remote
            remote.updatedAtMs > currentLocal.updatedAtMs -> remote
            else -> currentLocal
        }
        if (bindingEpoch.get() != startEpoch) {
            return _activeBinding.value
        }
        if (chosen != null) {
            saveLocalBinding(chosen)
            _activeBinding.value = chosen
        }
        return chosen
    }

    suspend fun createClass(
        cardId: String,
        name: String,
        description: String,
        displayName: String,
        roleLabel: String,
        language: AppLanguage
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        val cleanCardId = normalizeCardId(cardId)
        if (cleanCardId.length < 4) {
            return@withContext Result.failure(IllegalStateException(AppL10nClass.authGateTitle(language)))
        }
        val cleanName = name.trim().take(80)
        val cleanDesc = description.trim().take(300)
        val cleanOwnerName = displayName.trim().ifBlank { "Student" }.take(100)
        if (cleanName.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Class name required"))
        }

        membershipMutex.withLock {
            try {
                bindingEpoch.incrementAndGet()

                // Single active class per user: leave previous class first
                val prev = _activeBinding.value?.takeIf { it.cardId == cleanCardId }
                    ?: readLocalBinding(cleanCardId)
                    ?: fetchRemoteBinding(cleanCardId)
                if (prev != null && prev.classId.isNotBlank()) {
                    leaveClassLocked(prev.classId, cleanCardId, prev.restObjectId)
                }

                // Prefer permanent Worker+KV backend when configured
                if (PersistentServerConfig.isCustomServerConfigured()) {
                    val workerRes = createClassOnWorker(
                        cardId = cleanCardId,
                        name = cleanName,
                        description = cleanDesc,
                        displayName = cleanOwnerName,
                        roleLabel = roleLabel.take(40),
                        generalRoomTitle = AppL10nClass.defaultGeneralRoomTitle(language)
                    )
                    if (workerRes != null) {
                        val (wClassId, wCode, wBundle) = workerRes
                        val wBinding = PassportClassBinding(
                            cardId = cleanCardId,
                            classId = wClassId,
                            inviteCode = wCode,
                            inviteSecret = wBundle.classroom?.inviteSecret.orEmpty(),
                            restObjectId = "",
                            updatedAtMs = ServerClock.nowMs()
                        )
                        saveLocalSnapshot(wClassId, wBundle)
                        saveLocalBinding(wBinding)
                        bindingEpoch.incrementAndGet()
                        _activeBinding.value = wBinding
                        return@withLock Result.success(wClassId to wCode)
                    }
                }

                // Generate class-scoped secret and deterministic 6-hour rotating 6-digit code
                val now = ServerClock.nowMs()
                val slot = InviteCodeRotator.slotForTime(now)
                val codeExpiresAtMs = InviteCodeRotator.slotExpiresAtMs(slot)
                val existingDir = readDirectorySync()
                val existingCodes = existingDir?.optJSONObject("codes")
                var chosenSecret = ""
                var chosenCode = ""
                repeat(10) {
                    val candidateSecret = InviteCodeRotator.generateSecret()
                    val candidateCode = InviteCodeRotator.codeForSlot(candidateSecret, slot)
                    val takenInDir = existingCodes?.has(candidateCode) == true && !isCodeEntryExpired(existingCodes.optJSONObject(candidateCode), now)
                    if (!takenInDir) {
                        chosenSecret = candidateSecret
                        chosenCode = candidateCode
                        return@repeat
                    }
                }
                if (chosenCode.isEmpty() || chosenSecret.isEmpty()) {
                    return@withLock Result.failure(IllegalStateException("Could not allocate 6-digit code"))
                }

                val classId = UUID.randomUUID().toString().replace("-", "").take(20)
                val generalRoom = FirestoreCallRoom(
                    id = "general",
                    title = AppL10nClass.defaultGeneralRoomTitle(language),
                    createdBy = cleanCardId,
                    isVideoEnabled = true,
                    createdAtMs = now,
                    updatedAtMs = now
                )
                val ownerMember = FirestoreClassMember(
                    id = cleanCardId,
                    userId = cleanCardId,
                    displayName = cleanOwnerName,
                    roleLabel = roleLabel.take(40),
                    isOwner = true,
                    joinedAtMs = now,
                    updatedAtMs = now
                )
                var classroom = FirestoreClassroom(
                    id = classId,
                    name = cleanName,
                    description = cleanDesc,
                    inviteCode = chosenCode,
                    inviteSecret = chosenSecret,
                    codeExpiresAtMs = codeExpiresAtMs,
                    ownerId = cleanCardId,
                    ownerName = cleanOwnerName,
                    memberCount = 1,
                    restObjectId = "",
                    createdAtMs = now,
                    updatedAtMs = now
                )

                val initialBundle = ClassStateBundle(
                    classroom = classroom,
                    members = listOf(ownerMember),
                    callRooms = listOf(generalRoom)
                )

                // Retry creating persistent REST snapshot so restObjectId is never blank
                val restObjectId = createRestSnapshotWithRetry(initialBundle).orEmpty()
                classroom = classroom.copy(restObjectId = restObjectId)
                val persistedBundle = initialBundle.copy(classroom = classroom)
                if (restObjectId.isNotBlank()) {
                    updateRestSnapshot(restObjectId, persistedBundle)
                }

                val snapNtfyOk = publishSnapshotNtfy(classId, persistedBundle)

                val codeJson = buildCodeJson(
                    code = chosenCode,
                    classId = classId,
                    className = cleanName,
                    ownerId = cleanCardId,
                    ownerName = cleanOwnerName,
                    restObjectId = restObjectId,
                    inviteSecret = chosenSecret,
                    slot = slot,
                    expiresAtMs = codeExpiresAtMs,
                    now = now
                )
                val classMetaJson = buildClassMetaJson(
                    classId = classId,
                    className = cleanName,
                    ownerId = cleanCardId,
                    ownerName = cleanOwnerName,
                    restObjectId = restObjectId,
                    inviteSecret = chosenSecret,
                    updatedAtMs = now
                )
                val binding = PassportClassBinding(
                    cardId = cleanCardId,
                    classId = classId,
                    inviteCode = chosenCode,
                    inviteSecret = chosenSecret,
                    restObjectId = restObjectId,
                    updatedAtMs = now
                )

                val dirSaved = mutateDirectory(
                    verify = { data ->
                        val hasCls = data.optJSONObject("classes")?.optJSONObject(classId) != null
                        val hasCode = data.optJSONObject("codes")?.optJSONObject(chosenCode)
                            ?.optString("classId") == classId
                        hasCls && hasCode
                    }
                ) { data ->
                    pruneExpiredCodes(data, now)
                    data.optJSONObject("classes")?.put(classId, classMetaJson)
                    data.optJSONObject("codes")?.put(chosenCode, codeJson)
                    data.optJSONObject("bindings")?.put(hashToken(cleanCardId), bindingToJson(binding))
                }
                val codeNtfyOk = publishNtfy(codeTopic(chosenCode), codeJson.toString(), "Tablics Class Code")
                publishBindingNtfy(binding)

                if ((restObjectId.isBlank() && !snapNtfyOk) || (!dirSaved && !codeNtfyOk)) {
                    return@withLock Result.failure(IllegalStateException("Could not save class on server"))
                }

                saveLocalSnapshot(classId, persistedBundle)
                saveLocalBinding(binding)
                bindingEpoch.incrementAndGet()
                _activeBinding.value = binding

                Result.success(classId to chosenCode)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "createClass failed", e)
                Result.failure(e)
            }
        }
    }

    suspend fun joinClassByCode(
        cardId: String,
        rawCode: String,
        displayName: String,
        roleLabel: String,
        language: AppLanguage
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanCardId = normalizeCardId(cardId)
        if (cleanCardId.length < 4) {
            return@withContext Result.failure(IllegalStateException(AppL10nClass.authGateTitle(language)))
        }
        val code = rawCode.filter { it.isDigit() }
        if (code.length != 6) {
            return@withContext Result.failure(IllegalArgumentException(AppL10nClass.invalidCodeError(language)))
        }
        val cleanName = displayName.trim().ifBlank { "Student" }.take(100)

        membershipMutex.withLock {
            try {
                bindingEpoch.incrementAndGet()

                val codeInfo = when (val lookup = lookupInviteCode(code)) {
                    is CodeLookupResult.Found -> lookup.info
                    is CodeLookupResult.Expired -> return@withLock Result.failure(
                        IllegalStateException(AppL10nClass.classCodeExpiredError(language))
                    )
                    is CodeLookupResult.NotFound -> return@withLock Result.failure(
                        IllegalStateException(AppL10nClass.classCodeNotFoundError(language))
                    )
                }
                val classId = codeInfo.optString("classId", "")
                val className = codeInfo.optString("className", "")
                val ownerId = codeInfo.optString("ownerId", "")
                val ownerName = codeInfo.optString("ownerName", "")
                var restObjectId = codeInfo.optString("restObjectId", "")
                val inviteSecret = ensureInviteSecret(
                    classId = classId,
                    ownerId = ownerId,
                    rawSecret = codeInfo.optString("inviteSecret", "")
                )
                if (classId.isBlank()) {
                    return@withLock Result.failure(
                        IllegalStateException(AppL10nClass.classCodeNotFoundError(language))
                    )
                }

                // Single active class per user: leave previous class if switching
                val prev = _activeBinding.value?.takeIf { it.cardId == cleanCardId }
                    ?: readLocalBinding(cleanCardId)
                    ?: fetchRemoteBinding(cleanCardId)
                if (prev != null && prev.classId.isNotBlank() && prev.classId != classId) {
                    leaveClassLocked(prev.classId, cleanCardId, prev.restObjectId)
                }

                // Prefer permanent Worker+KV join when configured
                if (PersistentServerConfig.isCustomServerConfigured()) {
                    val workerJoin = joinClassOnWorker(
                        code = code,
                        cardId = cleanCardId,
                        displayName = cleanName,
                        roleLabel = roleLabel.take(40)
                    )
                    if (workerJoin != null) {
                        val (wBundle, wClassName) = workerJoin
                        val wBinding = PassportClassBinding(
                            cardId = cleanCardId,
                            classId = classId,
                            inviteCode = wBundle.classroom?.inviteCode.orEmpty().ifBlank { code },
                            inviteSecret = wBundle.classroom?.inviteSecret.orEmpty().ifBlank { inviteSecret },
                            restObjectId = "",
                            updatedAtMs = ServerClock.nowMs()
                        )
                        saveLocalSnapshot(classId, wBundle)
                        saveLocalBinding(wBinding)
                        bindingEpoch.incrementAndGet()
                        _activeBinding.value = wBinding
                        return@withLock Result.success(wClassName.ifBlank { className.ifBlank { classId } })
                    }
                }

                val now = ServerClock.nowMs()
                val slot = InviteCodeRotator.slotForTime(now)
                val customCodeFromLookup = codeInfo.optString("customInviteCode", "").trim()
                val customExpFromLookup = codeInfo.optLong("customCodeExpiresAtMs", 0L)
                val (activeCode, expiresAtMs) = InviteCodeRotator.resolveActiveCode(
                    secret = inviteSecret,
                    customCode = customCodeFromLookup,
                    customExpiresAtMs = customExpFromLookup,
                    nowMs = now
                )
                val member = FirestoreClassMember(
                    id = cleanCardId,
                    userId = cleanCardId,
                    displayName = cleanName,
                    roleLabel = roleLabel.take(40),
                    isOwner = ownerId == cleanCardId,
                    joinedAtMs = now,
                    updatedAtMs = now
                )

                val fallbackBundle = ClassStateBundle(
                    classroom = FirestoreClassroom(
                        id = classId,
                        name = className.ifBlank { "Class $activeCode" },
                        inviteCode = activeCode,
                        inviteSecret = inviteSecret,
                        codeExpiresAtMs = expiresAtMs,
                        customInviteCode = if (customExpFromLookup > now) customCodeFromLookup else "",
                        customCodeExpiresAtMs = if (customExpFromLookup > now) customExpFromLookup else 0L,
                        ownerId = ownerId,
                        ownerName = ownerName,
                        memberCount = 1,
                        restObjectId = restObjectId,
                        createdAtMs = now,
                        updatedAtMs = now
                    ),
                    members = listOf(member),
                    callRooms = listOf(
                        FirestoreCallRoom(
                            id = "general",
                            title = AppL10nClass.defaultGeneralRoomTitle(language),
                            createdBy = ownerId.ifBlank { cleanCardId },
                            isVideoEnabled = true,
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                )

                var updatedBundle = mutateRemoteClassSnapshot(
                    classId = classId,
                    restObjectId = restObjectId,
                    fallback = fallbackBundle,
                    saveLocally = true
                ) { base ->
                    val existingMember = base.members.firstOrNull { it.userId == cleanCardId }
                    val mergedMember = member.copy(joinedAtMs = existingMember?.joinedAtMs ?: now)
                    val mergedMembers = (base.members.filterNot { it.userId == cleanCardId } + mergedMember)
                        .sortedBy { it.joinedAtMs }
                    val nextTombstones = base.memberTombstones - cleanCardId
                    base.copy(
                        classroom = (base.classroom ?: fallbackBundle.classroom)?.let { cls ->
                            cls.copy(
                                inviteCode = activeCode,
                                inviteSecret = inviteSecret,
                                codeExpiresAtMs = expiresAtMs,
                                memberCount = mergedMembers.size,
                                restObjectId = restObjectId.ifBlank { cls.restObjectId },
                                updatedAtMs = maxOf(cls.updatedAtMs, now)
                            )
                        },
                        members = mergedMembers,
                        memberTombstones = nextTombstones
                    )
                } ?: fallbackBundle

                // Self-heal missing restObjectId so future reads and members always persist
                var healedRestId = updatedBundle.classroom?.restObjectId.orEmpty().ifBlank { restObjectId }
                if (healedRestId.isBlank()) {
                    healedRestId = createRestSnapshotWithRetry(updatedBundle).orEmpty()
                    if (healedRestId.isNotBlank()) {
                        updatedBundle = updatedBundle.copy(
                            classroom = updatedBundle.classroom?.copy(restObjectId = healedRestId, updatedAtMs = now)
                        )
                        updateRestSnapshot(healedRestId, updatedBundle)
                        publishMetaEvent(classId, cleanCardId, healedRestId, inviteSecret, activeCode, expiresAtMs, now)
                    }
                }
                restObjectId = healedRestId

                saveLocalSnapshot(classId, updatedBundle)

                val joinEv = JSONObject().apply {
                    put("evType", "MEMBER_JOIN")
                    put("evId", UUID.randomUUID().toString())
                    put("classId", classId)
                    put("actorId", cleanCardId)
                    put("ts", now)
                    put("displayName", cleanName)
                    put("roleLabel", roleLabel.take(40))
                }
                publishEvent(classId, joinEv)

                val binding = PassportClassBinding(
                    cardId = cleanCardId,
                    classId = classId,
                    inviteCode = activeCode,
                    inviteSecret = inviteSecret,
                    restObjectId = restObjectId,
                    updatedAtMs = now
                )
                val finalCls = updatedBundle.classroom
                val classMetaJson = buildClassMetaJson(
                    classId = classId,
                    className = finalCls?.name.orEmpty().ifBlank { className },
                    ownerId = finalCls?.ownerId.orEmpty().ifBlank { ownerId },
                    ownerName = finalCls?.ownerName.orEmpty().ifBlank { ownerName },
                    restObjectId = restObjectId,
                    inviteSecret = inviteSecret,
                    updatedAtMs = now
                )
                val codeJson = buildCodeJson(
                    code = activeCode,
                    classId = classId,
                    className = finalCls?.name.orEmpty().ifBlank { className },
                    ownerId = finalCls?.ownerId.orEmpty().ifBlank { ownerId },
                    ownerName = finalCls?.ownerName.orEmpty().ifBlank { ownerName },
                    restObjectId = restObjectId,
                    inviteSecret = inviteSecret,
                    slot = slot,
                    expiresAtMs = expiresAtMs,
                    now = now
                )
                saveLocalBinding(binding)
                mutateDirectory(
                    verify = { data ->
                        data.optJSONObject("bindings")?.optJSONObject(hashToken(cleanCardId))
                            ?.optString("classId") == classId
                    }
                ) { data ->
                    pruneExpiredCodes(data, now)
                    data.optJSONObject("classes")?.put(classId, classMetaJson)
                    data.optJSONObject("codes")?.put(activeCode, codeJson)
                    data.optJSONObject("bindings")?.put(hashToken(cleanCardId), bindingToJson(binding))
                }
                publishNtfy(codeTopic(activeCode), codeJson.toString(), "Tablics Class Code")
                publishBindingNtfy(binding)
                bindingEpoch.incrementAndGet()
                _activeBinding.value = binding

                Result.success(finalCls?.name?.ifBlank { className } ?: className.ifBlank { classId })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "joinClassByCode failed", e)
                Result.failure(e)
            }
        }
    }

    suspend fun leaveClass(
        classId: String,
        cardId: String,
        restObjectId: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanCardId = normalizeCardId(cardId)
        membershipMutex.withLock {
            leaveClassLocked(classId, cleanCardId, restObjectId)
        }
    }

    private suspend fun leaveClassLocked(
        classId: String,
        cleanCardId: String,
        restObjectId: String
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            bindingEpoch.incrementAndGet()

            val cachedRestId = restObjectId.ifBlank {
                readLocalSnapshot(classId)?.classroom?.restObjectId.orEmpty()
            }
            val cachedInviteCode = _activeBinding.value?.takeIf { it.classId == classId }?.inviteCode
                ?: readLocalBinding(cleanCardId)?.takeIf { it.classId == classId }?.inviteCode.orEmpty()

            if (classId.isNotBlank()) {
                prefs.edit().remove("snap_$classId").apply()
            }

            val cleared = if (cleanCardId.isNotBlank()) {
                PassportClassBinding(
                    cardId = cleanCardId,
                    classId = "",
                    inviteCode = "",
                    restObjectId = "",
                    updatedAtMs = now
                ).also { b ->
                    saveLocalBinding(b)
                    _activeBinding.value = b
                }
            } else {
                null
            }

            if (cleared != null) {
                mutateDirectory { data ->
                    data.optJSONObject("bindings")?.put(hashToken(cleanCardId), bindingToJson(cleared))
                }
                publishBindingNtfy(cleared)
            }

            if (classId.isNotBlank() && cleanCardId.isNotBlank()) {
                val leaveEv = JSONObject().apply {
                    put("evType", "MEMBER_LEAVE")
                    put("evId", UUID.randomUUID().toString())
                    put("classId", classId)
                    put("actorId", cleanCardId)
                    put("ts", now)
                }
                publishEvent(classId, leaveEv)

                val effectiveRestId = cachedRestId.ifBlank {
                    if (cachedInviteCode.length == 6) {
                        (lookupInviteCode(cachedInviteCode) as? CodeLookupResult.Found)
                            ?.info?.optString("restObjectId", "").orEmpty()
                    } else {
                        ""
                    }
                }
                if (effectiveRestId.isNotBlank()) {
                    mutateRemoteClassSnapshot(
                        classId = classId,
                        restObjectId = effectiveRestId,
                        saveLocally = false
                    ) { snap ->
                        val nextMembers = snap.members.filterNot { it.userId == cleanCardId }
                        val nextTombstones = snap.memberTombstones + (cleanCardId to now)
                        snap.copy(
                            classroom = snap.classroom?.copy(
                                memberCount = nextMembers.size,
                                updatedAtMs = maxOf(snap.classroom.updatedAtMs, now)
                            ),
                            members = nextMembers,
                            memberTombstones = nextTombstones
                        )
                    }
                }
            }

            bindingEpoch.incrementAndGet()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun changeClassCode(
        classId: String,
        cardId: String,
        requestedCustomCode: String?,
        language: AppLanguage
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanClassId = classId.trim()
        val cleanCardId = normalizeCardId(cardId)
        if (cleanClassId.isBlank() || cleanCardId.length < 4) {
            return@withContext Result.failure(IllegalStateException(AppL10nClass.authGateTitle(language)))
        }
        val customClean = requestedCustomCode?.filter { it.isDigit() }
        if (customClean != null && !InviteCodeRotator.isValidSixDigitCode(customClean)) {
            return@withContext Result.failure(IllegalArgumentException(AppL10nClass.invalidCodeError(language)))
        }

        membershipMutex.withLock {
            try {
                val base = fetchClassBaseline(cleanClassId, resolveRestObjectId(cleanClassId))
                    ?: readLocalSnapshot(cleanClassId)?.takeIf { it.classroom?.id == cleanClassId }
                    ?: return@withLock Result.failure(IllegalStateException("Class not found"))
                val cls = base.classroom
                    ?: return@withLock Result.failure(IllegalStateException("Class not found"))

                if (cls.ownerId.isNotBlank() && normalizeCardId(cls.ownerId) != cleanCardId) {
                    return@withLock Result.failure(
                        IllegalStateException(AppL10nClass.onlyOwnerCanChangeCodeError(language))
                    )
                }

                // 1. Try dedicated Worker endpoint if available (returns 404 on older deployed worker.js)
                if (PersistentServerConfig.isCustomServerConfigured()) {
                    when (val wRes = changeCodeOnWorker(cleanClassId, cleanCardId, customClean)) {
                        is WorkerCodeChangeResult.Success -> {
                            val updatedBundle = wRes.bundle
                            val newCls = updatedBundle.classroom ?: cls
                            val newBinding = PassportClassBinding(
                                cardId = cleanCardId,
                                classId = cleanClassId,
                                inviteCode = wRes.inviteCode,
                                inviteSecret = newCls.inviteSecret,
                                restObjectId = newCls.restObjectId,
                                updatedAtMs = ServerClock.nowMs()
                            )
                            saveLocalSnapshot(cleanClassId, updatedBundle)
                            saveLocalBinding(newBinding)
                            publishMetaEvent(
                                classId = cleanClassId,
                                actorId = cleanCardId,
                                restObjectId = newCls.restObjectId,
                                inviteSecret = newCls.inviteSecret,
                                inviteCode = wRes.inviteCode,
                                codeExpiresAtMs = newCls.codeExpiresAtMs,
                                customInviteCode = newCls.customInviteCode,
                                customCodeExpiresAtMs = newCls.customCodeExpiresAtMs,
                                now = ServerClock.nowMs()
                            )
                            publishNtfy(
                                codeTopic(wRes.inviteCode),
                                buildCodeJson(
                                    code = wRes.inviteCode,
                                    classId = cleanClassId,
                                    className = newCls.name,
                                    ownerId = newCls.ownerId,
                                    ownerName = newCls.ownerName,
                                    restObjectId = newCls.restObjectId,
                                    inviteSecret = newCls.inviteSecret,
                                    slot = InviteCodeRotator.slotForTime(ServerClock.nowMs()),
                                    expiresAtMs = newCls.codeExpiresAtMs,
                                    now = ServerClock.nowMs(),
                                    customInviteCode = newCls.customInviteCode,
                                    customCodeExpiresAtMs = newCls.customCodeExpiresAtMs
                                ).toString(),
                                "Tablics Class Code"
                            )
                            bindingEpoch.incrementAndGet()
                            _activeBinding.value = newBinding
                            return@withLock Result.success(wRes.inviteCode)
                        }
                        is WorkerCodeChangeResult.Conflict -> {
                            return@withLock Result.failure(
                                IllegalStateException(AppL10nClass.codeAlreadyUsedError(language))
                            )
                        }
                        is WorkerCodeChangeResult.Forbidden -> {
                            return@withLock Result.failure(
                                IllegalStateException(AppL10nClass.onlyOwnerCanChangeCodeError(language))
                            )
                        }
                        is WorkerCodeChangeResult.InvalidCode -> {
                            return@withLock Result.failure(
                                IllegalArgumentException(AppL10nClass.invalidCodeError(language))
                            )
                        }
                        is WorkerCodeChangeResult.Unavailable -> Unit
                    }
                }

                // 2. Resilient fallback (works even if Worker hasn't been redeployed with /code yet)
                val now = ServerClock.nowMs()
                val slot = InviteCodeRotator.slotForTime(now)
                val existingDir = readDirectorySync()
                val existingCodes = existingDir?.optJSONObject("codes")
                val existingClasses = existingDir?.optJSONObject("classes")

                var nextSecret = ensureInviteSecret(cleanClassId, cls.ownerId, cls.inviteSecret)
                var nextCustomCode = ""
                var nextCustomExp = 0L
                var nextCode = ""
                var nextExpiresAt = InviteCodeRotator.slotExpiresAtMs(slot)

                if (customClean != null) {
                    val takenByCode = existingCodes?.optJSONObject(customClean)?.let { entry ->
                        entry.optString("classId", "") != cleanClassId && !isCodeEntryExpired(entry, now)
                    } == true
                    val takenByClass = existingClasses?.let { classesObj ->
                        val keys = classesObj.keys()
                        var clash = false
                        while (keys.hasNext()) {
                            val cid = keys.next()
                            if (cid == cleanClassId) continue
                            val meta = classesObj.optJSONObject(cid) ?: continue
                            val cCode = meta.optString("customInviteCode", "")
                            val cExp = meta.optLong("customCodeExpiresAtMs", 0L)
                            val s = meta.optString("inviteSecret", "")
                            if ((cCode == customClean && cExp > now) ||
                                (s.isNotBlank() && InviteCodeRotator.isCodeValid(s, customClean, now))
                            ) {
                                clash = true
                                break
                            }
                        }
                        clash
                    } == true
                    if (takenByCode || takenByClass) {
                        return@withLock Result.failure(
                            IllegalStateException(AppL10nClass.codeAlreadyUsedError(language))
                        )
                    }
                    nextCustomCode = customClean
                    nextCustomExp = now + InviteCodeRotator.ROTATION_INTERVAL_MS
                    nextCode = customClean
                    nextExpiresAt = nextCustomExp
                } else {
                    repeat(10) {
                        val candidateSecret = InviteCodeRotator.generateSecret()
                        val candidateCode = InviteCodeRotator.codeForSlot(candidateSecret, slot)
                        val taken = existingCodes?.has(candidateCode) == true &&
                            !isCodeEntryExpired(existingCodes.optJSONObject(candidateCode), now)
                        if (!taken && candidateCode != cls.inviteCode) {
                            nextSecret = candidateSecret
                            nextCode = candidateCode
                            return@repeat
                        }
                    }
                    if (nextCode.isEmpty()) {
                        nextSecret = InviteCodeRotator.generateSecret()
                        nextCode = InviteCodeRotator.codeForSlot(nextSecret, slot)
                    }
                }

                val oldCode = cls.inviteCode
                val restId = cls.restObjectId.ifBlank { resolveRestObjectId(cleanClassId) }
                val updatedBundle = mutateRemoteClassSnapshot(
                    classId = cleanClassId,
                    restObjectId = restId,
                    fallback = base,
                    saveLocally = true
                ) { snap ->
                    val baseCls = snap.classroom ?: cls
                    snap.copy(
                        classroom = baseCls.copy(
                            inviteCode = nextCode,
                            inviteSecret = nextSecret,
                            codeExpiresAtMs = nextExpiresAt,
                            customInviteCode = nextCustomCode,
                            customCodeExpiresAtMs = nextCustomExp,
                            restObjectId = restId.ifBlank { baseCls.restObjectId },
                            updatedAtMs = maxOf(baseCls.updatedAtMs, now)
                        )
                    )
                } ?: base.copy(
                    classroom = cls.copy(
                        inviteCode = nextCode,
                        inviteSecret = nextSecret,
                        codeExpiresAtMs = nextExpiresAt,
                        customInviteCode = nextCustomCode,
                        customCodeExpiresAtMs = nextCustomExp,
                        updatedAtMs = maxOf(cls.updatedAtMs, now)
                    )
                )

                val finalCls = updatedBundle.classroom ?: cls
                val newBinding = PassportClassBinding(
                    cardId = cleanCardId,
                    classId = cleanClassId,
                    inviteCode = nextCode,
                    inviteSecret = nextSecret,
                    restObjectId = finalCls.restObjectId,
                    updatedAtMs = now
                )
                val codeJson = buildCodeJson(
                    code = nextCode,
                    classId = cleanClassId,
                    className = finalCls.name,
                    ownerId = finalCls.ownerId,
                    ownerName = finalCls.ownerName,
                    restObjectId = finalCls.restObjectId,
                    inviteSecret = nextSecret,
                    slot = slot,
                    expiresAtMs = nextExpiresAt,
                    now = now,
                    customInviteCode = nextCustomCode,
                    customCodeExpiresAtMs = nextCustomExp
                )
                val metaJson = buildClassMetaJson(
                    classId = cleanClassId,
                    className = finalCls.name,
                    ownerId = finalCls.ownerId,
                    ownerName = finalCls.ownerName,
                    restObjectId = finalCls.restObjectId,
                    inviteSecret = nextSecret,
                    updatedAtMs = now,
                    customInviteCode = nextCustomCode,
                    customCodeExpiresAtMs = nextCustomExp
                )
                mutateDirectory(
                    verify = { data ->
                        data.optJSONObject("codes")?.optJSONObject(nextCode)?.optString("classId") == cleanClassId
                    }
                ) { data ->
                    pruneExpiredCodes(data, now)
                    if (oldCode.length == 6 && oldCode != nextCode) {
                        val oldEntry = data.optJSONObject("codes")?.optJSONObject(oldCode)
                        if (oldEntry?.optString("classId") == cleanClassId) {
                            data.optJSONObject("codes")?.remove(oldCode)
                        }
                    }
                    data.optJSONObject("classes")?.put(cleanClassId, metaJson)
                    data.optJSONObject("codes")?.put(nextCode, codeJson)
                    data.optJSONObject("bindings")?.put(hashToken(cleanCardId), bindingToJson(newBinding))
                }
                publishNtfy(codeTopic(nextCode), codeJson.toString(), "Tablics Class Code")
                publishBindingNtfy(newBinding)
                publishMetaEvent(
                    classId = cleanClassId,
                    actorId = cleanCardId,
                    restObjectId = finalCls.restObjectId,
                    inviteSecret = nextSecret,
                    inviteCode = nextCode,
                    codeExpiresAtMs = nextExpiresAt,
                    customInviteCode = nextCustomCode,
                    customCodeExpiresAtMs = nextCustomExp,
                    now = now
                )
                saveLocalSnapshot(cleanClassId, updatedBundle)
                saveLocalBinding(newBinding)
                bindingEpoch.incrementAndGet()
                _activeBinding.value = newBinding
                Result.success(nextCode)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "changeClassCode failed", e)
                Result.failure(e)
            }
        }
    }

    fun observeClassState(classId: String, restObjectId: String): Flow<ClassStateBundle> {
        if (classId.isBlank()) return flow { emit(ClassStateBundle()) }

        return callbackFlow {
            val reducer = ClassStateReducer(expectedClassId = classId)
            val effectiveRestIdRef = AtomicReference(restObjectId)
            var lastPublishedSlot = -1L
            var lastPublishedRestId = ""
            var lastDirectorySyncMs = 0L

            suspend fun ensureRotationAndDirectory(currentBundle: ClassStateBundle) {
                val cls = currentBundle.classroom ?: return
                if (cls.id != classId) return
                val now = ServerClock.nowMs()
                val slot = InviteCodeRotator.slotForTime(now)
                val secret = ensureInviteSecret(cls.id, cls.ownerId, cls.inviteSecret)
                val (rotatedCode, expiresAtMs) = InviteCodeRotator.resolveActiveCode(
                    secret = secret,
                    customCode = cls.customInviteCode,
                    customExpiresAtMs = cls.customCodeExpiresAtMs,
                    nowMs = now
                )
                var restId = effectiveRestIdRef.get().ifBlank { cls.restObjectId }

                val codeChanged = cls.inviteCode != rotatedCode || cls.codeExpiresAtMs != expiresAtMs || cls.inviteSecret != secret
                var healedRestNow = false
                if (restId.isBlank() && !PersistentServerConfig.isCustomServerConfigured()) {
                    val created = createRestSnapshotWithRetry(
                        currentBundle.copy(
                            classroom = cls.copy(
                                inviteCode = rotatedCode,
                                inviteSecret = secret,
                                codeExpiresAtMs = expiresAtMs,
                                updatedAtMs = maxOf(cls.updatedAtMs, now)
                            )
                        )
                    ).orEmpty()
                    if (created.isNotBlank()) {
                        restId = created
                        effectiveRestIdRef.set(created)
                        healedRestNow = true
                    }
                } else if (restId.isNotBlank() && effectiveRestIdRef.get() != restId) {
                    effectiveRestIdRef.set(restId)
                }

                if (codeChanged || healedRestNow) {
                    val updatedCls = cls.copy(
                        inviteCode = rotatedCode,
                        inviteSecret = secret,
                        codeExpiresAtMs = expiresAtMs,
                        restObjectId = restId,
                        updatedAtMs = maxOf(cls.updatedAtMs, now)
                    )
                    val updatedSnap = currentBundle.copy(classroom = updatedCls)
                    reducer.applySnapshot(updatedSnap, isAuthoritativeRemote = false)
                    val merged = reducer.toBundle()
                    saveLocalSnapshot(classId, merged)
                    trySend(merged)
                    if (healedRestNow) {
                        updateRestSnapshot(restId, merged)
                    }
                    val active = _activeBinding.value
                    if (active != null && active.classId == classId && active.cardId.isNotBlank()) {
                        val updatedBinding = active.copy(
                            inviteCode = rotatedCode,
                            inviteSecret = secret,
                            restObjectId = restId.ifBlank { active.restObjectId },
                            updatedAtMs = now
                        )
                        saveLocalBinding(updatedBinding)
                        _activeBinding.value = updatedBinding
                    }
                }

                val needDirPublish = slot != lastPublishedSlot ||
                    (restId.isNotBlank() && restId != lastPublishedRestId) ||
                    (now - lastDirectorySyncMs > 2L * 60L * 60L * 1000L)

                if (needDirPublish && !PersistentServerConfig.isCustomServerConfigured()) {
                    lastDirectorySyncMs = now
                    val actorId = _activeBinding.value?.takeIf { it.classId == classId }?.cardId.orEmpty()
                    val metaJson = buildClassMetaJson(
                        classId = classId,
                        className = cls.name,
                        ownerId = cls.ownerId,
                        ownerName = cls.ownerName,
                        restObjectId = restId,
                        inviteSecret = secret,
                        updatedAtMs = now,
                        customInviteCode = cls.customInviteCode,
                        customCodeExpiresAtMs = cls.customCodeExpiresAtMs
                    )
                    val codeJson = buildCodeJson(
                        code = rotatedCode,
                        classId = classId,
                        className = cls.name,
                        ownerId = cls.ownerId,
                        ownerName = cls.ownerName,
                        restObjectId = restId,
                        inviteSecret = secret,
                        slot = slot,
                        expiresAtMs = expiresAtMs,
                        now = now,
                        customInviteCode = cls.customInviteCode,
                        customCodeExpiresAtMs = cls.customCodeExpiresAtMs
                    )
                    val activeB = _activeBinding.value?.takeIf { it.classId == classId && it.cardId.isNotBlank() }?.copy(
                        inviteCode = rotatedCode,
                        inviteSecret = secret,
                        restObjectId = restId,
                        updatedAtMs = now
                    )
                    val ok = mutateDirectory(
                        verify = { data ->
                            data.optJSONObject("classes")?.optJSONObject(classId) != null &&
                                data.optJSONObject("codes")?.optJSONObject(rotatedCode)?.optString("classId") == classId
                        }
                    ) { data ->
                        pruneExpiredCodes(data, now)
                        data.optJSONObject("classes")?.put(classId, metaJson)
                        data.optJSONObject("codes")?.put(rotatedCode, codeJson)
                        if (activeB != null) {
                            data.optJSONObject("bindings")?.put(hashToken(activeB.cardId), bindingToJson(activeB))
                        }
                    }
                    if (ok) {
                        lastPublishedSlot = slot
                        lastPublishedRestId = restId
                    }
                    publishNtfy(codeTopic(rotatedCode), codeJson.toString(), "Tablics Class Code")
                    if (healedRestNow && actorId.isNotBlank()) {
                        publishMetaEvent(
                            classId = classId,
                            actorId = actorId,
                            restObjectId = restId,
                            inviteSecret = secret,
                            inviteCode = rotatedCode,
                            codeExpiresAtMs = expiresAtMs,
                            now = now,
                            customInviteCode = cls.customInviteCode,
                            customCodeExpiresAtMs = cls.customCodeExpiresAtMs
                        )
                    }
                }
            }

            val reducerLock = Any()
            val lastWorkerEventTs = AtomicLong(0L)

            // 1. Instant local cache with live 6-hour rotated code applied immediately
            val localSnap = readLocalSnapshot(classId)
            if (localSnap != null && localSnap.classroom?.id == classId) {
                val decorated = applyLocalCodeRotation(localSnap)
                val initial = synchronized(reducerLock) {
                    reducer.applySnapshot(decorated, isAuthoritativeRemote = false)
                    reducer.toBundle()
                }
                initial.classroom?.restObjectId?.takeIf { it.isNotBlank() }?.let { effectiveRestIdRef.set(it) }
                trySend(initial)
            } else {
                trySend(ClassStateBundle())
            }

            // 2. Fetch authoritative baseline snapshot from server & self-heal directory/code
            val baselineBundle = withContext(Dispatchers.IO) {
                val baseline = fetchClassBaseline(classId, effectiveRestIdRef.get())
                if (baseline != null && baseline.classroom?.id == classId) {
                    baseline.classroom.restObjectId.takeIf { it.isNotBlank() }?.let { effectiveRestIdRef.set(it) }
                    val decorated = applyLocalCodeRotation(baseline)
                    val merged = synchronized(reducerLock) {
                        reducer.applySnapshot(decorated, isAuthoritativeRemote = true)
                        reducer.toBundle()
                    }
                    saveLocalSnapshot(classId, merged)
                    trySend(merged)
                }
                val current = synchronized(reducerLock) { reducer.toBundle() }
                ensureRotationAndDirectory(current)
                current
            }
            val latestMsgTs = baselineBundle.messages.maxOfOrNull { it.createdAtMs } ?: 0L
            lastWorkerEventTs.set(
                if (latestMsgTs > 0L) (latestMsgTs - 60_000L).coerceAtLeast(0L)
                else (ServerClock.nowMs() - 10 * 60_000L).coerceAtLeast(0L)
            )

            // 3. Periodic expiry tick for stale call participants (> 35s silent)
            val reaperJob = launch(Dispatchers.Default) {
                while (isActive) {
                    delay(8_000L)
                    val pruned = synchronized(reducerLock) {
                        if (reducer.pruneStaleCallParticipants(ServerClock.nowMs())) reducer.toBundle() else null
                    }
                    if (pruned != null) trySend(pruned)
                }
            }

            // 4. Periodic snapshot reconciliation + 6-hour code rotation check
            val restRefreshJob = launch(Dispatchers.IO) {
                while (isActive) {
                    delay(20_000L)
                    val currentRestId = effectiveRestIdRef.get()
                    val remoteSnap = fetchClassBaseline(classId, currentRestId)
                    if (remoteSnap != null && remoteSnap.classroom?.id == classId) {
                        remoteSnap.classroom.restObjectId.takeIf { it.isNotBlank() }?.let { effectiveRestIdRef.set(it) }
                        val decorated = applyLocalCodeRotation(remoteSnap)
                        val merged = synchronized(reducerLock) {
                            reducer.applySnapshot(decorated, isAuthoritativeRemote = true)
                            reducer.toBundle()
                        }
                        saveLocalSnapshot(classId, merged)
                        trySend(merged)
                    }
                    val cur = synchronized(reducerLock) { reducer.toBundle() }
                    ensureRotationAndDirectory(cur)
                }
            }

            // 5. Fast lightweight Worker events polling (delivers chat in ~1.8s even if ntfy.sh drops)
            val workerEventsJob = launch(Dispatchers.IO) {
                while (isActive) {
                    if (PersistentServerConfig.isCustomServerConfigured()) {
                        val sinceParam = (lastWorkerEventTs.get() - 5_000L).coerceAtLeast(0L)
                        val res = fetchWorkerEvents(classId, sinceParam)
                        if (res != null) {
                            val (events, serverTimeMs) = res
                            if (serverTimeMs > 0L) {
                                ServerClock.syncFromServerTimeMs(serverTimeMs)
                            }
                            if (events.isNotEmpty()) {
                                val updatedBundle = synchronized(reducerLock) {
                                    if (serverTimeMs > 0L) reducer.updateServerClockOffset(serverTimeMs)
                                    var changed = false
                                    var maxTs = lastWorkerEventTs.get()
                                    for (ev in events) {
                                        val evTs = ev.optLong("ts", 0L)
                                        if (evTs > maxTs) maxTs = evTs
                                        if (reducer.applyEvent(ev, serverTimeMs)) changed = true
                                    }
                                    lastWorkerEventTs.set(maxTs)
                                    if (changed) reducer.toBundle() else null
                                }
                                if (updatedBundle != null) {
                                    updatedBundle.classroom?.restObjectId?.takeIf { it.isNotBlank() }?.let {
                                        effectiveRestIdRef.set(it)
                                    }
                                    if (updatedBundle.classroom?.id == classId) {
                                        saveLocalSnapshot(classId, updatedBundle)
                                    }
                                    trySend(updatedBundle)
                                }
                            } else if (serverTimeMs > 0L) {
                                lastWorkerEventTs.updateAndGet { maxOf(it, serverTimeMs - 10_000L) }
                            }
                        }
                    }
                    delay(1_800L)
                }
            }

            // 6. Real-time SSE stream on class event topic (instant when ntfy.sh is healthy)
            val sseJob = launch(Dispatchers.IO) {
                val topic = eventTopic(classId)
                var firstConnect = true
                while (isActive) {
                    val sinceParam = if (firstConnect) "all" else "60s"
                    firstConnect = false
                    try {
                        val req = Request.Builder()
                            .url("https://ntfy.sh/$topic/sse?since=$sinceParam")
                            .header("Accept", "text/event-stream")
                            .build()
                        sseClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) {
                                delay(3_000L)
                                return@use
                            }
                            val source = resp.body?.source() ?: return@use
                            while (isActive && !source.exhausted()) {
                                val line = source.readUtf8Line() ?: break
                                if (line.startsWith("data:")) {
                                    val rawData = line.removePrefix("data:").trim()
                                    if (rawData.startsWith("{")) {
                                        try {
                                            val envelope = JSONObject(rawData)
                                            val serverTimeMs = envelope.optLong("time", 0L) * 1000L
                                            if (serverTimeMs > 0L) {
                                                ServerClock.syncFromServerTimeMs(serverTimeMs)
                                            }
                                            if (envelope.optString("event") == "message" && envelope.has("message")) {
                                                val evJson = JSONObject(envelope.getString("message"))
                                                val updatedBundle = synchronized(reducerLock) {
                                                    if (serverTimeMs > 0L) reducer.updateServerClockOffset(serverTimeMs)
                                                    if (reducer.applyEvent(evJson, serverTimeMs)) reducer.toBundle() else null
                                                }
                                                if (updatedBundle != null) {
                                                    updatedBundle.classroom?.restObjectId?.takeIf { it.isNotBlank() }?.let {
                                                        effectiveRestIdRef.set(it)
                                                    }
                                                    if (updatedBundle.classroom?.id == classId) {
                                                        saveLocalSnapshot(classId, updatedBundle)
                                                    }
                                                    trySend(updatedBundle)
                                                }
                                            }
                                        } catch (_: Exception) {
                                        }
                                    }
                                }
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                    }
                    if (isActive) delay(2_500L)
                }
            }

            awaitClose {
                reaperJob.cancel()
                restRefreshJob.cancel()
                workerEventsJob.cancel()
                sseJob.cancel()
            }
        }
    }

    // --- CHAT ---

    suspend fun sendMessage(
        classId: String,
        cardId: String,
        authorName: String,
        authorIsOwner: Boolean,
        text: String,
        replyTo: FirestoreClassMessage? = null,
        messageId: String = UUID.randomUUID().toString().take(16),
        createdAtMs: Long = ServerClock.nowMs()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanCardId = normalizeCardId(cardId)
        val cleanText = text.trim().take(2000)
        if (cleanText.isEmpty() || classId.isBlank() || cleanCardId.isBlank()) return@withContext Result.success(Unit)
        try {
            val cleanAuthor = authorName.trim().ifBlank { "Student" }.take(100)
            val ev = JSONObject().apply {
                put("evType", "MSG_ADD")
                put("evId", UUID.randomUUID().toString())
                put("classId", classId)
                put("id", messageId)
                put("actorId", cleanCardId)
                put("authorName", cleanAuthor)
                put("authorIsOwner", authorIsOwner)
                put("text", cleanText)
                put("ts", createdAtMs)
                if (replyTo != null) {
                    put("replyToId", replyTo.id.take(128))
                    put("replyToAuthor", replyTo.authorName.take(100))
                    put("replyToPreview", ChatMediaParser.previewText(replyTo.text).take(200))
                }
            }
            // Parallel delivery to Worker + ntfy.sh for minimum latency
            val ok = publishEventParallel(classId, ev)
            val restObjId = resolveRestObjectId(classId)
            val msg = FirestoreClassMessage(
                id = messageId,
                authorId = cleanCardId,
                authorName = cleanAuthor,
                authorIsOwner = authorIsOwner,
                text = cleanText,
                replyToId = replyTo?.id?.take(128),
                replyToAuthor = replyTo?.authorName?.take(100),
                replyToPreview = replyTo?.let { ChatMediaParser.previewText(it.text).take(200) },
                createdAtMs = createdAtMs,
                updatedAtMs = createdAtMs
            )
            if (ok) {
                if (restObjId.isNotBlank()) {
                    bgPersistScope.launch {
                        mutateRemoteClassSnapshot(classId, restObjId) { snap ->
                            val nextMsgs = (snap.messages.filterNot { it.id == messageId } + msg).takeLast(100)
                            snap.copy(
                                classroom = snap.classroom?.copy(updatedAtMs = maxOf(snap.classroom.updatedAtMs, createdAtMs)),
                                messages = nextMsgs
                            )
                        }
                    }
                }
                Result.success(Unit)
            } else if (restObjId.isNotBlank()) {
                val persisted = mutateRemoteClassSnapshot(classId, restObjId) { snap ->
                    val nextMsgs = (snap.messages.filterNot { it.id == messageId } + msg).takeLast(100)
                    snap.copy(
                        classroom = snap.classroom?.copy(updatedAtMs = maxOf(snap.classroom.updatedAtMs, createdAtMs)),
                        messages = nextMsgs
                    )
                } != null
                if (persisted) Result.success(Unit) else Result.failure(IllegalStateException("Network error"))
            } else {
                Result.failure(IllegalStateException("Network error"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(classId: String, cardId: String, messageId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val cleanCardId = normalizeCardId(cardId)
                val ev = JSONObject().apply {
                    put("evType", "MSG_DEL")
                    put("evId", UUID.randomUUID().toString())
                    put("classId", classId)
                    put("actorId", cleanCardId)
                    put("id", messageId)
                    put("ts", ServerClock.nowMs())
                }
                publishEventParallel(classId, ev)
                val restObjId = resolveRestObjectId(classId)
                if (restObjId.isNotBlank()) {
                    bgPersistScope.launch {
                        mutateRemoteClassSnapshot(classId, restObjId) { snap ->
                            snap.copy(messages = snap.messages.filterNot { it.id == messageId })
                        }
                    }
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    // --- IDEAS ---

    suspend fun createIdea(
        classId: String,
        restObjectId: String,
        cardId: String,
        authorName: String,
        title: String,
        description: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim().take(120)
        val cleanDesc = description.trim().take(1000)
        if (cleanTitle.isEmpty() || classId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Title required"))
        }
        try {
            val now = System.currentTimeMillis()
            val cleanCardId = normalizeCardId(cardId)
            val cleanAuthor = authorName.trim().ifBlank { "Student" }.take(100)
            val ideaId = UUID.randomUUID().toString().take(16)
            val ev = JSONObject().apply {
                put("evType", "IDEA_ADD")
                put("evId", UUID.randomUUID().toString())
                put("classId", classId)
                put("id", ideaId)
                put("actorId", cleanCardId)
                put("authorName", cleanAuthor)
                put("title", cleanTitle)
                if (cleanDesc.isNotEmpty()) put("description", cleanDesc)
                put("ts", now)
            }
            val ok = publishEvent(classId, ev)
            val effectiveRestId = restObjectId.ifBlank { resolveRestObjectId(classId) }
            val persisted = if (effectiveRestId.isNotBlank()) {
                val newIdea = FirestoreClassIdea(
                    id = ideaId,
                    authorId = cleanCardId,
                    authorName = cleanAuthor,
                    title = cleanTitle,
                    description = cleanDesc,
                    status = IdeaStatus.PROPOSED.name,
                    votesCount = 0,
                    createdAtMs = now,
                    updatedAtMs = now
                )
                mutateRemoteClassSnapshot(classId, effectiveRestId) { snap ->
                    snap.copy(ideas = listOf(newIdea) + snap.ideas.filterNot { it.id == ideaId })
                } != null
            } else {
                false
            }
            if (ok || persisted) Result.success(Unit) else Result.failure(IllegalStateException("Network error"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleIdeaVote(classId: String, cardId: String, ideaId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val cleanCardId = normalizeCardId(cardId)
                val now = System.currentTimeMillis()
                val ev = JSONObject().apply {
                    put("evType", "IDEA_VOTE")
                    put("evId", UUID.randomUUID().toString())
                    put("classId", classId)
                    put("id", ideaId)
                    put("actorId", cleanCardId)
                    put("ts", now)
                }
                publishEvent(classId, ev)
                val restObjId = resolveRestObjectId(classId)
                if (restObjId.isNotBlank()) {
                    mutateRemoteClassSnapshot(classId, restObjId) { snap ->
                        snap.copy(ideas = snap.ideas.map { idea ->
                            if (idea.id != ideaId) idea
                            else {
                                val nextVoters = if (cleanCardId in idea.voterIds) idea.voterIds - cleanCardId else idea.voterIds + cleanCardId
                                idea.copy(voterIds = nextVoters, votesCount = nextVoters.size, updatedAtMs = maxOf(idea.updatedAtMs, now))
                            }
                        })
                    }
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun updateIdeaStatus(
        classId: String,
        cardId: String,
        ideaId: String,
        status: IdeaStatus
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanCardId = normalizeCardId(cardId)
            val now = System.currentTimeMillis()
            val ev = JSONObject().apply {
                put("evType", "IDEA_STATUS")
                put("evId", UUID.randomUUID().toString())
                put("classId", classId)
                put("id", ideaId)
                put("actorId", cleanCardId)
                put("status", status.name)
                put("ts", now)
            }
            publishEvent(classId, ev)
            val restObjId = resolveRestObjectId(classId)
            if (restObjId.isNotBlank()) {
                mutateRemoteClassSnapshot(classId, restObjId) { snap ->
                    snap.copy(ideas = snap.ideas.map { idea ->
                        if (idea.id == ideaId) idea.copy(status = status.name, updatedAtMs = maxOf(idea.updatedAtMs, now)) else idea
                    })
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteIdea(classId: String, cardId: String, ideaId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val now = System.currentTimeMillis()
                val ev = JSONObject().apply {
                    put("evType", "IDEA_DEL")
                    put("evId", UUID.randomUUID().toString())
                    put("classId", classId)
                    put("id", ideaId)
                    put("actorId", normalizeCardId(cardId))
                    put("ts", now)
                }
                publishEvent(classId, ev)
                val restObjId = resolveRestObjectId(classId)
                if (restObjId.isNotBlank()) {
                    mutateRemoteClassSnapshot(classId, restObjId) { snap ->
                        snap.copy(
                            classroom = snap.classroom?.copy(updatedAtMs = maxOf(snap.classroom.updatedAtMs, now)),
                            ideas = snap.ideas.filterNot { it.id == ideaId }
                        )
                    }
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    // --- MEMOGRAM ---

    suspend fun createMeme(
        classId: String,
        restObjectId: String,
        cardId: String,
        authorName: String,
        authorRole: String,
        caption: String,
        imageBase64: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanCaption = caption.trim().take(500)
        val cleanImg = imageBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 }
        if (cleanCaption.isEmpty() && cleanImg == null) {
            return@withContext Result.failure(IllegalArgumentException("Text or image required"))
        }
        try {
            val now = System.currentTimeMillis()
            val cleanCardId = normalizeCardId(cardId)
            val cleanAuthor = authorName.trim().ifBlank { "Student" }.take(100)
            val memeId = UUID.randomUUID().toString().take(16)

            var uploadedImageObjId: String? = null
            if (cleanImg != null) {
                MemeImageHelper.cacheBase64Locally(appContext, memeId, cleanImg)
                uploadedImageObjId = uploadMemeImageObject(memeId, cleanImg)
                if (uploadedImageObjId == null) {
                    return@withContext Result.failure(IllegalStateException("Could not upload meme image"))
                }
            }

            val ev = JSONObject().apply {
                put("evType", "MEME_ADD")
                put("evId", UUID.randomUUID().toString())
                put("classId", classId)
                put("id", memeId)
                put("actorId", cleanCardId)
                put("authorName", cleanAuthor)
                put("authorRole", authorRole.take(40))
                if (cleanCaption.isNotEmpty()) put("caption", cleanCaption)
                if (!uploadedImageObjId.isNullOrBlank()) put("imageObjectId", uploadedImageObjId)
                put("ts", now)
            }
            val ok = publishEvent(classId, ev)

            val effectiveRestId = restObjectId.ifBlank { resolveRestObjectId(classId) }
            val persisted = if (effectiveRestId.isNotBlank()) {
                val newMeme = FirestoreClassMeme(
                    id = memeId,
                    authorId = cleanCardId,
                    authorName = cleanAuthor,
                    authorRole = authorRole.take(40),
                    caption = cleanCaption,
                    imageObjectId = uploadedImageObjId,
                    createdAtMs = now,
                    updatedAtMs = now
                )
                mutateRemoteClassSnapshot(classId, effectiveRestId) { snap ->
                    snap.copy(memes = listOf(newMeme) + snap.memes.filterNot { it.id == memeId })
                } != null
            } else {
                false
            }
            if (ok || persisted) Result.success(Unit) else Result.failure(IllegalStateException("Network error"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleMemeLike(classId: String, cardId: String, memeId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val cleanCardId = normalizeCardId(cardId)
                val now = System.currentTimeMillis()
                val ev = JSONObject().apply {
                    put("evType", "MEME_LIKE")
                    put("evId", UUID.randomUUID().toString())
                    put("classId", classId)
                    put("id", memeId)
                    put("actorId", cleanCardId)
                    put("ts", now)
                }
                publishEvent(classId, ev)
                val restObjId = resolveRestObjectId(classId)
                if (restObjId.isNotBlank()) {
                    mutateRemoteClassSnapshot(classId, restObjId) { snap ->
                        snap.copy(memes = snap.memes.map { meme ->
                            if (meme.id != memeId) meme
                            else {
                                val nextLikers = if (cleanCardId in meme.likerIds) meme.likerIds - cleanCardId else meme.likerIds + cleanCardId
                                meme.copy(likerIds = nextLikers, likesCount = nextLikers.size, updatedAtMs = maxOf(meme.updatedAtMs, now))
                            }
                        })
                    }
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun addMemeComment(
        classId: String,
        cardId: String,
        memeId: String,
        authorName: String,
        text: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanText = text.trim().take(500)
        if (cleanText.isEmpty()) return@withContext Result.success(Unit)
        try {
            val cleanCardId = normalizeCardId(cardId)
            val cleanAuthor = authorName.trim().ifBlank { "Student" }.take(100)
            val commentId = UUID.randomUUID().toString().take(16)
            val now = System.currentTimeMillis()
            val ev = JSONObject().apply {
                put("evType", "MEME_COMMENT")
                put("evId", UUID.randomUUID().toString())
                put("classId", classId)
                put("memeId", memeId)
                put("commentId", commentId)
                put("actorId", cleanCardId)
                put("authorName", cleanAuthor)
                put("text", cleanText)
                put("ts", now)
            }
            val ok = publishEvent(classId, ev)
            val restObjId = resolveRestObjectId(classId)
            val persisted = if (restObjId.isNotBlank()) {
                val cm = FirestoreMemeComment(
                    id = commentId,
                    authorId = cleanCardId,
                    authorName = cleanAuthor,
                    text = cleanText,
                    createdAtMs = now
                )
                mutateRemoteClassSnapshot(classId, restObjId) { snap ->
                    snap.copy(memes = snap.memes.map { meme ->
                        if (meme.id != memeId || meme.comments.any { it.id == commentId }) meme
                        else {
                            val updatedComments = (meme.comments + cm).sortedBy { it.createdAtMs }
                            meme.copy(
                                comments = updatedComments,
                                commentsCount = updatedComments.size,
                                updatedAtMs = maxOf(meme.updatedAtMs, now)
                            )
                        }
                    })
                } != null
            } else {
                false
            }
            if (ok || persisted) Result.success(Unit) else Result.failure(IllegalStateException("Network error"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMeme(classId: String, cardId: String, memeId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val now = System.currentTimeMillis()
                val ev = JSONObject().apply {
                    put("evType", "MEME_DEL")
                    put("evId", UUID.randomUUID().toString())
                    put("classId", classId)
                    put("id", memeId)
                    put("actorId", normalizeCardId(cardId))
                    put("ts", now)
                }
                publishEvent(classId, ev)
                val restObjId = resolveRestObjectId(classId)
                if (restObjId.isNotBlank()) {
                    mutateRemoteClassSnapshot(classId, restObjId) { snap ->
                        snap.copy(
                            classroom = snap.classroom?.copy(updatedAtMs = maxOf(snap.classroom.updatedAtMs, now)),
                            memes = snap.memes.filterNot { it.id == memeId }
                        )
                    }
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    // --- DISCORD-STYLE GROUP VIDEO CALLS & SIGNALING ---

    suspend fun createCallRoom(classId: String, cardId: String, title: String): Result<String> =
        withContext(Dispatchers.IO) {
            val cleanTitle = title.trim().take(60)
            if (cleanTitle.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Room title required"))
            }
            try {
                val cleanCardId = normalizeCardId(cardId)
                val roomId = UUID.randomUUID().toString().take(16)
                val now = System.currentTimeMillis()
                val ev = JSONObject().apply {
                    put("evType", "ROOM_ADD")
                    put("evId", UUID.randomUUID().toString())
                    put("classId", classId)
                    put("id", roomId)
                    put("actorId", cleanCardId)
                    put("title", cleanTitle)
                    put("isVideoEnabled", true)
                    put("ts", now)
                }
                publishEvent(classId, ev)
                val restObjId = resolveRestObjectId(classId)
                if (restObjId.isNotBlank()) {
                    val room = FirestoreCallRoom(
                        id = roomId,
                        title = cleanTitle,
                        createdBy = cleanCardId,
                        isVideoEnabled = true,
                        createdAtMs = now,
                        updatedAtMs = now
                    )
                    mutateRemoteClassSnapshot(classId, restObjId) { snap ->
                        snap.copy(callRooms = snap.callRooms.filterNot { it.id == roomId } + room)
                    }
                }
                Result.success(roomId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun upsertCallParticipant(
        classId: String,
        roomId: String,
        cardId: String,
        sessionId: String = "",
        displayName: String,
        micOn: Boolean,
        cameraOn: Boolean,
        deafened: Boolean,
        speaking: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val ev = JSONObject().apply {
                put("evType", "CALL_STATE")
                put("evId", UUID.randomUUID().toString())
                put("classId", classId)
                put("roomId", roomId)
                put("actorId", normalizeCardId(cardId))
                if (sessionId.isNotBlank()) put("sessionId", sessionId)
                put("displayName", displayName.trim().ifBlank { "Student" }.take(100))
                put("micOn", micOn)
                put("cameraOn", cameraOn)
                put("deafened", deafened)
                put("speaking", speaking)
                put("ts", System.currentTimeMillis())
            }
            publishEvent(classId, ev)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeCallParticipant(
        classId: String,
        roomId: String,
        cardId: String,
        sessionId: String = ""
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (classId.isBlank() || roomId.isBlank() || cardId.isBlank()) {
                return@withContext Result.success(Unit)
            }
            try {
                val ev = JSONObject().apply {
                    put("evType", "CALL_LEAVE")
                    put("evId", UUID.randomUUID().toString())
                    put("classId", classId)
                    put("roomId", roomId)
                    put("actorId", normalizeCardId(cardId))
                    if (sessionId.isNotBlank()) put("sessionId", sessionId)
                    put("ts", System.currentTimeMillis())
                }
                publishEvent(classId, ev)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun sendCallSignal(
        classId: String,
        roomId: String,
        fromCardId: String,
        toUid: String,
        type: String,
        payload: String,
        fromSessionId: String = "",
        toSessionId: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanFrom = normalizeCardId(fromCardId)
        val cleanTo = normalizeCardId(toUid)
        if (cleanFrom.isBlank() || cleanTo.isBlank() || cleanFrom == cleanTo) {
            return@withContext Result.success(Unit)
        }
        try {
            val encodedPayload = compressSignalPayload(payload)
            val sigJson = JSONObject().apply {
                put("id", UUID.randomUUID().toString())
                put("fromUid", cleanFrom)
                put("toUid", cleanTo)
                if (fromSessionId.isNotBlank()) put("fromSessionId", fromSessionId)
                if (toSessionId.isNotBlank()) put("toSessionId", toSessionId)
                put("type", type)
                put("payload", encodedPayload)
                put("createdAtMs", System.currentTimeMillis())
            }.toString()
            val topic = signalTopic(classId, roomId)
            var ok = publishNtfy(topic, sigJson, "Tablics Signal")
            if (!ok) {
                delay(250L)
                ok = publishNtfy(topic, sigJson, "Tablics Signal")
            }
            if (ok) Result.success(Unit) else Result.failure(IllegalStateException("Signal publish failed"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeIncomingSignals(
        classId: String,
        roomId: String,
        myCardId: String,
        mySessionId: String = "",
        joinedAtMs: Long
    ): Flow<FirestoreCallSignal> {
        val cleanMyId = normalizeCardId(myCardId)
        if (classId.isBlank() || roomId.isBlank() || cleanMyId.isBlank()) return flow {}

        return callbackFlow {
            val topic = signalTopic(classId, roomId)
            val sseJob = launch(Dispatchers.IO) {
                var firstConnect = true
                while (isActive) {
                    val sinceParam = if (firstConnect) "20s" else "45s"
                    firstConnect = false
                    try {
                        val req = Request.Builder()
                            .url("https://ntfy.sh/$topic/sse?since=$sinceParam")
                            .header("Accept", "text/event-stream")
                            .build()
                        sseClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) {
                                delay(2_000L)
                                return@use
                            }
                            val source = resp.body?.source() ?: return@use
                            while (isActive && !source.exhausted()) {
                                val line = source.readUtf8Line() ?: break
                                if (line.startsWith("data:")) {
                                    val rawData = line.removePrefix("data:").trim()
                                    if (rawData.startsWith("{")) {
                                        try {
                                            val envelope = JSONObject(rawData)
                                            if (envelope.optString("event") == "message") {
                                                val rawMsg = envelope.optString("message", "")
                                                val attUrl = envelope.optJSONObject("attachment")?.optString("url", "").orEmpty()
                                                val msgJsonText = when {
                                                    rawMsg.trimStart().startsWith("{") -> rawMsg
                                                    attUrl.isNotBlank() -> fetchTextUrl(attUrl).orEmpty()
                                                    else -> ""
                                                }
                                                if (msgJsonText.startsWith("{")) {
                                                    val sObj = JSONObject(msgJsonText)
                                                    val toUid = normalizeCardId(sObj.optString("toUid", ""))
                                                    val fromUid = normalizeCardId(sObj.optString("fromUid", ""))
                                                    val toSessionId = sObj.optString("toSessionId", "")
                                                    val fromSessionId = sObj.optString("fromSessionId", "")
                                                    val createdMs = sObj.optLong("createdAtMs", 0L)
                                                    val sessionMatch = if (toSessionId.isNotBlank() && mySessionId.isNotBlank()) {
                                                        toSessionId == mySessionId
                                                    } else {
                                                        createdMs >= joinedAtMs - 60_000L
                                                    }
                                                    if (toUid == cleanMyId && fromUid != cleanMyId && sessionMatch) {
                                                        val rawPayload = sObj.optString("payload", "")
                                                        trySend(
                                                            FirestoreCallSignal(
                                                                id = sObj.optString("id", ""),
                                                                fromUid = fromUid,
                                                                toUid = toUid,
                                                                fromSessionId = fromSessionId,
                                                                toSessionId = toSessionId,
                                                                type = sObj.optString("type", ""),
                                                                payload = decompressSignalPayload(rawPayload),
                                                                createdAtMs = createdMs
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        } catch (_: Exception) {
                                        }
                                    }
                                }
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                    }
                    if (isActive) delay(2_000L)
                }
            }
            awaitClose { sseJob.cancel() }
        }
    }

    private fun ensureInviteSecret(classId: String, ownerId: String, rawSecret: String): String {
        val clean = rawSecret.trim()
        if (clean.length >= 16) return clean
        return InviteCodeRotator.deriveLegacySecret(classId, ownerId)
    }

    private fun applyLocalCodeRotation(bundle: ClassStateBundle): ClassStateBundle {
        val cls = bundle.classroom ?: return bundle
        val now = ServerClock.nowMs()
        val secret = ensureInviteSecret(cls.id, cls.ownerId, cls.inviteSecret)
        val (code, expiresAtMs) = InviteCodeRotator.resolveActiveCode(
            secret = secret,
            customCode = cls.customInviteCode,
            customExpiresAtMs = cls.customCodeExpiresAtMs,
            nowMs = now
        )
        return bundle.copy(
            classroom = cls.copy(
                inviteCode = code,
                inviteSecret = secret,
                codeExpiresAtMs = expiresAtMs
            )
        )
    }

    private fun buildCodeJson(
        code: String,
        classId: String,
        className: String,
        ownerId: String,
        ownerName: String,
        restObjectId: String,
        inviteSecret: String,
        slot: Long,
        expiresAtMs: Long,
        now: Long,
        customInviteCode: String = "",
        customCodeExpiresAtMs: Long = 0L
    ): JSONObject = JSONObject().apply {
        put("code", code)
        put("classId", classId)
        put("className", className)
        put("ownerId", ownerId)
        put("ownerName", ownerName)
        put("restObjectId", restObjectId)
        put("inviteSecret", inviteSecret)
        if (customInviteCode.isNotBlank()) put("customInviteCode", customInviteCode)
        if (customCodeExpiresAtMs > 0L) put("customCodeExpiresAtMs", customCodeExpiresAtMs)
        put("slot", slot)
        put("expiresAtMs", expiresAtMs)
        put("createdAtMs", now)
    }

    private fun buildClassMetaJson(
        classId: String,
        className: String,
        ownerId: String,
        ownerName: String,
        restObjectId: String,
        inviteSecret: String,
        updatedAtMs: Long,
        customInviteCode: String = "",
        customCodeExpiresAtMs: Long = 0L
    ): JSONObject = JSONObject().apply {
        put("classId", classId)
        put("className", className)
        put("ownerId", ownerId)
        put("ownerName", ownerName)
        put("restObjectId", restObjectId)
        put("inviteSecret", inviteSecret)
        if (customInviteCode.isNotBlank()) put("customInviteCode", customInviteCode)
        if (customCodeExpiresAtMs > 0L) put("customCodeExpiresAtMs", customCodeExpiresAtMs)
        put("updatedAtMs", updatedAtMs)
    }

    private fun publishMetaEvent(
        classId: String,
        actorId: String,
        restObjectId: String,
        inviteSecret: String,
        inviteCode: String,
        codeExpiresAtMs: Long,
        now: Long,
        customInviteCode: String = "",
        customCodeExpiresAtMs: Long = 0L
    ) {
        val ev = JSONObject().apply {
            put("evType", "CLASS_META")
            put("evId", UUID.randomUUID().toString())
            put("classId", classId)
            put("actorId", actorId)
            put("restObjectId", restObjectId)
            put("inviteSecret", inviteSecret)
            put("inviteCode", inviteCode)
            put("codeExpiresAtMs", codeExpiresAtMs)
            put("customInviteCode", customInviteCode)
            put("customCodeExpiresAtMs", customCodeExpiresAtMs)
            put("ts", now)
        }
        publishEvent(classId, ev)
    }

    private fun isCodeEntryExpired(obj: JSONObject?, now: Long): Boolean {
        if (obj == null) return true
        val expiresAt = obj.optLong("expiresAtMs", 0L)
        return expiresAt > 0L && now > expiresAt + InviteCodeRotator.CLOCK_SKEW_GRACE_MS
    }

    private fun pruneExpiredCodes(data: JSONObject, now: Long) {
        val codesObj = data.optJSONObject("codes") ?: return
        val toRemove = ArrayList<String>()
        val keys = codesObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val entry = codesObj.optJSONObject(k) ?: continue
            val expiresAt = entry.optLong("expiresAtMs", 0L)
            if (expiresAt > 0L && now - expiresAt > InviteCodeRotator.EXPIRED_CODE_TTL_MS) {
                toRemove.add(k)
            }
        }
        toRemove.forEach { codesObj.remove(it) }
    }

    private fun resolveRestObjectId(classId: String): String {
        val fromActive = _activeBinding.value?.takeIf { it.classId == classId }?.restObjectId.orEmpty()
        if (fromActive.isNotBlank()) return fromActive
        return readLocalSnapshot(classId)?.classroom?.restObjectId.orEmpty()
    }

    private fun ensureDirectoryShape(data: JSONObject): JSONObject {
        if (!data.has("schemaVersion")) data.put("schemaVersion", 2)
        if (data.optJSONObject("codes") == null) data.put("codes", JSONObject())
        if (data.optJSONObject("classes") == null) data.put("classes", JSONObject())
        if (data.optJSONObject("bindings") == null) data.put("bindings", JSONObject())
        return data
    }

    private fun readDirectorySync(): JSONObject? {
        return try {
            val req = Request.Builder().url("$REST_BASE_URL/$CLASS_DIRECTORY_ID").get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val root = JSONObject(resp.body?.string().orEmpty())
                val data = root.optJSONObject("data") ?: return null
                ensureDirectoryShape(data)
            }
        } catch (e: Exception) {
            Log.w(TAG, "readDirectorySync failed: ${e.message}")
            null
        }
    }

    private suspend fun mutateDirectory(
        verify: ((JSONObject) -> Boolean)? = null,
        transform: (JSONObject) -> Unit
    ): Boolean {
        return directoryMutex.withLock {
            var attempt = 0
            val maxAttempts = 4
            while (attempt < maxAttempts) {
                attempt++
                val current = readDirectorySync()
                if (current != null) {
                    try {
                        transform(current)
                        val payload = JSONObject().apply {
                            put("name", CLASS_DIRECTORY_NAME)
                            put("data", current)
                        }
                        val req = Request.Builder()
                            .url("$REST_BASE_URL/$CLASS_DIRECTORY_ID")
                            .put(payload.toString().toRequestBody(jsonMediaType))
                            .build()
                        val putOk = httpClient.newCall(req).execute().use { it.isSuccessful }
                        if (putOk) {
                            if (verify == null) return@withLock true
                            val check = readDirectorySync()
                            if (check != null && verify(check)) return@withLock true
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "mutateDirectory attempt $attempt failed: ${e.message}")
                    }
                }
                if (attempt < maxAttempts) delay(300L * attempt)
            }
            false
        }
    }

    private suspend fun mutateRemoteClassSnapshot(
        classId: String,
        restObjectId: String,
        fallback: ClassStateBundle? = null,
        saveLocally: Boolean = true,
        transform: (ClassStateBundle) -> ClassStateBundle
    ): ClassStateBundle? {
        return snapshotMutex.withLock {
            val base = fetchClassBaseline(classId, restObjectId)
                ?: readLocalSnapshot(classId)?.takeIf { it.classroom?.id == classId }
                ?: fallback
                ?: return@withLock null
            val updated = transform(base)
            if (saveLocally) {
                saveLocalSnapshot(classId, updated)
            }
            if (PersistentServerConfig.isCustomServerConfigured() && classId.isNotBlank()) {
                try {
                    val baseUrl = PersistentServerConfig.customServerBaseUrl()
                    val bodyObj = JSONObject().apply {
                        put("bundle", bundleToJson(updated))
                    }
                    val req = Request.Builder()
                        .url("$baseUrl/api/classes/$classId")
                        .put(bodyObj.toString().toRequestBody(jsonMediaType))
                        .build()
                    httpClient.newCall(req).execute().close()
                } catch (_: Exception) {
                }
            }
            if (restObjectId.isNotBlank()) {
                updateRestSnapshot(restObjectId, updated)
            }
            updated
        }
    }

    private fun lookupInviteCodeNtfyOnly(code: String): JSONObject? {
        return pollLatestNtfyMessage(codeTopic(code)) { obj ->
            obj.optString("code", "") == code && obj.optString("classId", "").isNotBlank()
        }
    }

    private fun lookupInviteCode(code: String): CodeLookupResult {
        val now = ServerClock.nowMs()

        // 1. Optional permanent Cloudflare Worker + KV backend
        if (PersistentServerConfig.isCustomServerConfigured()) {
            when (val workerRes = resolveCodeOnWorker(code)) {
                is CodeLookupResult.Found, is CodeLookupResult.Expired -> return workerRes
                is CodeLookupResult.NotFound -> Unit
            }
        }

        var sawExpired = false
        val dir = readDirectorySync()
        if (dir != null) {
            // 2. Scan permanent classes registry using deterministic 6-hour HMAC rotation (works even if owner is offline!)
            val classesObj = dir.optJSONObject("classes")
            if (classesObj != null) {
                val keys = classesObj.keys()
                while (keys.hasNext()) {
                    val cid = keys.next()
                    val meta = classesObj.optJSONObject(cid) ?: continue
                    val secret = ensureInviteSecret(
                        classId = meta.optString("classId", cid),
                        ownerId = meta.optString("ownerId", ""),
                        rawSecret = meta.optString("inviteSecret", "")
                    )
                    val customCode = meta.optString("customInviteCode", "").trim()
                    val customExp = meta.optLong("customCodeExpiresAtMs", 0L)
                    if (customCode == code && InviteCodeRotator.isValidSixDigitCode(customCode)) {
                        if (customExp > now) {
                            return CodeLookupResult.Found(
                                buildCodeJson(
                                    code = code,
                                    classId = meta.optString("classId", cid),
                                    className = meta.optString("className", ""),
                                    ownerId = meta.optString("ownerId", ""),
                                    ownerName = meta.optString("ownerName", ""),
                                    restObjectId = meta.optString("restObjectId", ""),
                                    inviteSecret = secret,
                                    slot = InviteCodeRotator.slotForTime(now),
                                    expiresAtMs = customExp,
                                    now = now,
                                    customInviteCode = customCode,
                                    customCodeExpiresAtMs = customExp
                                )
                            )
                        } else {
                            sawExpired = true
                        }
                    } else if (InviteCodeRotator.isCodeValid(secret, code, now)) {
                        val slot = InviteCodeRotator.slotForTime(now)
                        return CodeLookupResult.Found(
                            buildCodeJson(
                                code = code,
                                classId = meta.optString("classId", cid),
                                className = meta.optString("className", ""),
                                ownerId = meta.optString("ownerId", ""),
                                ownerName = meta.optString("ownerName", ""),
                                restObjectId = meta.optString("restObjectId", ""),
                                inviteSecret = secret,
                                slot = slot,
                                expiresAtMs = if (customExp > now) customExp else InviteCodeRotator.slotExpiresAtMs(slot),
                                now = now,
                                customInviteCode = if (customExp > now) customCode else "",
                                customCodeExpiresAtMs = if (customExp > now) customExp else 0L
                            )
                        )
                    } else if (InviteCodeRotator.isCodeExpired(secret, code, now)) {
                        sawExpired = true
                    }
                }
            }

            // 3. Direct lookup in directory.codes with expiration enforcement
            val codeEntry = dir.optJSONObject("codes")?.optJSONObject(code)
                ?.takeIf { it.optString("classId", "").isNotBlank() }
            if (codeEntry != null) {
                val rawSecret = codeEntry.optString("inviteSecret", "")
                val cid = codeEntry.optString("classId", "")
                val oid = codeEntry.optString("ownerId", "")
                if (rawSecret.isNotBlank()) {
                    if (InviteCodeRotator.isCodeValid(rawSecret, code, now)) {
                        return CodeLookupResult.Found(codeEntry)
                    }
                    sawExpired = true
                } else {
                    val expiresAt = codeEntry.optLong("expiresAtMs", 0L)
                    val createdAt = codeEntry.optLong("createdAtMs", 0L)
                    val legacySecret = InviteCodeRotator.deriveLegacySecret(cid, oid)
                    val validByTime = if (expiresAt > 0L) {
                        now <= expiresAt + InviteCodeRotator.CLOCK_SKEW_GRACE_MS
                    } else {
                        createdAt > 0L && now - createdAt <= InviteCodeRotator.ROTATION_INTERVAL_MS
                    }
                    if (validByTime || InviteCodeRotator.isCodeValid(legacySecret, code, now)) {
                        return CodeLookupResult.Found(codeEntry)
                    }
                    sawExpired = true
                }
            }

            // 4. Recovery scan over bindings that already carry inviteSecret
            val bindingsObj = dir.optJSONObject("bindings")
            if (bindingsObj != null) {
                val bKeys = bindingsObj.keys()
                while (bKeys.hasNext()) {
                    val b = bindingsObj.optJSONObject(bKeys.next()) ?: continue
                    val cid = b.optString("classId", "")
                    val secret = b.optString("inviteSecret", "")
                    if (cid.isBlank() || secret.isBlank()) continue
                    if (InviteCodeRotator.isCodeValid(secret, code, now)) {
                        val slot = InviteCodeRotator.slotForTime(now)
                        return CodeLookupResult.Found(
                            buildCodeJson(
                                code = code,
                                classId = cid,
                                className = "",
                                ownerId = "",
                                ownerName = "",
                                restObjectId = b.optString("restObjectId", ""),
                                inviteSecret = secret,
                                slot = slot,
                                expiresAtMs = InviteCodeRotator.slotExpiresAtMs(slot),
                                now = now
                            )
                        )
                    } else if (InviteCodeRotator.isCodeExpired(secret, code, now)) {
                        sawExpired = true
                    }
                }
            }
        }

        // 5. Fallback to ntfy topic with expiration enforcement
        val ntfyEntry = lookupInviteCodeNtfyOnly(code)
        if (ntfyEntry != null) {
            val rawSecret = ntfyEntry.optString("inviteSecret", "")
            val expiresAt = ntfyEntry.optLong("expiresAtMs", 0L)
            val valid = when {
                rawSecret.isNotBlank() -> InviteCodeRotator.isCodeValid(rawSecret, code, now)
                expiresAt > 0L -> now <= expiresAt + InviteCodeRotator.CLOCK_SKEW_GRACE_MS
                else -> (now - ntfyEntry.optLong("createdAtMs", 0L)) <= InviteCodeRotator.ROTATION_INTERVAL_MS
            }
            if (valid) return CodeLookupResult.Found(ntfyEntry)
            sawExpired = true
        }

        return if (sawExpired) CodeLookupResult.Expired else CodeLookupResult.NotFound
    }

    private fun bindingToJson(binding: PassportClassBinding): JSONObject {
        return JSONObject().apply {
            put("cardId", binding.cardId)
            put("classId", binding.classId)
            put("inviteCode", binding.inviteCode)
            if (binding.inviteSecret.isNotBlank()) put("inviteSecret", binding.inviteSecret)
            put("restObjectId", binding.restObjectId)
            put("updatedAtMs", binding.updatedAtMs)
        }
    }

    private fun bindingFromJson(obj: JSONObject, fallbackCardId: String): PassportClassBinding {
        return PassportClassBinding(
            cardId = normalizeCardId(obj.optString("cardId", fallbackCardId)),
            classId = obj.optString("classId", ""),
            inviteCode = obj.optString("inviteCode", ""),
            inviteSecret = obj.optString("inviteSecret", ""),
            restObjectId = obj.optString("restObjectId", ""),
            updatedAtMs = obj.optLong("updatedAtMs", 0L)
        )
    }

    private fun fetchRemoteBinding(cardId: String): PassportClassBinding? {
        if (PersistentServerConfig.isCustomServerConfigured()) {
            try {
                val base = PersistentServerConfig.customServerBaseUrl()
                val req = Request.Builder().url("$base/api/bindings/${hashToken(cardId)}").get().build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val obj = JSONObject(resp.body?.string().orEmpty())
                        if (obj.optString("cardId", "").equals(cardId, ignoreCase = true)) {
                            return bindingFromJson(obj, cardId)
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        val fromDir = readDirectorySync()
            ?.optJSONObject("bindings")
            ?.optJSONObject(hashToken(cardId))
            ?.takeIf { it.optString("cardId", "").equals(cardId, ignoreCase = true) }
            ?.let { bindingFromJson(it, cardId) }

        val fromNtfy = pollLatestNtfyMessage(bindingTopic(cardId)) {
            it.optString("cardId", "").equals(cardId, ignoreCase = true)
        }?.let { bindingFromJson(it, cardId) }

        return when {
            fromDir == null -> fromNtfy
            fromNtfy == null -> fromDir
            fromDir.updatedAtMs >= fromNtfy.updatedAtMs -> fromDir
            else -> fromNtfy
        }
    }

    private fun publishBindingNtfy(binding: PassportClassBinding) {
        if (PersistentServerConfig.isCustomServerConfigured()) {
            try {
                val base = PersistentServerConfig.customServerBaseUrl()
                val req = Request.Builder()
                    .url("$base/api/bindings/${hashToken(binding.cardId)}")
                    .put(bindingToJson(binding).toString().toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(req).execute().close()
            } catch (_: Exception) {
            }
        }
        publishNtfy(bindingTopic(binding.cardId), bindingToJson(binding).toString(), "Tablics Passport Class")
    }

    private fun readLocalBinding(cardId: String): PassportClassBinding? {
        val raw = prefs.getString("binding_${normalizeCardId(cardId)}", null) ?: return null
        return try {
            bindingFromJson(JSONObject(raw), cardId)
        } catch (_: Exception) {
            null
        }
    }

    private fun saveLocalBinding(binding: PassportClassBinding) {
        prefs.edit().putString("binding_${normalizeCardId(binding.cardId)}", bindingToJson(binding).toString()).apply()
    }

    private suspend fun createRestSnapshotWithRetry(bundle: ClassStateBundle): String? {
        repeat(3) { attempt ->
            val id = createRestSnapshot(bundle)
            if (!id.isNullOrBlank()) return id
            if (attempt < 2) delay(350L * (attempt + 1))
        }
        return null
    }

    private fun createRestSnapshot(bundle: ClassStateBundle): String? {
        return try {
            val bodyObj = JSONObject().apply {
                put("name", "tablics_class_${bundle.classroom?.id.orEmpty()}")
                put("data", bundleToJson(bundle))
            }
            val req = Request.Builder()
                .url(REST_BASE_URL)
                .post(bodyObj.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val respStr = resp.body?.string().orEmpty()
                JSONObject(respStr).optString("id", "").takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun updateRestSnapshot(objectId: String, bundle: ClassStateBundle): Boolean {
        if (objectId.isBlank()) return false
        return try {
            val bodyObj = JSONObject().apply {
                put("name", "tablics_class_${bundle.classroom?.id.orEmpty()}")
                put("data", bundleToJson(bundle))
            }
            val req = Request.Builder()
                .url("$REST_BASE_URL/$objectId")
                .put(bodyObj.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    // --- OPTIONAL PERMANENT CLOUDFLARE WORKER + KV HELPERS ---

    private fun createClassOnWorker(
        cardId: String,
        name: String,
        description: String,
        displayName: String,
        roleLabel: String,
        generalRoomTitle: String
    ): Triple<String, String, ClassStateBundle>? {
        return try {
            val base = PersistentServerConfig.customServerBaseUrl()
            val body = JSONObject().apply {
                put("ownerId", cardId)
                put("name", name)
                put("description", description)
                put("ownerName", displayName)
                put("roleLabel", roleLabel)
                put("generalRoomTitle", generalRoomTitle)
            }
            val req = Request.Builder()
                .url("$base/api/classes")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val cid = json.optString("classId", "")
                val code = json.optString("inviteCode", "")
                val bundleObj = json.optJSONObject("bundle") ?: return null
                if (cid.isBlank() || code.length != 6) return null
                Triple(cid, code, bundleFromJson(bundleObj))
            }
        } catch (e: Exception) {
            Log.w(TAG, "createClassOnWorker fallback: ${e.message}")
            null
        }
    }

    private fun resolveCodeOnWorker(code: String): CodeLookupResult {
        return try {
            val base = PersistentServerConfig.customServerBaseUrl()
            val body = JSONObject().apply { put("code", code) }
            val req = Request.Builder()
                .url("$base/api/classes/resolve-code")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                when (resp.code) {
                    200 -> {
                        val obj = JSONObject(resp.body?.string().orEmpty())
                        if (obj.optString("classId", "").isNotBlank()) CodeLookupResult.Found(obj)
                        else CodeLookupResult.NotFound
                    }
                    410 -> CodeLookupResult.Expired
                    else -> CodeLookupResult.NotFound
                }
            }
        } catch (_: Exception) {
            CodeLookupResult.NotFound
        }
    }

    private fun joinClassOnWorker(
        code: String,
        cardId: String,
        displayName: String,
        roleLabel: String
    ): Pair<ClassStateBundle, String>? {
        return try {
            val base = PersistentServerConfig.customServerBaseUrl()
            val body = JSONObject().apply {
                put("code", code)
                put("cardId", cardId)
                put("displayName", displayName)
                put("roleLabel", roleLabel)
            }
            val req = Request.Builder()
                .url("$base/api/classes/join")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val bundleObj = json.optJSONObject("bundle") ?: return null
                val clsName = json.optString("className", "")
                bundleFromJson(bundleObj) to clsName
            }
        } catch (_: Exception) {
            null
        }
    }

    private sealed class WorkerCodeChangeResult {
        data class Success(val inviteCode: String, val bundle: ClassStateBundle) : WorkerCodeChangeResult()
        data object Conflict : WorkerCodeChangeResult()
        data object Forbidden : WorkerCodeChangeResult()
        data object InvalidCode : WorkerCodeChangeResult()
        data object Unavailable : WorkerCodeChangeResult()
    }

    private fun changeCodeOnWorker(
        classId: String,
        ownerId: String,
        customCode: String?
    ): WorkerCodeChangeResult {
        return try {
            val base = PersistentServerConfig.customServerBaseUrl()
            val body = JSONObject().apply {
                put("ownerId", ownerId)
                put("mode", if (customCode != null) "custom" else "random")
                if (customCode != null) put("code", customCode)
            }
            val req = Request.Builder()
                .url("$base/api/classes/$classId/code")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                when (resp.code) {
                    200 -> {
                        val json = JSONObject(resp.body?.string().orEmpty())
                        val code = json.optString("inviteCode", "")
                        val bundleObj = json.optJSONObject("bundle") ?: return WorkerCodeChangeResult.Unavailable
                        if (InviteCodeRotator.isValidSixDigitCode(code)) {
                            WorkerCodeChangeResult.Success(code, bundleFromJson(bundleObj))
                        } else {
                            WorkerCodeChangeResult.Unavailable
                        }
                    }
                    409 -> WorkerCodeChangeResult.Conflict
                    403 -> WorkerCodeChangeResult.Forbidden
                    400 -> WorkerCodeChangeResult.InvalidCode
                    else -> WorkerCodeChangeResult.Unavailable
                }
            }
        } catch (_: Exception) {
            WorkerCodeChangeResult.Unavailable
        }
    }

    private fun uploadMemeImageObject(memeId: String, base64: String): String? {
        return try {
            val payload = JSONObject().apply {
                put("name", "tablics_meme_img_$memeId")
                put("data", JSONObject().apply {
                    put("memeId", memeId)
                    put("imageBase64", base64)
                })
            }
            val req = Request.Builder()
                .url(REST_BASE_URL)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                JSONObject(resp.body?.string().orEmpty()).optString("id", "").takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun uploadChatVoiceObject(audioBase64: String): String? = withContext(Dispatchers.IO) {
        try {
            val id = UUID.randomUUID().toString().take(16)
            val payload = JSONObject().apply {
                put("name", "tablics_voice_$id")
                put("data", JSONObject().apply {
                    put("voiceId", id)
                    put("audioBase64", audioBase64)
                })
            }
            val req = Request.Builder()
                .url(REST_BASE_URL)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                JSONObject(resp.body?.string().orEmpty()).optString("id", "").takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun uploadChatImageObject(base64: String): String? = withContext(Dispatchers.IO) {
        uploadMemeImageObject("chat_${UUID.randomUUID().toString().take(12)}", base64)
    }

    private fun fetchRemoteRestSnapshot(restObjectId: String): ClassStateBundle? {
        if (restObjectId.isBlank()) return null
        return try {
            val req = Request.Builder().url("$REST_BASE_URL/$restObjectId").get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val data = JSONObject(resp.body?.string().orEmpty()).optJSONObject("data") ?: return null
                bundleFromJson(data)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchClassBaseline(classId: String, restObjectId: String): ClassStateBundle? {
        if (PersistentServerConfig.isCustomServerConfigured() && classId.isNotBlank()) {
            try {
                val base = PersistentServerConfig.customServerBaseUrl()
                val req = Request.Builder().url("$base/api/classes/$classId").get().build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val root = JSONObject(resp.body?.string().orEmpty())
                        val bObj = root.optJSONObject("bundle") ?: root
                        if (bObj.has("classroom")) {
                            return bundleFromJson(bObj)
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
        fetchRemoteRestSnapshot(restObjectId)?.let { return it }
        val ntfySnap = pollLatestNtfyMessage(snapshotTopic(classId)) {
            it.has("classroom")
        }
        return ntfySnap?.let { bundleFromJson(it) }
    }

    private fun publishSnapshotNtfy(classId: String, bundle: ClassStateBundle): Boolean {
        val compact = bundle.copy(
            messages = bundle.messages.takeLast(12),
            memes = bundle.memes.take(10)
        )
        val raw = bundleToJson(compact).toString()
        return if (raw.toByteArray(Charsets.UTF_8).size <= 3800) {
            publishNtfy(snapshotTopic(classId), raw, "Tablics Class Snap")
        } else {
            false
        }
    }

    private fun saveLocalSnapshot(classId: String, bundle: ClassStateBundle) {
        if (classId.isBlank()) return
        try {
            prefs.edit().putString("snap_$classId", bundleToJson(bundle).toString()).apply()
        } catch (_: Exception) {
        }
    }

    private fun readLocalSnapshot(classId: String): ClassStateBundle? {
        val raw = prefs.getString("snap_$classId", null) ?: return null
        return try {
            bundleFromJson(JSONObject(raw))
        } catch (_: Exception) {
            null
        }
    }

    private val bgPersistScope = CoroutineScope(Dispatchers.IO)

    private suspend fun publishEventParallel(classId: String, evJson: JSONObject): Boolean = coroutineScope {
        val raw = evJson.toString()
        val workerDeferred = if (PersistentServerConfig.isCustomServerConfigured() && classId.isNotBlank()) {
            async(Dispatchers.IO) {
                try {
                    val base = PersistentServerConfig.customServerBaseUrl()
                    val req = Request.Builder()
                        .url("$base/api/classes/$classId/events")
                        .post(raw.toRequestBody(jsonMediaType))
                        .build()
                    httpClient.newCall(req).execute().use { it.isSuccessful }
                } catch (_: Exception) {
                    false
                }
            }
        } else null
        val ntfyDeferred = async(Dispatchers.IO) {
            publishNtfy(eventTopic(classId), raw, "Tablics Class Event")
        }
        val workerOk = workerDeferred?.await() == true
        val ntfyOk = ntfyDeferred.await()
        workerOk || ntfyOk
    }

    private fun fetchWorkerEvents(classId: String, sinceMs: Long): Pair<List<JSONObject>, Long>? {
        if (classId.isBlank()) return null
        return try {
            val base = PersistentServerConfig.customServerBaseUrl()
            val req = Request.Builder()
                .url("$base/api/classes/$classId/events?since=${sinceMs.coerceAtLeast(0L)}")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (!body.trimStart().startsWith("{")) return null
                val root = JSONObject(body)
                val serverTimeMs = root.optLong("serverTimeMs", 0L)
                val arr = root.optJSONArray("events") ?: JSONArray()
                val list = ArrayList<JSONObject>(arr.length())
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { list.add(it) }
                }
                list to serverTimeMs
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun publishEvent(classId: String, evJson: JSONObject): Boolean {
        var workerOk = false
        if (PersistentServerConfig.isCustomServerConfigured() && classId.isNotBlank()) {
            try {
                val base = PersistentServerConfig.customServerBaseUrl()
                val req = Request.Builder()
                    .url("$base/api/classes/$classId/events")
                    .post(evJson.toString().toRequestBody(jsonMediaType))
                    .build()
                workerOk = httpClient.newCall(req).execute().use { it.isSuccessful }
            } catch (_: Exception) {
            }
        }
        val ntfyOk = publishNtfy(eventTopic(classId), evJson.toString(), "Tablics Class Event")
        return workerOk || ntfyOk
    }

    private fun publishNtfy(topic: String, body: String, title: String): Boolean {
        return try {
            val req = Request.Builder()
                .url("https://ntfy.sh/$topic")
                .post(body.toRequestBody(jsonMediaType))
                .header("Title", title)
                .build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            Log.w(TAG, "publishNtfy($topic) failed: ${e.message}")
            false
        }
    }

    private fun fetchTextUrl(url: String): String? {
        return try {
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun compressSignalPayload(raw: String): String {
        if (raw.length <= 400) return raw
        return try {
            val bos = ByteArrayOutputStream()
            GZIPOutputStream(bos).use { gzip ->
                gzip.write(raw.toByteArray(Charsets.UTF_8))
            }
            "gz:" + Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            raw.take(32_000)
        }
    }

    private fun decompressSignalPayload(raw: String): String {
        if (!raw.startsWith("gz:")) return raw
        return try {
            val compressed = Base64.decode(raw.removePrefix("gz:"), Base64.DEFAULT)
            GZIPInputStream(ByteArrayInputStream(compressed)).use { gzip ->
                gzip.readBytes().toString(Charsets.UTF_8)
            }
        } catch (_: Exception) {
            raw
        }
    }

    private fun pollLatestNtfyMessage(topic: String, predicate: (JSONObject) -> Boolean): JSONObject? {
        return try {
            val req = Request.Builder().url("https://ntfy.sh/$topic/json?poll=1&since=all").get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return null
                val lines = body.trim().lines().filter { it.isNotBlank() }
                for (line in lines.reversed()) {
                    try {
                        val env = JSONObject(line)
                        if (env.optString("event") == "message" && env.has("message")) {
                            val parsed = JSONObject(env.getString("message"))
                            if (predicate(parsed)) return parsed
                        }
                    } catch (_: Exception) {
                    }
                }
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    // --- JSON SERIALIZATION ---

    private fun bundleToJson(bundle: ClassStateBundle): JSONObject {
        return JSONObject().apply {
            bundle.classroom?.let { c ->
                put("classroom", JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("description", c.description)
                    put("inviteCode", c.inviteCode)
                    if (c.inviteSecret.isNotBlank()) put("inviteSecret", c.inviteSecret)
                    if (c.codeExpiresAtMs > 0L) put("codeExpiresAtMs", c.codeExpiresAtMs)
                    if (c.customInviteCode.isNotBlank()) put("customInviteCode", c.customInviteCode)
                    if (c.customCodeExpiresAtMs > 0L) put("customCodeExpiresAtMs", c.customCodeExpiresAtMs)
                    put("ownerId", c.ownerId)
                    put("ownerName", c.ownerName)
                    put("memberCount", c.memberCount)
                    put("restObjectId", c.restObjectId)
                    put("createdAtMs", c.createdAtMs)
                    put("updatedAtMs", c.updatedAtMs)
                })
            }
            put("members", JSONArray().apply {
                bundle.members.forEach { m ->
                    put(JSONObject().apply {
                        put("userId", m.userId)
                        put("displayName", m.displayName)
                        put("roleLabel", m.roleLabel)
                        put("isOwner", m.isOwner)
                        put("joinedAtMs", m.joinedAtMs)
                        put("updatedAtMs", m.updatedAtMs)
                    })
                }
            })
            if (bundle.memberTombstones.isNotEmpty()) {
                put("memberTombstones", JSONObject().apply {
                    bundle.memberTombstones.forEach { (uid, ts) -> put(uid, ts) }
                })
            }
            put("messages", JSONArray().apply {
                bundle.messages.takeLast(100).forEach { msg ->
                    put(JSONObject().apply {
                        put("id", msg.id)
                        put("authorId", msg.authorId)
                        put("authorName", msg.authorName)
                        put("authorIsOwner", msg.authorIsOwner)
                        put("text", msg.text)
                        if (!msg.replyToId.isNullOrBlank()) put("replyToId", msg.replyToId)
                        if (!msg.replyToAuthor.isNullOrBlank()) put("replyToAuthor", msg.replyToAuthor)
                        if (!msg.replyToPreview.isNullOrBlank()) put("replyToPreview", msg.replyToPreview)
                        put("createdAtMs", msg.createdAtMs)
                        put("updatedAtMs", msg.updatedAtMs)
                    })
                }
            })
            put("ideas", JSONArray().apply {
                bundle.ideas.forEach { idea ->
                    put(JSONObject().apply {
                        put("id", idea.id)
                        put("authorId", idea.authorId)
                        put("authorName", idea.authorName)
                        put("title", idea.title)
                        put("description", idea.description)
                        put("status", idea.status)
                        put("voterIds", JSONArray(idea.voterIds.toList()))
                        put("createdAtMs", idea.createdAtMs)
                        put("updatedAtMs", idea.updatedAtMs)
                    })
                }
            })
            put("memes", JSONArray().apply {
                bundle.memes.forEach { meme ->
                    put(JSONObject().apply {
                        put("id", meme.id)
                        put("authorId", meme.authorId)
                        put("authorName", meme.authorName)
                        put("authorRole", meme.authorRole)
                        put("caption", meme.caption)
                        if (!meme.imageObjectId.isNullOrBlank()) put("imageObjectId", meme.imageObjectId)
                        put("likerIds", JSONArray(meme.likerIds.toList()))
                        put("comments", JSONArray().apply {
                            meme.comments.forEach { cm ->
                                put(JSONObject().apply {
                                    put("id", cm.id)
                                    put("authorId", cm.authorId)
                                    put("authorName", cm.authorName)
                                    put("text", cm.text)
                                    put("createdAtMs", cm.createdAtMs)
                                })
                            }
                        })
                        put("createdAtMs", meme.createdAtMs)
                        put("updatedAtMs", meme.updatedAtMs)
                    })
                }
            })
            put("callRooms", JSONArray().apply {
                bundle.callRooms.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("title", r.title)
                        put("createdBy", r.createdBy)
                        put("isVideoEnabled", r.isVideoEnabled)
                        put("createdAtMs", r.createdAtMs)
                        put("updatedAtMs", r.updatedAtMs)
                    })
                }
            })
        }
    }

    private fun bundleFromJson(obj: JSONObject): ClassStateBundle {
        val cObj = obj.optJSONObject("classroom")
        val classroom = cObj?.let {
            FirestoreClassroom(
                id = it.optString("id", ""),
                name = it.optString("name", ""),
                description = it.optString("description", ""),
                inviteCode = it.optString("inviteCode", ""),
                inviteSecret = it.optString("inviteSecret", ""),
                codeExpiresAtMs = it.optLong("codeExpiresAtMs", 0L),
                customInviteCode = it.optString("customInviteCode", ""),
                customCodeExpiresAtMs = it.optLong("customCodeExpiresAtMs", 0L),
                ownerId = it.optString("ownerId", ""),
                ownerName = it.optString("ownerName", ""),
                memberCount = it.optInt("memberCount", 0),
                restObjectId = it.optString("restObjectId", ""),
                createdAtMs = it.optLong("createdAtMs", 0L),
                updatedAtMs = it.optLong("updatedAtMs", 0L)
            )
        }
        val membersArr = obj.optJSONArray("members") ?: JSONArray()
        val members = buildList {
            for (i in 0 until membersArr.length()) {
                val m = membersArr.optJSONObject(i) ?: continue
                val uid = normalizeCardId(m.optString("userId", ""))
                if (uid.isNotBlank()) {
                    add(
                        FirestoreClassMember(
                            id = uid,
                            userId = uid,
                            displayName = m.optString("displayName", "Student"),
                            roleLabel = m.optString("roleLabel", "STUDENT"),
                            isOwner = uid == classroom?.ownerId || m.optBoolean("isOwner", false),
                            joinedAtMs = m.optLong("joinedAtMs", 0L),
                            updatedAtMs = m.optLong("updatedAtMs", 0L)
                        )
                    )
                }
            }
        }
        val tombObj = obj.optJSONObject("memberTombstones")
        val memberTombstones = buildMap {
            if (tombObj != null) {
                val keys = tombObj.keys()
                while (keys.hasNext()) {
                    val k = normalizeCardId(keys.next())
                    if (k.isNotBlank()) {
                        put(k, tombObj.optLong(k, 0L))
                    }
                }
            }
        }
        val msgsArr = obj.optJSONArray("messages") ?: JSONArray()
        val messages = buildList {
            for (i in 0 until msgsArr.length()) {
                val m = msgsArr.optJSONObject(i) ?: continue
                val id = m.optString("id", "")
                val text = m.optString("text", "")
                if (id.isNotBlank() && text.isNotBlank()) {
                    add(
                        FirestoreClassMessage(
                            id = id,
                            authorId = normalizeCardId(m.optString("authorId", "")),
                            authorName = m.optString("authorName", "Student"),
                            authorIsOwner = m.optBoolean("authorIsOwner", false),
                            text = text,
                            replyToId = m.optString("replyToId", "").takeIf { it.isNotBlank() },
                            replyToAuthor = m.optString("replyToAuthor", "").takeIf { it.isNotBlank() },
                            replyToPreview = m.optString("replyToPreview", "").takeIf { it.isNotBlank() },
                            createdAtMs = m.optLong("createdAtMs", 0L),
                            updatedAtMs = m.optLong("updatedAtMs", 0L)
                        )
                    )
                }
            }
        }
        val ideasArr = obj.optJSONArray("ideas") ?: JSONArray()
        val ideas = buildList {
            for (i in 0 until ideasArr.length()) {
                val it = ideasArr.optJSONObject(i) ?: continue
                val votersArr = it.optJSONArray("voterIds") ?: JSONArray()
                val voters = buildSet {
                    for (j in 0 until votersArr.length()) {
                        votersArr.optString(j).takeIf { v -> v.isNotBlank() }?.let(::add)
                    }
                }
                add(
                    FirestoreClassIdea(
                        id = it.optString("id", ""),
                        authorId = it.optString("authorId", ""),
                        authorName = it.optString("authorName", "Student"),
                        title = it.optString("title", ""),
                        description = it.optString("description", ""),
                        status = IdeaStatus.fromCode(it.optString("status", "PROPOSED")).name,
                        votesCount = voters.size,
                        voterIds = voters,
                        createdAtMs = it.optLong("createdAtMs", 0L),
                        updatedAtMs = it.optLong("updatedAtMs", 0L)
                    )
                )
            }
        }
        val memesArr = obj.optJSONArray("memes") ?: JSONArray()
        val memes = buildList {
            for (i in 0 until memesArr.length()) {
                val it = memesArr.optJSONObject(i) ?: continue
                val likersArr = it.optJSONArray("likerIds") ?: JSONArray()
                val likers = buildSet {
                    for (j in 0 until likersArr.length()) {
                        likersArr.optString(j).takeIf { l -> l.isNotBlank() }?.let(::add)
                    }
                }
                val commentsArr = it.optJSONArray("comments") ?: JSONArray()
                val comments = buildList {
                    for (j in 0 until commentsArr.length()) {
                        val c = commentsArr.optJSONObject(j) ?: continue
                        add(
                            FirestoreMemeComment(
                                id = c.optString("id", ""),
                                authorId = c.optString("authorId", ""),
                                authorName = c.optString("authorName", "Student"),
                                text = c.optString("text", ""),
                                createdAtMs = c.optLong("createdAtMs", 0L)
                            )
                        )
                    }
                }
                add(
                    FirestoreClassMeme(
                        id = it.optString("id", ""),
                        authorId = it.optString("authorId", ""),
                        authorName = it.optString("authorName", "Student"),
                        authorRole = it.optString("authorRole", "STUDENT"),
                        caption = it.optString("caption", ""),
                        imageObjectId = it.optString("imageObjectId", "").takeIf { s -> s.isNotBlank() },
                        likesCount = likers.size,
                        likerIds = likers,
                        commentsCount = comments.size,
                        comments = comments,
                        createdAtMs = it.optLong("createdAtMs", 0L),
                        updatedAtMs = it.optLong("updatedAtMs", 0L)
                    )
                )
            }
        }
        val roomsArr = obj.optJSONArray("callRooms") ?: JSONArray()
        val rooms = buildList {
            for (i in 0 until roomsArr.length()) {
                val it = roomsArr.optJSONObject(i) ?: continue
                add(
                    FirestoreCallRoom(
                        id = it.optString("id", ""),
                        title = it.optString("title", ""),
                        createdBy = it.optString("createdBy", ""),
                        isVideoEnabled = it.optBoolean("isVideoEnabled", true),
                        createdAtMs = it.optLong("createdAtMs", 0L),
                        updatedAtMs = it.optLong("updatedAtMs", 0L)
                    )
                )
            }
        }
        return ClassStateBundle(
            classroom = classroom,
            members = members,
            messages = messages,
            ideas = ideas,
            memes = memes,
            callRooms = rooms,
            memberTombstones = memberTombstones
        )
    }

    internal class ClassStateReducer(private val expectedClassId: String = "") {
        private var classroom: FirestoreClassroom? = null
        private val members = LinkedHashMap<String, FirestoreClassMember>()
        private val memberTombstones = HashMap<String, Long>()
        private val messages = LinkedHashMap<String, FirestoreClassMessage>()
        private val deletedMessageIds = HashSet<String>()
        private val ideas = LinkedHashMap<String, FirestoreClassIdea>()
        private val deletedIdeaIds = HashSet<String>()
        private val memes = LinkedHashMap<String, FirestoreClassMeme>()
        private val deletedMemeIds = HashSet<String>()
        private val callRooms = LinkedHashMap<String, FirestoreCallRoom>()
        private val roomParticipants = LinkedHashMap<String, LinkedHashMap<String, FirestoreCallParticipant>>()
        private val appliedEventIds = HashSet<String>()
        private var serverClockOffsetMs: Long = 0L

        fun updateServerClockOffset(serverTimeMs: Long) {
            if (serverTimeMs > 0L) {
                serverClockOffsetMs = serverTimeMs - System.currentTimeMillis()
            }
        }

        private fun adjustedNowMs(nowMs: Long = System.currentTimeMillis()): Long = nowMs + serverClockOffsetMs

        fun applySnapshot(bundle: ClassStateBundle, isAuthoritativeRemote: Boolean = false) {
            val snapCid = bundle.classroom?.id.orEmpty()
            if (expectedClassId.isNotBlank() && snapCid.isNotBlank() && snapCid != expectedClassId) {
                return
            }

            bundle.memberTombstones.forEach { (uid, ts) ->
                val cleanUid = normalizeCardId(uid)
                if (cleanUid.isNotBlank()) {
                    val prev = memberTombstones[cleanUid] ?: 0L
                    if (ts > prev) memberTombstones[cleanUid] = ts
                }
            }

            val snapTs = bundle.classroom?.updatedAtMs ?: 0L
            if (classroom == null || (bundle.classroom != null && (isAuthoritativeRemote || snapTs >= (classroom?.updatedAtMs ?: 0L)))) {
                classroom = bundle.classroom
            }

            if (isAuthoritativeRemote) {
                val reconciled = LinkedHashMap<String, FirestoreClassMember>()
                bundle.members.forEach { m ->
                    val uid = normalizeCardId(m.userId)
                    if (uid.isNotBlank()) {
                        val tombTs = memberTombstones[uid] ?: 0L
                        if (m.updatedAtMs >= tombTs) {
                            val existing = members[uid]
                            reconciled[uid] = if (existing != null && existing.updatedAtMs > m.updatedAtMs) {
                                existing
                            } else {
                                m.copy(id = uid, userId = uid)
                            }
                        }
                    }
                }
                members.forEach { (uid, m) ->
                    if (!reconciled.containsKey(uid)) {
                        val tombTs = memberTombstones[uid] ?: 0L
                        if (m.updatedAtMs > snapTs && m.updatedAtMs > tombTs) {
                            reconciled[uid] = m
                        }
                    }
                }
                members.clear()
                members.putAll(reconciled)
            } else {
                bundle.members.forEach { m ->
                    val uid = normalizeCardId(m.userId)
                    if (uid.isNotBlank()) {
                        val tombTs = memberTombstones[uid] ?: 0L
                        if (m.updatedAtMs >= tombTs) {
                            val existing = members[uid]
                            if (existing == null || m.updatedAtMs > existing.updatedAtMs) {
                                members[uid] = m.copy(id = uid, userId = uid)
                            }
                        }
                    }
                }
            }

            bundle.messages.forEach { msg ->
                if (msg.id !in deletedMessageIds) {
                    val existing = messages[msg.id]
                    if (existing == null || msg.updatedAtMs > existing.updatedAtMs) {
                        messages[msg.id] = msg
                    }
                }
            }

            if (isAuthoritativeRemote) {
                val remoteIdeaIds = bundle.ideas.mapTo(HashSet()) { it.id }
                val ideasIter = ideas.entries.iterator()
                while (ideasIter.hasNext()) {
                    val entry = ideasIter.next()
                    if (entry.key !in remoteIdeaIds && entry.value.updatedAtMs <= snapTs) {
                        ideasIter.remove()
                    }
                }
            }
            bundle.ideas.forEach { idea ->
                if (idea.id !in deletedIdeaIds) {
                    val existing = ideas[idea.id]
                    if (existing == null || idea.updatedAtMs > existing.updatedAtMs) {
                        ideas[idea.id] = idea
                    }
                }
            }

            if (isAuthoritativeRemote) {
                val remoteMemeIds = bundle.memes.mapTo(HashSet()) { it.id }
                val memesIter = memes.entries.iterator()
                while (memesIter.hasNext()) {
                    val entry = memesIter.next()
                    if (entry.key !in remoteMemeIds && entry.value.updatedAtMs <= snapTs) {
                        memesIter.remove()
                    }
                }
            }
            bundle.memes.forEach { meme ->
                if (meme.id !in deletedMemeIds) {
                    val existing = memes[meme.id]
                    if (existing == null || meme.updatedAtMs > existing.updatedAtMs) {
                        memes[meme.id] = meme
                    }
                }
            }

            bundle.callRooms.forEach { r ->
                val existing = callRooms[r.id]
                if (existing == null || r.updatedAtMs > existing.updatedAtMs) {
                    callRooms[r.id] = r
                }
            }

            if (members.isNotEmpty() || isAuthoritativeRemote) {
                classroom = classroom?.copy(memberCount = members.size)
            }
        }

        fun pruneStaleCallParticipants(nowMs: Long): Boolean {
            val effectiveNow = adjustedNowMs(nowMs)
            var changed = false
            for ((_, map) in roomParticipants) {
                val it = map.entries.iterator()
                while (it.hasNext()) {
                    val entry = it.next()
                    if (effectiveNow - entry.value.updatedAtMs > 35_000L) {
                        it.remove()
                        changed = true
                    }
                }
            }
            return changed
        }

        fun applyEvent(ev: JSONObject, serverTimeMs: Long = 0L): Boolean {
            if (serverTimeMs > 0L) {
                updateServerClockOffset(serverTimeMs)
            }
            val evCid = ev.optString("classId", "")
            if (expectedClassId.isNotBlank() && evCid.isNotBlank() && evCid != expectedClassId) {
                return false
            }
            val evId = ev.optString("evId", "")
            if (evId.isNotBlank() && !appliedEventIds.add(evId)) return false
            val evType = ev.optString("evType", "")
            val actorId = normalizeCardId(ev.optString("actorId", ""))
            val ts = ev.optLong("ts", System.currentTimeMillis())
            if (actorId.isBlank()) return false

            return when (evType) {
                "CLASS_META" -> {
                    val cur = classroom ?: return false
                    val newRest = ev.optString("restObjectId", "").ifBlank { cur.restObjectId }
                    val newSecret = ev.optString("inviteSecret", "").ifBlank { cur.inviteSecret }
                    val newCode = ev.optString("inviteCode", "").ifBlank { cur.inviteCode }
                    val newExp = ev.optLong("codeExpiresAtMs", 0L).takeIf { it > 0L } ?: cur.codeExpiresAtMs
                    val hasCustomField = ev.has("customInviteCode")
                    val newCustomCode = if (hasCustomField) ev.optString("customInviteCode", "") else cur.customInviteCode
                    val newCustomExp = if (ev.has("customCodeExpiresAtMs")) {
                        ev.optLong("customCodeExpiresAtMs", 0L)
                    } else {
                        cur.customCodeExpiresAtMs
                    }
                    val changed = newRest != cur.restObjectId || newSecret != cur.inviteSecret ||
                        newCode != cur.inviteCode || newExp != cur.codeExpiresAtMs ||
                        newCustomCode != cur.customInviteCode || newCustomExp != cur.customCodeExpiresAtMs
                    if (changed) {
                        classroom = cur.copy(
                            restObjectId = newRest,
                            inviteSecret = newSecret,
                            inviteCode = newCode,
                            codeExpiresAtMs = newExp,
                            customInviteCode = newCustomCode,
                            customCodeExpiresAtMs = newCustomExp,
                            updatedAtMs = maxOf(cur.updatedAtMs, ts)
                        )
                    }
                    changed
                }

                "MEMBER_JOIN" -> {
                    val tombTs = memberTombstones[actorId] ?: 0L
                    if (ts <= tombTs) return false
                    val isOwner = actorId == classroom?.ownerId
                    val m = FirestoreClassMember(
                        id = actorId,
                        userId = actorId,
                        displayName = ev.optString("displayName", "Student").take(100),
                        roleLabel = ev.optString("roleLabel", "STUDENT").take(40),
                        isOwner = isOwner,
                        joinedAtMs = members[actorId]?.joinedAtMs ?: ts,
                        updatedAtMs = ts
                    )
                    members[actorId] = m
                    classroom = classroom?.copy(memberCount = members.size, updatedAtMs = maxOf(classroom?.updatedAtMs ?: 0L, ts))
                    true
                }

                "MEMBER_LEAVE" -> {
                    val prevTomb = memberTombstones[actorId] ?: 0L
                    if (ts > prevTomb) memberTombstones[actorId] = ts
                    val existingMember = members[actorId]
                    val removed = if (existingMember == null || ts >= existingMember.updatedAtMs) {
                        val wasPresent = members.remove(actorId) != null
                        for ((_, pMap) in roomParticipants) {
                            pMap.remove(actorId)
                        }
                        classroom = classroom?.copy(memberCount = members.size, updatedAtMs = maxOf(classroom?.updatedAtMs ?: 0L, ts))
                        wasPresent
                    } else {
                        false
                    }
                    removed
                }

                "MSG_ADD" -> {
                    val id = ev.optString("id", "").take(128)
                    val text = ev.optString("text", "").take(2000)
                    if (id.isBlank() || text.isBlank() || id in deletedMessageIds) return false
                    messages[id] = FirestoreClassMessage(
                        id = id,
                        authorId = actorId,
                        authorName = ev.optString("authorName", "Student").take(100),
                        authorIsOwner = actorId == classroom?.ownerId,
                        text = text,
                        replyToId = ev.optString("replyToId", "").takeIf { it.isNotBlank() },
                        replyToAuthor = ev.optString("replyToAuthor", "").takeIf { it.isNotBlank() },
                        replyToPreview = ev.optString("replyToPreview", "").takeIf { it.isNotBlank() },
                        createdAtMs = ts,
                        updatedAtMs = ts
                    )
                    true
                }

                "MSG_DEL" -> {
                    val id = ev.optString("id", "")
                    val existing = messages[id]
                    if (existing != null && existing.authorId != actorId && actorId != classroom?.ownerId) {
                        return false
                    }
                    deletedMessageIds.add(id)
                    messages.remove(id)
                    true
                }

                "IDEA_ADD" -> {
                    val id = ev.optString("id", "")
                    val title = ev.optString("title", "").take(120)
                    if (id.isBlank() || title.isBlank() || id in deletedIdeaIds) return false
                    ideas[id] = FirestoreClassIdea(
                        id = id,
                        authorId = actorId,
                        authorName = ev.optString("authorName", "Student").take(100),
                        title = title,
                        description = ev.optString("description", "").take(1000),
                        status = IdeaStatus.PROPOSED.name,
                        votesCount = 0,
                        voterIds = emptySet(),
                        createdAtMs = ts,
                        updatedAtMs = ts
                    )
                    true
                }

                "IDEA_VOTE" -> {
                    val id = ev.optString("id", "")
                    val existing = ideas[id] ?: return false
                    val nextVoters = if (actorId in existing.voterIds) {
                        existing.voterIds - actorId
                    } else {
                        existing.voterIds + actorId
                    }
                    ideas[id] = existing.copy(
                        voterIds = nextVoters,
                        votesCount = nextVoters.size,
                        updatedAtMs = maxOf(existing.updatedAtMs, ts)
                    )
                    true
                }

                "IDEA_STATUS" -> {
                    if (actorId != classroom?.ownerId) return false
                    val id = ev.optString("id", "")
                    val existing = ideas[id] ?: return false
                    val nextStatus = IdeaStatus.fromCode(ev.optString("status", ""))
                    ideas[id] = existing.copy(status = nextStatus.name, updatedAtMs = maxOf(existing.updatedAtMs, ts))
                    true
                }

                "IDEA_DEL" -> {
                    val id = ev.optString("id", "")
                    val existing = ideas[id]
                    if (existing != null && existing.authorId != actorId && actorId != classroom?.ownerId) {
                        return false
                    }
                    deletedIdeaIds.add(id)
                    ideas.remove(id)
                    true
                }

                "MEME_ADD" -> {
                    val id = ev.optString("id", "")
                    val caption = ev.optString("caption", "").take(500)
                    val imgObjId = ev.optString("imageObjectId", "").takeIf { it.isNotBlank() }
                    if (id.isBlank() || id in deletedMemeIds || (caption.isBlank() && imgObjId == null)) return false
                    memes[id] = FirestoreClassMeme(
                        id = id,
                        authorId = actorId,
                        authorName = ev.optString("authorName", "Student").take(100),
                        authorRole = ev.optString("authorRole", "STUDENT").take(40),
                        caption = caption,
                        imageObjectId = imgObjId,
                        createdAtMs = ts,
                        updatedAtMs = ts
                    )
                    true
                }

                "MEME_LIKE" -> {
                    val id = ev.optString("id", "")
                    val existing = memes[id] ?: return false
                    val nextLikers = if (actorId in existing.likerIds) {
                        existing.likerIds - actorId
                    } else {
                        existing.likerIds + actorId
                    }
                    memes[id] = existing.copy(
                        likerIds = nextLikers,
                        likesCount = nextLikers.size,
                        updatedAtMs = maxOf(existing.updatedAtMs, ts)
                    )
                    true
                }

                "MEME_COMMENT" -> {
                    val memeId = ev.optString("memeId", "")
                    val commentId = ev.optString("commentId", "")
                    val text = ev.optString("text", "").take(500)
                    val existing = memes[memeId] ?: return false
                    if (commentId.isBlank() || text.isBlank()) return false
                    if (existing.comments.any { it.id == commentId }) return false
                    val newComment = FirestoreMemeComment(
                        id = commentId,
                        authorId = actorId,
                        authorName = ev.optString("authorName", "Student").take(100),
                        text = text,
                        createdAtMs = ts
                    )
                    val updatedComments = (existing.comments + newComment).sortedBy { it.createdAtMs }
                    memes[memeId] = existing.copy(
                        comments = updatedComments,
                        commentsCount = updatedComments.size,
                        updatedAtMs = maxOf(existing.updatedAtMs, ts)
                    )
                    true
                }

                "MEME_DEL" -> {
                    val id = ev.optString("id", "")
                    val existing = memes[id]
                    if (existing != null && existing.authorId != actorId && actorId != classroom?.ownerId) {
                        return false
                    }
                    deletedMemeIds.add(id)
                    memes.remove(id)
                    true
                }

                "ROOM_ADD" -> {
                    val id = ev.optString("id", "")
                    val title = ev.optString("title", "").take(60)
                    if (id.isBlank() || title.isBlank()) return false
                    callRooms[id] = FirestoreCallRoom(
                        id = id,
                        title = title,
                        createdBy = actorId,
                        isVideoEnabled = ev.optBoolean("isVideoEnabled", true),
                        createdAtMs = ts,
                        updatedAtMs = ts
                    )
                    true
                }

                "CALL_STATE" -> {
                    val roomId = ev.optString("roomId", "")
                    if (roomId.isBlank()) return false
                    val effectiveTs = if (serverTimeMs > 0L) serverTimeMs else ts
                    if (adjustedNowMs() - effectiveTs > 35_000L) return false
                    val pMap = roomParticipants.getOrPut(roomId) { LinkedHashMap() }
                    val prev = pMap[actorId]
                    val sessionId = ev.optString("sessionId", "").ifBlank { prev?.sessionId.orEmpty() }
                    pMap[actorId] = FirestoreCallParticipant(
                        id = actorId,
                        userId = actorId,
                        sessionId = sessionId,
                        displayName = ev.optString("displayName", "Student").take(100),
                        micOn = ev.optBoolean("micOn", true),
                        cameraOn = ev.optBoolean("cameraOn", true),
                        deafened = ev.optBoolean("deafened", false),
                        speaking = ev.optBoolean("speaking", false),
                        joinedAtMs = prev?.joinedAtMs ?: effectiveTs,
                        updatedAtMs = effectiveTs
                    )
                    true
                }

                "CALL_LEAVE" -> {
                    val roomId = ev.optString("roomId", "")
                    val pMap = roomParticipants[roomId] ?: return false
                    val existing = pMap[actorId] ?: return false
                    val leaveSession = ev.optString("sessionId", "")
                    if (leaveSession.isNotBlank() && existing.sessionId.isNotBlank() && existing.sessionId != leaveSession) {
                        return false
                    }
                    pMap.remove(actorId) != null
                }

                else -> false
            }
        }

        fun toBundle(): ClassStateBundle {
            return ClassStateBundle(
                classroom = classroom,
                members = members.values.sortedBy { it.joinedAtMs },
                messages = messages.values.sortedBy { it.createdAtMs }.takeLast(200),
                ideas = ideas.values.sortedByDescending { it.createdAtMs },
                memes = memes.values.sortedByDescending { it.createdAtMs },
                callRooms = callRooms.values.sortedBy { it.createdAtMs },
                roomParticipants = roomParticipants.mapValues { (_, m) -> m.values.sortedBy { it.joinedAtMs } },
                memberTombstones = memberTombstones.toMap()
            )
        }
    }

    companion object {
        private const val TAG = "ClassroomServerRepo"
        private const val PREFS_NAME = "tablics_class_server_prefs"
        private const val REST_BASE_URL = "https://api.restful-api.dev/objects"
        private const val CLASS_DIRECTORY_ID = "ff808181a2289a8e01a288c59fc8470d"
        private const val CLASS_DIRECTORY_NAME = "tablics_classes_directory_v1"

        fun normalizeCardId(raw: String): String =
            raw.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }

        private fun hashToken(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest("tablics:$input".toByteArray())
            return digest.take(12).joinToString("") { "%02x".format(it) }
        }

        private fun codeTopic(code: String): String = "tablics_cls_code_v2_${hashToken("code:$code")}"
        private fun bindingTopic(cardId: String): String = "tablics_passport_cls_v2_${hashToken(normalizeCardId(cardId))}"
        private fun snapshotTopic(classId: String): String = "tablics_cls_snap_v2_$classId"
        private fun eventTopic(classId: String): String = "tablics_cls_ev_v2_$classId"
        private fun signalTopic(classId: String, roomId: String): String = "tablics_cls_sig_v2_${classId}_$roomId"
    }
}

package com.example.data.idcard

import android.content.Context
import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StudentIdCardData(
    val firstName: String = "",
    val surname: String = "",
    val cardId: String = "",
    val cardNumber: String = "",
    val createdDate: String = "",
    val photoPath: String? = null,
    val photoVersion: Long = 0L
) {
    val effectiveFirstName: String
        get() {
            val trimmedName = firstName.trim()
            if (surname.isNotBlank()) return trimmedName
            return if (trimmedName.contains(' ')) {
                trimmedName.substringBefore(' ').trim()
            } else {
                trimmedName
            }
        }

    val effectiveSurname: String
        get() {
            val trimmedSurname = surname.trim()
            if (trimmedSurname.isNotBlank()) return trimmedSurname
            val trimmedName = firstName.trim()
            return if (trimmedName.contains(' ')) {
                trimmedName.substringAfter(' ').trim()
            } else {
                ""
            }
        }

    val displayFullName: String
        get() {
            val combined = listOf(effectiveFirstName, effectiveSurname)
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .uppercase(Locale.getDefault())
            return combined.ifBlank { "NAME LASTNAME" }
        }

    fun toQrPayload(): String {
        return buildString {
            append("Name: ").append(effectiveFirstName).append('\n')
            append("Surname: ").append(effectiveSurname).append('\n')
            append("ID: ").append(cardId).append('\n')
            append("Card number: ").append(cardNumber).append('\n')
            append("Created date: ").append(createdDate)
        }
    }
}

class StudentIdCardManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureRandom = SecureRandom()

    private val _cardData = MutableStateFlow(loadOrInitialize())
    val cardData: StateFlow<StudentIdCardData> = _cardData.asStateFlow()

    private fun loadOrInitialize(): StudentIdCardData {
        val cardId = getOrCreateCardId()
        val cardNumber = getOrCreateCardNumber()
        val createdTs = getOrCreateAccountTimestamp()
        val createdDate = prefs.getString(KEY_CREATED_DATE_STR, null)
            ?.takeIf { it.isNotBlank() }
            ?: formatDate(createdTs)
        val firstName = prefs.getString(KEY_USER_NAME, "") ?: ""
        val surname = prefs.getString(KEY_USER_SURNAME, "") ?: ""
        val photoFile = resolveExistingPhotoFile()

        return StudentIdCardData(
            firstName = firstName,
            surname = surname,
            cardId = cardId,
            cardNumber = cardNumber,
            createdDate = createdDate,
            photoPath = photoFile?.absolutePath,
            photoVersion = photoFile?.lastModified() ?: 0L
        )
    }

    fun refreshFromPrefs() {
        val current = _cardData.value
        val cardId = getOrCreateCardId()
        val cardNumber = getOrCreateCardNumber()
        val firstName = prefs.getString(KEY_USER_NAME, "") ?: ""
        val surname = prefs.getString(KEY_USER_SURNAME, "") ?: ""
        val createdTs = getOrCreateAccountTimestamp()
        val createdDate = prefs.getString(KEY_CREATED_DATE_STR, null)
            ?.takeIf { it.isNotBlank() }
            ?: formatDate(createdTs)
        val photoFile = resolveExistingPhotoFile()
        _cardData.value = current.copy(
            firstName = firstName,
            surname = surname,
            cardId = cardId,
            cardNumber = cardNumber,
            createdDate = createdDate,
            photoPath = photoFile?.absolutePath,
            photoVersion = photoFile?.lastModified() ?: 0L
        )
    }

    fun regenerateCardId(): String {
        val generated = generateRandomCardId()
        prefs.edit().putString(KEY_CARD_ID, generated).apply()
        _cardData.value = _cardData.value.copy(cardId = generated)
        return generated
    }

    fun prepareFreshCardForSignup(firstName: String = "", surname: String = "") {
        val cleanName = firstName.trim()
        val cleanSurname = surname.trim()
        val newId = generateRandomCardId()
        val newNumber = generateRandomCardNumber()
        val nowTs = System.currentTimeMillis()
        val newDate = formatDate(nowTs)
        val photoFile = File(appContext.filesDir, PHOTO_FILE_NAME)
        if (photoFile.exists()) {
            photoFile.delete()
        }
        prefs.edit()
            .putString(KEY_CARD_ID, newId)
            .putString(KEY_CARD_NUMBER, newNumber)
            .putLong(KEY_ACCOUNT_CREATED_TS, nowTs)
            .putString(KEY_CREATED_DATE_STR, newDate)
            .putString(KEY_USER_NAME, cleanName)
            .putString(KEY_USER_SURNAME, cleanSurname)
            .remove(KEY_PHOTO_PATH)
            .apply()
        _cardData.value = StudentIdCardData(
            firstName = cleanName,
            surname = cleanSurname,
            cardId = newId,
            cardNumber = newNumber,
            createdDate = newDate,
            photoPath = null,
            photoVersion = nowTs
        )
    }

    fun restoreAccountCard(
        cardId: String,
        cardNumber: String,
        createdDate: String,
        firstName: String,
        surname: String
    ) {
        val previousId = _cardData.value.cardId
        val cleanId = cardId.trim().uppercase(Locale.US)
        val cleanNumber = cardNumber.trim().ifBlank { getOrCreateCardNumber() }
        val cleanName = firstName.trim()
        val cleanSurname = surname.trim()
        val cleanDate = createdDate.trim().ifBlank { formatDate(System.currentTimeMillis()) }
        val parsedTs = try {
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).parse(cleanDate)?.time
        } catch (_: Exception) {
            null
        } ?: System.currentTimeMillis()

        val switchingCard = previousId.isNotBlank() && !previousId.equals(cleanId, ignoreCase = true)
        if (switchingCard) {
            val photoFile = File(appContext.filesDir, PHOTO_FILE_NAME)
            if (photoFile.exists()) {
                photoFile.delete()
            }
        }

        val editor = prefs.edit()
            .putString(KEY_CARD_ID, cleanId)
            .putString(KEY_CARD_NUMBER, cleanNumber)
            .putLong(KEY_ACCOUNT_CREATED_TS, parsedTs)
            .putString(KEY_CREATED_DATE_STR, cleanDate)
            .putString(KEY_USER_NAME, cleanName)
            .putString(KEY_USER_SURNAME, cleanSurname)
        if (switchingCard) {
            editor.remove(KEY_PHOTO_PATH)
        }
        editor.apply()

        val photoFile = if (switchingCard) null else resolveExistingPhotoFile()
        _cardData.value = StudentIdCardData(
            firstName = cleanName,
            surname = cleanSurname,
            cardId = cleanId,
            cardNumber = cleanNumber,
            createdDate = cleanDate,
            photoPath = photoFile?.absolutePath,
            photoVersion = photoFile?.lastModified() ?: System.currentTimeMillis()
        )
    }

    fun updateNameAndSurname(firstName: String, surname: String) {
        val cleanName = firstName.trim()
        val cleanSurname = surname.trim()
        prefs.edit()
            .putString(KEY_USER_NAME, cleanName)
            .putString(KEY_USER_SURNAME, cleanSurname)
            .apply()
        _cardData.value = _cardData.value.copy(
            firstName = cleanName,
            surname = cleanSurname
        )
    }

    suspend fun savePhotoFromUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val photoFile = File(appContext.filesDir, PHOTO_FILE_NAME)
            val tempFile = File(appContext.filesDir, "$PHOTO_FILE_NAME.tmp")
            val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
                true
            } ?: false

            if (!copied || !tempFile.exists() || tempFile.length() == 0L) {
                tempFile.delete()
                return@withContext false
            }

            if (photoFile.exists()) {
                photoFile.delete()
            }
            if (!tempFile.renameTo(photoFile)) {
                tempFile.copyTo(photoFile, overwrite = true)
                tempFile.delete()
            }

            val version = System.currentTimeMillis()
            prefs.edit().putString(KEY_PHOTO_PATH, photoFile.absolutePath).apply()
            _cardData.value = _cardData.value.copy(
                photoPath = photoFile.absolutePath,
                photoVersion = version
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun clearPhoto() {
        val photoFile = File(appContext.filesDir, PHOTO_FILE_NAME)
        if (photoFile.exists()) {
            photoFile.delete()
        }
        prefs.edit().remove(KEY_PHOTO_PATH).apply()
        _cardData.value = _cardData.value.copy(
            photoPath = null,
            photoVersion = System.currentTimeMillis()
        )
    }

    private fun resolveExistingPhotoFile(): File? {
        val savedPath = prefs.getString(KEY_PHOTO_PATH, null)
        if (!savedPath.isNullOrBlank()) {
            val savedFile = File(savedPath)
            if (savedFile.exists() && savedFile.length() > 0L) {
                return savedFile
            }
        }
        val defaultFile = File(appContext.filesDir, PHOTO_FILE_NAME)
        return if (defaultFile.exists() && defaultFile.length() > 0L) defaultFile else null
    }

    private fun generateRandomCardId(): String {
        val chars = mutableListOf<Char>()
        val digits = "0123456789"
        val letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        repeat(4) { chars.add(digits[secureRandom.nextInt(digits.length)]) }
        repeat(4) { chars.add(letters[secureRandom.nextInt(letters.length)]) }
        chars.shuffle(secureRandom)
        return chars.joinToString("")
    }

    private fun generateRandomCardNumber(): String {
        val block3 = buildString {
            repeat(4) { append(secureRandom.nextInt(10)) }
        }
        val block4 = buildString {
            repeat(4) { append(secureRandom.nextInt(10)) }
        }
        return "5451 8821 $block3 $block4"
    }

    private fun getOrCreateCardId(): String {
        val existing = prefs.getString(KEY_CARD_ID, null)
        if (!existing.isNullOrBlank() && existing.length == 8 && existing.all { it.isLetterOrDigit() }) {
            return existing.uppercase(Locale.US)
        }
        val generated = generateRandomCardId()
        prefs.edit().putString(KEY_CARD_ID, generated).apply()
        return generated
    }

    private fun getOrCreateCardNumber(): String {
        val existing = prefs.getString(KEY_CARD_NUMBER, null)
        if (!existing.isNullOrBlank() && existing.startsWith("5451 8821 ") && existing.length == 19) {
            return existing
        }
        val generated = generateRandomCardNumber()
        prefs.edit().putString(KEY_CARD_NUMBER, generated).apply()
        return generated
    }

    private fun getOrCreateAccountTimestamp(): Long {
        val saved = prefs.getLong(KEY_ACCOUNT_CREATED_TS, 0L)
        val firebaseCreated = try {
            Firebase.auth.currentUser?.metadata?.creationTimestamp?.takeIf { it > 0L }
        } catch (_: Exception) {
            null
        }
        if (saved > 0L) {
            if (firebaseCreated != null && firebaseCreated < saved) {
                prefs.edit().putLong(KEY_ACCOUNT_CREATED_TS, firebaseCreated).apply()
                return firebaseCreated
            }
            return saved
        }
        val initial = firebaseCreated ?: System.currentTimeMillis()
        prefs.edit().putLong(KEY_ACCOUNT_CREATED_TS, initial).apply()
        return initial
    }

    private fun formatDate(timestampMs: Long): String {
        return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(timestampMs))
    }

    companion object {
        private const val PREFS_NAME = "tablics_prefs"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_SURNAME = "user_surname"
        private const val KEY_CARD_ID = "student_id_code"
        private const val KEY_CARD_NUMBER = "student_card_number"
        private const val KEY_ACCOUNT_CREATED_TS = "account_created_timestamp"
        private const val KEY_CREATED_DATE_STR = "student_created_date_str"
        private const val KEY_PHOTO_PATH = "student_photo_path"
        private const val PHOTO_FILE_NAME = "student_id_photo.jpg"
    }
}

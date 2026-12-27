package com.example.data.book

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.Strings
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class SubjectBook(
    val subject: String,
    val fileName: String,
    val fileUri: String,
    val mimeType: String = "application/pdf",
    val fileSizeFormatted: String = "",
    val addedAt: Long = System.currentTimeMillis()
)

class SubjectBookManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("tablics_subject_books", Context.MODE_PRIVATE)

    fun getBookForSubject(subject: String): SubjectBook? {
        val key = normalizeKey(subject)
        val jsonStr = prefs.getString("book_$key", null) ?: return null
        return try {
            val json = JSONObject(jsonStr)
            SubjectBook(
                subject = json.optString("subject", subject),
                fileName = json.optString("fileName", ""),
                fileUri = json.optString("fileUri", ""),
                mimeType = json.optString("mimeType", "application/pdf"),
                fileSizeFormatted = json.optString("fileSizeFormatted", ""),
                addedAt = json.optLong("addedAt", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun hasBook(subject: String): Boolean {
        return getBookForSubject(subject) != null
    }

    fun saveBook(book: SubjectBook) {
        val key = normalizeKey(book.subject)
        val json = JSONObject().apply {
            put("subject", book.subject)
            put("fileName", book.fileName)
            put("fileUri", book.fileUri)
            put("mimeType", book.mimeType)
            put("fileSizeFormatted", book.fileSizeFormatted)
            put("addedAt", book.addedAt)
        }
        prefs.edit().putString("book_$key", json.toString()).apply()
    }

    fun removeBook(subject: String) {
        val key = normalizeKey(subject)
        prefs.edit().remove("book_$key").apply()
    }

    fun openBook(book: SubjectBook): Boolean {
        val lang = Strings.currentLanguage(context)
        if (book.fileUri.isBlank()) {
            Toast.makeText(context, AppL10nServices.fileNotFound(lang), Toast.LENGTH_SHORT).show()
            return false
        }
        val uri = Uri.parse(book.fileUri)
        val mime = if (book.mimeType.isNotBlank()) book.mimeType else "application/pdf"

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
        }

        return try {
            context.startActivity(Intent.createChooser(intent, AppL10nServices.openChooserTitle(book.fileName, lang)))
            true
        } catch (_: Exception) {
            try {
                val genericIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "*/*")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                }
                context.startActivity(Intent.createChooser(genericIntent, AppL10nServices.openFileChooser(lang)))
                true
            } catch (_: Exception) {
                Toast.makeText(context, AppL10nServices.noPdfReaderApp(book.fileName, lang), Toast.LENGTH_LONG).show()
                false
            }
        }
    }

    fun persistUriPermission(uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
            // Some URI providers don't support persistable permissions
        }
    }

    fun extractFileInfo(uri: Uri): Pair<String, String> {
        val lang = Strings.currentLanguage(context)
        var name = AppL10nServices.defaultBookFileName(lang)
        var sizeFormatted = ""
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex != -1) {
                        name = cursor.getString(nameIndex) ?: name
                    }
                    if (sizeIndex != -1) {
                        val bytes = cursor.getLong(sizeIndex)
                        if (bytes > 0) {
                            sizeFormatted = formatBytes(bytes)
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        return name to sizeFormatted
    }

    private fun normalizeKey(subject: String): String {
        return subject.trim().lowercase(Locale.ROOT)
    }

    private fun formatBytes(bytes: Long): String {
        val lang = Strings.currentLanguage(context)
        val locale = Strings.localeFor(lang)
        return when {
            bytes >= 1024 * 1024 -> String.format(locale, "%.1f %s", bytes.toDouble() / (1024 * 1024), AppL10nServices.unitMb(lang))
            bytes >= 1024 -> String.format(locale, "%.1f %s", bytes.toDouble() / 1024, AppL10nServices.unitKb(lang))
            else -> "$bytes ${AppL10nServices.unitB(lang)}"
        }
    }
}

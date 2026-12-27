package com.example.data.textbook

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.Strings
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class SubjectTextbookManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("tablics_textbooks_prefs", Context.MODE_PRIVATE)

    private val textbooksDir: File by lazy {
        val dir = File(context.filesDir, "textbooks")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        dir
    }

    private fun normalizeKey(subject: String): String {
        return subject.trim().lowercase(Locale.ROOT)
    }

    fun getAllTextbooks(): Map<String, SubjectTextbook> {
        val all = mutableMapOf<String, SubjectTextbook>()
        prefs.all.forEach { (key, value) ->
            if (key.startsWith("book_") && value is String) {
                val tb = SubjectTextbook.fromJson(value)
                if (tb != null) {
                    val file = File(tb.internalPath)
                    if (file.exists()) {
                        all[normalizeKey(tb.subjectName)] = tb
                    }
                }
            }
        }
        return all
    }

    fun getTextbook(subject: String): SubjectTextbook? {
        val key = "book_${normalizeKey(subject)}"
        val json = prefs.getString(key, null) ?: return null
        val textbook = SubjectTextbook.fromJson(json) ?: return null
        val file = File(textbook.internalPath)
        return if (file.exists()) textbook else null
    }

    fun attachTextbook(subject: String, sourceUri: Uri): SubjectTextbook? {
        return try {
            val resolver = context.contentResolver
            var fileName = "book_${System.currentTimeMillis()}.pdf"
            var fileSize = 0L

            resolver.query(sourceUri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex) ?: fileName
                    }
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex != -1) {
                        fileSize = cursor.getLong(sizeIndex)
                    }
                }
            }

            var mimeType = resolver.getType(sourceUri)
            if (mimeType.isNullOrBlank() || mimeType == "*/*") {
                mimeType = inferMimeType(fileName)
            }

            // Clean file name
            val safeBaseName = fileName.replace("[^a-zA-Z0-9._-]".toRegex(), "_")
            val targetFile = File(textbooksDir, "${System.currentTimeMillis()}_$safeBaseName")

            resolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            if (fileSize <= 0) {
                fileSize = targetFile.length()
            }

            val formattedSize = formatFileSize(fileSize)
            val textbook = SubjectTextbook(
                subjectName = subject.trim(),
                fileName = fileName,
                internalPath = targetFile.absolutePath,
                mimeType = mimeType,
                fileSizeFormatted = formattedSize,
                attachedAt = System.currentTimeMillis()
            )

            val key = "book_${normalizeKey(subject)}"
            prefs.edit().putString(key, textbook.toJson()).apply()
            textbook
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun removeTextbook(subject: String): Boolean {
        val key = "book_${normalizeKey(subject)}"
        val json = prefs.getString(key, null) ?: return false
        val textbook = SubjectTextbook.fromJson(json)
        if (textbook != null) {
            val file = File(textbook.internalPath)
            if (file.exists()) {
                file.delete()
            }
        }
        prefs.edit().remove(key).apply()
        return true
    }

    fun openTextbook(activityOrContext: Context, textbook: SubjectTextbook): Boolean {
        val lang = Strings.currentLanguage(activityOrContext)
        val file = File(textbook.internalPath)
        if (!file.exists()) {
            Toast.makeText(
                activityOrContext,
                AppL10nServices.fileNameNotFound(textbook.fileName, lang),
                Toast.LENGTH_SHORT
            ).show()
            return false
        }

        return try {
            val uri = FileProvider.getUriForFile(
                activityOrContext,
                "${activityOrContext.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, textbook.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            activityOrContext.startActivity(
                Intent.createChooser(intent, AppL10nServices.openChooserTitle(textbook.subjectName, lang))
            )
            true
        } catch (e: ActivityNotFoundException) {
            // Fallback: try opening with generic "*/*" or prompt to install reader
            try {
                val uri = FileProvider.getUriForFile(
                    activityOrContext,
                    "${activityOrContext.packageName}.fileprovider",
                    file
                )
                val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "*/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                activityOrContext.startActivity(
                    Intent.createChooser(fallbackIntent, AppL10nServices.openFileNamedChooser(textbook.fileName, lang))
                )
                true
            } catch (ex: Exception) {
                Toast.makeText(
                    activityOrContext,
                    AppL10nServices.noPdfReaderApp(textbook.fileName, lang),
                    Toast.LENGTH_LONG
                ).show()
                false
            }
        } catch (e: Exception) {
            Toast.makeText(
                activityOrContext,
                AppL10nServices.openFileError(e.localizedMessage, lang),
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }

    private fun inferMimeType(fileName: String): String {
        val lower = fileName.lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".epub") -> "application/epub+zip"
            lower.endsWith(".fb2") -> "application/x-fictionbook+xml"
            lower.endsWith(".djvu") || lower.endsWith(".djv") -> "image/vnd.djvu"
            lower.endsWith(".doc") -> "application/msword"
            lower.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            lower.endsWith(".txt") -> "text/plain"
            lower.endsWith(".ppt") -> "application/vnd.ms-powerpoint"
            lower.endsWith(".pptx") -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            lower.endsWith(".xls") -> "application/vnd.ms-excel"
            lower.endsWith(".xlsx") -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            else -> "application/pdf"
        }
    }

    private fun formatFileSize(bytes: Long): String {
        val lang = Strings.currentLanguage(context)
        val locale = Strings.localeFor(lang)
        if (bytes <= 0) return "0 ${AppL10nServices.unitB(lang)}"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(locale, "%.1f %s", gb, AppL10nServices.unitGb(lang))
            mb >= 1.0 -> String.format(locale, "%.1f %s", mb, AppL10nServices.unitMb(lang))
            kb >= 1.0 -> String.format(locale, "%.0f %s", kb, AppL10nServices.unitKb(lang))
            else -> "$bytes ${AppL10nServices.unitB(lang)}"
        }
    }
}

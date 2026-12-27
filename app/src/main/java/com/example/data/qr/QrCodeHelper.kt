package com.example.data.qr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.Base64
import com.example.data.Lesson
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.AppLanguage
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

sealed class QrScanResult {
    data class DirectSchedule(val lessons: List<Lesson>) : QrScanResult()
    data class CloudSyncCode(val syncId: String) : QrScanResult()
    data class StudentIdCard(
        val name: String,
        val surname: String,
        val id: String,
        val cardNumber: String,
        val createdDate: String,
        val rawText: String
    ) : QrScanResult()
    data class Error(val message: String) : QrScanResult()
}

object QrCodeHelper {

    /**
     * Generates a modern, clean QR Code Bitmap with low dot density (ErrorCorrectionLevel.L)
     * and high contrast for effortless instant scanning from any device.
     */
    fun generateQrBitmap(
        content: String,
        sizePx: Int = 600,
        darkColor: Int = Color.parseColor("#1E1B4B"),
        lightColor: Int = Color.WHITE
    ): Bitmap {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1,
            // ErrorCorrectionLevel.L uses minimal redundancy -> drastically fewer dots and huge scan speed
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L
        )
        val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
        val matrixWidth = bitMatrix.width
        val matrixHeight = bitMatrix.height

        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(lightColor)

        val cellSize = sizePx.toFloat() / matrixWidth
        val padding = cellSize * 0.05f

        val defaultDark = Color.parseColor("#1E1B4B")
        val useGradient = (darkColor == defaultDark)

        val dataPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            if (useGradient) {
                shader = LinearGradient(
                    0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                    defaultDark,
                    Color.parseColor("#4338CA"),
                    Shader.TileMode.CLAMP
                )
            } else {
                color = darkColor
            }
            style = Paint.Style.FILL
        }

        val finderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkColor
            style = Paint.Style.FILL
        }

        val finderStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkColor
            style = Paint.Style.STROKE
            strokeWidth = cellSize * 0.95f
        }

        fun isFinder(x: Int, y: Int): Boolean {
            return (x in 0..6 && y in 0..6) ||
                   (x in (matrixWidth - 7) until matrixWidth && y in 0..6) ||
                   (x in 0..6 && y in (matrixHeight - 7) until matrixHeight)
        }

        // 1. Draw rounded data dots
        for (y in 0 until matrixHeight) {
            for (x in 0 until matrixWidth) {
                if (isFinder(x, y)) continue
                if (bitMatrix.get(x, y)) {
                    val left = x * cellSize + padding
                    val top = y * cellSize + padding
                    val right = (x + 1) * cellSize - padding
                    val bottom = (y + 1) * cellSize - padding
                    val cornerRadius = cellSize * 0.28f
                    canvas.drawRoundRect(RectF(left, top, right, bottom), cornerRadius, cornerRadius, dataPaint)
                }
            }
        }

        // 2. Draw sharp, high-contrast finder patterns
        fun drawFinderPattern(startX: Float, startY: Float) {
            val outerBox = RectF(
                startX + cellSize * 0.5f,
                startY + cellSize * 0.5f,
                startX + cellSize * 6.5f,
                startY + cellSize * 6.5f
            )
            val outerRadius = cellSize * 1.5f
            canvas.drawRoundRect(outerBox, outerRadius, outerRadius, finderStrokePaint)

            val innerBox = RectF(
                startX + cellSize * 2f,
                startY + cellSize * 2f,
                startX + cellSize * 5f,
                startY + cellSize * 5f
            )
            val innerRadius = cellSize * 0.8f
            canvas.drawRoundRect(innerBox, innerRadius, innerRadius, finderPaint)
        }

        // Top-left
        drawFinderPattern(0f, 0f)
        // Top-right
        drawFinderPattern((matrixWidth - 7) * cellSize, 0f)
        // Bottom-left
        drawFinderPattern(0f, (matrixHeight - 7) * cellSize)

        return bitmap
    }

    /**
     * Compresses the lessons list into an ultra-compact payload with minimal footprint.
     */
    fun encodeLessonsToQrPayload(lessons: List<Lesson>): String {
        // Build compact pipe-delimited format:
        // s|d|t1|t2|r|tea|tp|c|i|hw|n|w
        val sb = StringBuilder()
        for ((idx, l) in lessons.withIndex()) {
            if (idx > 0) sb.append("\n")
            sb.append(escape(l.subject)).append("|")
            sb.append(l.dayOfWeek).append("|")
            sb.append(l.startTime).append("|")
            sb.append(l.endTime).append("|")
            sb.append(escape(l.classroom)).append("|")
            sb.append(escape(l.teacher)).append("|")
            sb.append(escape(l.type)).append("|")
            sb.append(l.colorHex).append("|")
            sb.append(l.iconName).append("|")
            sb.append(escape(l.homework)).append("|")
            sb.append(escape(l.note)).append("|")
            sb.append(l.weekType)
        }

        val rawBytes = sb.toString().toByteArray(Charsets.UTF_8)
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(rawBytes) }
        val compressed = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
        return "TABLICS:V2:$compressed"
    }

    private fun escape(text: String): String {
        return text.replace("|", "/").replace("\n", " ")
    }

    /**
     * Decodes QR payload text. Supports ultra-compact V2 format, V1 JSON format, Cloud sync code, or raw JSON.
     */
    fun parseScannedPayload(payload: String, language: AppLanguage = AppLanguage.RU): QrScanResult {
        val trimmed = payload.trim()
        if (trimmed.isEmpty()) {
            return QrScanResult.Error(AppL10nServices.qrEmpty(language))
        }

        // 1. Ultra-compact V2 format
        if (trimmed.startsWith("TABLICS:V2:")) {
            val base64Data = trimmed.removePrefix("TABLICS:V2:")
            try {
                val compressed = Base64.decode(base64Data, Base64.DEFAULT)
                val bis = ByteArrayInputStream(compressed)
                val decompressed = GZIPInputStream(bis).bufferedReader(Charsets.UTF_8).use { it.readText() }
                val lessons = parseCompactDelimited(decompressed, language)
                if (lessons.isNotEmpty()) {
                    return QrScanResult.DirectSchedule(lessons)
                }
            } catch (e: Exception) {
                return QrScanResult.Error(AppL10nServices.qrReadScheduleError(e.localizedMessage, language))
            }
        }

        // 2. Direct offline compressed schedule (Legacy V1)
        if (trimmed.startsWith("TABLICS:DATA:") || trimmed.startsWith("TABLICS:OFFLINE:")) {
            val base64Data = if (trimmed.startsWith("TABLICS:DATA:")) {
                trimmed.removePrefix("TABLICS:DATA:")
            } else {
                trimmed.removePrefix("TABLICS:OFFLINE:")
            }
            try {
                val compressed = Base64.decode(base64Data, Base64.DEFAULT)
                val bis = ByteArrayInputStream(compressed)
                val decompressed = GZIPInputStream(bis).bufferedReader(Charsets.UTF_8).use { it.readText() }
                val array = JSONArray(decompressed)
                val lessons = parseJsonArray(array, language)
                if (lessons.isNotEmpty()) {
                    return QrScanResult.DirectSchedule(lessons)
                }
            } catch (e: Exception) {
                return QrScanResult.Error(AppL10nServices.qrReadScheduleError(e.localizedMessage, language))
            }
        }

        // 3. Cloud Sync Code format
        if (trimmed.startsWith("TABLICS:SYNC:") || trimmed.startsWith("TABLICS:CODE:")) {
            val code = trimmed.substringAfter(":")
            val syncId = code.substringAfter(":")
            if (syncId.isNotBlank()) {
                return QrScanResult.CloudSyncCode(syncId.trim())
            }
        }

        // 4. Raw JSON containing "lessons"
        if (trimmed.startsWith("{") && trimmed.contains("lessons")) {
            try {
                val root = JSONObject(trimmed)
                val array = if (root.has("lessons")) {
                    root.getJSONArray("lessons")
                } else if (root.has("data") && root.getJSONObject("data").has("lessons")) {
                    root.getJSONObject("data").getJSONArray("lessons")
                } else {
                    null
                }
                if (array != null) {
                    val lessons = parseFullJsonArray(array, language)
                    if (lessons.isNotEmpty()) {
                        return QrScanResult.DirectSchedule(lessons)
                    }
                }
            } catch (_: Exception) { }
        }

        // 5. Student ID Card plain-text QR format
        if (trimmed.startsWith("Name:") &&
            trimmed.contains("ID:") &&
            trimmed.contains("Card number:")
        ) {
            val fields = mutableMapOf<String, String>()
            trimmed.lines().forEach { line ->
                val idx = line.indexOf(':')
                if (idx > 0) {
                    val key = line.substring(0, idx).trim()
                    val value = line.substring(idx + 1).trim()
                    fields[key] = value
                }
            }
            return QrScanResult.StudentIdCard(
                name = fields["Name"].orEmpty(),
                surname = fields["Surname"].orEmpty(),
                id = fields["ID"].orEmpty(),
                cardNumber = fields["Card number"].orEmpty(),
                createdDate = fields["Created date"].orEmpty(),
                rawText = trimmed
            )
        }

        // 6. Plain sync ID if it looks like an identifier
        if (trimmed.length in 6..40 && trimmed.matches(Regex("^[a-zA-Z0-9_-]+$"))) {
            return QrScanResult.CloudSyncCode(trimmed)
        }

        return QrScanResult.Error(AppL10nServices.qrUnrecognizedFormat(language))
    }

    private fun parseCompactDelimited(text: String, language: AppLanguage): List<Lesson> {
        val list = mutableListOf<Lesson>()
        val lines = text.lines()
        val defaultSubject = AppL10nServices.qrDefaultSubject(language)
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isBlank()) continue
            val parts = trimmed.split("|")
            if (parts.isNotEmpty()) {
                val subject = parts.getOrNull(0) ?: defaultSubject
                val day = parts.getOrNull(1)?.toIntOrNull() ?: 1
                val t1 = parts.getOrNull(2) ?: "08:30"
                val t2 = parts.getOrNull(3) ?: "09:15"
                val room = parts.getOrNull(4) ?: ""
                val teacher = parts.getOrNull(5) ?: ""
                val type = parts.getOrNull(6) ?: "Урок"
                val color = parts.getOrNull(7) ?: "#4F46E5"
                val icon = parts.getOrNull(8) ?: "book"
                val hw = parts.getOrNull(9) ?: ""
                val note = parts.getOrNull(10) ?: ""
                val week = parts.getOrNull(11)?.toIntOrNull() ?: 0

                list.add(
                    Lesson(
                        id = 0,
                        subject = subject,
                        dayOfWeek = day,
                        startTime = t1,
                        endTime = t2,
                        classroom = room,
                        teacher = teacher,
                        type = type,
                        colorHex = if (color.startsWith("#")) color else "#4F46E5",
                        iconName = icon,
                        homework = hw,
                        isHomeworkDone = false,
                        note = note,
                        weekType = week,
                        isCompleted = false
                    )
                )
            }
        }
        return list
    }

    private fun parseJsonArray(array: JSONArray, language: AppLanguage): List<Lesson> {
        val list = mutableListOf<Lesson>()
        val defaultSubject = AppL10nServices.qrDefaultSubject(language)
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            list.add(
                Lesson(
                    id = 0,
                    subject = o.optString("s", defaultSubject),
                    dayOfWeek = o.optInt("d", 1),
                    startTime = o.optString("t1", "08:30"),
                    endTime = o.optString("t2", "09:15"),
                    classroom = o.optString("r", ""),
                    teacher = o.optString("tea", ""),
                    type = o.optString("tp", "Урок"),
                    colorHex = o.optString("c", "#4F46E5"),
                    iconName = o.optString("i", "book"),
                    homework = o.optString("hw", ""),
                    isHomeworkDone = false,
                    note = o.optString("n", ""),
                    weekType = o.optInt("w", 0),
                    isCompleted = false
                )
            )
        }
        return list
    }

    private fun parseFullJsonArray(array: JSONArray, language: AppLanguage): List<Lesson> {
        val list = mutableListOf<Lesson>()
        val defaultSubject = AppL10nServices.qrDefaultSubject(language)
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            list.add(
                Lesson(
                    id = 0,
                    subject = o.optString("subject", defaultSubject),
                    teacher = o.optString("teacher", ""),
                    classroom = o.optString("classroom", ""),
                    dayOfWeek = o.optInt("dayOfWeek", 1),
                    startTime = o.optString("startTime", "08:30"),
                    endTime = o.optString("endTime", "09:15"),
                    type = o.optString("type", "Урок"),
                    colorHex = o.optString("colorHex", "#4F46E5"),
                    homework = o.optString("homework", ""),
                    isHomeworkDone = o.optBoolean("isHomeworkDone", false),
                    note = o.optString("note", ""),
                    iconName = o.optString("iconName", "book"),
                    weekType = o.optInt("weekType", 0),
                    isCompleted = o.optBoolean("isCompleted", false)
                )
            )
        }
        return list
    }

    /**
     * Decodes a QR Code from a Bitmap image.
     */
    fun decodeQrFromBitmap(bitmap: Bitmap, rotationDegrees: Int = 0): String? {
        val processedBitmap = if (rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } else {
            bitmap
        }

        return try {
            val width = processedBitmap.width
            val height = processedBitmap.height
            val pixels = IntArray(width * height)
            processedBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val source = RGBLuminanceSource(width, height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            val hints = mapOf(
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.CHARACTER_SET to "UTF-8"
            )
            val result = MultiFormatReader().decode(binaryBitmap, hints)
            result.text
        } catch (_: Exception) {
            null
        }
    }
}

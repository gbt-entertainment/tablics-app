package com.example.data.textbook

import org.json.JSONObject

data class SubjectTextbook(
    val subjectName: String,
    val fileName: String,
    val internalPath: String,
    val mimeType: String,
    val fileSizeFormatted: String,
    val attachedAt: Long = System.currentTimeMillis()
) {
    fun toJson(): String {
        val json = JSONObject()
        json.put("subjectName", subjectName)
        json.put("fileName", fileName)
        json.put("internalPath", internalPath)
        json.put("mimeType", mimeType)
        json.put("fileSizeFormatted", fileSizeFormatted)
        json.put("attachedAt", attachedAt)
        return json.toString()
    }

    companion object {
        fun fromJson(jsonStr: String): SubjectTextbook? {
            return try {
                val json = JSONObject(jsonStr)
                SubjectTextbook(
                    subjectName = json.getString("subjectName"),
                    fileName = json.getString("fileName"),
                    internalPath = json.getString("internalPath"),
                    mimeType = json.optString("mimeType", "application/pdf"),
                    fileSizeFormatted = json.optString("fileSizeFormatted", ""),
                    attachedAt = json.optLong("attachedAt", System.currentTimeMillis())
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}

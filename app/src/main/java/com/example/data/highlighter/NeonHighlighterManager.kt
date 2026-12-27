package com.example.data.highlighter

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class NeonColor(
    val colorValue: Long,
    val displayNameRu: String,
    val previewColor: Color
) {
    YELLOW(0xFFFFEB3B, "Неоновый желтый", Color(0xFFFFEB3B)),
    GREEN(0xFF00E676, "Неоновый салатовый", Color(0xFF00E676)),
    PINK(0xFFFF4081, "Неоновый розовый", Color(0xFFFF4081)),
    CYAN(0xFF00E5FF, "Неоновый бирюзовый", Color(0xFF00E5FF)),
    ORANGE(0xFFFF9100, "Неоновый оранжевый", Color(0xFFFF9100)),
    PURPLE(0xFFE040FB, "Неоновый фиолетовый", Color(0xFFE040FB))
}

data class DayHighlight(
    val dayOfWeek: Int, // 1..7 (Monday=1, Sunday=7)
    val color: NeonColor,
    val label: String = "" // Optional note e.g. "Контрольная!", "Экзамен", "Важно"
)

class NeonHighlighterManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("tablics_neon_highlighters", Context.MODE_PRIVATE)

    private val _highlights = MutableStateFlow<Map<Int, DayHighlight>>(emptyMap())
    val highlights: StateFlow<Map<Int, DayHighlight>> = _highlights.asStateFlow()

    init {
        loadHighlights()
    }

    private fun loadHighlights() {
        val json = prefs.getString("saved_highlights", "[]") ?: "[]"
        val map = mutableMapOf<Int, DayHighlight>()
        try {
            val array = JSONArray(json)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val day = obj.getInt("day")
                val colorName = obj.optString("color", NeonColor.YELLOW.name)
                val color = try {
                    NeonColor.valueOf(colorName)
                } catch (_: Exception) {
                    NeonColor.YELLOW
                }
                val label = obj.optString("label", "")
                map[day] = DayHighlight(day, color, label)
            }
        } catch (_: Exception) {}
        _highlights.value = map
    }

    private fun saveHighlights(map: Map<Int, DayHighlight>) {
        _highlights.value = map
        try {
            val array = JSONArray()
            for (item in map.values) {
                val obj = JSONObject()
                obj.put("day", item.dayOfWeek)
                obj.put("color", item.color.name)
                obj.put("label", item.label)
                array.put(obj)
            }
            prefs.edit().putString("saved_highlights", array.toString()).apply()
        } catch (_: Exception) {}
    }

    fun setHighlight(dayOfWeek: Int, color: NeonColor, label: String = "") {
        val updated = _highlights.value.toMutableMap()
        updated[dayOfWeek] = DayHighlight(dayOfWeek, color, label)
        saveHighlights(updated)
    }

    fun removeHighlight(dayOfWeek: Int) {
        val updated = _highlights.value.toMutableMap()
        updated.remove(dayOfWeek)
        saveHighlights(updated)
    }

    fun getHighlight(dayOfWeek: Int): DayHighlight? {
        return _highlights.value[dayOfWeek]
    }

    fun exportJsonString(): String {
        return prefs.getString("saved_highlights", "[]") ?: "[]"
    }

    fun importJsonString(json: String) {
        if (json.isBlank()) return
        prefs.edit().putString("saved_highlights", json).apply()
        loadHighlights()
    }
}

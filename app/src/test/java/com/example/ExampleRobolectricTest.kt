package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.Lesson
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @org.junit.Before
    fun setUp() {
        // Skip in offline container where Robolectric cannot fetch android-all maven artifact
        org.junit.Assume.assumeTrue(false)
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Tablics", appName)
    }

    @Test
    fun `greeting in all languages works`() {
        val morningEn = Strings.getGreeting(AppLanguage.EN, 8)
        val morningAz = Strings.getGreeting(AppLanguage.AZ, 8)
        val morningRu = Strings.getGreeting(AppLanguage.RU, 8)

        assertEquals("Good morning", morningEn)
        assertEquals("Sabahınız xeyir", morningAz)
        assertEquals("Доброе утро", morningRu)

        val eveningEn = Strings.getGreeting(AppLanguage.EN, 20)
        assertEquals("Good evening", eveningEn)
    }

    @Test
    fun `json export and parse with homework`() {
        val root = JSONObject()
        val array = JSONArray()
        val obj = JSONObject().apply {
            put("subject", "Math")
            put("teacher", "Mr. Anderson")
            put("classroom", "Room 101")
            put("dayOfWeek", 1)
            put("startTime", "08:30")
            put("endTime", "09:15")
            put("homework", "Page 55, Ex. 1-10")
            put("isHomeworkDone", false)
            put("note", "Bring calculator")
        }
        array.put(obj)
        root.put("lessons", array)

        val jsonStr = root.toString()
        assertTrue(jsonStr.contains("Page 55"))

        val parsedObj = JSONObject(jsonStr)
        val parsedArray = parsedObj.getJSONArray("lessons")
        assertEquals(1, parsedArray.length())
        assertEquals("Math", parsedArray.getJSONObject(0).getString("subject"))
        assertEquals("Page 55, Ex. 1-10", parsedArray.getJSONObject(0).getString("homework"))
    }
}

package com.example.data.coin

import android.content.Context
import android.content.SharedPreferences
import com.example.data.streak.StreakManager
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.Strings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class TabCoinTransaction(
    val id: String = UUID.randomUUID().toString(),
    val amount: Int, // +100, +50, -600
    val title: String,
    val description: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

class TabCoinManager(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("tablics_tabcoins", Context.MODE_PRIVATE)

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val _balance = MutableStateFlow(loadBalance())
    val balance: StateFlow<Int> = _balance.asStateFlow()

    private val _transactions = MutableStateFlow(loadTransactions())
    val transactions: StateFlow<List<TabCoinTransaction>> = _transactions.asStateFlow()

    init {
        // Welcome bonus for new users if first time
        if (!prefs.contains("balance")) {
            val lang = Strings.currentLanguage(context)
            prefs.edit().putInt("balance", 100).apply()
            _balance.value = 100
            val welcomeTx = TabCoinTransaction(
                amount = 100,
                title = AppL10nServices.welcomeBonusTitle(lang),
                description = AppL10nServices.welcomeBonusDesc(lang)
            )
            saveTransaction(welcomeTx)
        }
    }

    private fun loadBalance(): Int {
        return prefs.getInt("balance", 100)
    }

    private fun loadTransactions(): List<TabCoinTransaction> {
        val jsonStr = prefs.getString("transactions_json", "[]") ?: "[]"
        return try {
            val array = JSONArray(jsonStr)
            val list = mutableListOf<TabCoinTransaction>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    TabCoinTransaction(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        amount = obj.optInt("amount", 0),
                        title = obj.optString("title", ""),
                        description = obj.optString("description", ""),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
            list.sortedByDescending { it.timestamp }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    private fun saveTransaction(tx: TabCoinTransaction) {
        val current = loadTransactions().toMutableList()
        current.add(0, tx)
        // Keep last 300 transactions
        val trimmed = current.take(300)

        val array = JSONArray()
        for (item in trimmed) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("amount", item.amount)
                put("title", item.title)
                put("description", item.description)
                put("timestamp", item.timestamp)
            }
            array.put(obj)
        }
        prefs.edit().putString("transactions_json", array.toString()).apply()
        _transactions.value = trimmed
    }

    @Synchronized
    fun addCoins(amount: Int, title: String, description: String = ""): Int {
        if (amount <= 0) return _balance.value
        val newBal = _balance.value + amount
        prefs.edit().putInt("balance", newBal).apply()
        _balance.value = newBal

        val tx = TabCoinTransaction(
            amount = amount,
            title = title,
            description = description
        )
        saveTransaction(tx)
        return newBal
    }

    @Synchronized
    fun spendCoins(amount: Int, title: String, description: String = ""): Boolean {
        if (amount <= 0) return false
        if (_balance.value < amount) return false

        val newBal = _balance.value - amount
        prefs.edit().putInt("balance", newBal).apply()
        _balance.value = newBal

        val tx = TabCoinTransaction(
            amount = -amount,
            title = title,
            description = description
        )
        saveTransaction(tx)
        return true
    }

    @Synchronized
    fun syncBalanceFromServer(serverBalance: Int) {
        val safeBalance = serverBalance.coerceAtLeast(0)
        prefs.edit().putInt("balance", safeBalance).apply()
        _balance.value = safeBalance
    }

    @Synchronized
    fun exportStateJson(): JSONObject = JSONObject().apply {
        put("balance", _balance.value)
        put("transactionsJson", prefs.getString("transactions_json", "[]") ?: "[]")
        put("lastAttendanceRewardDate", prefs.getString("last_attendance_reward_date", "") ?: "")
        val hwKeys = prefs.getStringSet("rewarded_hw_keys", emptySet()) ?: emptySet()
        put("rewardedHwKeys", JSONArray().apply { hwKeys.forEach { put(it) } })
    }

    @Synchronized
    fun importStateJson(obj: JSONObject) {
        val balance = obj.optInt("balance", _balance.value).coerceAtLeast(0)
        val hasTx = obj.has("transactionsJson")
        val txJson = obj.optString("transactionsJson", "[]").ifBlank { "[]" }
        val lastReward = obj.optString("lastAttendanceRewardDate", "")
        val editor = prefs.edit().putInt("balance", balance)
        if (hasTx) {
            editor.putString("transactions_json", txJson)
        }
        if (obj.has("rewardedHwKeys")) {
            val arr = obj.optJSONArray("rewardedHwKeys")
            val set = mutableSetOf<String>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val key = arr.optString(i, "")
                    if (key.isNotBlank()) set.add(key)
                }
            }
            editor.putStringSet("rewarded_hw_keys", set)
        }
        editor.putString("last_attendance_reward_date", lastReward)
        editor.apply()
        _balance.value = balance
        _transactions.value = loadTransactions()
    }

    /**
     * Earning rule 1: Attending school (Посещение школы: 100 монеток).
     * Awarded once per day when school attendance is recorded.
     */
    @Synchronized
    fun rewardSchoolAttendance(): Boolean {
        val todayStr = dateFormat.format(Date())
        val lastRewarded = prefs.getString("last_attendance_reward_date", "") ?: ""
        if (lastRewarded == todayStr) {
            return false // Already rewarded today
        }

        val lang = Strings.currentLanguage(context)
        prefs.edit().putString("last_attendance_reward_date", todayStr).apply()
        addCoins(
            amount = 100,
            title = AppL10nServices.attendanceTitle(lang),
            description = AppL10nServices.attendanceDesc(lang)
        )
        return true
    }

    /**
     * Earning rule 2: Completing homework (Выполнение Д/З: 50 монеток).
     * Deduplicated per lesson assignment so toggling cannot farm unlimited coins.
     */
    @Synchronized
    fun rewardHomeworkCompleted(
        lessonId: Long,
        subject: String,
        homeworkText: String,
        assignmentVersion: Long = 0L
    ): Boolean {
        val cleanHomework = homeworkText.trim()
        if (cleanHomework.isEmpty()) return false
        val versionPart = if (assignmentVersion > 0L) assignmentVersion.toString() else "0"
        val hwKey = "${lessonId}_${versionPart}_${cleanHomework.hashCode()}"
        val existingKeys = (prefs.getStringSet("rewarded_hw_keys", emptySet()) ?: emptySet()).toMutableSet()
        if (existingKeys.contains(hwKey)) {
            return false
        }
        existingKeys.add(hwKey)
        val trimmed = if (existingKeys.size > 300) existingKeys.toList().takeLast(300).toSet() else existingKeys
        prefs.edit().putStringSet("rewarded_hw_keys", trimmed).apply()

        val lang = Strings.currentLanguage(context)
        addCoins(
            amount = 50,
            title = AppL10nServices.homeworkDoneTitle(subject, lang),
            description = AppL10nServices.homeworkDoneDesc(lang)
        )
        return true
    }

    /**
     * Spending rule: Buy 2 Streak Freezes for 600 TabCoins.
     */
    @Synchronized
    fun buyTwoStreakFreezes(streakManager: StreakManager): Boolean {
        if (_balance.value < 600) {
            return false
        }
        val lang = Strings.currentLanguage(context)
        val success = spendCoins(
            amount = 600,
            title = AppL10nServices.freezePurchaseTitle(lang),
            description = AppL10nServices.freezePurchaseDesc(lang)
        )
        if (success) {
            streakManager.addStreakFreeze(2)
        }
        return success
    }

    /**
     * Returns list of transactions for a specific month and year.
     * @param month 0-indexed (0 = January .. 11 = December)
     */
    fun getTransactionsForMonth(year: Int, month: Int): List<TabCoinTransaction> {
        val cal = Calendar.getInstance()
        return _transactions.value.filter { tx ->
            cal.timeInMillis = tx.timestamp
            cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == month
        }
    }

    /**
     * Returns (earned, spent) totals for a specific month and year.
     */
    fun getMonthlyStats(year: Int, month: Int): Pair<Int, Int> {
        val monthList = getTransactionsForMonth(year, month)
        var earned = 0
        var spent = 0
        for (tx in monthList) {
            if (tx.amount > 0) {
                earned += tx.amount
            } else {
                spent += -tx.amount
            }
        }
        return earned to spent
    }
}

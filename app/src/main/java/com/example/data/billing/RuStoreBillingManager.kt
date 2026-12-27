package com.example.data.billing

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.util.Log
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.rustore.sdk.pay.RuStorePayClient
import ru.rustore.sdk.pay.model.AcknowledgementState
import ru.rustore.sdk.pay.model.BillingSubscription
import ru.rustore.sdk.pay.model.OrderId
import ru.rustore.sdk.pay.model.PreferredPurchaseType
import ru.rustore.sdk.pay.model.ProductId
import ru.rustore.sdk.pay.model.ProductPurchase
import ru.rustore.sdk.pay.model.ProductPurchaseParams
import ru.rustore.sdk.pay.model.ProductPurchaseResult
import ru.rustore.sdk.pay.model.ProductPurchaseStatus
import ru.rustore.sdk.pay.model.Purchase
import ru.rustore.sdk.pay.model.PurchaseAvailabilityResult
import ru.rustore.sdk.pay.model.Quantity
import ru.rustore.sdk.pay.model.SdkTheme
import ru.rustore.sdk.pay.model.SubscriptionPurchase
import ru.rustore.sdk.pay.model.SubscriptionPurchaseStatus
import java.util.UUID

/**
 * Менеджер платежей RuStore Pay SDK для подписки Tablics Premium.
 *
 * Приложение в RuStore: ID 2063766106 (com.gbtent.tablics)
 * Подписка: tablics_premium_monthly
 */
object RuStoreBillingManager {

    private const val TAG = "RuStoreBilling"

    // Константы идентификаторов RuStore
    const val RUSTORE_CONSOLE_APP_ID = "2063766106"
    const val PRODUCT_ID_PREMIUM = "tablics_premium_monthly"
    const val DEEPLINK_SCHEME = "tablics"

    private const val PREFS_NAME = "tablics_rustore_billing"
    private const val KEY_IS_PREMIUM = "is_tablics_premium_active"
    private const val KEY_PREMIUM_ACTIVATED_AT = "premium_activated_at"

    private var sharedPreferences: SharedPreferences? = null
    private var appContextRef: Context? = null

    private fun currentLang(ctx: Context? = appContextRef): AppLanguage =
        ctx?.let { Strings.currentLanguage(it) } ?: AppLanguage.RU

    // Реактивный статус премиум-подписки
    private val _isPremium = MutableStateFlow(false)
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    // Доступность платежей в RuStore на устройстве
    private val _isPaymentAvailable = MutableStateFlow(true)
    val isPaymentAvailable: StateFlow<Boolean> = _isPaymentAvailable.asStateFlow()

    // Состояние процесса покупки
    private val _isPurchasing = MutableStateFlow(false)
    val isPurchasing: StateFlow<Boolean> = _isPurchasing.asStateFlow()

    // Сообщение о статусе операции для UI
    private val _billingStatusMessage = MutableStateFlow<String?>(null)
    val billingStatusMessage: StateFlow<String?> = _billingStatusMessage.asStateFlow()

    /**
     * Инициализация менеджера платежей при старте приложения.
     * Загружает сохранённый статус из SharedPreferences,
     * проверяет доступность RuStore Pay и выполняет восстановление покупок.
     */
    fun init(context: Context) {
        val appContext = context.applicationContext
        appContextRef = appContext
        sharedPreferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Загрузка локально сохранённого статуса премиума
        val savedPremium = sharedPreferences?.getBoolean(KEY_IS_PREMIUM, false) ?: false
        _isPremium.value = savedPremium

        // Проверка доступности платежей RuStore
        checkPurchaseAvailability(appContext)

        // Восстановление активных покупок при старте приложения
        restorePurchases(appContext)
    }

    /**
     * 1. Проверка доступности платежей через getPurchaseAvailability()
     * Проверяет, установлен ли RuStore, авторизован ли пользователь и включена ли монетизация.
     */
    fun checkPurchaseAvailability(
        context: Context,
        onResult: ((isAvailable: Boolean, errorMessage: String?) -> Unit)? = null
    ) {
        appContextRef = context.applicationContext
        val lang = currentLang(context)
        try {
            val purchaseInteractor = RuStorePayClient.instance.getPurchaseInteractor()
            purchaseInteractor.getPurchaseAvailability()
                .addOnSuccessListener { result ->
                    when (result) {
                        is PurchaseAvailabilityResult.Available -> {
                            Log.d(TAG, "RuStore Pay доступен для оплаты")
                            _isPaymentAvailable.value = true
                            _billingStatusMessage.value = null
                            onResult?.invoke(true, null)
                        }
                        is PurchaseAvailabilityResult.Unavailable -> {
                            val causeMessage = result.cause.localizedMessage
                                ?: AppL10nServices.billingUnavailable(lang)
                            Log.w(TAG, "RuStore Pay недоступен: $causeMessage")
                            _isPaymentAvailable.value = false
                            _billingStatusMessage.value = causeMessage
                            onResult?.invoke(false, causeMessage)
                        }
                    }
                }
                .addOnFailureListener { throwable ->
                    val errorMsg = throwable.localizedMessage ?: AppL10nServices.billingAvailabilityError(lang)
                    Log.e(TAG, "Сбой проверки getPurchaseAvailability: $errorMsg", throwable)
                    _isPaymentAvailable.value = false
                    _billingStatusMessage.value = errorMsg
                    onResult?.invoke(false, errorMsg)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Исключение при вызове getPurchaseAvailability", e)
            _isPaymentAvailable.value = false
            onResult?.invoke(false, e.localizedMessage)
        }
    }

    /**
     * 2. Инициализация покупки через ProductPurchaseParams и метод purchase()
     * Создаёт параметры покупки с productId ("tablics_premium_monthly") и запускает платёжный сценарий.
     */
    fun purchase(
        activity: Activity,
        productId: String = PRODUCT_ID_PREMIUM,
        onComplete: ((isSuccess: Boolean, message: String) -> Unit)? = null
    ) {
        if (_isPurchasing.value) {
            Log.w(TAG, "Покупка уже в процессе")
            return
        }

        appContextRef = activity.applicationContext
        val lang = currentLang(activity)
        _isPurchasing.value = true
        _billingStatusMessage.value = AppL10nServices.billingInitializing(lang)

        try {
            // Формирование уникального идентификатора заказа и параметров покупки
            val uniqueOrderId = "tablics_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
            val purchaseParams = ProductPurchaseParams(
                productId = ProductId(productId),
                quantity = Quantity(1),
                orderId = OrderId(uniqueOrderId)
            )

            val purchaseInteractor = RuStorePayClient.instance.getPurchaseInteractor()

            // Запуск покупки через RuStore Pay SDK
            purchaseInteractor.purchase(
                params = purchaseParams,
                preferredPurchaseType = PreferredPurchaseType.ONE_STEP,
                sdkTheme = SdkTheme.DARK
            )
            .addOnSuccessListener { productPurchaseResult: ProductPurchaseResult ->
                _isPurchasing.value = false
                Log.d(TAG, "Покупка успешно завершена: invoiceId=${productPurchaseResult.invoiceId.value}")

                // 3. Активация премиум-доступа для пользователя при успешной оплате
                activatePremium(activity.applicationContext, true)

                val successMsg = AppL10nServices.billingSuccess(lang)
                _billingStatusMessage.value = successMsg
                onComplete?.invoke(true, successMsg)
            }
            .addOnFailureListener { throwable ->
                _isPurchasing.value = false
                val errorMsg = throwable.localizedMessage ?: AppL10nServices.billingCancelledOrFailed(lang)
                Log.e(TAG, "Ошибка проведения платежа RuStore: $errorMsg", throwable)
                _billingStatusMessage.value = errorMsg
                onComplete?.invoke(false, errorMsg)
            }
        } catch (e: Exception) {
            _isPurchasing.value = false
            val errorMsg = e.localizedMessage ?: AppL10nServices.billingRequestError(lang)
            Log.e(TAG, "Исключение при инициализации purchase", e)
            _billingStatusMessage.value = errorMsg
            onComplete?.invoke(false, errorMsg)
        }
    }

    /**
     * 4. Метод восстановления покупок (getPurchases) при старте приложения или по запросу пользователя.
     * Запрашивает список приобретённых товаров/подписок и активирует премиум при наличии активной подписки.
     */
    fun restorePurchases(
        context: Context,
        onComplete: ((isSuccess: Boolean, message: String) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        appContextRef = appContext
        val lang = currentLang(appContext)
        try {
            val purchaseInteractor = RuStorePayClient.instance.getPurchaseInteractor()

            purchaseInteractor.getPurchases()
                .addOnSuccessListener { purchases: List<Purchase> ->
                    Log.d(TAG, "Получено покупок из RuStore: ${purchases.size}")

                    // Поиск активной подписки tablics_premium_monthly
                    val hasActivePremium = purchases.any { purchase ->
                        isPremiumPurchaseActive(purchase)
                    }

                    if (hasActivePremium) {
                        Log.d(TAG, "Найдена активная подписка Tablics Premium!")
                        activatePremium(appContext, true)
                        val msg = AppL10nServices.billingRestored(lang)
                        _billingStatusMessage.value = msg
                        onComplete?.invoke(true, msg)
                    } else {
                        Log.d(TAG, "Активных подписок Tablics Premium не обнаружено.")
                        val currentCached = sharedPreferences?.getBoolean(KEY_IS_PREMIUM, false) ?: false
                        if (currentCached) {
                            Log.d(TAG, "Сохранен локальный статус премиума")
                        }
                        val msg = AppL10nServices.billingNoActiveSubs(lang)
                        onComplete?.invoke(false, msg)
                    }
                }
                .addOnFailureListener { throwable ->
                    val errorMsg = throwable.localizedMessage ?: AppL10nServices.billingNetworkError(lang)
                    Log.w(TAG, "Не удалось выполнить getPurchases: $errorMsg", throwable)
                    onComplete?.invoke(false, errorMsg)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Исключение при вызове getPurchases", e)
            onComplete?.invoke(false, e.localizedMessage ?: AppL10nServices.billingRestoreError(lang))
        }
    }

    /**
     * Проверяет, относится ли покупка к Tablics Premium и активна ли она.
     */
    private fun isPremiumPurchaseActive(purchase: Purchase): Boolean {
        return when (purchase) {
            is BillingSubscription -> {
                val isTargetProduct = purchase.productId.value == PRODUCT_ID_PREMIUM
                val isActive = purchase.status == SubscriptionPurchaseStatus.ACTIVE
                isTargetProduct && isActive
            }
            is SubscriptionPurchase -> {
                val isTargetProduct = purchase.productId.value == PRODUCT_ID_PREMIUM
                val isActive = purchase.status == SubscriptionPurchaseStatus.ACTIVE
                isTargetProduct && isActive
            }
            is ProductPurchase -> {
                val isTargetProduct = purchase.productId.value == PRODUCT_ID_PREMIUM
                val isConfirmedOrPaid = purchase.status == ProductPurchaseStatus.CONFIRMED ||
                        purchase.status == ProductPurchaseStatus.PAID
                isTargetProduct && isConfirmedOrPaid
            }
            else -> false
        }
    }

    /**
     * Активация или деактивация премиум-доступа с локальным кэшированием в SharedPreferences.
     */
    fun activatePremium(context: Context, active: Boolean) {
        _isPremium.value = active
        val prefs = sharedPreferences ?: context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_IS_PREMIUM, active)
            .putLong(KEY_PREMIUM_ACTIVATED_AT, if (active) System.currentTimeMillis() else 0L)
            .apply()
        Log.i(TAG, "Статус Tablics Premium обновлен: isPremium=$active")
    }

    /**
     * Обработка обратного deeplink из банковских приложений (SberPay, T-Pay, СБП).
     */
    fun handleDeeplink(intent: Intent) {
        try {
            val intentInteractor = RuStorePayClient.instance.getIntentInteractor()
            intentInteractor.proceedIntent(intent, SdkTheme.DARK)
            Log.d(TAG, "Deeplink RuStore успешно обработан")
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка при обработке RuStore deeplink", e)
        }
    }

    /**
     * Очистка сообщений статуса.
     */
    fun clearStatusMessage() {
        _billingStatusMessage.value = null
    }
}

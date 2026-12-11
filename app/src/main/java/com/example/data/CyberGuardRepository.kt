package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class CyberGuardRepository(
    context: Context,
    private val scanLogDao: ScanLogDao,
    private val financeDao: FinanceDao = CyberGuardDatabase.getInstance(context).financeDao()
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val allLogs: Flow<List<ScanLogEntity>> = scanLogDao.getAllLogs()
    val allTransactions: Flow<List<FinanceTransactionEntity>> = financeDao.getAllTransactions()
    val allBudgets: Flow<List<FinanceBudgetEntity>> = financeDao.getAllBudgets()
    val allCustomCategories: Flow<List<FinanceCustomCategoryEntity>> = financeDao.getAllCustomCategories()

    fun getSavedBotToken(): String {
        return prefs.getString(KEY_TG_TOKEN, "")?.trim().orEmpty()
    }

    fun getSavedChatId(): String {
        return prefs.getString(KEY_TG_CHAT_ID, "")?.trim().orEmpty()
    }

    fun getSavedBotUsername(): String {
        return prefs.getString(KEY_TG_BOT_USERNAME, "")?.trim().orEmpty()
    }

    fun saveAuthConfig(token: String, chatId: String) {
        val oldToken = getSavedBotToken()
        val editor = prefs.edit()
            .putString(KEY_TG_TOKEN, token.trim())
            .putString(KEY_TG_CHAT_ID, chatId.trim())
        if (oldToken != token.trim()) {
            editor.remove(KEY_TG_BOT_USERNAME)
        }
        editor.apply()
    }

    fun saveBotUsername(username: String) {
        prefs.edit()
            .putString(KEY_TG_BOT_USERNAME, username.trim().removePrefix("@"))
            .apply()
    }

    fun getSavedGoogleSheetUrl(): String {
        return prefs.getString(KEY_GOOGLE_SHEET_URL, "")?.trim().orEmpty()
    }

    fun saveGoogleSheetUrl(url: String) {
        prefs.edit()
            .putString(KEY_GOOGLE_SHEET_URL, url.trim())
            .apply()
    }

    fun getSavedLastSheetSyncTime(): String {
        return prefs.getString(KEY_GOOGLE_SHEET_LAST_SYNC, "")?.trim().orEmpty()
    }

    fun saveLastSheetSyncTime(timestamp: String) {
        prefs.edit()
            .putString(KEY_GOOGLE_SHEET_LAST_SYNC, timestamp.trim())
            .apply()
    }

    fun getOrCreateDeviceId(): String {
        val existing = prefs.getString(KEY_DEVICE_ID, "")?.trim().orEmpty()
        if (existing.isNotBlank()) return existing
        val generated = "CG-" + java.util.UUID.randomUUID().toString()
            .replace("-", "")
            .take(10)
            .uppercase(java.util.Locale.US)
        prefs.edit().putString(KEY_DEVICE_ID, generated).apply()
        return generated
    }

    fun getControlServerUrl(): String {
        val saved = prefs.getString(KEY_CONTROL_SERVER_URL, "")?.trim().orEmpty()
        if (saved.isNotBlank()) return saved
        return com.example.domain.RemoteDeviceControlClient.DEFAULT_CONTROL_SERVER_URL.trim()
    }

    fun saveControlServerUrl(url: String) {
        prefs.edit().putString(KEY_CONTROL_SERVER_URL, url.trim()).apply()
    }

    fun isParentDevice(): Boolean {
        return prefs.getBoolean(KEY_IS_PARENT_DEVICE, false)
    }

    fun saveParentDevice(isParent: Boolean) {
        prefs.edit().putBoolean(KEY_IS_PARENT_DEVICE, isParent).apply()
    }

    fun getSavedParentPinHash(): String {
        return prefs.getString(KEY_PARENT_PIN_HASH, "")?.trim().orEmpty()
    }

    fun saveParentPinHash(pinHash: String) {
        prefs.edit().putString(KEY_PARENT_PIN_HASH, pinHash.trim()).apply()
    }

    fun isServerPinConfiguredHint(): Boolean {
        return prefs.getBoolean(KEY_SERVER_PIN_CONFIGURED, false)
    }

    fun saveServerPinConfiguredHint(configured: Boolean) {
        prefs.edit().putBoolean(KEY_SERVER_PIN_CONFIGURED, configured).apply()
    }

    fun getCachedChildPolicy(): com.example.domain.ChildFeaturePolicy {
        val savedSchema = prefs.getInt(KEY_POLICY_SCHEMA_VER, 1)
        if (savedSchema < CURRENT_POLICY_SCHEMA_VER) {
            prefs.edit()
                .remove(KEY_CACHED_POLICY_JSON)
                .putInt(KEY_POLICY_SCHEMA_VER, CURRENT_POLICY_SCHEMA_VER)
                .apply()
            return com.example.domain.ChildFeaturePolicy()
        }
        val raw = prefs.getString(KEY_CACHED_POLICY_JSON, "")?.trim().orEmpty()
        if (raw.isBlank()) return com.example.domain.ChildFeaturePolicy()
        return runCatching {
            com.example.domain.ChildFeaturePolicy.fromJson(org.json.JSONObject(raw))
        }.getOrDefault(com.example.domain.ChildFeaturePolicy())
    }

    fun saveCachedChildPolicy(policy: com.example.domain.ChildFeaturePolicy) {
        prefs.edit()
            .putInt(KEY_POLICY_SCHEMA_VER, CURRENT_POLICY_SCHEMA_VER)
            .putString(KEY_CACHED_POLICY_JSON, policy.toJson().toString())
            .apply()
    }

    fun getCachedAppRelease(): com.example.domain.AppReleaseConfig {
        val raw = prefs.getString(KEY_CACHED_RELEASE_JSON, "")?.trim().orEmpty()
        if (raw.isBlank()) return com.example.domain.AppReleaseConfig()
        return runCatching {
            com.example.domain.AppReleaseConfig.fromJson(org.json.JSONObject(raw))
        }.getOrDefault(com.example.domain.AppReleaseConfig())
    }

    fun saveCachedAppRelease(release: com.example.domain.AppReleaseConfig) {
        prefs.edit().putString(KEY_CACHED_RELEASE_JSON, release.toJson().toString()).apply()
    }

    fun getLastNotifiedVersionCode(): Int {
        return prefs.getInt(KEY_LAST_NOTIFIED_VERSION_CODE, 0)
    }

    fun getLastNotifiedReleaseSignature(): String {
        return prefs.getString(KEY_LAST_NOTIFIED_RELEASE_SIG, "")?.trim().orEmpty()
    }

    fun saveLastNotifiedRelease(versionCode: Int, apkUrl: String) {
        prefs.edit()
            .putInt(KEY_LAST_NOTIFIED_VERSION_CODE, versionCode)
            .putString(KEY_LAST_NOTIFIED_RELEASE_SIG, "${versionCode}|${apkUrl.trim()}")
            .apply()
    }

    suspend fun insertScanLog(log: ScanLogEntity) {
        scanLogDao.insertLog(log)
    }

    suspend fun clearAllLogs() {
        scanLogDao.clearAllLogs()
    }

    suspend fun getAllFinanceTransactionsOnce(): List<FinanceTransactionEntity> {
        return financeDao.getAllTransactionsOnce()
    }

    suspend fun upsertFinanceTransaction(transaction: FinanceTransactionEntity): Long {
        return financeDao.upsertTransaction(transaction)
    }

    suspend fun updateFinanceTransactionSyncStatus(id: Long, status: String) {
        financeDao.updateTransactionSyncStatus(id, status)
    }

    suspend fun deleteFinanceTransaction(id: Long) {
        financeDao.deleteTransactionById(id)
    }

    suspend fun upsertFinanceBudget(budget: FinanceBudgetEntity) {
        financeDao.upsertBudget(budget)
    }

    suspend fun deleteFinanceBudget(category: String) {
        financeDao.deleteBudget(category)
    }

    suspend fun upsertFinanceCustomCategory(category: FinanceCustomCategoryEntity) {
        financeDao.upsertCustomCategory(category)
    }

    fun useModernUi(): Boolean {
        return prefs.getBoolean(KEY_USE_MODERN_UI, true)
    }

    fun saveUseModernUi(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_USE_MODERN_UI, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "cyberguard_edr_prefs"
        private const val KEY_TG_TOKEN = "CG_TG_TOKEN"
        private const val KEY_TG_CHAT_ID = "CG_TG_CHAT_ID"
        private const val KEY_TG_BOT_USERNAME = "CG_TG_BOT_USERNAME"
        private const val KEY_GOOGLE_SHEET_URL = "CG_GOOGLE_SHEET_URL"
        private const val KEY_GOOGLE_SHEET_LAST_SYNC = "CG_GOOGLE_SHEET_LAST_SYNC"
        private const val KEY_DEVICE_ID = "CG_DEVICE_ID"
        private const val KEY_CONTROL_SERVER_URL = "CG_CONTROL_SERVER_URL"
        private const val KEY_IS_PARENT_DEVICE = "CG_IS_PARENT_DEVICE"
        private const val KEY_PARENT_PIN_HASH = "CG_PARENT_PIN_HASH"
        private const val KEY_SERVER_PIN_CONFIGURED = "CG_SERVER_PIN_CONFIGURED"
        private const val KEY_CACHED_POLICY_JSON = "CG_CACHED_POLICY_JSON"
        private const val KEY_POLICY_SCHEMA_VER = "CG_POLICY_SCHEMA_VER"
        private const val CURRENT_POLICY_SCHEMA_VER = 2
        private const val KEY_CACHED_RELEASE_JSON = "CG_CACHED_RELEASE_JSON"
        private const val KEY_LAST_NOTIFIED_VERSION_CODE = "CG_LAST_NOTIFIED_VERSION_CODE"
        private const val KEY_LAST_NOTIFIED_RELEASE_SIG = "CG_LAST_NOTIFIED_RELEASE_SIG"
        private const val KEY_USE_MODERN_UI = "CG_USE_MODERN_UI"
    }
}

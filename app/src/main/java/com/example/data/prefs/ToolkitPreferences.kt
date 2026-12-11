package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.CartoonThemeData
import com.example.ui.theme.CartoonThemePresets
import com.example.ui.theme.ComicPatternType
import com.example.ui.theme.ComicPresetId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wa_toolkit_prefs")

data class ToolkitSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val statusTreeUri: String? = null,
    val autoReplyEnabled: Boolean = false,
    val pinLockEnabled: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val biometricEnabled: Boolean = false,
    val bridgeUrl: String = "http://10.0.2.2:3000",
    val bridgeToken: String = "",
    val focusModeEnabled: Boolean = false,
    val webPrivacyBlurEnabled: Boolean = false,
    val awayAutoReplyText: String = "Hi! I'm currently in Focus Mode and will respond shortly.",
    val lastAwayReplyAt: Long = 0L,
    val safeSendDelaySec: Int = 8,
    val dailySendCap: Int = 30,
    val dailySendCount: Int = 0,
    val dailySendDate: String = "",
    val comicPresetId: ComicPresetId = ComicPresetId.JUNGLE_CARTOON,
    val customBgColorArgb: Long = 0xFF0A2218,
    val customButtonColorArgb: Long = 0xFF68F86A,
    val customOutlineThicknessDp: Float = 3f,
    val customPatternType: ComicPatternType = ComicPatternType.HALFTONE_DOTS,
    val botMasterEnabled: Boolean = true,
    val botCommandPrefix: String = ".",
    val botWelcomeGroupEnabled: Boolean = false,
    val botAntiLinkGuardEnabled: Boolean = false,
    val botTimeGreetingEnabled: Boolean = true,
    val botAutoVaultHookEnabled: Boolean = true,
    val botAfkEnabled: Boolean = false,
    val botAfkMessage: String = "Hi! I'm away/studying right now and will respond shortly.",
    val botWelcomeMessage: String = "Welcome to the group!",
    val botGoodbyeMessage: String = "Goodbye!",
    val botForbiddenWordsCsv: String = ""
) {
    val activeCartoonTheme: CartoonThemeData
        get() = CartoonThemePresets.resolveTheme(
            presetId = comicPresetId,
            customBgArgb = customBgColorArgb,
            customButtonArgb = customButtonColorArgb,
            customOutlineDp = customOutlineThicknessDp,
            customPatternType = customPatternType
        )
}

class ToolkitPreferences(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val STATUS_TREE_URI = stringPreferencesKey("status_tree_uri")
        val AUTO_REPLY_ENABLED = booleanPreferencesKey("auto_reply_enabled")
        val PIN_LOCK_ENABLED = booleanPreferencesKey("pin_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val BRIDGE_URL = stringPreferencesKey("bridge_url")
        val BRIDGE_TOKEN = stringPreferencesKey("bridge_token")
        val FOCUS_MODE_ENABLED = booleanPreferencesKey("focus_mode_enabled")
        val WEB_PRIVACY_BLUR_ENABLED = booleanPreferencesKey("web_privacy_blur_enabled")
        val AWAY_AUTO_REPLY_TEXT = stringPreferencesKey("away_auto_reply_text")
        val LAST_AWAY_REPLY_AT = longPreferencesKey("last_away_reply_at")
        val SAFE_SEND_DELAY_SEC = intPreferencesKey("safe_send_delay_sec")
        val DAILY_SEND_CAP = intPreferencesKey("daily_send_cap")
        val DAILY_SEND_COUNT = intPreferencesKey("daily_send_count")
        val DAILY_SEND_DATE = stringPreferencesKey("daily_send_date")
        val COMIC_PRESET_ID = stringPreferencesKey("comic_preset_id")
        val CUSTOM_BG_COLOR = longPreferencesKey("custom_bg_color_argb")
        val CUSTOM_BTN_COLOR = longPreferencesKey("custom_btn_color_argb")
        val CUSTOM_OUTLINE_DP = floatPreferencesKey("custom_outline_dp")
        val CUSTOM_PATTERN_TYPE = stringPreferencesKey("custom_pattern_type")
        val BOT_MASTER_ENABLED = booleanPreferencesKey("bot_master_enabled")
        val BOT_COMMAND_PREFIX = stringPreferencesKey("bot_command_prefix")
        val BOT_WELCOME_GROUP_ENABLED = booleanPreferencesKey("bot_welcome_group_enabled")
        val BOT_ANTILINK_ENABLED = booleanPreferencesKey("bot_antilink_enabled")
        val BOT_TIME_GREETING_ENABLED = booleanPreferencesKey("bot_time_greeting_enabled")
        val BOT_AUTOVAULT_ENABLED = booleanPreferencesKey("bot_autovault_enabled")
        val BOT_AFK_ENABLED = booleanPreferencesKey("bot_afk_enabled")
        val BOT_AFK_MESSAGE = stringPreferencesKey("bot_afk_message")
        val BOT_WELCOME_MESSAGE = stringPreferencesKey("bot_welcome_message")
        val BOT_GOODBYE_MESSAGE = stringPreferencesKey("bot_goodbye_message")
        val BOT_FORBIDDEN_WORDS = stringPreferencesKey("bot_forbidden_words_csv")
    }

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val settingsFlow: Flow<ToolkitSettings> = context.dataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.code
        val today = todayKey()
        val storedDate = prefs[Keys.DAILY_SEND_DATE] ?: ""
        val countForToday = if (storedDate == today) (prefs[Keys.DAILY_SEND_COUNT] ?: 0) else 0

        ToolkitSettings(
            language = if (langCode == AppLanguage.SINHALA.code) AppLanguage.SINHALA else AppLanguage.ENGLISH,
            statusTreeUri = prefs[Keys.STATUS_TREE_URI],
            autoReplyEnabled = prefs[Keys.AUTO_REPLY_ENABLED] ?: false,
            pinLockEnabled = prefs[Keys.PIN_LOCK_ENABLED] ?: false,
            hasPinConfigured = !prefs[Keys.PIN_HASH].isNullOrBlank(),
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            bridgeUrl = prefs[Keys.BRIDGE_URL] ?: "http://10.0.2.2:3000",
            bridgeToken = prefs[Keys.BRIDGE_TOKEN] ?: "",
            focusModeEnabled = prefs[Keys.FOCUS_MODE_ENABLED] ?: false,
            webPrivacyBlurEnabled = prefs[Keys.WEB_PRIVACY_BLUR_ENABLED] ?: false,
            awayAutoReplyText = prefs[Keys.AWAY_AUTO_REPLY_TEXT]
                ?: "Hi! I'm currently in Focus Mode and will respond shortly.",
            lastAwayReplyAt = prefs[Keys.LAST_AWAY_REPLY_AT] ?: 0L,
            safeSendDelaySec = (prefs[Keys.SAFE_SEND_DELAY_SEC] ?: 8).coerceIn(4, 30),
            dailySendCap = (prefs[Keys.DAILY_SEND_CAP] ?: 30).coerceIn(5, 100),
            dailySendCount = countForToday,
            dailySendDate = today,
            comicPresetId = CartoonThemePresets.parsePresetId(prefs[Keys.COMIC_PRESET_ID]),
            customBgColorArgb = prefs[Keys.CUSTOM_BG_COLOR] ?: 0xFF0A2218,
            customButtonColorArgb = prefs[Keys.CUSTOM_BTN_COLOR] ?: 0xFF68F86A,
            customOutlineThicknessDp = (prefs[Keys.CUSTOM_OUTLINE_DP] ?: 3f).coerceIn(1.5f, 4.5f),
            customPatternType = CartoonThemePresets.parsePatternType(prefs[Keys.CUSTOM_PATTERN_TYPE]),
            botMasterEnabled = prefs[Keys.BOT_MASTER_ENABLED] ?: true,
            botCommandPrefix = prefs[Keys.BOT_COMMAND_PREFIX] ?: ".",
            botWelcomeGroupEnabled = prefs[Keys.BOT_WELCOME_GROUP_ENABLED] ?: false,
            botAntiLinkGuardEnabled = prefs[Keys.BOT_ANTILINK_ENABLED] ?: false,
            botTimeGreetingEnabled = prefs[Keys.BOT_TIME_GREETING_ENABLED] ?: true,
            botAutoVaultHookEnabled = prefs[Keys.BOT_AUTOVAULT_ENABLED] ?: true,
            botAfkEnabled = prefs[Keys.BOT_AFK_ENABLED] ?: false,
            botAfkMessage = prefs[Keys.BOT_AFK_MESSAGE] ?: "Hi! I'm away/studying right now and will respond shortly.",
            botWelcomeMessage = prefs[Keys.BOT_WELCOME_MESSAGE] ?: "Welcome to the group!",
            botGoodbyeMessage = prefs[Keys.BOT_GOODBYE_MESSAGE] ?: "Goodbye!",
            botForbiddenWordsCsv = prefs[Keys.BOT_FORBIDDEN_WORDS] ?: ""
        )
    }

    suspend fun getSettingsSnapshot(): ToolkitSettings = settingsFlow.first()

    suspend fun getPinHashAndSalt(): Pair<String?, String?> {
        val prefs = context.dataStore.data.first()
        return prefs[Keys.PIN_HASH] to prefs[Keys.PIN_SALT]
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setStatusTreeUri(uriString: String?) {
        context.dataStore.edit { prefs ->
            if (uriString == null) prefs.remove(Keys.STATUS_TREE_URI)
            else prefs[Keys.STATUS_TREE_URI] = uriString
        }
    }

    suspend fun setAutoReplyEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_REPLY_ENABLED] = enabled }
    }

    suspend fun setPinLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PIN_LOCK_ENABLED] = enabled }
    }

    suspend fun savePinCredentials(hash: String, salt: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_LOCK_ENABLED] = true
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setBridgeConfig(url: String, token: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BRIDGE_URL] = url.trim()
            prefs[Keys.BRIDGE_TOKEN] = token.trim()
        }
    }

    suspend fun setFocusModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FOCUS_MODE_ENABLED] = enabled }
    }

    suspend fun setWebPrivacyBlurEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WEB_PRIVACY_BLUR_ENABLED] = enabled }
    }

    suspend fun setAwayAutoReplyText(text: String) {
        context.dataStore.edit { it[Keys.AWAY_AUTO_REPLY_TEXT] = text.trim() }
    }

    suspend fun markAwayReplyTriggered(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_AWAY_REPLY_AT] = timestamp }
    }

    suspend fun setRateLimitConfig(delaySec: Int, dailyCap: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SAFE_SEND_DELAY_SEC] = delaySec.coerceIn(4, 30)
            prefs[Keys.DAILY_SEND_CAP] = dailyCap.coerceIn(5, 100)
        }
    }

    suspend fun incrementDailySendCount() {
        val today = todayKey()
        context.dataStore.edit { prefs ->
            val prevDate = prefs[Keys.DAILY_SEND_DATE] ?: ""
            val prevCount = if (prevDate == today) (prefs[Keys.DAILY_SEND_COUNT] ?: 0) else 0
            prefs[Keys.DAILY_SEND_DATE] = today
            prefs[Keys.DAILY_SEND_COUNT] = prevCount + 1
        }
    }

    suspend fun setComicPreset(presetId: ComicPresetId) {
        context.dataStore.edit { it[Keys.COMIC_PRESET_ID] = presetId.name }
    }

    suspend fun setCustomThemeConfig(
        bgColorArgb: Long,
        buttonColorArgb: Long,
        outlineThicknessDp: Float,
        patternType: ComicPatternType
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.COMIC_PRESET_ID] = ComicPresetId.CUSTOM.name
            prefs[Keys.CUSTOM_BG_COLOR] = bgColorArgb
            prefs[Keys.CUSTOM_BTN_COLOR] = buttonColorArgb
            prefs[Keys.CUSTOM_OUTLINE_DP] = outlineThicknessDp.coerceIn(1.5f, 4.5f)
            prefs[Keys.CUSTOM_PATTERN_TYPE] = patternType.name
        }
    }

    suspend fun setBotStudioConfig(
        masterEnabled: Boolean,
        commandPrefix: String,
        welcomeGroupEnabled: Boolean,
        antiLinkGuardEnabled: Boolean,
        timeGreetingEnabled: Boolean,
        autoVaultHookEnabled: Boolean,
        afkEnabled: Boolean = false,
        afkMessage: String = "Hi! I'm away/studying right now and will respond shortly.",
        welcomeMessage: String = "Welcome to the group!",
        goodbyeMessage: String = "Goodbye!",
        forbiddenWordsCsv: String = ""
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BOT_MASTER_ENABLED] = masterEnabled
            prefs[Keys.BOT_COMMAND_PREFIX] = commandPrefix.trim().ifBlank { "." }.take(2)
            prefs[Keys.BOT_WELCOME_GROUP_ENABLED] = welcomeGroupEnabled
            prefs[Keys.BOT_ANTILINK_ENABLED] = antiLinkGuardEnabled
            prefs[Keys.BOT_TIME_GREETING_ENABLED] = timeGreetingEnabled
            prefs[Keys.BOT_AUTOVAULT_ENABLED] = autoVaultHookEnabled
            prefs[Keys.BOT_AFK_ENABLED] = afkEnabled
            prefs[Keys.BOT_AFK_MESSAGE] = afkMessage.trim().ifBlank { "Hi! I'm away/studying right now and will respond shortly." }
            prefs[Keys.BOT_WELCOME_MESSAGE] = welcomeMessage.trim().ifBlank { "Welcome to the group!" }
            prefs[Keys.BOT_GOODBYE_MESSAGE] = goodbyeMessage.trim().ifBlank { "Goodbye!" }
            prefs[Keys.BOT_FORBIDDEN_WORDS] = forbiddenWordsCsv.trim()
        }
    }
}

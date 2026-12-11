package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val shortLabel: String) {
    ENGLISH("en", "EN"),
    SINHALA("si", "සිං")
}

@Immutable
interface AppStrings {
    val appName: String
    val appTagline: String
    val companionDisclaimer: String
    val navHome: String
    val navAntiDelete: String
    val navStatus: String
    val navChat: String
    val navAutomation: String
    val navTools: String
    val activeStatus: String
    val setupNeeded: String
    val grantAccess: String
    val openSettings: String
    val messagesCaptured: String
    val deletedCaught: String
    val activeRules: String
    val queuedReminders: String
    val quickActions: String
    val antiDeleteTitle: String
    val antiDeleteSubtitle: String
    val antiDeleteOnboardingTitle: String
    val antiDeleteOnboardingDesc: String
    val antiDeleteStep1: String
    val antiDeleteStep2: String
    val antiDeleteStep3: String
    val enableNotificationAccess: String
    val searchMessagesHint: String
    val filterAll: String
    val filterDeleted: String
    val deletedBadge: String
    val noMessagesTitle: String
    val noMessagesDesc: String
    val clearLogs: String
    val deleteEntry: String
    val senderChatCount: String
    val statusSaverTitle: String
    val statusSaverSubtitle: String
    val selectStatusFolder: String
    val switchBusinessFolder: String
    val rescanFolder: String
    val statusOnboardingTitle: String
    val statusOnboardingDesc: String
    val saveToGallery: String
    val savedSuccess: String
    val saveFailed: String
    val noStatusFound: String
    val videoSplitterTitle: String
    val videoSplitterSubtitle: String
    val pickVideoToSplit: String
    val splittingProgress: String
    val splitChunksTitle: String
    val shareChunk: String
    val playChunk: String
    val splitCompleteMsg: String
    val directChatTitle: String
    val directChatSubtitle: String
    val countryCodeLabel: String
    val phoneNumberLabel: String
    val phoneNumberHint: String
    val pasteFromClipboard: String
    val messageOptionalLabel: String
    val messageOptionalHint: String
    val openInWhatsApp: String
    val openInBusiness: String
    val quickTemplates: String
    val recentNumbers: String
    val invalidPhoneMsg: String
    val whatsappNotInstalled: String
    val automationTitle: String
    val automationSubtitle: String
    val tabAutoReply: String
    val tabReminders: String
    val autoReplyMasterTitle: String
    val autoReplyMasterDesc: String
    val playSafetyNoteTitle: String
    val playSafetyNoteDesc: String
    val addRule: String
    val keywordTrigger: String
    val allIncomingTrigger: String
    val exactTrigger: String
    val triggerKeywordHint: String
    val replyBodyHint: String
    val cooldownLabel: String
    val noRulesYet: String
    val addReminder: String
    val recipientNameHint: String
    val pickDateTime: String
    val scheduleReminderBtn: String
    val noRemindersYet: String
    val dueLabel: String
    val sentLabel: String
    val pendingLabel: String
    val notificationPermTitle: String
    val notificationPermDesc: String
    val allowNotifications: String
    val textToolsTitle: String
    val textToolsSubtitle: String
    val tabStylishText: String
    val tabRepeater: String
    val tabBlankText: String
    val enterTextHint: String
    val repeatCountLabel: String
    val newLineSeparator: String
    val generateInvisibleDesc: String
    val charCountLabel: String
    val copyBtn: String
    val copiedToast: String
    val shareWhatsAppBtn: String
    val securityLockTitle: String
    val securityLockSubtitle: String
    val enablePinLock: String
    val setChangePin: String
    val enableBiometric: String
    val biometricUnavailable: String
    val enterPinPrompt: String
    val createPinPrompt: String
    val confirmPinPrompt: String
    val wrongPinError: String
    val pinMismatchError: String
    val pinSavedSuccess: String
    val unlockWithBiometric: String
    val languageLabel: String
    val lockNow: String
    val cancel: String
    val save: String
    val delete: String
    val refresh: String
    val copyAction: String
    val copiedMsg: String
    val templateGreeting: String
    val templateCallBack: String
    val templateLocation: String
    val templatePrice: String
    // HD Status Upload Preparer
    val tabHdPreparer: String
    val hdPreparerTitle: String
    val hdPreparerSubtitle: String
    val pickMediaForHd: String
    val framingModeLabel: String
    val framingFitBlur: String
    val framingCleanCrop: String
    val splitLongVideoToggle: String
    val prepareHdExportBtn: String
    val preparingHdProgress: String
    val hdExportSuccess: String
    val hdExportFailed: String
    val hdQualityReminderTitle: String
    val hdQualityReminderDesc: String
    val shareToWhatsAppHd: String
    val shareAllPartsHd: String
    val hdOutputFolderLabel: String
    val sourceInfoLabel: String
    // Video-to-Sound-Sticker Clip Maker
    val stickerMakerTitle: String
    val stickerMakerSubtitle: String
    val pickVideoForSticker: String
    val trimWindowLabel: String
    val stickerBorderToggle: String
    val stickerCaptionHint: String
    val exportWebpToggle: String
    val createSoundStickerBtn: String
    val creatingStickerProgress: String
    val stickerReadyTitle: String
    val mp4WithSoundLabel: String
    val animatedWebpLabel: String
    val shareStickerMp4: String
    val shareStickerWebp: String
    val audioPreservedTag: String
    // View-Once Fetcher (Baileys Bridge)
    val viewOnceTitle: String
    val viewOnceSubtitle: String
    val unofficialSocketWarningTitle: String
    val unofficialSocketWarningDesc: String
    val bridgeUrlLabel: String
    val bridgeTokenLabel: String
    val messageIdOrPayloadLabel: String
    val messageIdOrPayloadHint: String
    val fetchRecentIdsBtn: String
    val extractViewOnceBtn: String
    val extractingProgress: String
    val recentBridgeItemsTitle: String
    val vaultTitle: String
    val vaultEmptyDesc: String
    val saveToGalleryBtn: String
    val playPreviewBtn: String
    val stopAudioBtn: String
    // Unified Workflow: Alert 1-tap actions, Share Handoff, Bridge Health, Vault Notes & Focus Mode
    val filterUnread: String
    val filterViewOnce: String
    val unreadBadge: String
    val viewOnceBadge: String
    val markReadBtn: String
    val markAllReadBtn: String
    val actionDirectChat: String
    val actionQuickReply: String
    val actionSaveNote: String
    val actionFetchViewOnce: String
    val quickReplyDialogTitle: String
    val quickReplyHint: String
    val sendReplyBtn: String
    val quickReplySentToast: String
    val quickReplyFallbackToast: String
    val savedToVaultNoteToast: String
    val shareHandoffTitle: String
    val shareHandoffDesc: String
    val chooseHdStatusBtn: String
    val chooseSoundStickerBtn: String
    val sharedContentLoadedMsg: String
    val bridgeOnlineConnected: String
    val bridgeOnlineQrNeeded: String
    val bridgeOffline: String
    val checkBridgeBtn: String
    val vaultNotesTitle: String
    val addNoteBtn: String
    val noteTitleHint: String
    val noteBodyHint: String
    val vaultNotesEmpty: String
    val backupVaultBtn: String
    val backupSuccessToast: String
    val focusModeLabel: String
    val focusModeActiveLabel: String
    val focusModeDesc: String
    // Pairing Code & In-App WhatsApp Web Workspace
    val tabPairingAndVault: String
    val tabWhatsAppWeb: String
    val pairingSectionTitle: String
    val pairingPhoneLabel: String
    val pairingPhoneHint: String
    val generatePairingCodeBtn: String
    val resetBridgeSessionBtn: String
    val pairingCodeReadyLabel: String
    val bridgeOnlinePairingNeeded: String
    val waWebDesktopToggle: String
    val waWebReloadBtn: String
    val waWebHelperNote: String
    // Web Mode & 20-Tool Drawer
    val webModeTitle: String
    val tabWebViewShort: String
    val tabPairingShort: String
    val tabVaultShort: String
    val toolsDrawerBtn: String
    val privacyShieldBtn: String
    val privacyShieldActiveTitle: String
    val privacyShieldActiveDesc: String
    val unlockRevealBtn: String
    val drawerTabMessaging: String
    val drawerTabAutomation: String
    val drawerTabMedia: String
    val drawerTabSearchExport: String
    val savedSnippetsTitle: String
    val addSnippetBtn: String
    val batchSenderTitle: String
    val batchRecipientsHint: String
    val batchMessageHint: String
    val startBatchBtn: String
    val stopBatchBtn: String
    val rateLimitGuardTitle: String
    val sendDelaySecLabel: String
    val dailyCapLabel: String
    val awayPresetTitle: String
    val awayPresetHint: String
    val followUpTitle: String
    val followUp15m: String
    val followUp1h: String
    val followUpTomorrow: String
    val vipSendersTitle: String
    val vipSenderHint: String
    val vipBadge: String
    val voiceSpeedTitle: String
    val mediaFilterAll: String
    val mediaFilterPhotos: String
    val mediaFilterVideos: String
    val mediaFilterDocs: String
    val mediaFilterAudio: String
    val editedBadge: String
    val previousTextLabel: String
    val linksExtractorTitle: String
    val noLinksFound: String
    val exportTxtBtn: String
    val sessionHealthTitle: String
    // Cartoon Theme Studio
    val themeStudioTitle: String
    val themeStudioSubtitle: String
    val tabThemeStudio: String
    val livePreviewLabel: String
    val themePresetsLabel: String
    val presetJungleCartoon: String
    val presetClassicComic: String
    val presetPastelBubbly: String
    val presetRetro90s: String
    val presetCustomBuilder: String
    val customBuilderTitle: String
    val bgColorSwatchesLabel: String
    val btnColorSwatchesLabel: String
    val outlineThicknessLabel: String
    val patternStyleLabel: String
    val patternHalftoneDots: String
    val patternDiagonalStripes: String
    val patternStars: String
    val patternClean: String
    // WhatsApp Web-First Hub, Smart Error System, 20 Bot Studio & In-Call Floating Player
    val navWebHub: String
    val navOverview: String
    val smartErrorTitle: String
    val retryAction: String
    val dismissAction: String
    val pairQuickBtn: String
    val drawerTabBotStudio: String
    val botMasterToggleLabel: String
    val botPrefixLabel: String
    val botWelcomeGroupLabel: String
    val botAntiLinkGuardLabel: String
    val botTimeGreetingLabel: String
    val botAutoVaultHookLabel: String
    val botSyncToBridgeBtn: String
    val floatingCallVideoTitle: String
    val floatingCallVideoPick: String
    val floatingCallVideoLimitation: String
    val openSoundStickerAction: String
    val openHdPrepAction: String
    val openThemeStudioAction: String
    val bridgeDbStatusLabel: String
    val bridgeUptimeLabel: String
    val botAfkToggleLabel: String
    val botAfkMessageHint: String
    val botWelcomeMsgHint: String
    val botGoodbyeMsgHint: String
    val botForbiddenWordsHint: String
    val botLiveLogsTitle: String
    val botNoLogsYet: String
}

object EnglishStrings : AppStrings {
    override val appName = "WA Toolkit"
    override val appTagline = "Personal Companion & Utility Suite"
    override val companionDisclaimer = "Independent third-party companion utility. Not affiliated with or a modified WhatsApp client."
    override val navHome = "Home"
    override val navAntiDelete = "Logs"
    override val navStatus = "Status"
    override val navChat = "Direct"
    override val navAutomation = "Queue"
    override val navTools = "Tools"
    override val activeStatus = "Active"
    override val setupNeeded = "Setup Needed"
    override val grantAccess = "Grant Access"
    override val openSettings = "Open Settings"
    override val messagesCaptured = "Captured"
    override val deletedCaught = "Deleted Alerts"
    override val activeRules = "Active Rules"
    override val queuedReminders = "Reminders"
    override val quickActions = "Toolkit Modules"
    override val antiDeleteTitle = "Anti-Delete Message Logger"
    override val antiDeleteSubtitle = "Real-time WhatsApp notification history & deletion tracker"
    override val antiDeleteOnboardingTitle = "Enable Notification Access"
    override val antiDeleteOnboardingDesc = "WA Toolkit listens locally to incoming WhatsApp notifications to preserve messages before senders delete them. All data stays strictly on your device."
    override val antiDeleteStep1 = "1. Tap \"Grant Access\" below to open Android Notification Access."
    override val antiDeleteStep2 = "2. Find \"WA Toolkit Message Logger\" in the list and toggle it on."
    override val antiDeleteStep3 = "3. Return here — incoming & deleted alerts will appear automatically."
    override val enableNotificationAccess = "Enable Notification Access"
    override val searchMessagesHint = "Search sender or message..."
    override val filterAll = "All Chats"
    override val filterDeleted = "Deleted Only"
    override val deletedBadge = "DELETED"
    override val noMessagesTitle = "No Captured Messages Yet"
    override val noMessagesDesc = "Once Notification Access is active, incoming WhatsApp messages and deletion alerts will be logged safely here."
    override val clearLogs = "Clear All Logs"
    override val deleteEntry = "Remove"
    override val senderChatCount = "messages"
    override val statusSaverTitle = "Status Saver & Video Splitter"
    override val statusSaverSubtitle = "SAF-powered status media viewer & 30-second video cutter"
    override val selectStatusFolder = "Pick WhatsApp .Statuses Folder"
    override val switchBusinessFolder = "Switch Folder (WA / Business)"
    override val rescanFolder = "Rescan"
    override val statusOnboardingTitle = "Select Status Folder Safely (SAF)"
    override val statusOnboardingDesc = "Android 11+ protects app folders. Use the system picker to grant access specifically to Android/media/com.whatsapp/WhatsApp/Media/.Statuses without broad storage permissions."
    override val saveToGallery = "Save"
    override val savedSuccess = "Saved to Gallery!"
    override val saveFailed = "Could not save media."
    override val noStatusFound = "No status photos or videos found in the selected folder yet."
    override val videoSplitterTitle = "30-Second Status Video Splitter"
    override val videoSplitterSubtitle = "Split long videos into 30s status-ready MP4 segments"
    override val pickVideoToSplit = "Pick Video to Split"
    override val splittingProgress = "Splitting video into 30s clips..."
    override val splitChunksTitle = "Ready 30s Segments"
    override val shareChunk = "Share"
    override val playChunk = "Play"
    override val splitCompleteMsg = "Video split complete! Segments saved to Movies/WA Toolkit."
    override val directChatTitle = "Direct Chat"
    override val directChatSubtitle = "Message any WhatsApp number without saving to contacts"
    override val countryCodeLabel = "Code"
    override val phoneNumberLabel = "Phone Number"
    override val phoneNumberHint = "77 123 4567"
    override val pasteFromClipboard = "Paste"
    override val messageOptionalLabel = "Pre-filled Message (Optional)"
    override val messageOptionalHint = "Hi, reaching out regarding..."
    override val openInWhatsApp = "Chat on WhatsApp"
    override val openInBusiness = "WA Business"
    override val quickTemplates = "Quick Templates"
    override val recentNumbers = "Recent Numbers"
    override val invalidPhoneMsg = "Enter a valid phone number (at least 6 digits)."
    override val whatsappNotInstalled = "WhatsApp or a browser to open wa.me could not be found."
    override val automationTitle = "Auto-Reply & Reminders"
    override val automationSubtitle = "Notification reply rules & scheduled message queue"
    override val tabAutoReply = "Auto-Reply"
    override val tabReminders = "Reminders"
    override val autoReplyMasterTitle = "Notification Auto-Reply Engine"
    override val autoReplyMasterDesc = "Replies automatically via Android's official notification reply action when WhatsApp notifications arrive."
    override val playSafetyNoteTitle = "Play Store Safe Architecture"
    override val playSafetyNoteDesc = "Auto-replies use official Notification RemoteInput actions rather than invasive AccessibilityService automation. Scheduled reminders notify you at the chosen time with a one-tap Send button."
    override val addRule = "Add Rule"
    override val keywordTrigger = "Contains Keyword"
    override val allIncomingTrigger = "All Messages"
    override val exactTrigger = "Exact Match"
    override val triggerKeywordHint = "Trigger keyword (e.g. price, location)"
    override val replyBodyHint = "Auto-reply text..."
    override val cooldownLabel = "Cooldown (min)"
    override val noRulesYet = "No Auto-Reply Rules Yet"
    override val addReminder = "Schedule Reminder"
    override val recipientNameHint = "Contact name or label"
    override val pickDateTime = "Pick Date & Time"
    override val scheduleReminderBtn = "Queue Reminder"
    override val noRemindersYet = "No Scheduled Reminders"
    override val dueLabel = "Scheduled"
    override val sentLabel = "Triggered"
    override val pendingLabel = "Queued"
    override val notificationPermTitle = "Allow Reminder Notifications"
    override val notificationPermDesc = "Grant notification permission so scheduled WhatsApp reminders alert you on time."
    override val allowNotifications = "Allow"
    override val textToolsTitle = "Text Tools & Vault Lock"
    override val textToolsSubtitle = "Stylish fonts, repeater, invisible text & privacy lock"
    override val tabStylishText = "Stylish"
    override val tabRepeater = "Repeater"
    override val tabBlankText = "Invisible"
    override val enterTextHint = "Type your text here..."
    override val repeatCountLabel = "Repeat Count"
    override val newLineSeparator = "Each on new line"
    override val generateInvisibleDesc = "Generate invisible zero-width / Hangul filler text for blank WhatsApp messages."
    override val charCountLabel = "Characters"
    override val copyBtn = "Copy"
    override val copiedToast = "Copied to clipboard"
    override val shareWhatsAppBtn = "Send to WA"
    override val securityLockTitle = "Privacy Vault & App Lock"
    override val securityLockSubtitle = "Protect captured logs & tools with PIN or biometrics"
    override val enablePinLock = "Require PIN Lock on Launch"
    override val setChangePin = "Set / Change 4-Digit PIN"
    override val enableBiometric = "Unlock with Fingerprint / Face"
    override val biometricUnavailable = "Biometric hardware not enrolled on this device"
    override val enterPinPrompt = "Enter your 4-digit PIN to unlock WA Toolkit"
    override val createPinPrompt = "Create a new 4-digit PIN"
    override val confirmPinPrompt = "Re-enter PIN to confirm"
    override val wrongPinError = "Incorrect PIN. Try again."
    override val pinMismatchError = "PINs did not match. Start again."
    override val pinSavedSuccess = "PIN lock updated!"
    override val unlockWithBiometric = "Use Biometrics"
    override val languageLabel = "Language / භාෂාව"
    override val lockNow = "Lock App Now"
    override val cancel = "Cancel"
    override val save = "Save"
    override val delete = "Delete"
    override val refresh = "Refresh"
    override val copyAction = "Copy"
    override val copiedMsg = "Copied!"
    override val templateGreeting = "Hello! How are you doing?"
    override val templateCallBack = "I'm unavailable right now. I'll call you back soon."
    override val templateLocation = "Could you please share your current location?"
    override val templatePrice = "Hi, could you share the price and availability?"
    override val tabHdPreparer = "HD Prep"
    override val hdPreparerTitle = "HD Status Upload Preparer"
    override val hdPreparerSubtitle = "9:16 status framing, zero-recompress video prep & high-bitrate HD export"
    override val pickMediaForHd = "Pick Photo or Video"
    override val framingModeLabel = "9:16 Status Framing"
    override val framingFitBlur = "Fit + Blurred BG"
    override val framingCleanCrop = "Clean 9:16 Crop"
    override val splitLongVideoToggle = "Split videos > 30s into status chunks"
    override val prepareHdExportBtn = "Prepare & Export to WA Toolkit HD"
    override val preparingHdProgress = "Preparing high-clarity status media..."
    override val hdExportSuccess = "Exported to WA Toolkit HD folder!"
    override val hdExportFailed = "Could not prepare selected media."
    override val hdQualityReminderTitle = "Keep HD Quality Enabled"
    override val hdQualityReminderDesc = "When WhatsApp's status editor opens, tap the HD icon at the top and choose HD quality before sending."
    override val shareToWhatsAppHd = "Share to WhatsApp"
    override val shareAllPartsHd = "Share All Parts to WA"
    override val hdOutputFolderLabel = "Saved in WA Toolkit HD"
    override val sourceInfoLabel = "Source Media"
    override val stickerMakerTitle = "Sound Sticker Clip Maker"
    override val stickerMakerSubtitle = "512×512 square die-cut sticker MP4 with audio & optional animated WebP"
    override val pickVideoForSticker = "Pick Short Video"
    override val trimWindowLabel = "Trim Clip (3s–15s)"
    override val stickerBorderToggle = "Die-Cut White Sticker Border"
    override val stickerCaptionHint = "Optional sticker caption (e.g. Wait for it!)"
    override val exportWebpToggle = "Also export silent Animated WebP sticker"
    override val createSoundStickerBtn = "Create Sound Sticker"
    override val creatingStickerProgress = "Rendering 512×512 sticker clip..."
    override val stickerReadyTitle = "Sticker Clip Ready"
    override val mp4WithSoundLabel = "512×512 Sticker MP4 (With Audio)"
    override val animatedWebpLabel = "512×512 Silent Animated WebP"
    override val shareStickerMp4 = "Share MP4 to WA"
    override val shareStickerWebp = "Share WebP"
    override val audioPreservedTag = "Audio Preserved"
    override val viewOnceTitle = "View-Once Fetcher"
    override val viewOnceSubtitle = "Extract View-Once photos, videos & audio via your Baileys bridge"
    override val unofficialSocketWarningTitle = "Unofficial Socket Notice"
    override val unofficialSocketWarningDesc = "This feature connects to your self-hosted Node.js @whiskeysockets/baileys bridge. Unofficial WhatsApp Web sockets carry account restriction/ban risks—use responsibly on your own linked device."
    override val bridgeUrlLabel = "Bridge Base URL"
    override val bridgeTokenLabel = "Bridge Bearer Token"
    override val messageIdOrPayloadLabel = "Message ID or JSON Payload"
    override val messageIdOrPayloadHint = "Paste message ID (e.g. 3EB0...) or raw message JSON"
    override val fetchRecentIdsBtn = "Load Recent IDs"
    override val extractViewOnceBtn = "Fetch & Save to Vault"
    override val extractingProgress = "Extracting View-Once media from bridge..."
    override val recentBridgeItemsTitle = "Recent Bridge View-Once Queue"
    override val vaultTitle = "wa_toolkit_vault"
    override val vaultEmptyDesc = "Extracted View-Once photos, videos, and voice notes will be stored safely here."
    override val saveToGalleryBtn = "Save to Gallery"
    override val playPreviewBtn = "Preview"
    override val stopAudioBtn = "Stop"
    override val filterUnread = "Unread"
    override val filterViewOnce = "View-Once"
    override val unreadBadge = "UNREAD"
    override val viewOnceBadge = "VIEW-ONCE"
    override val markReadBtn = "Mark Read"
    override val markAllReadBtn = "Mark All Read"
    override val actionDirectChat = "Direct Chat"
    override val actionQuickReply = "Quick Reply"
    override val actionSaveNote = "Save Note"
    override val actionFetchViewOnce = "Fetch View-Once"
    override val quickReplyDialogTitle = "Quick Reply"
    override val quickReplyHint = "Type a reply or pick a template..."
    override val sendReplyBtn = "Send Reply"
    override val quickReplySentToast = "Reply sent via WhatsApp notification!"
    override val quickReplyFallbackToast = "No active notification reply slot — opening Direct Chat."
    override val savedToVaultNoteToast = "Saved note to Vault!"
    override val shareHandoffTitle = "Shared to WA Toolkit"
    override val shareHandoffDesc = "Choose how you want to prepare this shared video for WhatsApp:"
    override val chooseHdStatusBtn = "Prepare HD Status (9:16)"
    override val chooseSoundStickerBtn = "Create Sound Sticker (512×512)"
    override val sharedContentLoadedMsg = "Loaded shared media from Share Sheet"
    override val bridgeOnlineConnected = "Bridge Online • WA Linked"
    override val bridgeOnlineQrNeeded = "Bridge Online • Scan QR"
    override val bridgeOffline = "Bridge Offline"
    override val checkBridgeBtn = "Check Health"
    override val vaultNotesTitle = "Pinned Vault Notes"
    override val addNoteBtn = "Add Note"
    override val noteTitleHint = "Note title or contact"
    override val noteBodyHint = "Pinned message, code, or reminder..."
    override val vaultNotesEmpty = "Save captured messages or pinned notes safely into your local Vault."
    override val backupVaultBtn = "Backup Vault JSON"
    override val backupSuccessToast = "Vault backup saved in wa_toolkit_vault!"
    override val focusModeLabel = "Focus Mode"
    override val focusModeActiveLabel = "Focus Active"
    override val focusModeDesc = "Quiet scheduled reminders & prioritize unread/view-once alerts"
    override val tabPairingAndVault = "Pairing & Vault"
    override val tabWhatsAppWeb = "WhatsApp Web"
    override val pairingSectionTitle = "Link WhatsApp via Pairing Code"
    override val pairingPhoneLabel = "WhatsApp Phone (with country code)"
    override val pairingPhoneHint = "94771234567"
    override val generatePairingCodeBtn = "Generate Pairing Code"
    override val resetBridgeSessionBtn = "Reset Link"
    override val pairingCodeReadyLabel = "Tap code to copy • Enter in WhatsApp > Linked Devices > Link with phone number"
    override val bridgeOnlinePairingNeeded = "Bridge Online • Ready to Pair"
    override val waWebDesktopToggle = "Desktop Mode"
    override val waWebReloadBtn = "Reload"
    override val waWebHelperNote = "Embedded WhatsApp Web workspace. Keep Desktop Mode enabled so web.whatsapp.com loads the full web client."
    override val webModeTitle = "Web Mode & Session"
    override val tabWebViewShort = "WebView"
    override val tabPairingShort = "Pairing"
    override val tabVaultShort = "Vault"
    override val toolsDrawerBtn = "Tools"
    override val privacyShieldBtn = "Shield"
    override val privacyShieldActiveTitle = "Privacy Shield Active"
    override val privacyShieldActiveDesc = "WebView contents are obscured while you step away."
    override val unlockRevealBtn = "Reveal Screen"
    override val drawerTabMessaging = "Messaging"
    override val drawerTabAutomation = "Automation"
    override val drawerTabMedia = "Media"
    override val drawerTabSearchExport = "Search & Export"
    override val savedSnippetsTitle = "Saved Reply Snippets"
    override val addSnippetBtn = "Add Snippet"
    override val batchSenderTitle = "Controlled Batch Sender"
    override val batchRecipientsHint = "One per line: 94771234567, Kasun"
    override val batchMessageHint = "Hi {name}, sharing an update..."
    override val startBatchBtn = "Start Safe Batch"
    override val stopBatchBtn = "Stop Batch"
    override val rateLimitGuardTitle = "Safe Rate-Limit & Anti-Spam Guard"
    override val sendDelaySecLabel = "Delay between sends"
    override val dailyCapLabel = "Daily send cap"
    override val awayPresetTitle = "Away / Focus Auto-Reply"
    override val awayPresetHint = "Away auto-reply message..."
    override val followUpTitle = "Quick Follow-Up Timer"
    override val followUp15m = "In 15m"
    override val followUp1h = "In 1h"
    override val followUpTomorrow = "Tomorrow"
    override val vipSendersTitle = "VIP / Priority Senders"
    override val vipSenderHint = "Contact or group name..."
    override val vipBadge = "VIP"
    override val voiceSpeedTitle = "Voice Note Speed Preview"
    override val mediaFilterAll = "All"
    override val mediaFilterPhotos = "Photos"
    override val mediaFilterVideos = "Videos"
    override val mediaFilterDocs = "Docs"
    override val mediaFilterAudio = "Audio"
    override val editedBadge = "EDITED"
    override val previousTextLabel = "Previous"
    override val linksExtractorTitle = "Extracted Links & Domains"
    override val noLinksFound = "No shared URLs detected in captured logs yet."
    override val exportTxtBtn = "Export Reader TXT"
    override val sessionHealthTitle = "Session Health & Monitor"
    override val themeStudioTitle = "Cartoon Theme Studio"
    override val themeStudioSubtitle = "Switch comic presets or build your custom cartoon style"
    override val tabThemeStudio = "Theme"
    override val livePreviewLabel = "Live Comic Preview"
    override val themePresetsLabel = "Theme Presets"
    override val presetJungleCartoon = "Jungle Cartoon"
    override val presetClassicComic = "Classic Comic Pop"
    override val presetPastelBubbly = "Pastel Bubbly"
    override val presetRetro90s = "Retro 90s"
    override val presetCustomBuilder = "Custom Builder"
    override val customBuilderTitle = "Custom Theme Builder"
    override val bgColorSwatchesLabel = "Background Color"
    override val btnColorSwatchesLabel = "3D Button Accent"
    override val outlineThicknessLabel = "Comic Ink Outline"
    override val patternStyleLabel = "Backdrop Pattern"
    override val patternHalftoneDots = "Halftone Dots"
    override val patternDiagonalStripes = "Stripes"
    override val patternStars = "Stars"
    override val patternClean = "Clean"
    override val navWebHub = "Web Hub"
    override val navOverview = "Overview"
    override val smartErrorTitle = "Bridge Diagnostics"
    override val retryAction = "Retry"
    override val dismissAction = "Dismiss"
    override val pairQuickBtn = "Pair Code"
    override val drawerTabBotStudio = "Bot Studio"
    override val botMasterToggleLabel = "Enable 20-Feature Bot Engine"
    override val botPrefixLabel = "Command Prefix"
    override val botWelcomeGroupLabel = "Welcome / Goodbye Group Bot"
    override val botAntiLinkGuardLabel = "Anti-Link & Keyword Guard"
    override val botTimeGreetingLabel = "Time-Based Greeting Prefix"
    override val botAutoVaultHookLabel = "Auto-Vault View-Once Hook"
    override val botSyncToBridgeBtn = "Sync Bot Config to Bridge"
    override val floatingCallVideoTitle = "In-Call Floating Video Player"
    override val floatingCallVideoPick = "Pick Video Clip"
    override val floatingCallVideoLimitation = "Android note: App audio is isolated from WhatsApp call microphones and Android does not inject virtual cameras into third-party calls. Use this draggable preview cleanly for visual reference."
    override val openSoundStickerAction = "Sound Sticker"
    override val openHdPrepAction = "HD Status"
    override val openThemeStudioAction = "Themes"
    override val bridgeDbStatusLabel = "Session DB"
    override val bridgeUptimeLabel = "Uptime"
    override val botAfkToggleLabel = "AFK / Study Mode Responder"
    override val botAfkMessageHint = "AFK auto-reply message..."
    override val botWelcomeMsgHint = "Group welcome message..."
    override val botGoodbyeMsgHint = "Group goodbye message..."
    override val botForbiddenWordsHint = "Forbidden words (comma-separated)..."
    override val botLiveLogsTitle = "Live Bridge Bot Activity"
    override val botNoLogsYet = "No bridge bot events logged yet. Sync config or tap Refresh."
}

object SinhalaStrings : AppStrings {
    override val appName = "WA Toolkit"
    override val appTagline = "පුද්ගලික WhatsApp සහායක මෙවලම් කට්ටලය"
    override val companionDisclaimer = "ස්වාධීන තෙවන පාර්ශවීය උපයෝගීතා යෙදුමකි. WhatsApp සමඟ සම්බන්ධ හෝ වෙනස් කළ යෙදුමක් නොවේ."
    override val navHome = "මුල් පිටුව"
    override val navAntiDelete = "ලොග්"
    override val navStatus = "ස්ටේටස්"
    override val navChat = "සෘජු කතා"
    override val navAutomation = "සැලසුම්"
    override val navTools = "මෙවලම්"
    override val activeStatus = "සක්‍රීයයි"
    override val setupNeeded = "සැකසීම අවශ්‍යයි"
    override val grantAccess = "අවසර දෙන්න"
    override val openSettings = "සැකසුම් අරින්න"
    override val messagesCaptured = "සුරැකි පණිවිඩ"
    override val deletedCaught = "මැකූ ඇඟවීම්"
    override val activeRules = "සක්‍රීය නීති"
    override val queuedReminders = "මතක් කිරීම්"
    override val quickActions = "ප්‍රධාන මෙවලම්"
    override val antiDeleteTitle = "මැකූ පණිවිඩ සුරැකුම"
    override val antiDeleteSubtitle = "WhatsApp දැනුම්දීම් හරහා පණිවිඩ හා මැකීම් ඉතිහාසය"
    override val antiDeleteOnboardingTitle = "දැනුම්දීම් ප්‍රවේශය සක්‍රීය කරන්න"
    override val antiDeleteOnboardingDesc = "පණිවිඩ මැකීමට පෙර ඒවා දේශීයව සුරැකීමට WA Toolkit හට Notification Access අවශ්‍ය වේ. සියලු දත්ත ඔබගේ දුරකථනයේ පමණක් පවතී."
    override val antiDeleteStep1 = "1. පහත \"අවසර දෙන්න\" බොත්තම ඔබා Notification Access විවෘත කරන්න."
    override val antiDeleteStep2 = "2. ලැයිස්තුවෙන් \"WA Toolkit Message Logger\" තෝරා සක්‍රීය කරන්න."
    override val antiDeleteStep3 = "3. ආපසු පැමිණෙන්න — පණිවිඩ සහ මැකූ ඇඟවීම් ස්වයංක්‍රීයව දිස්වනු ඇත."
    override val enableNotificationAccess = "දැනුම්දීම් අවසරය සක්‍රීය කරන්න"
    override val searchMessagesHint = "යවන්නා හෝ පණිවිඩය සොයන්න..."
    override val filterAll = "සියල්ල"
    override val filterDeleted = "මැකූ පමණයි"
    override val deletedBadge = "මකා ඇත"
    override val noMessagesTitle = "තවම පණිවිඩ සටහන් වී නැත"
    override val noMessagesDesc = "Notification Access සක්‍රීය කළ පසු, ලැබෙන WhatsApp පණිවිඩ සහ මැකූ ඇඟවීම් මෙහි සුරැකේ."
    override val clearLogs = "සියලු ලොග් මකන්න"
    override val deleteEntry = "ඉවත් කරන්න"
    override val senderChatCount = "පණිවිඩ"
    override val statusSaverTitle = "Status සුරැකුම සහ වීඩියෝ බෙදුම"
    override val statusSaverSubtitle = "SAF හරහා Status මාධ්‍ය සහ තත්පර 30 වීඩියෝ බෙදීම"
    override val selectStatusFolder = "WhatsApp .Statuses ෆෝල්ඩරය තෝරන්න"
    override val switchBusinessFolder = "ෆෝල්ඩරය මාරු කරන්න"
    override val rescanFolder = "නැවත පරීක්ෂා"
    override val statusOnboardingTitle = "ආරක්ෂිතව Status ෆෝල්ඩරය තෝරන්න (SAF)"
    override val statusOnboardingDesc = "Android 11+ හි ගබඩා ආරක්ෂාව සඳහා, පද්ධති තේරීම හරහා Android/media/com.whatsapp/WhatsApp/Media/.Statuses වෙත පමණක් ප්‍රවේශය දෙන්න."
    override val saveToGallery = "සුරකින්න"
    override val savedSuccess = "ගැලරියට සුරකින ලදී!"
    override val saveFailed = "මාධ්‍ය සුරැකීමට නොහැකි විය."
    override val noStatusFound = "තෝරාගත් ෆෝල්ඩරයේ Status ඡායාරූප හෝ වීඩියෝ තවම හමු නොවීය."
    override val videoSplitterTitle = "තත්පර 30 Status වීඩියෝ බෙදුම"
    override val videoSplitterSubtitle = "දිගු වීඩියෝ තත්පර 30 කොටස් වලට බෙදන්න"
    override val pickVideoToSplit = "බෙදීමට වීඩියෝවක් තෝරන්න"
    override val splittingProgress = "වීඩියෝව තත්පර 30 කොටස් වලට බෙදමින් පවතී..."
    override val splitChunksTitle = "සූදානම් කළ කොටස්"
    override val shareChunk = "බෙදාගන්න"
    override val playChunk = "වයන්න"
    override val splitCompleteMsg = "වීඩියෝව බෙදීම අවසන්! Movies/WA Toolkit හි සුරැකිනි."
    override val directChatTitle = "සෘජු කතාබහ"
    override val directChatSubtitle = "දුරකථන අංකය සුරැකීමෙන් තොරව WhatsApp පණිවිඩ යවන්න"
    override val countryCodeLabel = "කේතය"
    override val phoneNumberLabel = "දුරකථන අංකය"
    override val phoneNumberHint = "77 123 4567"
    override val pasteFromClipboard = "අලවන්න"
    override val messageOptionalLabel = "පණිවිඩය (විකල්ප)"
    override val messageOptionalHint = "ආයුබෝවන්, මම කතා කරන්නේ..."
    override val openInWhatsApp = "WhatsApp හි අරින්න"
    override val openInBusiness = "WA Business"
    override val quickTemplates = "ඉක්මන් ආදර්ශ"
    override val recentNumbers = "මෑත අංක"
    override val invalidPhoneMsg = "වලංගු දුරකථන අංකයක් ඇතුළත් කරන්න (අවම ඉලක්කම් 6)."
    override val whatsappNotInstalled = "WhatsApp හෝ බ්‍රවුසරය විවෘත කළ නොහැකි විය."
    override val automationTitle = "ස්වයං-පිළිතුරු සහ මතක් කිරීම්"
    override val automationSubtitle = "දැනුම්දීම් පිළිතුරු නීති සහ නියමිත පණිවිඩ පෙළ"
    override val tabAutoReply = "ස්වයං-පිළිතුරු"
    override val tabReminders = "මතක් කිරීම්"
    override val autoReplyMasterTitle = "දැනුම්දීම් ස්වයං-පිළිතුරු එන්ජිම"
    override val autoReplyMasterDesc = "WhatsApp දැනුම්දීම් ලැබෙන විට නිල Notification Reply ක්‍රියාව මගින් ස්වයංක්‍රීයව පිළිතුරු යවයි."
    override val playSafetyNoteTitle = "Play Store ආරක්ෂිත ක්‍රමවේදය"
    override val playSafetyNoteDesc = "මෙම යෙදුම AccessibilityService අවභාවිතය වෙනුවට නිල Notification RemoteInput භාවිතා කරයි. මතක් කිරීම් නියමිත වේලාවට එක් ක්ලික් කිරීමකින් යැවීමට දැනුම්දීමක් ලබා දෙයි."
    override val addRule = "නීතියක් එක් කරන්න"
    override val keywordTrigger = "වචනය අඩංගු නම්"
    override val allIncomingTrigger = "සියලු පණිවිඩ"
    override val exactTrigger = "සම්පූර්ණ ගැලපීම"
    override val triggerKeywordHint = "මූල පදය (උදා: මිල, ස්ථානය)"
    override val replyBodyHint = "ස්වයංක්‍රීය පිළිතුර..."
    override val cooldownLabel = "විරාමය (මිනිත්තු)"
    override val noRulesYet = "තවම ස්වයං-පිළිතුරු නීති නැත"
    override val addReminder = "මතක් කිරීමක් සැලසුම් කරන්න"
    override val recipientNameHint = "ලබන්නාගේ නම හෝ ලේබලය"
    override val pickDateTime = "දිනය සහ වේලාව තෝරන්න"
    override val scheduleReminderBtn = "මතක් කිරීම සුරකින්න"
    override val noRemindersYet = "සැලසුම් කළ මතක් කිරීම් නැත"
    override val dueLabel = "නියමිත වේලාව"
    override val sentLabel = "දැනුම් දුනි"
    override val pendingLabel = "පොරොත්තුවෙන්"
    override val notificationPermTitle = "මතක් කිරීම් දැනුම්දීම් අවසරය"
    override val notificationPermDesc = "නියමිත වේලාවට WhatsApp මතක් කිරීම් ලබා ගැනීමට දැනුම්දීම් අවසරය ලබා දෙන්න."
    override val allowNotifications = "අවසර දෙන්න"
    override val textToolsTitle = "අකුරු මෙවලම් සහ ආරක්ෂක අගුල"
    override val textToolsSubtitle = "හැඩකාර අකුරු, පුනරාවර්තකය, හිස් පණිවිඩ සහ PIN අගුල"
    override val tabStylishText = "හැඩකාර"
    override val tabRepeater = "පුනරාවර්තන"
    override val tabBlankText = "හිස් පණිවිඩ"
    override val enterTextHint = "ඔබේ පෙළ මෙහි ටයිප් කරන්න..."
    override val repeatCountLabel = "වාර ගණන"
    override val newLineSeparator = "එක් එක් නව පේළියක"
    override val generateInvisibleDesc = "හිස් WhatsApp පණිවිඩ යැවීම සඳහා නොපෙනෙන අක්ෂර සාදන්න."
    override val charCountLabel = "අක්ෂර"
    override val copyBtn = "පිටපත්"
    override val copiedToast = "පසුරු පුවරුවට පිටපත් විය"
    override val shareWhatsAppBtn = "WA වෙත යවන්න"
    override val securityLockTitle = "පුද්ගලික අගුල සහ ජෛවමිතික ආරක්ෂාව"
    override val securityLockSubtitle = "සුරැකි ලොග් සහ මෙවලම් PIN හෝ ඇඟිලි සලකුණින් ආරක්ෂා කරන්න"
    override val enablePinLock = "ආරම්භයේදී PIN අගුල අවශ්‍යයි"
    override val setChangePin = "ඉලක්කම් 4 PIN සකසන්න / වෙනස් කරන්න"
    override val enableBiometric = "ඇඟිලි සලකුණ / මුහුණෙන් අගුළු හරින්න"
    override val biometricUnavailable = "මෙම උපාංගයේ ජෛවමිතික පහසුකම සකසා නැත"
    override val enterPinPrompt = "WA Toolkit විවෘත කිරීමට ඔබේ ඉලක්කම් 4 PIN ඇතුළත් කරන්න"
    override val createPinPrompt = "නව ඉලක්කම් 4 PIN එකක් සාදන්න"
    override val confirmPinPrompt = "තහවුරු කිරීමට PIN නැවත ඇතුළත් කරන්න"
    override val wrongPinError = "වැරදි PIN අංකයකි. නැවත උත්සාහ කරන්න."
    override val pinMismatchError = "PIN අංක නොගැලපේ. නැවත ආරම්භ කරන්න."
    override val pinSavedSuccess = "PIN අගුල යාවත්කාලීන විය!"
    override val unlockWithBiometric = "ජෛවමිතික භාවිතය"
    override val languageLabel = "Language / භාෂාව"
    override val lockNow = "දැන් අගුළු දමන්න"
    override val cancel = "අවලංගු"
    override val save = "සුරකින්න"
    override val delete = "මකන්න"
    override val refresh = "නැවත"
    override val copyAction = "පිටපත්"
    override val copiedMsg = "පිටපත් විය!"
    override val templateGreeting = "ආයුබෝවන්! කොහොමද ඔබට?"
    override val templateCallBack = "මම දැන් කාර්යබහුලයි. ඉක්මනින්ම ආපසු කතා කරන්නම්."
    override val templateLocation = "කරුණාකර ඔබගේ දැන් සිටින ස්ථානය (Location) එවන්න පුළුවන්ද?"
    override val templatePrice = "ආයුබෝවන්, මෙහි මිල සහ ලබා ගැනීමේ හැකියාව දැනගන්න පුළුවන්ද?"
    override val tabHdPreparer = "HD සැකසුම"
    override val hdPreparerTitle = "HD Status උඩුගත සැකසුම"
    override val hdPreparerSubtitle = "9:16 රාමු කිරීම, වීඩියෝ බෙදීම සහ ඉහළ ගුණාත්මක අපනයනය"
    override val pickMediaForHd = "ඡායාරූපයක් හෝ වීඩියෝවක් තෝරන්න"
    override val framingModeLabel = "9:16 Status රාමුව"
    override val framingFitBlur = "සම්පූර්ණ + බොඳ පසුබිම"
    override val framingCleanCrop = "9:16 පිරිසිදු කැපුම"
    override val splitLongVideoToggle = "තත්පර 30 ට වැඩි වීඩියෝ කොටස් වලට බෙදන්න"
    override val prepareHdExportBtn = "WA Toolkit HD වෙත සකසා සුරකින්න"
    override val preparingHdProgress = "ඉහළ පැහැදිලිතාවයෙන් Status මාධ්‍ය සකසමින් පවතී..."
    override val hdExportSuccess = "WA Toolkit HD ෆෝල්ඩරයට සුරකින ලදී!"
    override val hdExportFailed = "තෝරාගත් මාධ්‍ය සැකසීමට නොහැකි විය."
    override val hdQualityReminderTitle = "HD ගුණාත්මකභාවය සක්‍රීයව තබන්න"
    override val hdQualityReminderDesc = "WhatsApp Status සංස්කාරකය විවෘත වූ පසු, යැවීමට පෙර ඉහළ ඇති HD අයිකනය ඔබා HD තෝරන්න."
    override val shareToWhatsAppHd = "WhatsApp වෙත බෙදාගන්න"
    override val shareAllPartsHd = "සියලු කොටස් WA වෙත යවන්න"
    override val hdOutputFolderLabel = "WA Toolkit HD හි සුරැකිනි"
    override val sourceInfoLabel = "මූල මාධ්‍ය"
    override val stickerMakerTitle = "ශබ්ද ස්ටිකර් ක්ලිප් සාදනය"
    override val stickerMakerSubtitle = "ශබ්දය සහිත 512×512 ස්ටිකර් MP4 සහ විකල්ප Animated WebP"
    override val pickVideoForSticker = "කෙටි වීඩියෝවක් තෝරන්න"
    override val trimWindowLabel = "කාලය කපන්න (තත්. 3–15)"
    override val stickerBorderToggle = "සුදු ස්ටිකර් දාරය (Die-Cut Border)"
    override val stickerCaptionHint = "විකල්ප ස්ටිකර් පෙළ (උදා: මරු නේද!)"
    override val exportWebpToggle = "නිහඬ Animated WebP ස්ටිකරය ද සාදන්න"
    override val createSoundStickerBtn = "ශබ්ද ස්ටිකරය සාදන්න"
    override val creatingStickerProgress = "512×512 ස්ටිකර් ක්ලිප් එක සකසමින් පවතී..."
    override val stickerReadyTitle = "ස්ටිකර් ක්ලිප් එක සූදානම්"
    override val mp4WithSoundLabel = "512×512 ස්ටිකර් MP4 (ශබ්දය සහිත)"
    override val animatedWebpLabel = "512×512 නිහඬ Animated WebP"
    override val shareStickerMp4 = "MP4 WA වෙත යවන්න"
    override val shareStickerWebp = "WebP යවන්න"
    override val audioPreservedTag = "ශබ්දය සුරැකිණි"
    override val viewOnceTitle = "View-Once මාධ්‍ය ලබාගැනීම"
    override val viewOnceSubtitle = "Baileys bridge හරහා View-Once ඡායාරූප, වීඩියෝ සහ හඬ පණිවිඩ ලබාගන්න"
    override val unofficialSocketWarningTitle = "නිල නොවන Socket අවවාදය"
    override val unofficialSocketWarningDesc = "මෙම විශේෂාංගය ඔබගේ Node.js @whiskeysockets/baileys bridge සේවාදායකය වෙත සම්බන්ධ වේ. නිල නොවන WhatsApp Web sockets භාවිතයේදී ගිණුම් සීමා වීමේ අවදානමක් ඇති බැවින් වගකීමෙන් භාවිතා කරන්න."
    override val bridgeUrlLabel = "Bridge URL ලිපිනය"
    override val bridgeTokenLabel = "Bearer Token කේතය"
    override val messageIdOrPayloadLabel = "Message ID හෝ JSON දත්ත"
    override val messageIdOrPayloadHint = "Message ID (උදා: 3EB0...) හෝ JSON අලවන්න"
    override val fetchRecentIdsBtn = "මෑත IDs ගන්න"
    override val extractViewOnceBtn = "ලබාගෙන Vault හි සුරකින්න"
    override val extractingProgress = "Bridge වෙතින් View-Once මාධ්‍ය බාගත වෙමින් පවතී..."
    override val recentBridgeItemsTitle = "මෑත View-Once ලැයිස්තුව"
    override val vaultTitle = "wa_toolkit_vault"
    override val vaultEmptyDesc = "ලබාගත් View-Once ඡායාරූප, වීඩියෝ සහ හඬ පණිවිඩ මෙහි සුරක්ෂිතව ගබඩා වේ."
    override val saveToGalleryBtn = "ගැලරියට සුරකින්න"
    override val playPreviewBtn = "බලන්න"
    override val stopAudioBtn = "නවතන්න"
    override val filterUnread = "නොකියවූ"
    override val filterViewOnce = "View-Once"
    override val unreadBadge = "නොකියවූ"
    override val viewOnceBadge = "VIEW-ONCE"
    override val markReadBtn = "කියවූ ලෙස"
    override val markAllReadBtn = "සියල්ල කියවූ ලෙස"
    override val actionDirectChat = "සෘජු කතා"
    override val actionQuickReply = "ඉක්මන් පිළිතුර"
    override val actionSaveNote = "සටහන සුරකින්න"
    override val actionFetchViewOnce = "View-Once ගන්න"
    override val quickReplyDialogTitle = "ඉක්මන් පිළිතුර"
    override val quickReplyHint = "පිළිතුර ටයිප් කරන්න හෝ ආදර්ශයක් තෝරන්න..."
    override val sendReplyBtn = "පිළිතුර යවන්න"
    override val quickReplySentToast = "WhatsApp දැනුම්දීම හරහා පිළිතුර යවන ලදී!"
    override val quickReplyFallbackToast = "සක්‍රීය පිළිතුරු කවුළුවක් නැත — සෘජු කතා වෙත යොමු වේ."
    override val savedToVaultNoteToast = "සටහන Vault හි සුරැකිනි!"
    override val shareHandoffTitle = "WA Toolkit වෙත බෙදාගන්නා ලදී"
    override val shareHandoffDesc = "බෙදාගත් වීඩියෝව WhatsApp සඳහා සැකසීමට ක්‍රමයක් තෝරන්න:"
    override val chooseHdStatusBtn = "HD Status සකසන්න (9:16)"
    override val chooseSoundStickerBtn = "ශබ්ද ස්ටිකර් සාදන්න (512×512)"
    override val sharedContentLoadedMsg = "Share Sheet වෙතින් මාධ්‍ය ලබාගන්නා ලදී"
    override val bridgeOnlineConnected = "Bridge සක්‍රීයයි • WA සම්බන්ධයි"
    override val bridgeOnlineQrNeeded = "Bridge සක්‍රීයයි • QR ස්කෑන් කරන්න"
    override val bridgeOffline = "Bridge අක්‍රීයයි"
    override val checkBridgeBtn = "තත්ත්වය බලන්න"
    override val vaultNotesTitle = "සුරැකි Vault සටහන්"
    override val addNoteBtn = "සටහනක් එක් කරන්න"
    override val noteTitleHint = "මාතෘකාව හෝ නම"
    override val noteBodyHint = "සුරැකීමට අවශ්‍ය පණිවිඩය හෝ සටහන..."
    override val vaultNotesEmpty = "වැදගත් පණිවිඩ හෝ සටහන් ඔබගේ ආරක්ෂිත Vault හි සුරකින්න."
    override val backupVaultBtn = "Vault JSON උපස්ථය"
    override val backupSuccessToast = "Vault උපස්ථය wa_toolkit_vault හි සුරැකිනි!"
    override val focusModeLabel = "Focus ප්‍රකාරය"
    override val focusModeActiveLabel = "Focus සක්‍රීයයි"
    override val focusModeDesc = "නියමිත මතක් කිරීම් නිහඬ කර නොකියවූ පණිවිඩ පෙන්වන්න"
    override val tabPairingAndVault = "සම්බන්ධතාව සහ Vault"
    override val tabWhatsAppWeb = "WhatsApp Web"
    override val pairingSectionTitle = "Pairing Code මගින් සම්බන්ධ කරන්න"
    override val pairingPhoneLabel = "WhatsApp අංකය (රටේ කේතය සමඟ)"
    override val pairingPhoneHint = "94771234567"
    override val generatePairingCodeBtn = "Pairing Code සාදන්න"
    override val resetBridgeSessionBtn = "සම්බන්ධතාව නැවත අරඹන්න"
    override val pairingCodeReadyLabel = "පිටපත් කිරීමට කේතය ඔබන්න • WhatsApp > Linked Devices > Link with phone number හි ඇතුළත් කරන්න"
    override val bridgeOnlinePairingNeeded = "Bridge සක්‍රීයයි • සම්බන්ධ වීමට සූදානම්"
    override val waWebDesktopToggle = "Desktop ප්‍රකාරය"
    override val waWebReloadBtn = "නැවත පූරණය"
    override val waWebHelperNote = "WA Toolkit තුළම WhatsApp Web භාවිතා කරන්න. web.whatsapp.com නිවැරදිව පූරණය වීමට Desktop ප්‍රකාරය සක්‍රීයව තබන්න."
    override val webModeTitle = "Web Mode සහ සැසිය"
    override val tabWebViewShort = "WebView"
    override val tabPairingShort = "Pairing"
    override val tabVaultShort = "Vault"
    override val toolsDrawerBtn = "මෙවලම්"
    override val privacyShieldBtn = "ආවරණය"
    override val privacyShieldActiveTitle = "රහස්‍යතා ආවරණය සක්‍රීයයි"
    override val privacyShieldActiveDesc = "ඔබ බැහැරව සිටින විට WebView තිරය ආවරණය කර ඇත."
    override val unlockRevealBtn = "තිරය පෙන්වන්න"
    override val drawerTabMessaging = "පණිවිඩ"
    override val drawerTabAutomation = "ස්වයංක්‍රීය"
    override val drawerTabMedia = "මාධ්‍ය"
    override val drawerTabSearchExport = "සෙවුම්/උපස්ථ"
    override val savedSnippetsTitle = "සුරැකි පිළිතුරු කොටස්"
    override val addSnippetBtn = "කොටසක් එක් කරන්න"
    override val batchSenderTitle = "පාලිත සමූහ යවන්නා"
    override val batchRecipientsHint = "පේළියකට එකක්: 94771234567, කසුන්"
    override val batchMessageHint = "ආයුබෝවන් {name}, ..."
    override val startBatchBtn = "ආරක්ෂිතව යැවීම අරඹන්න"
    override val stopBatchBtn = "නවතන්න"
    override val rateLimitGuardTitle = "ආරක්ෂිත වේග සීමාව (Anti-Spam)"
    override val sendDelaySecLabel = "පණිවිඩ අතර ප්‍රමාදය"
    override val dailyCapLabel = "දෛනික උපරිමය"
    override val awayPresetTitle = "Focus / බැහැර පිළිතුර"
    override val awayPresetHint = "බැහැර සිටින විට යවන පිළිතුර..."
    override val followUpTitle = "ඉක්මන් පසු විපරම් මතක් කිරීම"
    override val followUp15m = "මිනි. 15"
    override val followUp1h = "පැය 1"
    override val followUpTomorrow = "හෙට"
    override val vipSendersTitle = "VIP / ප්‍රමුඛ යවන්නන්"
    override val vipSenderHint = "නම හෝ සමූහය..."
    override val vipBadge = "VIP"
    override val voiceSpeedTitle = "හඬ පට වේග පෙරදසුන"
    override val mediaFilterAll = "සියල්ල"
    override val mediaFilterPhotos = "ඡායාරූප"
    override val mediaFilterVideos = "වීඩියෝ"
    override val mediaFilterDocs = "ලේඛන"
    override val mediaFilterAudio = "ශ්‍රව්‍ය"
    override val editedBadge = "සංස්කරිත"
    override val previousTextLabel = "පෙර පෙළ"
    override val linksExtractorTitle = "සබැඳි සහ වසම් (Links)"
    override val noLinksFound = "සටහන් වල තවම සබැඳි (URLs) හමු නොවීය."
    override val exportTxtBtn = "Reader TXT සුරකින්න"
    override val sessionHealthTitle = "සැසි සෞඛ්‍යය සහ නිරීක්ෂණය"
    override val themeStudioTitle = "කාටූන් තේමා මැදිරිය"
    override val themeStudioSubtitle = "කාටූන් තේමා මාරු කරන්න හෝ ඔබේම විලාසිතාව සාදන්න"
    override val tabThemeStudio = "තේමා"
    override val livePreviewLabel = "සජීවී පෙරදසුන"
    override val themePresetsLabel = "තේමා පෙරසැකසුම්"
    override val presetJungleCartoon = "වනාන්තර කාටූන්"
    override val presetClassicComic = "කොමික් පොප්"
    override val presetPastelBubbly = "පැස්ටල් බුබුළු"
    override val presetRetro90s = "රෙට්‍රෝ 90 දශකය"
    override val presetCustomBuilder = "අභිරුචි තේමාව"
    override val customBuilderTitle = "අභිරුචි තේමා සාදන්නා"
    override val bgColorSwatchesLabel = "පසුබිම් වර්ණය"
    override val btnColorSwatchesLabel = "3D බොත්තම් වර්ණය"
    override val outlineThicknessLabel = "තීන්ත දාර ඝනකම"
    override val patternStyleLabel = "පසුබිම් රටාව"
    override val patternHalftoneDots = "තිත් රටාව"
    override val patternDiagonalStripes = "ඉරි රටාව"
    override val patternStars = "තරු රටාව"
    override val patternClean = "පිරිසිදු"
    override val navWebHub = "වෙබ් හබ්"
    override val navOverview = "සාරාංශය"
    override val smartErrorTitle = "Bridge දෝෂ විශ්ලේෂකය"
    override val retryAction = "නැවත උත්සාහ"
    override val dismissAction = "ඉවත්"
    override val pairQuickBtn = "Pairing කේතය"
    override val drawerTabBotStudio = "Bot මැදිරිය"
    override val botMasterToggleLabel = "Bot විශේෂාංග 20 සක්‍රීය කරන්න"
    override val botPrefixLabel = "විධාන උපසර්ගය (Prefix)"
    override val botWelcomeGroupLabel = "සමූහ පිළිගැනීමේ / සමුගැනීමේ Bot"
    override val botAntiLinkGuardLabel = "සබැඳි සහ අහිතකර වචන ආරක්ෂාව"
    override val botTimeGreetingLabel = "වේලාව අනුව සුබ පැතුම්"
    override val botAutoVaultHookLabel = "View-Once ස්වයං-සුරැකුම"
    override val botSyncToBridgeBtn = "Bot සැකසුම් Bridge වෙත යවන්න"
    override val floatingCallVideoTitle = "ඇමතුම් තුළ පාවෙන වීඩියෝ ධාවකය"
    override val floatingCallVideoPick = "වීඩියෝවක් තෝරන්න"
    override val floatingCallVideoLimitation = "Android සටහන: තෙවන පාර්ශවීය WhatsApp ඇමතුම් මයික්‍රෆෝන හෝ Virtual Camera වෙත යෙදුම් ශ්‍රව්‍ය/වීඩියෝ සෘජුවම ඇතුළත් කිරීම Android මගින් සීමා කරයි."
    override val openSoundStickerAction = "ශබ්ද ස්ටිකර්"
    override val openHdPrepAction = "HD ස්ටේටස්"
    override val openThemeStudioAction = "තේමා"
    override val bridgeDbStatusLabel = "දත්ත ගබඩාව"
    override val bridgeUptimeLabel = "ක්‍රියාකාරී කාලය"
    override val botAfkToggleLabel = "AFK / අධ්‍යයන ස්වයං-පිළිතුර"
    override val botAfkMessageHint = "AFK ස්වයං-පිළිතුරු පණිවිඩය..."
    override val botWelcomeMsgHint = "සමූහ පිළිගැනීමේ පණිවිඩය..."
    override val botGoodbyeMsgHint = "සමූහ සමුගැනීමේ පණිවිඩය..."
    override val botForbiddenWordsHint = "තහනම් වචන (කොමාවෙන් වෙන් කරන්න)..."
    override val botLiveLogsTitle = "සජීවී Bridge Bot ක්‍රියාකාරකම්"
    override val botNoLogsYet = "තවම Bot ක්‍රියාකාරකම් සටහන් වී නැත. නැවත පූරණය කරන්න."
}

val LocalStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }

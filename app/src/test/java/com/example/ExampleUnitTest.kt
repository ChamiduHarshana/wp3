package com.example

import com.example.data.local.CapturedMessageEntity
import com.example.data.local.VaultNoteEntity
import com.example.security.SecurityHelper
import com.example.ui.theme.CartoonThemePresets
import com.example.ui.theme.ClassicComicPopTheme
import com.example.ui.theme.ComicPatternType
import com.example.ui.theme.ComicPresetId
import com.example.ui.theme.JungleCartoonTheme
import com.example.ui.theme.PastelBubblyTheme
import com.example.ui.theme.Retro90sTheme
import com.example.util.AnimatedWebpEncoder
import com.example.util.HdStatusPreparerEngine
import com.example.util.PermissionAndIntentHelper
import com.example.util.TextToolsEngine
import com.example.util.ViewOnceVaultEngine
import com.example.util.WebModeHelpers
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.SinhalaStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun stylishTextGenerator_producesVariants() {
        val variants = TextToolsEngine.generateStylishVariants("Hello")
        assertTrue(variants.size >= 8)
        assertTrue(variants.all { it.transformed.isNotEmpty() })
    }

    @Test
    fun textRepeater_repeatsWithSeparator() {
        val repeated = TextToolsEngine.repeatText("Hi", 3, newLine = true)
        assertEquals("Hi\nHi\nHi", repeated)
    }

    @Test
    fun blankMessage_generatesExactLength() {
        val blank = TextToolsEngine.generateBlankMessage(12)
        assertEquals(12, blank.length)
    }

    @Test
    fun pinHash_verifiesWithSameSaltAndRejectsWrongPin() {
        val salt = SecurityHelper.generateSalt()
        val hash1 = SecurityHelper.hashPin("1234", salt)
        val hash2 = SecurityHelper.hashPin("1234", salt)
        val wrongHash = SecurityHelper.hashPin("9999", salt)
        assertEquals(hash1, hash2)
        assertNotEquals(hash1, wrongHash)
    }

    @Test
    fun hdBitrateFormatter_formatsMbpsCleanly() {
        assertEquals("8.5 Mbps", HdStatusPreparerEngine.formatBitrateMbps(8_500_000L))
        assertEquals("HD", HdStatusPreparerEngine.formatBitrateMbps(0L))
    }

    @Test
    fun animatedWebpRiffAssembler_writesValidHeaderAndChunks() {
        val fakeVp8 = "VP8 ".toByteArray(Charsets.US_ASCII) + byteArrayOf(4, 0, 0, 0, 1, 2, 3, 4)
        val anmf = AnimatedWebpEncoder.buildAnmfChunk(512, 512, 100, listOf(fakeVp8))
        val riff = AnimatedWebpEncoder.assembleAnimatedWebpRiff(512, 512, listOf(anmf))
        assertEquals("RIFF", String(riff, 0, 4, Charsets.US_ASCII))
        assertEquals("WEBP", String(riff, 8, 4, Charsets.US_ASCII))
        assertEquals("VP8X", String(riff, 12, 4, Charsets.US_ASCII))
        assertEquals("ANIM", String(riff, 30, 4, Charsets.US_ASCII))
        assertEquals("ANMF", String(riff, 44, 4, Charsets.US_ASCII))
    }

    @Test
    fun viewOnceMimeExtension_mapsAudioVideoImageCorrectly() {
        assertEquals("ogg", ViewOnceVaultEngine.extensionForMime("audio", "audio/ogg; codecs=opus"))
        assertEquals("mp4", ViewOnceVaultEngine.extensionForMime("video", "video/mp4"))
        assertEquals("png", ViewOnceVaultEngine.extensionForMime("image", "image/png"))
        assertEquals("jpg", ViewOnceVaultEngine.extensionForMime("image", "image/jpeg"))
    }

    @Test
    fun sharedTextParser_extractsWaLinkAndInlinePhone() {
        val (waDigits, waMsg) = PermissionAndIntentHelper.parseSharedTextForDirectChat(
            "https://wa.me/94771234567?text=Hello%20Toolkit"
        )
        assertEquals("94771234567", waDigits)
        assertEquals("Hello Toolkit", waMsg)

        val (inlineDigits, inlineMsg) = PermissionAndIntentHelper.parseSharedTextForDirectChat(
            "+94 77 555 8899 - Please send quote"
        )
        assertEquals("94775558899", inlineDigits)
        assertEquals("Please send quote", inlineMsg)
    }

    @Test
    fun pairingPhoneSanitizer_stripsNonDigits() {
        assertEquals("94771234567", ViewOnceVaultEngine.sanitizePhoneForPairing("+94 77-123 4567"))
    }

    @Test
    fun webModeLinkExtractor_extractsUniqueUrlsAndDomains() {
        val msgs = listOf(
            CapturedMessageEntity(
                sender = "Kasun",
                messageText = "Check https://example.com/shop?id=1 and https://watoolkit.dev/docs.",
                packageName = "com.whatsapp",
                notificationKey = "k1"
            ),
            CapturedMessageEntity(
                sender = "Nimal",
                messageText = "Duplicate https://example.com/shop?id=1",
                packageName = "com.whatsapp",
                notificationKey = "k2"
            )
        )
        val links = WebModeHelpers.extractLinksFromMessages(msgs, emptyList<VaultNoteEntity>())
        assertEquals(2, links.size)
        assertTrue(links.any { it.domain == "example.com" && it.url == "https://example.com/shop?id=1" })
        assertTrue(links.any { it.domain == "watoolkit.dev" && it.url == "https://watoolkit.dev/docs" })
    }

    @Test
    fun webModeBatchParser_parsesRecipientsAndFormatsGreeting() {
        val parsed = WebModeHelpers.parseBatchRecipients("94771234567, Kasun\n+94 71 555 1234\ninvalid")
        assertEquals(2, parsed.size)
        assertEquals("94771234567" to "Kasun", parsed[0])
        assertEquals("Hi Kasun, your order is ready!", WebModeHelpers.formatPersonalizedMessage("Hi {name}, your order is ready!", parsed[0].second))
        assertEquals("Hi there, update!", WebModeHelpers.formatPersonalizedMessage("Hi {name}, update!", parsed[1].second))
    }

    @Test
    fun webModeTxtExport_includesEditedDeletedVipHistory() {
        val msgs = listOf(
            CapturedMessageEntity(
                sender = "Amaya",
                messageText = "Updated meeting at 4 PM",
                packageName = "com.whatsapp",
                notificationKey = "k3",
                isDeleted = true,
                isEdited = true,
                previousTexts = "Meeting at 3 PM",
                isVip = true
            )
        )
        val txt = WebModeHelpers.buildReadableChatExportTxt(msgs, emptyList())
        assertTrue(txt.contains("[DELETED, EDITED, VIP]"))
        assertTrue(txt.contains("Updated meeting at 4 PM"))
        assertTrue(txt.contains("Previous: Meeting at 3 PM"))
    }

    @Test
    fun cartoonThemePresets_resolveBuiltInAndCustomThemes() {
        assertEquals(
            JungleCartoonTheme,
            CartoonThemePresets.resolveTheme(ComicPresetId.JUNGLE_CARTOON, 0L, 0L, 3f, ComicPatternType.HALFTONE_DOTS)
        )
        assertEquals(
            ClassicComicPopTheme,
            CartoonThemePresets.resolveTheme(ComicPresetId.CLASSIC_COMIC_POP, 0L, 0L, 3f, ComicPatternType.HALFTONE_DOTS)
        )
        assertEquals(
            PastelBubblyTheme,
            CartoonThemePresets.resolveTheme(ComicPresetId.PASTEL_BUBBLY, 0L, 0L, 3f, ComicPatternType.HALFTONE_DOTS)
        )
        assertEquals(
            Retro90sTheme,
            CartoonThemePresets.resolveTheme(ComicPresetId.RETRO_90S, 0L, 0L, 3f, ComicPatternType.HALFTONE_DOTS)
        )
    }

    @Test
    fun cartoonThemePresets_customBuilderClampsOutlineAndDetectsContrast() {
        val darkCustom = CartoonThemePresets.buildCustomTheme(
            bgColorArgb = 0xFF0A2218,
            buttonColorArgb = 0xFF68F86A,
            outlineThicknessDp = 9.0f,
            patternType = ComicPatternType.STARS
        )
        assertEquals(4.5f, darkCustom.outlineThicknessDp)
        assertTrue(darkCustom.isDark)
        assertEquals(ComicPatternType.STARS, darkCustom.patternType)

        val lightCustom = CartoonThemePresets.buildCustomTheme(
            bgColorArgb = 0xFFFFF39C,
            buttonColorArgb = 0xFF00D4FF,
            outlineThicknessDp = 0.2f,
            patternType = ComicPatternType.DIAGONAL_STRIPES
        )
        assertEquals(1.5f, lightCustom.outlineThicknessDp)
        assertTrue(!lightCustom.isDark)
        assertEquals(ComicPatternType.DIAGONAL_STRIPES, lightCustom.patternType)
    }

    @Test
    fun appStrings_initializeCleanlyForEnglishAndSinhala() {
        assertEquals("WA Toolkit", EnglishStrings.appName)
        assertEquals("Web Hub", EnglishStrings.navWebHub)
        assertEquals("WA Toolkit", SinhalaStrings.appName)
        assertTrue(SinhalaStrings.navWebHub.isNotBlank())
    }
}

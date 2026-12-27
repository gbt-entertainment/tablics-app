package com.example

import com.example.data.classroom.ClassSubTab
import com.example.data.classroom.IdeaStatus
import com.example.data.streak.StreakTier
import com.example.ui.components.MascotPhraseBank
import com.example.ui.localization.AppL10nCatalogs
import com.example.ui.localization.AppL10nClass
import com.example.ui.localization.AppL10nCore
import com.example.ui.localization.AppL10nDialogs
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.MascotPhraseBankLocalized
import com.example.ui.localization.Strings
import com.example.ui.theme.ExpressivePalette
import com.example.ui.theme.LessonThemeHelper
import com.example.ui.theme.SkinRarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class LocalizationTest {

    @Test
    fun appLanguage_containsOnlyEnglishAzerbaijaniAndRussian() {
        assertEquals(
            listOf(AppLanguage.EN, AppLanguage.AZ, AppLanguage.RU),
            AppLanguage.entries
        )
    }

    @Test
    fun fromCode_resolvesDirectAndLegacyCodes() {
        val originalLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            assertEquals(AppLanguage.EN, AppLanguage.fromCode("en"))
            assertEquals(AppLanguage.EN, AppLanguage.fromCode("en-US"))
            assertEquals(AppLanguage.AZ, AppLanguage.fromCode("az"))
            assertEquals(AppLanguage.AZ, AppLanguage.fromCode("az-Latn-AZ"))
            assertEquals(AppLanguage.RU, AppLanguage.fromCode("ru"))
            assertEquals(AppLanguage.RU, AppLanguage.fromCode("ru-RU"))
            assertEquals(AppLanguage.EN, AppLanguage.fromCode("tr"))
            assertEquals(AppLanguage.EN, AppLanguage.fromCode("es"))
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun coreStringsAndServices_areLocalizedForAllThreeLanguages() {
        val enTab = Strings.tabToday(AppLanguage.EN)
        val azTab = Strings.tabToday(AppLanguage.AZ)
        val ruTab = Strings.tabToday(AppLanguage.RU)

        assertEquals("Today", enTab)
        assertEquals("Bu gün", azTab)
        assertEquals("Сегодня", ruTab)

        for (lang in AppLanguage.entries) {
            assertTrue(AppL10nCore.markAttendance(lang).isNotBlank())
            assertTrue(AppL10nServices.lessonChannelName(lang).isNotBlank())
            assertTrue(AppL10nServices.widgetAllDoneStatus(lang).isNotBlank())
            assertTrue(AppL10nServices.liveTestSubject(lang).isNotBlank())
            assertTrue(AppL10nCatalogs.streakTier(StreakTier.GOLD, lang).isNotBlank())
            assertTrue(AppL10nCatalogs.paletteTitle(ExpressivePalette.INDIGO, lang).isNotBlank())
            assertTrue(AppL10nCatalogs.skinRarity(SkinRarity.LEGENDARY, lang).isNotBlank())
        }

        assertNotEquals(
            AppL10nDialogs.localizeLessonType("Урок", AppLanguage.EN),
            AppL10nDialogs.localizeLessonType("Урок", AppLanguage.AZ)
        )
        assertNotEquals(
            AppL10nDialogs.localizeLessonType("Урок", AppLanguage.AZ),
            AppL10nDialogs.localizeLessonType("Урок", AppLanguage.RU)
        )
    }

    @Test
    fun mascotPhrases_areNonEmptyAcrossAllLanguages() {
        assertEquals(100, MascotPhraseBank.russianPhrases.size)
        assertTrue(MascotPhraseBankLocalized.phrasesFor(AppLanguage.EN).isNotEmpty())
        assertTrue(MascotPhraseBankLocalized.phrasesFor(AppLanguage.AZ).isNotEmpty())

        for (lang in AppLanguage.entries) {
            val event = MascotPhraseBank.pickRandomPhrase(language = lang)
            assertTrue(event.text.isNotBlank())
        }
    }

    @Test
    fun lessonThemeHelper_guessesThemesAcrossAllThreeLanguages() {
        assertEquals("math", LessonThemeHelper.guessThemeForSubject("Mathematics").second)
        assertEquals("math", LessonThemeHelper.guessThemeForSubject("Riyaziyyat").second)
        assertEquals("math", LessonThemeHelper.guessThemeForSubject("Математика").second)
        assertEquals("physics", LessonThemeHelper.guessThemeForSubject("Fizika").second)
        assertEquals("history", LessonThemeHelper.guessThemeForSubject("Tarix").second)
        assertEquals("computer", LessonThemeHelper.guessThemeForSubject("İnformatika").second)
    }

    @Test
    fun classroomStrings_andModels_areLocalizedForAllThreeLanguages() {
        assertEquals(IdeaStatus.IN_PROGRESS, IdeaStatus.fromCode("IN_PROGRESS"))
        assertEquals(IdeaStatus.PROPOSED, IdeaStatus.fromCode("UNKNOWN"))

        for (lang in AppLanguage.entries) {
            assertTrue(AppL10nClass.tabMyClass(lang).isNotBlank())
            assertTrue(AppL10nClass.authGateTitle(lang).isNotBlank())
            assertTrue(AppL10nClass.authGateBtn(lang).isNotBlank())
            assertTrue(AppL10nClass.passportBadgeLabel("7K2M9P1Q", "Ali", lang).contains("7K2M9P1Q"))
            assertTrue(AppL10nClass.waitingForGroupNotice(lang).isNotBlank())
            ClassSubTab.entries.forEach { tab ->
                assertTrue(AppL10nClass.subTabTitle(tab, lang).isNotBlank())
            }
            IdeaStatus.entries.forEach { st ->
                assertTrue(AppL10nClass.ideaStatusLabel(st, lang).isNotBlank())
            }
        }
        assertEquals("Мой класс", AppL10nClass.tabMyClass(AppLanguage.RU))
        assertEquals("My Class", AppL10nClass.tabMyClass(AppLanguage.EN))
        assertEquals("Sinifim", AppL10nClass.tabMyClass(AppLanguage.AZ))
    }
}

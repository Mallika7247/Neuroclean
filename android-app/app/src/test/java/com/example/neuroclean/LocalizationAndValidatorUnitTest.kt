package com.example.neuroclean

import com.example.neuroclean.ai.validator.MedicalScanValidator
import com.example.neuroclean.i18n.AppLanguage
import com.example.neuroclean.i18n.AppThemeMode
import com.example.neuroclean.i18n.stringsForLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationAndValidatorUnitTest {

    @Test
    fun allLanguagesHaveNonBlankCoreLabels() {
        for (lang in AppLanguage.entries) {
            val s = stringsForLanguage(lang)
            assertTrue(s.navHome.isNotBlank())
            assertTrue(s.navSettings.isNotBlank())
            assertTrue(s.navNotifications.isNotBlank())
            assertTrue(s.denoisedScan.isNotBlank())
            assertTrue(s.originalScan.isNotBlank())
            assertEquals("please upload valid image", s.invalidImageMessage)
        }
    }

    @Test
    fun rejectionMessageMatchesClinicalRequirement() {
        assertEquals("please upload valid image", MedicalScanValidator.REJECTION_MESSAGE)
    }

    @Test
    fun themeAndLanguageParsersHandleAllSupportedValues() {
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromCode("light"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromCode("dark"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromCode("system"))

        assertEquals(AppLanguage.EN, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.TE, AppLanguage.fromCode("te"))
        assertEquals(AppLanguage.HI, AppLanguage.fromCode("hi"))
    }
}

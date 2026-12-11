package com.belajar.spoint.data

import com.belajar.spoint.model.AppLanguage
import org.junit.Assert.assertTrue
import org.junit.Test

class StadiaLocalizationTest {

    @Test
    fun funFact_generatesLocalizedTextForIndonesianAndEnglish() {
        val idFact = FunFactProvider.generate(13272.0, AppLanguage.INDONESIAN)
        val enFact = FunFactProvider.generate(13272.0, AppLanguage.ENGLISH)

        assertTrue(idFact.text.contains("Everest"))
        assertTrue(enFact.text.contains("Everest"))
        assertTrue(idFact.text != enFact.text)
    }

    @Test
    fun rollingTagline_returnsNonEmptyLocalizedStrings() {
        val idTag0 = AppStringsProvider.pickTagline(AppLanguage.INDONESIAN, 0)
        val idTag1 = AppStringsProvider.pickTagline(AppLanguage.INDONESIAN, 1)
        val enTag0 = AppStringsProvider.pickTagline(AppLanguage.ENGLISH, 0)

        assertTrue(idTag0.contains("Stadia"))
        assertTrue(idTag1.contains("Stadia"))
        assertTrue(idTag0 != idTag1)
        assertTrue(enTag0.contains("Stadia"))
    }
}

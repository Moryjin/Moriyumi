package com.moryjin.moriyumi

import com.moryjin.moriyumi.core.model.MoriyumiReleaseInfo
import com.moryjin.moriyumi.core.model.MoriyumiThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaelithBrandContractTest {

    @Test
    fun brandConstantsMatchVaelith100RenIdentity() {
        assertEquals("VÆLITH", MoriyumiReleaseInfo.BRAND_NAME)
        assertEquals("Vaelith", MoriyumiReleaseInfo.BRAND_ASCII)
        assertEquals("Beyond the Ordinary.", MoriyumiReleaseInfo.TAGLINE_EN)
        assertEquals("Moriyumi", MoriyumiReleaseInfo.LEGACY_NAME)
        assertEquals("1.0.0", MoriyumiReleaseInfo.VERSION_NAME)
        assertEquals("رين", MoriyumiReleaseInfo.CODENAME_AR)
        assertTrue(
            "versionCode must strictly exceed legacy 70001 for in-place upgrades",
            MoriyumiReleaseInfo.VERSION_CODE > 70001,
        )
    }

    @Test
    fun legacyThemeModeEnumNamesRemainStableForUpgrades() {
        val names = MoriyumiThemeMode.entries.map { it.name }.toSet()
        assertTrue("MORI_GLASS" in names)
        assertTrue("DARK" in names)
        assertTrue("OBSIDIAN_VIOLET" in names)
        assertTrue("LIGHT" in names)
        assertTrue("AMOLED" in names)
    }
}

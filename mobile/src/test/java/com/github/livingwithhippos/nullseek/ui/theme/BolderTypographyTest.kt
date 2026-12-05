package com.github.livingwithhippos.nullseek.ui.theme

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Test

class BolderTypographyTest {
    @Test
    fun weightGoesUpByThreeHundred() {
        assertEquals(FontWeight.Bold, FontWeight.Normal.bolder())
        assertEquals(FontWeight.SemiBold, FontWeight.W300.bolder())
    }

    @Test
    fun missingWeightCountsAsNormal() {
        assertEquals(FontWeight.Bold, (null as FontWeight?).bolder())
    }

    @Test
    fun weightIsCappedAtBlack() {
        assertEquals(FontWeight.Black, FontWeight.Bold.bolder())
        assertEquals(FontWeight.Black, FontWeight.Black.bolder())
    }

    @Test
    fun everyTypographyStyleGetsHeavier() {
        val bolder = Typography.bolder()
        assertEquals(FontWeight.Bold, bolder.bodyMedium.fontWeight)
        assertEquals(FontWeight.Bold, bolder.bodyLarge.fontWeight)
        assertEquals(FontWeight.ExtraBold, bolder.titleMedium.fontWeight)
    }
}

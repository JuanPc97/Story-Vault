package com.shadow.storyvault.ui.tools.guide

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LaboratoryMosaicTest {

    @Test
    fun phoneWidthUsesTwoColumns() {
        assertEquals(1, laboratoryMosaicColumns(240.dp))
        assertEquals(2, laboratoryMosaicColumns(280.dp))
        assertEquals(2, laboratoryMosaicColumns(328.dp))
        assertEquals(2, laboratoryMosaicColumns(360.dp))
    }

    @Test
    fun widerScreensAddColumns() {
        assertTrue(laboratoryMosaicColumns(500.dp) >= 3)
        assertTrue(laboratoryMosaicColumns(680.dp) >= 4)
    }
}

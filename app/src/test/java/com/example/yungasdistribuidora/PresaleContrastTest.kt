package com.example.yungasdistribuidora

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.yungasdistribuidora.ui.theme.PresaleColors as P
import org.junit.Assert.assertTrue
import org.junit.Test

class PresaleContrastTest {
    private fun contrast(a: Color, b: Color): Float {
        val x = a.luminance()
        val y = b.luminance()
        return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
    }

    @Test fun textAndActionsMeetMinimumContrast() {
        for (background in listOf(P.Background, P.Header, P.Card, P.Dialog)) {
            for (foreground in listOf(P.Text, P.SecondaryText, P.Action, P.Success, P.Warning, P.Error)) {
                assertTrue("Contrast $foreground on $background", contrast(foreground, background) >= 4.5f)
            }
            assertTrue(contrast(P.Outline, background) >= 3f)
        }
        for (button in listOf(P.Action, P.Success, P.Warning, P.Error)) {
            assertTrue(contrast(P.OnAction, button) >= 4.5f)
        }
        assertTrue(contrast(P.Success, P.SuccessContainer) >= 4.5f)
        assertTrue(contrast(P.Warning, P.WarningContainer) >= 4.5f)
        assertTrue(contrast(P.Error, P.ErrorContainer) >= 4.5f)
    }
}

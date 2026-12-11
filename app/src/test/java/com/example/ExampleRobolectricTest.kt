package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.designsystem.IdeThemeMode
import com.example.core.designsystem.PyStudioTheme
import com.example.core.navigation.LiquidGlassBottomNavBar
import com.example.core.navigation.PrimaryDestination
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name resource matches PyStudio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("PyStudio", context.getString(R.string.app_name))
    }

    @Test
    fun `liquid glass bottom navigation renders all destinations and handles selection`() {
        var selected = PrimaryDestination.HOME
        composeTestRule.setContent {
            PyStudioTheme(themeMode = IdeThemeMode.LIQUID_GLASS_DARK) {
                LiquidGlassBottomNavBar(
                    selectedDestination = selected,
                    hapticEnabled = false,
                    onSelect = { selected = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("liquid_glass_bottom_nav").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_editor").performClick()
        composeTestRule.waitForIdle()
        assertEquals(PrimaryDestination.EDITOR, selected)
    }
}

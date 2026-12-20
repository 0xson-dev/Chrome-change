package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PrivacyProfileType
import com.example.privacy.PrivacyConfigSerializer
import com.example.privacy.PrivacyRandomizerEngine
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `verify app name and bilingual startup dialog strings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Stealth Browser", context.getString(R.string.app_name))
        assertEquals("Bạn có muốn Randomizer?", context.getString(R.string.startup_dialog_title))
        assertEquals("YES — RANDOMIZE", context.getString(R.string.startup_dialog_yes))
        assertEquals("NO — CONTINUE", context.getString(R.string.startup_dialog_no))

        val viConfig = Configuration(context.resources.configuration)
        viConfig.setLocale(Locale.forLanguageTag("vi"))
        val viContext = context.createConfigurationContext(viConfig)
        assertEquals("Bạn có muốn Randomizer?", viContext.getString(R.string.startup_dialog_title))
        assertEquals("Cài đặt", viContext.getString(R.string.settings_title))
    }

    @Test
    fun `privacy config JSON serialization round trip`() {
        val original = PrivacyRandomizerEngine.generateConfig(PrivacyProfileType.BALANCED, Random(99))
        val json = PrivacyConfigSerializer.toJson(original)
        val restored = PrivacyConfigSerializer.fromJson(json)
        assertEquals(original, restored)
    }

    @Test
    fun `startup popup appears on launch and YES RANDOMIZE creates active session`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("startup_randomizer_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("startup_yes_randomize_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("startup_no_continue_button").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("startup_yes_randomize_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("startup_randomizer_dialog").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_randomizer_button").assertIsDisplayed()
    }

    @Test
    fun `startup popup NO CONTINUE dismisses cleanly to browser shell`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("startup_no_continue_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("startup_randomizer_dialog").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_tabs_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tabs_new_tab_fab").assertIsDisplayed()
    }
}

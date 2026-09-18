package com.example

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.example.data.model.PatternInsightEntity
import com.example.ui.components.InsightCard
import com.example.ui.components.LumaBackground
import com.example.ui.theme.LumaTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun greeting_screenshot() {
    composeTestRule.setContent {
      LumaTheme {
        LumaBackground {
          InsightCard(
            insight = PatternInsightEntity(
              id = 1,
              title = "Food spending rises on meeting-heavy days",
              observation = "Over 7 meeting-heavy days, dining expenses averaged ₹612 compared with ₹348 on quiet days.",
              pattern = "Food delivery frequency correlates with congested calendar blocks.",
              interpretation = "Context switching and fatigue steer lunch decisions toward delivery.",
              optionalAction = "Protect a 45-minute lunch buffer on Tuesdays.",
              domain = "CrossDomain",
              evidenceSummary = "7 meeting days · 5 food orders"
            ),
            onExploreEvidence = {},
            onDismiss = {},
            onSave = {},
            onCorrect = {},
            modifier = Modifier.padding(16.dp)
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}

package com.huly.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.huly.domain.DesignStyle
import org.junit.Rule
import org.junit.Test

class ThemeSwitchTest {
    @get:Rule val rule = createComposeRule()

    @Test fun switchingStyleKeepsScreenState() {
        var style by mutableStateOf(DesignStyle.CLAY)
        rule.setContent {
            HulyTheme(style, dark = false) {
                var count by rememberSaveable { mutableStateOf(0) }
                HulyButton("Hitung $count", { count++ })
            }
        }
        rule.onNodeWithText("Hitung 0").performClick()
        style = DesignStyle.NEU
        rule.onNodeWithText("Hitung 1").assertIsDisplayed()
    }
}

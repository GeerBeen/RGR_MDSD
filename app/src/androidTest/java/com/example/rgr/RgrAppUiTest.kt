package com.example.rgr

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class RgrAppUiTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun dashboardDisplaysPowerGaugeAndParameters() {
        composeTestRule.onNodeWithText("Поточна активна потужність").assertIsDisplayed()
        composeTestRule.onNodeWithText("Напруга (U)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Струм (I)").assertIsDisplayed()
    }

    @Test
    fun bottomNavigationSwitchesBetweenAllFourTabs() {
        composeTestRule.onNodeWithText("Об'єкти").performClick()
        composeTestRule.onNodeWithText("Об'єкти електроустановки").assertIsDisplayed()

        composeTestRule.onNodeWithText("Аналітика").performClick()
        composeTestRule.onNodeWithText("Аналітика та калькулятор").assertIsDisplayed()

        composeTestRule.onNodeWithText("Журнал").performClick()
        composeTestRule.onNodeWithText("Журнал тривог та налаштування").assertIsDisplayed()

        composeTestRule.onNodeWithText("Моніторинг").performClick()
        composeTestRule.onNodeWithText("Поточна активна потужність").assertIsDisplayed()
    }
}

package com.example.premierleagueapp

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test

/**
 * Sprawdza szkielet aplikacji: cztery zakładki, przełączanie między nimi i linki ze Startu.
 * Uruchamia prawdziwą [MainActivity], bo od etapu 3 ekrany pobierają ViewModele z Hilt.
 */
@OptIn(ExperimentalTestApi::class)
class NavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun tab(label: String) = composeRule.onNode(hasText(label) and isSelectable())

    /** Fake'i startują puste i wypełniają się po symulowanym pobieraniu (800 ms). */
    private fun waitForText(text: String) =
        composeRule.waitUntilAtLeastOneExists(hasText(text), timeoutMillis = 5_000)

    @Test
    fun startTabIsSelectedOnLaunch() {
        tab("Start").assertIsSelected()
        waitForText("OSTATNIE WYNIKI")
        composeRule.onNodeWithText("Kolejka 8 • sezon 2026/27").assertIsDisplayed()
        composeRule.onNodeWithText("NAJBLIŻSZE MECZE").assertIsDisplayed()
    }

    @Test
    fun startLinksSwitchTabs() {
        waitForText("OSTATNIE WYNIKI")
        composeRule.onAllNodesWithText("Zobacz wszystkie").onFirst().performClick()
        tab("Mecze").assertIsSelected()
        waitForText("Kolejka 8")

        tab("Start").performClick()
        waitForText("OSTATNIE WYNIKI")
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Pełna tabela"))
        composeRule.onNodeWithText("Pełna tabela").performClick()
        tab("Tabela").assertIsSelected()
        waitForText("Ogółem")
    }

    @Test
    fun allFourTabsAreVisible() {
        listOf("Start", "Tabela", "Mecze", "Kibic").forEach { tab(it).assertIsDisplayed() }
    }

    @Test
    fun clickingTabShowsItsScreen() {
        tab("Tabela").performClick()
        tab("Tabela").assertIsSelected()
        waitForText("Ogółem")
        composeRule.onNodeWithText("Arsenal").assertIsDisplayed()

        tab("Mecze").performClick()
        tab("Mecze").assertIsSelected()
        waitForText("Kolejka 8")
        composeRule.onNodeWithText("SOBOTA, 3 PAŹDZIERNIKA").assertIsDisplayed()

        tab("Kibic").performClick()
        tab("Kibic").assertIsSelected()
        composeRule.onNodeWithText("Dziennik kibica").assertIsDisplayed()

        tab("Start").performClick()
        tab("Start").assertIsSelected()
        waitForText("OSTATNIE WYNIKI")
    }
}

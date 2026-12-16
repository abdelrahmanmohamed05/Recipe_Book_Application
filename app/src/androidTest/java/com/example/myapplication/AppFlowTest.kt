package com.example.myapplication

import android.content.Context
import android.view.View
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.RecipeRepository
import com.example.myapplication.data.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.Matcher
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppFlowTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun setUp() {
        AppDatabase.getInstance(context).clearAllTables()
        runBlocking {
            RecipeRepository(AppDatabase.getInstance(context)).seedIfEmpty()
            SettingsRepository(context).setDarkMode(false)
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForView(title("Koshari"))
    }

    @After
    fun tearDown() {
        scenario.close()
        runBlocking { SettingsRepository(context).setDarkMode(false) }
    }

    private fun title(text: String): Matcher<View> =
        allOf(withId(R.id.tvRecipeTitle), withText(text))

    private fun waitForView(matcher: Matcher<View>, timeoutMs: Long = 15_000L) {
        val deadline = System.currentTimeMillis() + timeoutMs
        var lastError: Throwable? = null
        while (System.currentTimeMillis() < deadline) {
            try {
                onView(matcher).check(matches(isDisplayed()))
                return
            } catch (e: Throwable) {
                lastError = e
                Thread.sleep(200)
            }
        }
        throw AssertionError("Timed out after ${timeoutMs}ms waiting for view: $matcher", lastError)
    }

    private fun waitUntilGone(matcher: Matcher<View>, timeoutMs: Long = 15_000L) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val stillVisible = try {
                onView(matcher).check(matches(isDisplayed()))
                true
            } catch (e: Throwable) {
                false
            }
            if (!stillVisible) return
            Thread.sleep(200)
        }
        throw AssertionError("Timed out after ${timeoutMs}ms waiting for view to disappear: $matcher")
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun search(text: String) {
        onView(withId(R.id.etSearchQuery)).perform(replaceText(text), ViewActions.closeSoftKeyboard())
    }

    private fun typeInto(label: String, text: String) {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(label))
        composeRule.onNodeWithText(label).performTextInput(text)
    }

    private fun openDetailOf(name: String) {
        search(name)
        waitForView(title(name))
        onView(title(name)).perform(click())
        waitForText("Ingredients")
    }

    @Test
    fun addRecipe_showsUpOnHome() {
        onView(withId(R.id.fabAddRecipe)).perform(click())
        waitForText("Add Recipe")

        typeInto("Title", "Lentil Soup")
        typeInto("Category", "Soup")
        typeInto("Prep time (min)", "30")
        typeInto("Servings", "4")
        typeInto("Name", "Lentils")
        typeInto("Qty", "1 cup")
        typeInto("Step 1", "Boil the lentils")

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Save"))
        composeRule.onNodeWithText("Save").performClick()

        waitForView(withId(R.id.fabAddRecipe))
        search("Lentil Soup")
        waitForView(title("Lentil Soup"))
    }

    @Test
    fun addRecipe_withoutTitle_showsError() {
        onView(withId(R.id.fabAddRecipe)).perform(click())
        waitForText("Add Recipe")

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Save"))
        composeRule.onNodeWithText("Save").performClick()

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Title is required"))
        composeRule.onNodeWithText("Title is required").assertIsDisplayed()
    }

    @Test
    fun search_filtersTheList() {
        search("Pancakes")

        waitForView(title("Pancakes"))
        waitUntilGone(title("Koshari"))
    }

    @Test
    fun favorite_recipeShowsUpInFavorites() {
        search("Greek")
        waitUntilGone(title("Koshari"))

        onView(withId(R.id.btnFavorite)).perform(click())

        composeRule.onNodeWithText("Favorites").performClick()
        waitForView(title("Greek Salad"))
    }

    @Test
    fun openDetail_showsRecipeInfo() {
        openDetailOf("Koshari")

        composeRule.onNodeWithText("Koshari").assertIsDisplayed()
        composeRule.onNodeWithText("• 1 cup Rice").assertIsDisplayed()
    }

    @Test
    fun deleteFromDetail_removesTheRecipe() {
        openDetailOf("Koshari")

        composeRule.onNodeWithContentDescription("Delete").performClick()
        composeRule.onNodeWithText("Delete recipe?").assertIsDisplayed()
        composeRule.onNodeWithText("Delete").performClick()

        waitForView(withId(R.id.fabAddRecipe))
        search("Koshari")
        waitUntilGone(title("Koshari"))
    }

    @Test
    fun cancelDelete_keepsTheRecipe() {
        openDetailOf("Koshari")

        composeRule.onNodeWithContentDescription("Delete").performClick()
        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.onNodeWithText("Koshari").assertIsDisplayed()
    }

    @Test
    fun darkModeSwitch_turnsOnAndIsSaved() {
        composeRule.onNodeWithText("Settings").performClick()
        waitForText("Dark Mode")

        composeRule.onNode(isToggleable()).assertIsOff()
        composeRule.onNode(isToggleable()).performClick()

        composeRule.waitUntil(5000) {
            composeRule.onAllNodes(isToggleable() and isOn()).fetchSemanticsNodes().isNotEmpty()
        }
        val saved = runBlocking { SettingsRepository(context).darkModeFlow.first() }
        assertTrue(saved)
    }
}

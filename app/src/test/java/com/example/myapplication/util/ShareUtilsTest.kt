package com.example.myapplication.util

import com.example.myapplication.data.Ingredient
import com.example.myapplication.data.Step
import com.example.myapplication.testutil.fakeRecipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareUtilsTest {

    @Test
    fun buildRecipeText_formatsTitleIngredientsAndSteps() {
        val item = fakeRecipe(
            id = 1,
            title = "Pancakes",
            ingredients = listOf(
                Ingredient(recipeId = 1, name = "Flour", quantity = "2 cups"),
                Ingredient(recipeId = 1, name = "Egg", quantity = "1")
            ),
            steps = listOf(
                Step(recipeId = 1, stepNumber = 1, instruction = "Mix"),
                Step(recipeId = 1, stepNumber = 2, instruction = "Cook")
            )
        )

        val expected = listOf(
            "Pancakes",
            "",
            "Ingredients:",
            "- 2 cups Flour",
            "- 1 Egg",
            "",
            "Steps:",
            "1. Mix",
            "2. Cook"
        ).joinToString(separator = "\n", postfix = "\n")

        assertEquals(expected, buildRecipeText(item))
    }

    @Test
    fun buildRecipeText_sortsStepsByStepNumberAndRenumbersFromOne() {
        val item = fakeRecipe(
            id = 1,
            title = "Salad",
            steps = listOf(
                Step(recipeId = 1, stepNumber = 5, instruction = "Serve"),
                Step(recipeId = 1, stepNumber = 2, instruction = "Chop")
            )
        )

        val lines = buildRecipeText(item).lines()

        assertTrue(lines.contains("1. Chop"))
        assertTrue(lines.contains("2. Serve"))
        assertTrue(lines.indexOf("1. Chop") < lines.indexOf("2. Serve"))
    }

    @Test
    fun buildRecipeText_withoutIngredientsAndSteps_stillHasSectionHeaders() {
        val text = buildRecipeText(fakeRecipe(id = 1, title = "Empty"))
        val lines = text.lines()

        assertEquals("Empty", lines.first())
        assertTrue(lines.contains("Ingredients:"))
        assertTrue(lines.contains("Steps:"))
    }

    @Test
    fun buildRecipeText_keepsIngredientOrder() {
        val item = fakeRecipe(
            id = 1,
            title = "Mix",
            ingredients = listOf(
                Ingredient(recipeId = 1, name = "B", quantity = "1"),
                Ingredient(recipeId = 1, name = "A", quantity = "2")
            )
        )
        val lines = buildRecipeText(item).lines()
        assertTrue(lines.indexOf("- 1 B") < lines.indexOf("- 2 A"))
    }
}

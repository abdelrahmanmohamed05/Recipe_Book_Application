package com.example.myapplication.ui.addedit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Extra cases on top of the existing RecipeFormTest. */
class RecipeFormEdgeCasesTest {

    private val validForm = RecipeForm(
        title = "Pancakes",
        ingredients = listOf(IngredientInput("Flour", "2 cups")),
        steps = listOf("Mix everything")
    )

    @Test
    fun emptyStringTitle_isRejected() {
        assertNotNull(validate(validForm.copy(title = "")).title)
    }

    @Test
    fun titleWithSurroundingSpaces_isAccepted() {
        assertNull(validate(validForm.copy(title = "  Pancakes  ")).title)
    }

    @Test
    fun ingredientWithQuantityButBlankName_countsAsMissing() {
        val form = validForm.copy(ingredients = listOf(IngredientInput(name = "  ", quantity = "2 cups")))
        assertNotNull(validate(form).ingredients)
    }

    @Test
    fun ingredientWithNameButNoQuantity_isAccepted() {
        val form = validForm.copy(ingredients = listOf(IngredientInput(name = "Salt", quantity = "")))
        assertNull(validate(form).ingredients)
    }

    @Test
    fun blankRowsAreIgnored_whenAtLeastOneIngredientIsFilled() {
        val form = validForm.copy(
            ingredients = listOf(IngredientInput(), IngredientInput("Milk", "1 cup"), IngredientInput())
        )
        assertFalse(validate(form).hasErrors)
    }

    @Test
    fun whitespaceOnlySteps_countAsNoSteps() {
        val form = validForm.copy(steps = listOf("   ", ""))
        assertNotNull(validate(form).steps)
    }

    @Test
    fun blankStepRowsAreIgnored_whenAtLeastOneStepIsFilled() {
        val form = validForm.copy(steps = listOf("", "Bake", "  "))
        assertNull(validate(form).steps)
    }

    @Test
    fun onlyTheBrokenFieldGetsAnError() {
        val errors = validate(validForm.copy(steps = emptyList()))
        assertNull(errors.title)
        assertNull(errors.ingredients)
        assertNotNull(errors.steps)
        assertTrue(errors.hasErrors)
    }

    @Test
    fun formErrors_withNoMessages_hasNoErrors() {
        assertFalse(FormErrors().hasErrors)
    }

    @Test
    fun replaceAt_withOutOfRangeIndex_changesNothing() {
        assertEquals(listOf("a", "b"), listOf("a", "b").replaceAt(5, "x"))
    }

    @Test
    fun removeAtIndex_withOutOfRangeIndex_changesNothing() {
        assertEquals(listOf("a", "b"), listOf("a", "b").removeAtIndex(9))
    }

    @Test
    fun removeAtIndex_onSingleItemList_returnsEmptyList() {
        assertTrue(listOf("a").removeAtIndex(0).isEmpty())
    }
}

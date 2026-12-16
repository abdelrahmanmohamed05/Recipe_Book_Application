package com.example.myapplication.viewmodel

import com.example.myapplication.data.Ingredient
import com.example.myapplication.data.Recipe
import com.example.myapplication.data.RecipeRepository
import com.example.myapplication.data.Step
import com.example.myapplication.testutil.MainDispatcherRule
import com.example.myapplication.testutil.fakeRecipe
import com.example.myapplication.ui.addedit.IngredientInput
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class AddEditRecipeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: RecipeRepository = mock {
        onBlocking { addRecipe(any(), any(), any()) } doReturn 1
    }

    private fun createMode() = AddEditRecipeViewModel(repository, recipeId = 0)

    private fun AddEditRecipeViewModel.fillValidForm() {
        updateTitle("Pancakes")
        updateIngredient(0, IngredientInput("Flour", "1 cup"))
        updateStep(0, "Mix")
    }

    // ---------- initial state ----------

    @Test
    fun createMode_startsWithEmptyForm() {
        val state = createMode().uiState.value
        assertEquals("", state.form.title)
        assertEquals(1, state.form.ingredients.size)
        assertEquals(1, state.form.steps.size)
        assertFalse(state.isEditMode)
        assertFalse(state.isSaved)
        assertFalse(state.errors.hasErrors)
    }

    @Test
    fun createMode_doesNotTouchRepositoryOnInit() = runTest {
        createMode()
        verify(repository, never()).getRecipe(any())
    }

    // ---------- field updates ----------

    @Test
    fun updatePrepTime_keepsOnlyDigits() {
        val vm = createMode()
        vm.updatePrepTime("1a2-3 ")
        assertEquals("123", vm.uiState.value.form.prepTime)
    }

    @Test
    fun updateServings_minusSignIsStripped_soServingsCanNeverBeNegative() {
        val vm = createMode()
        vm.updateServings("-5")
        assertEquals("5", vm.uiState.value.form.servings)
    }

    @Test
    fun updateTitle_clearsOnlyTheTitleError() {
        val vm = createMode()
        vm.validateForm()
        assertNotNull(vm.uiState.value.errors.title)

        vm.updateTitle("P")

        assertNull(vm.uiState.value.errors.title)
        assertNotNull(vm.uiState.value.errors.ingredients)
        assertNotNull(vm.uiState.value.errors.steps)
    }

    @Test
    fun addIngredient_appendsBlankRowAndClearsIngredientError() {
        val vm = createMode()
        vm.validateForm()
        vm.addIngredient()

        assertEquals(2, vm.uiState.value.form.ingredients.size)
        assertEquals(IngredientInput(), vm.uiState.value.form.ingredients.last())
        assertNull(vm.uiState.value.errors.ingredients)
    }

    @Test
    fun updateIngredient_replacesOnlyThatRow() {
        val vm = createMode()
        vm.addIngredient()
        vm.updateIngredient(1, IngredientInput("Milk", "1 cup"))

        val rows = vm.uiState.value.form.ingredients
        assertEquals(IngredientInput(), rows[0])
        assertEquals(IngredientInput("Milk", "1 cup"), rows[1])
    }

    @Test
    fun removeIngredient_removesThatRow() {
        val vm = createMode()
        vm.addIngredient()
        vm.updateIngredient(1, IngredientInput("Milk", "1 cup"))
        vm.removeIngredient(0)

        assertEquals(listOf(IngredientInput("Milk", "1 cup")), vm.uiState.value.form.ingredients)
    }

    @Test
    fun addUpdateRemoveStep_workOnTheRightRow() {
        val vm = createMode()
        vm.addStep()
        vm.updateStep(0, "Mix")
        vm.updateStep(1, "Cook")
        assertEquals(listOf("Mix", "Cook"), vm.uiState.value.form.steps)

        vm.removeStep(0)
        assertEquals(listOf("Cook"), vm.uiState.value.form.steps)
    }

    @Test
    fun addStep_clearsStepError() {
        val vm = createMode()
        vm.validateForm()
        assertNotNull(vm.uiState.value.errors.steps)
        vm.addStep()
        assertNull(vm.uiState.value.errors.steps)
    }

    // ---------- validation ----------

    @Test
    fun validateForm_emptyForm_returnsFalseAndSetsAllErrors() {
        val vm = createMode()
        assertFalse(vm.validateForm())

        val errors = vm.uiState.value.errors
        assertNotNull(errors.title)
        assertNotNull(errors.ingredients)
        assertNotNull(errors.steps)
    }

    @Test
    fun validateForm_validForm_returnsTrue() {
        val vm = createMode()
        vm.fillValidForm()
        assertTrue(vm.validateForm())
        assertFalse(vm.uiState.value.errors.hasErrors)
    }

    @Test
    fun validateForm_blankTitleWithSpaces_isRejected() {
        val vm = createMode()
        vm.fillValidForm()
        vm.updateTitle("    ")
        assertFalse(vm.validateForm())
        assertNotNull(vm.uiState.value.errors.title)
    }

    // ---------- save (create mode) ----------

    @Test
    fun save_invalidForm_doesNotCallRepository() = runTest {
        val vm = createMode()
        vm.save()

        verify(repository, never()).addRecipe(any(), any(), any())
        assertFalse(vm.uiState.value.isSaved)
        assertTrue(vm.uiState.value.errors.hasErrors)
    }

    @Test
    fun save_validForm_callsAddRecipeAndMarksSaved() = runTest {
        val vm = createMode()
        vm.fillValidForm()
        vm.save()

        verify(repository).addRecipe(any(), any(), any())
        verify(repository, never()).updateRecipe(any(), any(), any())
        assertTrue(vm.uiState.value.isSaved)
    }

    @Test
    fun save_trimsTextAndDropsBlankRows() = runTest {
        val vm = createMode()
        vm.updateTitle("  Pancakes  ")
        vm.updateDescription("  Fluffy  ")
        vm.updateCategory(" Breakfast ")
        vm.updatePrepTime("20")
        vm.updateServings("2")

        // ingredients: [Flour, <blank>, Milk]
        vm.updateIngredient(0, IngredientInput(" Flour ", " 2 cups "))
        vm.addIngredient()
        vm.addIngredient()
        vm.updateIngredient(2, IngredientInput("Milk", "1 cup"))

        // steps: [Mix, <blank>, Cook]
        vm.updateStep(0, " Mix ")
        vm.addStep()
        vm.addStep()
        vm.updateStep(2, "Cook")

        vm.save()

        val recipeCaptor = argumentCaptor<Recipe>()
        val ingredientsCaptor = argumentCaptor<List<Ingredient>>()
        val stepsCaptor = argumentCaptor<List<Step>>()
        verify(repository).addRecipe(
            recipeCaptor.capture(),
            ingredientsCaptor.capture(),
            stepsCaptor.capture()
        )

        val recipe = recipeCaptor.firstValue
        assertEquals("Pancakes", recipe.title)
        assertEquals("Fluffy", recipe.description)
        assertEquals("Breakfast", recipe.category)
        assertEquals(20, recipe.prepTimeMinutes)
        assertEquals(2, recipe.servings)
        assertFalse(recipe.isFavorite)

        val ingredients = ingredientsCaptor.firstValue
        assertEquals(listOf("Flour", "Milk"), ingredients.map { it.name })
        assertEquals(listOf("2 cups", "1 cup"), ingredients.map { it.quantity })

        val steps = stepsCaptor.firstValue
        assertEquals(listOf("Mix", "Cook"), steps.map { it.instruction })
        assertEquals(listOf(1, 2), steps.map { it.stepNumber })
    }

    @Test
    fun save_emptyNumbers_fallBackToDefaults() = runTest {
        val vm = createMode()
        vm.fillValidForm() // prepTime and servings left empty
        vm.save()

        val recipeCaptor = argumentCaptor<Recipe>()
        verify(repository).addRecipe(recipeCaptor.capture(), any(), any())
        assertEquals(0, recipeCaptor.firstValue.prepTimeMinutes)
        assertEquals(1, recipeCaptor.firstValue.servings)
    }

    // ---------- edit mode ----------

    private val existing = fakeRecipe(
        id = 7,
        title = "Koshari",
        description = "Egyptian",
        category = "Main",
        favorite = true,
        ingredients = listOf(Ingredient(id = 1, recipeId = 7, name = "Rice", quantity = "1 cup")),
        steps = listOf(
            Step(id = 2, recipeId = 7, stepNumber = 2, instruction = "Mix"),
            Step(id = 1, recipeId = 7, stepNumber = 1, instruction = "Boil")
        )
    )

    private fun editMode(): AddEditRecipeViewModel {
        whenever(repository.getRecipe(7)).thenReturn(flowOf(existing))
        return AddEditRecipeViewModel(repository, recipeId = 7)
    }

    @Test
    fun editMode_loadsExistingRecipeIntoForm() {
        val state = editMode().uiState.value

        assertTrue(state.isEditMode)
        assertEquals("Koshari", state.form.title)
        assertEquals("Egyptian", state.form.description)
        assertEquals("Main", state.form.category)
        assertEquals(listOf(IngredientInput("Rice", "1 cup")), state.form.ingredients)
    }

    @Test
    fun editMode_sortsStepsByStepNumber() {
        val state = editMode().uiState.value
        assertEquals(listOf("Boil", "Mix"), state.form.steps)
    }

    @Test
    fun editMode_zeroPrepTimeShowsEmpty_andServingsDefaultToOne() {
        // fakeRecipe() creates Recipe with prepTimeMinutes = 0 and servings = 1
        val form = editMode().uiState.value.form
        assertEquals("", form.prepTime)
        assertEquals("1", form.servings)
    }

    @Test
    fun editMode_recipeNotFound_staysInCreateMode() {
        whenever(repository.getRecipe(99)).thenReturn(flowOf(null))
        val vm = AddEditRecipeViewModel(repository, recipeId = 99)
        assertFalse(vm.uiState.value.isEditMode)
    }

    @Test
    fun editMode_save_updatesExistingRecipeAndKeepsFavorite() = runTest {
        val vm = editMode()
        vm.updateTitle("Koshari Deluxe")
        vm.save()

        val recipeCaptor = argumentCaptor<Recipe>()
        val ingredientsCaptor = argumentCaptor<List<Ingredient>>()
        verify(repository).updateRecipe(recipeCaptor.capture(), ingredientsCaptor.capture(), any())
        verify(repository, never()).addRecipe(any(), any(), any())

        assertEquals(7, recipeCaptor.firstValue.id)
        assertEquals("Koshari Deluxe", recipeCaptor.firstValue.title)
        assertTrue(recipeCaptor.firstValue.isFavorite)
        assertEquals(listOf(7), ingredientsCaptor.firstValue.map { it.recipeId })
        assertTrue(vm.uiState.value.isSaved)
    }

    // ---------- delete ----------

    @Test
    fun editMode_deleteRecipe_deletesExistingAndMarksDeleted() = runTest {
        val vm = editMode()
        vm.deleteRecipe()

        verify(repository).deleteRecipe(existing.recipe)
        assertTrue(vm.uiState.value.isDeleted)
    }

    @Test
    fun createMode_deleteRecipe_doesNothing() = runTest {
        val vm = createMode()
        vm.deleteRecipe()

        verify(repository, never()).deleteRecipe(any())
        assertFalse(vm.uiState.value.isDeleted)
    }
}

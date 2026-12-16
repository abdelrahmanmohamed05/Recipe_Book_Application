package com.example.myapplication.viewmodel

import com.example.myapplication.data.RecipeRepository
import com.example.myapplication.data.RecipeWithDetails
import com.example.myapplication.testutil.MainDispatcherRule
import com.example.myapplication.testutil.fakeRecipe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: RecipeRepository = mock()
    private val recipeFlow = MutableStateFlow<RecipeWithDetails?>(null)
    private val koshari = fakeRecipe(id = 5, title = "Koshari")

    private fun TestScope.createViewModel(recipeId: Int = 5): RecipeDetailViewModel {
        whenever(repository.getRecipe(recipeId)).thenReturn(recipeFlow)
        val vm = RecipeDetailViewModel(repository, recipeId)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.recipe.collect { }
        }
        runCurrent()
        return vm
    }

    @Test
    fun recipe_isNullWhileNothingIsLoaded() = runTest {
        val vm = createViewModel()
        assertNull(vm.recipe.value)
    }

    @Test
    fun recipe_exposesLoadedRecipe() = runTest {
        val vm = createViewModel()
        recipeFlow.value = koshari
        assertEquals("Koshari", vm.recipe.value?.recipe?.title)
    }

    @Test
    fun recipe_becomesNullWhenRecipeIsRemoved() = runTest {
        recipeFlow.value = koshari
        val vm = createViewModel()
        recipeFlow.value = null
        assertNull(vm.recipe.value)
    }

    @Test
    fun toggleFavorite_usesTheRecipeIdOfThisScreen() = runTest {
        val vm = createViewModel(recipeId = 5)
        vm.toggleFavorite()
        verify(repository).toggleFavorite(5)
    }

    @Test
    fun deleteRecipe_deletesTheLoadedRecipe() = runTest {
        recipeFlow.value = koshari
        val vm = createViewModel()
        vm.deleteRecipe()
        verify(repository).deleteRecipe(koshari.recipe)
    }

    @Test
    fun deleteRecipe_doesNothingWhenRecipeNotLoaded() = runTest {
        val vm = createViewModel() // flow still holds null
        vm.deleteRecipe()
        verify(repository, never()).deleteRecipe(any())
    }
}

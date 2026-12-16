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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: RecipeRepository = mock()
    private val allRecipes = MutableStateFlow<List<RecipeWithDetails>>(emptyList())

    private val koshari = fakeRecipe(id = 1, title = "Koshari", description = "Egyptian street food", favorite = true)
    private val pancakes = fakeRecipe(id = 2, title = "Pancakes", description = "Fluffy breakfast")
    private val salad = fakeRecipe(id = 3, title = "Greek Salad", description = "Fresh and light", favorite = true)

    @Before
    fun setUp() {
        allRecipes.value = listOf(koshari, pancakes, salad)
        whenever(repository.getAllRecipes()).thenReturn(allRecipes)
    }

    /**
     * `recipes` is built with stateIn(WhileSubscribed), so it only produces values
     * while someone collects it. We keep a background collector alive during the test.
     */
    private fun TestScope.createViewModel(): RecipeListViewModel {
        val vm = RecipeListViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.recipes.collect { }
        }
        runCurrent()
        return vm
    }

    private fun RecipeListViewModel.titles(): List<String> = recipes.value.map { it.recipe.title }

    @Test
    fun init_seedsDatabaseIfEmpty() = runTest {
        createViewModel()
        verify(repository).seedIfEmpty()
    }

    @Test
    fun blankQuery_showsAllRecipes() = runTest {
        val vm = createViewModel()
        assertEquals(listOf("Koshari", "Pancakes", "Greek Salad"), vm.titles())
    }

    @Test
    fun searchByTitle_isCaseInsensitive() = runTest {
        val vm = createViewModel()
        vm.setSearchQuery("PANcake")
        assertEquals(listOf("Pancakes"), vm.titles())
    }

    @Test
    fun searchByDescription_matches() = runTest {
        val vm = createViewModel()
        vm.setSearchQuery("street food")
        assertEquals(listOf("Koshari"), vm.titles())
    }

    @Test
    fun searchWithNoMatch_returnsEmptyList() = runTest {
        val vm = createViewModel()
        vm.setSearchQuery("sushi")
        assertTrue(vm.recipes.value.isEmpty())
    }

    @Test
    fun whitespaceOnlyQuery_isTreatedAsBlank() = runTest {
        val vm = createViewModel()
        vm.setSearchQuery("   ")
        assertEquals(3, vm.recipes.value.size)
    }

    @Test
    fun setSearchQuery_updatesSearchQueryState() = runTest {
        val vm = createViewModel()
        vm.setSearchQuery("salad")
        assertEquals("salad", vm.searchQuery.value)
    }

    @Test
    fun favoritesOnly_hidesNonFavorites() = runTest {
        val vm = createViewModel()
        vm.toggleFavoritesOnly()
        assertTrue(vm.favoritesOnly.value)
        assertEquals(listOf("Koshari", "Greek Salad"), vm.titles())
    }

    @Test
    fun toggleFavoritesOnly_twice_restoresFullList() = runTest {
        val vm = createViewModel()
        vm.toggleFavoritesOnly()
        vm.toggleFavoritesOnly()
        assertFalse(vm.favoritesOnly.value)
        assertEquals(3, vm.recipes.value.size)
    }

    @Test
    fun searchAndFavoritesOnly_areCombined() = runTest {
        val vm = createViewModel()
        vm.toggleFavoritesOnly()
        vm.setSearchQuery("greek")
        assertEquals(listOf("Greek Salad"), vm.titles())

        vm.setSearchQuery("pancakes") // exists, but is not a favorite
        assertTrue(vm.recipes.value.isEmpty())
    }

    @Test
    fun recipes_reactToRepositoryUpdates() = runTest {
        val vm = createViewModel()
        allRecipes.value = listOf(pancakes)
        assertEquals(listOf("Pancakes"), vm.titles())
    }

    @Test
    fun toggleFavorite_delegatesToRepository() = runTest {
        val vm = createViewModel()
        vm.toggleFavorite(2)
        verify(repository).toggleFavorite(2)
    }
}

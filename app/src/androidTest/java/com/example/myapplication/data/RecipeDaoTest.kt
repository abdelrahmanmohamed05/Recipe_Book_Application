package com.example.myapplication.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecipeDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: RecipeDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.recipeDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    private fun rowCount(table: String): Int {
        val cursor = db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $table")
        return cursor.use {
            it.moveToFirst()
            it.getInt(0)
        }
    }

    @Test
    fun insertRecipe_canBeReadBack() = runBlocking<Unit> {
        dao.insertRecipe(Recipe(title = "Koshari", category = "Main", prepTimeMinutes = 45, servings = 4))

        val all = dao.getAllRecipes()

        assertEquals(1, all.size)
        assertEquals("Koshari", all[0].title)
        assertEquals("Main", all[0].category)
        assertEquals(45, all[0].prepTimeMinutes)
        assertEquals(4, all[0].servings)
    }

    @Test
    fun recipeWithDetails_loadsIngredientsAndSteps() = runBlocking<Unit> {
        val id = dao.insertRecipe(Recipe(title = "Pancakes")).toInt()
        dao.insertIngredients(
            listOf(
                Ingredient(recipeId = id, name = "Flour", quantity = "1 cup"),
                Ingredient(recipeId = id, name = "Milk", quantity = "1 cup")
            )
        )
        dao.insertSteps(
            listOf(
                Step(recipeId = id, stepNumber = 1, instruction = "Mix"),
                Step(recipeId = id, stepNumber = 2, instruction = "Cook")
            )
        )

        val result = dao.getRecipeWithDetails(id).first()!!

        assertEquals("Pancakes", result.recipe.title)
        assertEquals(2, result.ingredients.size)
        assertEquals(2, result.steps.size)
    }

    @Test
    fun recipeWithDetails_isNullForUnknownId() = runBlocking<Unit> {
        assertEquals(null, dao.getRecipeWithDetails(999).first())
    }

    @Test
    fun updateRecipe_changesTheStoredValues() = runBlocking<Unit> {
        val id = dao.insertRecipe(Recipe(title = "Old title", servings = 2)).toInt()

        dao.updateRecipe(Recipe(id = id, title = "New title", servings = 6))

        val saved = dao.getAllRecipes()[0]
        assertEquals("New title", saved.title)
        assertEquals(6, saved.servings)
    }

    @Test
    fun replacingIngredients_keepsOnlyTheNewOnes() = runBlocking<Unit> {
        val id = dao.insertRecipe(Recipe(title = "Salad")).toInt()
        dao.insertIngredients(listOf(Ingredient(recipeId = id, name = "Cucumber", quantity = "2")))

        dao.deleteIngredientsOf(id)
        dao.insertIngredients(listOf(Ingredient(recipeId = id, name = "Tomato", quantity = "3")))

        val result = dao.getRecipeWithDetails(id).first()!!
        assertEquals(1, result.ingredients.size)
        assertEquals("Tomato", result.ingredients[0].name)
    }

    @Test
    fun replacingSteps_keepsOnlyTheNewOnes() = runBlocking<Unit> {
        val id = dao.insertRecipe(Recipe(title = "Salad")).toInt()
        dao.insertSteps(listOf(Step(recipeId = id, stepNumber = 1, instruction = "Old step")))

        dao.deleteStepsOf(id)
        dao.insertSteps(listOf(Step(recipeId = id, stepNumber = 1, instruction = "New step")))

        val result = dao.getRecipeWithDetails(id).first()!!
        assertEquals(1, result.steps.size)
        assertEquals("New step", result.steps[0].instruction)
    }

    @Test
    fun deleteRecipe_alsoRemovesIngredientsAndSteps() = runBlocking<Unit> {
        val id = dao.insertRecipe(Recipe(title = "Koshari")).toInt()
        dao.insertIngredients(listOf(Ingredient(recipeId = id, name = "Rice", quantity = "1 cup")))
        dao.insertSteps(listOf(Step(recipeId = id, stepNumber = 1, instruction = "Boil")))

        dao.deleteRecipe(dao.getAllRecipes()[0])

        assertEquals(0, dao.count())
        assertEquals(0, rowCount("ingredients"))
        assertEquals(0, rowCount("steps"))
    }

    @Test
    fun searchByTitle_matchesPartOfTheTitleIgnoringCase() = runBlocking<Unit> {
        dao.insertRecipe(Recipe(title = "Chicken Soup"))
        dao.insertRecipe(Recipe(title = "Pancakes"))

        assertEquals(1, dao.searchByTitle("soup").size)
        assertEquals(1, dao.searchByTitle("PAN").size)
        assertEquals(0, dao.searchByTitle("pizza").size)
    }

    @Test
    fun toggleFavorite_flipsTheFlagEachTime() = runBlocking<Unit> {
        val id = dao.insertRecipe(Recipe(title = "Koshari")).toInt()
        assertTrue(dao.getFavorites().isEmpty())

        dao.toggleFavorite(id)
        assertEquals(1, dao.getFavorites().size)

        dao.toggleFavorite(id)
        assertTrue(dao.getFavorites().isEmpty())
    }

    @Test
    fun favoritesFlow_onlyReturnsFavoriteRecipes() = runBlocking<Unit> {
        dao.insertRecipe(Recipe(title = "Koshari", isFavorite = true))
        dao.insertRecipe(Recipe(title = "Pancakes"))

        val favorites = dao.getFavoritesWithDetails().first()

        assertEquals(1, favorites.size)
        assertEquals("Koshari", favorites[0].recipe.title)
    }

    @Test
    fun count_matchesNumberOfInsertedRecipes() = runBlocking<Unit> {
        assertEquals(0, dao.count())
        dao.insertRecipe(Recipe(title = "One"))
        dao.insertRecipe(Recipe(title = "Two"))
        assertEquals(2, dao.count())
    }
}

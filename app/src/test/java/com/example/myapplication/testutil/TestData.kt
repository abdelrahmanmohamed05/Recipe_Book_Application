package com.example.myapplication.testutil

import com.example.myapplication.data.Ingredient
import com.example.myapplication.data.Recipe
import com.example.myapplication.data.RecipeWithDetails
import com.example.myapplication.data.Step

fun fakeRecipe(
    id: Int = 1,
    title: String = "Recipe $id",
    description: String = "",
    category: String = "",
    favorite: Boolean = false,
    ingredients: List<Ingredient> = emptyList(),
    steps: List<Step> = emptyList()
): RecipeWithDetails = RecipeWithDetails(
    recipe = Recipe(
        id = id,
        title = title,
        description = description,
        category = category,
        isFavorite = favorite
    ),
    ingredients = ingredients,
    steps = steps
)

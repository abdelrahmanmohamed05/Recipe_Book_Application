package com.example.myapplication.data.agent

import com.example.myapplication.data.Ingredient
import com.example.myapplication.data.Recipe
import com.example.myapplication.data.RecipeRepository
import com.example.myapplication.data.RecipeWithDetails
import com.example.myapplication.data.Step
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject


class RecipeToolExecutor(
    private val repository: RecipeRepository,
    private val confirmation: ConfirmationManager
) : ToolExecutor {

    override suspend fun execute(toolCall: ToolCall): ToolResult {
        val args = toolCall.arguments
        return try {
            val output = when (toolCall.name) {
                "search_recipes" -> searchRecipes(args)
                "get_recipe" -> getRecipe(args)
                "add_recipe" -> addRecipe(args)
                "edit_recipe" -> editRecipe(args)
                "delete_recipe" -> deleteRecipe(args)
                "toggle_favorite" -> toggleFavorite(args)
                "suggest_from_ingredients" -> suggestFromIngredients(args)
                else -> return ToolResult(toolCall.name, fail("Unknown tool: ${toolCall.name}"), true)
            }
            ToolResult(toolCall.name, output)
        } catch (e: Exception) {
            ToolResult(toolCall.name, fail(e.message ?: "Tool failed"), true)
        }
    }

    private suspend fun searchRecipes(args: Map<String, Any>): String {
        val query = args.text("query") ?: ""
        val category = args.text("category")

        val result = repository.getAllRecipes().first().filter { item ->
            val r = item.recipe
            val matchesQuery = query.isEmpty() ||
                    r.title.contains(query, ignoreCase = true) ||
                    r.description.contains(query, ignoreCase = true) ||
                    r.category.contains(query, ignoreCase = true)
            val matchesCategory = category == null || r.category.equals(category, ignoreCase = true)
            matchesQuery && matchesCategory
        }

        val array = JSONArray()
        result.forEach { array.put(summaryJson(it)) }
        return array.toString()
    }

    private suspend fun getRecipe(args: Map<String, Any>): String {
        val id = args.number("recipeId") ?: return fail("recipeId is required")
        val item = repository.getRecipe(id).first() ?: return fail("Recipe $id not found")
        return detailJson(item)
    }

    private suspend fun addRecipe(args: Map<String, Any>): String {
        val title = args.text("title") ?: return fail("title is required")
        val ingredients = args.list("ingredients")
        val steps = args.list("steps")
        // same rules as the Add/Edit form
        if (ingredients.isEmpty()) return fail("Add at least one ingredient")
        if (steps.isEmpty()) return fail("Add at least one step")

        val recipe = Recipe(
            title = title,
            category = args.text("category") ?: "",
            prepTimeMinutes = args.number("prepTimeMinutes") ?: 0,
            servings = (args.number("servings") ?: 1).coerceAtLeast(1),
            isFavorite = (args["isFavorite"] as? Boolean) ?: false
        )
        val newId = repository.addRecipe(
            recipe,
            ingredients.map { Ingredient(recipeId = 0, name = it, quantity = "") },
            steps.mapIndexed { i, text -> Step(recipeId = 0, stepNumber = i + 1, instruction = text) }
        )
        return ok("Recipe \"$title\" added", newId)
    }

    private suspend fun editRecipe(args: Map<String, Any>): String {
        val id = args.number("recipeId") ?: return fail("recipeId is required")
        val old = repository.getRecipe(id).first() ?: return fail("Recipe $id not found")

        val allowed = confirmation.ask("Let the assistant change the recipe \"${old.recipe.title}\"?")
        if (!allowed) return cancelled()

        val updated = Recipe(
            id = old.recipe.id,
            title = args.text("title") ?: old.recipe.title,
            description = old.recipe.description,
            category = args.text("category") ?: old.recipe.category,
            prepTimeMinutes = args.number("prepTimeMinutes") ?: old.recipe.prepTimeMinutes,
            servings = args.number("servings")?.coerceAtLeast(1) ?: old.recipe.servings,
            isFavorite = old.recipe.isFavorite
        )
        val newIngredients = if (args.containsKey("ingredients")) {
            args.list("ingredients").map { Ingredient(recipeId = id, name = it, quantity = "") }
        } else old.ingredients
        val newSteps = if (args.containsKey("steps")) {
            args.list("steps").mapIndexed { i, text -> Step(recipeId = id, stepNumber = i + 1, instruction = text) }
        } else old.steps

        repository.updateRecipe(updated, newIngredients, newSteps)
        return ok("Recipe \"${updated.title}\" updated", id)
    }

    private suspend fun deleteRecipe(args: Map<String, Any>): String {
        val id = args.number("recipeId") ?: return fail("recipeId is required")
        val old = repository.getRecipe(id).first() ?: return fail("Recipe $id not found")

        val allowed = confirmation.ask("Delete the recipe \"${old.recipe.title}\"? This cannot be undone.")
        if (!allowed) return cancelled()

        repository.deleteRecipe(old.recipe)
        return ok("Recipe \"${old.recipe.title}\" deleted", id)
    }

    private suspend fun toggleFavorite(args: Map<String, Any>): String {
        val id = args.number("recipeId") ?: return fail("recipeId is required")
        repository.getRecipe(id).first() ?: return fail("Recipe $id not found")

        repository.toggleFavorite(id)
        val nowFavorite = repository.getRecipe(id).first()?.recipe?.isFavorite ?: false
        return JSONObject()
            .put("success", true)
            .put("recipeId", id)
            .put("isFavorite", nowFavorite)
            .toString()
    }

    private suspend fun suggestFromIngredients(args: Map<String, Any>): String {
        val have = args.list("ingredients").map { it.lowercase() }

        val matches = repository.getAllRecipes().first()
            .map { item ->
                val matched = item.ingredients.map { it.name }.filter { name ->
                    have.any { h -> name.lowercase().contains(h) || h.contains(name.lowercase()) }
                }
                item to matched
            }
            .filter { it.second.isNotEmpty() }
            .sortedByDescending { it.second.size }

        val array = JSONArray()
        matches.forEach { (item, matched) ->
            array.put(
                summaryJson(item)
                    .put("matchedIngredients", JSONArray(matched))
                    .put("totalIngredients", item.ingredients.size)
            )
        }
        return array.toString()
    }

    private fun summaryJson(item: RecipeWithDetails): JSONObject = JSONObject()
        .put("id", item.recipe.id)
        .put("title", item.recipe.title)
        .put("category", item.recipe.category)
        .put("isFavorite", item.recipe.isFavorite)

    private fun detailJson(item: RecipeWithDetails): String {
        val ingredients = JSONArray()
        item.ingredients.forEach { ingredients.put("${it.quantity} ${it.name}".trim()) }
        val steps = JSONArray()
        item.steps.sortedBy { it.stepNumber }.forEach { steps.put(it.instruction) }

        return summaryJson(item)
            .put("description", item.recipe.description)
            .put("prepTimeMinutes", item.recipe.prepTimeMinutes)
            .put("servings", item.recipe.servings)
            .put("ingredients", ingredients)
            .put("steps", steps)
            .toString()
    }

    private fun ok(message: String, id: Int): String =
        JSONObject().put("success", true).put("message", message).put("recipeId", id).toString()

    private fun fail(message: String): String =
        JSONObject().put("success", false).put("error", message).toString()

    private fun cancelled(): String =
        JSONObject().put("success", false).put("cancelled", true)
            .put("message", "The user said NO. Do not try again.").toString()

    private fun Map<String, Any>.text(key: String): String? =
        (this[key] as? String)?.trim()?.takeIf { it.isNotEmpty() }

    private fun Map<String, Any>.number(key: String): Int? =
        (this[key] as? Number)?.toInt() ?: (this[key] as? String)?.toIntOrNull()

    private fun Map<String, Any>.list(key: String): List<String> =
        (this[key] as? List<*>)?.map { it.toString().trim() }?.filter { it.isNotEmpty() } ?: emptyList()
}
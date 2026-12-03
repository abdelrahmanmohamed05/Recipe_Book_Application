package com.example.myapplication.data.agent

object RecipeToolDefinitions {
    val allTools = listOf(
        ToolDefinition(
            name = "search_recipes",
            description = "Search recipes by query string and optional category.",
            parameters = mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "query" to mapOf("type" to "string", "description" to "Search keyword"),
                    "category" to mapOf("type" to "string", "description" to "Optional recipe category filter")
                ),
                "required" to listOf("query")
            )
        ),
        ToolDefinition(
            name = "get_recipe",
            description = "Get detailed recipe information by recipe ID.",
            parameters = mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "recipeId" to mapOf("type" to "integer", "description" to "The unique recipe ID")
                ),
                "required" to listOf("recipeId")
            )
        ),
        ToolDefinition(
            name = "add_recipe",
            description = "Add a new recipe to the recipe book.",
            parameters = mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "title" to mapOf("type" to "string", "description" to "Recipe title"),
                    "category" to mapOf("type" to "string", "description" to "Recipe category"),
                    "prepTimeMinutes" to mapOf("type" to "integer", "description" to "Preparation time in minutes"),
                    "servings" to mapOf("type" to "integer", "description" to "Number of servings"),
                    "ingredients" to mapOf("type" to "array", "items" to mapOf("type" to "string"), "description" to "List of ingredients"),
                    "steps" to mapOf("type" to "array", "items" to mapOf("type" to "string"), "description" to "List of cooking steps"),
                    "isFavorite" to mapOf("type" to "boolean", "description" to "Optional favorite flag")
                ),
                "required" to listOf("title", "category", "prepTimeMinutes", "servings", "ingredients", "steps")
            )
        ),
        ToolDefinition(
            name = "edit_recipe",
            description = "Edit an existing recipe by ID.",
            parameters = mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "recipeId" to mapOf("type" to "integer", "description" to "Recipe ID to edit"),
                    "title" to mapOf("type" to "string", "description" to "Updated title"),
                    "category" to mapOf("type" to "string", "description" to "Updated category"),
                    "prepTimeMinutes" to mapOf("type" to "integer", "description" to "Updated prep time"),
                    "servings" to mapOf("type" to "integer", "description" to "Updated servings"),
                    "ingredients" to mapOf("type" to "array", "items" to mapOf("type" to "string"), "description" to "Updated ingredients"),
                    "steps" to mapOf("type" to "array", "items" to mapOf("type" to "string"), "description" to "Updated steps")
                ),
                "required" to listOf("recipeId")
            )
        ),
        ToolDefinition(
            name = "delete_recipe",
            description = "Delete a recipe by ID. Requires explicit user confirmation.",
            parameters = mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "recipeId" to mapOf("type" to "integer", "description" to "Recipe ID to delete")
                ),
                "required" to listOf("recipeId")
            )
        ),
        ToolDefinition(
            name = "toggle_favorite",
            description = "Toggle favorite status of a recipe by ID.",
            parameters = mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "recipeId" to mapOf("type" to "integer", "description" to "Recipe ID")
                ),
                "required" to listOf("recipeId")
            )
        ),
        ToolDefinition(
            name = "suggest_from_ingredients",
            description = "Suggest recipes based on available ingredients in the fridge.",
            parameters = mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "ingredients" to mapOf("type" to "array", "items" to mapOf("type" to "string"), "description" to "Available ingredients")
                ),
                "required" to listOf("ingredients")
            )
        )
    )
}

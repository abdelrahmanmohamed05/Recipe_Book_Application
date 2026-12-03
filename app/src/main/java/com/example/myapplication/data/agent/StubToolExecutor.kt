package com.example.myapplication.data.agent

class StubToolExecutor : ToolExecutor {
    override suspend fun execute(toolCall: ToolCall): ToolResult {
        return when (toolCall.name) {
            "search_recipes" -> ToolResult(
                name = toolCall.name,
                outputJson = "[{\"id\":1,\"title\":\"Koshari\",\"description\":\"Egyptian street food classic\",\"category\":\"Main\"},{\"id\":2,\"title\":\"Pancakes\",\"description\":\"Fluffy breakfast pancakes\",\"category\":\"Breakfast\"}]"
            )
            "get_recipe" -> ToolResult(
                name = toolCall.name,
                outputJson = "{\"id\":1,\"title\":\"Koshari\",\"category\":\"Main\",\"prepTimeMinutes\":45,\"servings\":4,\"ingredients\":[{\"name\":\"Rice\",\"quantity\":\"1 cup\"},{\"name\":\"Lentils\",\"quantity\":\"1 cup\"}],\"steps\":[{\"stepNumber\":1,\"instruction\":\"Boil lentils and rice\"}]}"
            )
            "add_recipe" -> ToolResult(
                name = toolCall.name,
                outputJson = "{\"success\":true,\"message\":\"Recipe added successfully with ID 4\"}"
            )
            "edit_recipe" -> ToolResult(
                name = toolCall.name,
                outputJson = "{\"success\":true,\"message\":\"Recipe updated successfully\"}"
            )
            "delete_recipe" -> ToolResult(
                name = toolCall.name,
                outputJson = "{\"success\":true,\"message\":\"Recipe deleted successfully\"}"
            )
            "toggle_favorite" -> ToolResult(
                name = toolCall.name,
                outputJson = "{\"success\":true,\"message\":\"Favorite toggled successfully\"}"
            )
            "suggest_from_ingredients" -> ToolResult(
                name = toolCall.name,
                outputJson = "[{\"id\":2,\"title\":\"Pancakes\",\"match\":\"Matches flour and milk\"}]"
            )
            else -> ToolResult(
                name = toolCall.name,
                outputJson = "{\"error\": \"Unknown tool: ${toolCall.name}\"}",
                isError = true
            )
        }
    }
}

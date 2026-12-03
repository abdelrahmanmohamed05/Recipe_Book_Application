package com.example.myapplication.data.agent

class StubToolExecutor : ToolExecutor {
    override suspend fun execute(toolCall: ToolCall): ToolResult {
        return when (toolCall.name) {
            "search_recipes" -> ToolResult(
                name = toolCall.name,
                outputJson = "[{\"id\":1,\"title\":\"Koshari\",\"description\":\"Egyptian street food classic\"}]"
            )
            "get_recipe" -> ToolResult(
                name = toolCall.name,
                outputJson = "{\"id\":1,\"title\":\"Koshari\",\"ingredients\":[\"Rice\",\"Lentils\",\"Macaroni\"],\"steps\":[\"Boil lentils and rice\",\"Top with sauce\"]}"
            )
            else -> ToolResult(
                name = toolCall.name,
                outputJson = "{\"error\": \"Unknown tool: ${toolCall.name}\"}",
                isError = true
            )
        }
    }
}

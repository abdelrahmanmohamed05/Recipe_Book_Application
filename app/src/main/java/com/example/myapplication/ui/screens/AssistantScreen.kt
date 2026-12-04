package com.example.myapplication.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.viewmodel.AgentViewModel
import com.example.myapplication.viewmodel.ChatMessage
import com.example.myapplication.viewmodel.ViewModelFactory

@Composable
fun AssistantScreen(
    viewModel: AgentViewModel = viewModel(
        factory = ViewModelFactory(LocalContext.current)
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val question by viewModel.confirmation.pending.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, state.isLoading) {
        if (state.messages.isNotEmpty()) {
            val last = state.messages.size - 1 + if (state.isLoading) 1 else 0
            listState.animateScrollToItem(last)
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recipe Assistant", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { viewModel.resetChat() }) { Text("New chat") }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.messages.isEmpty()) {
                    item {
                        Text(
                            "Hi! I can search, add, edit and delete recipes for you.\n" +
                                    "Try: \"Add a pasta recipe and mark it favorite\".",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                items(state.messages) { message -> ChatBubble(message) }
                if (state.isLoading) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Thinking...")
                        }
                    }
                }
            }

            state.errorMessage?.let { message ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier
                                .weight(1f)
                                .padding(8.dp)
                        )
                        TextButton(onClick = { viewModel.clearError() }) { Text("Dismiss") }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask about recipes...") },
                    maxLines = 3
                )
                IconButton(
                    onClick = {
                        viewModel.sendMessage(input)
                        input = ""
                    },
                    enabled = input.isNotBlank() && !state.isLoading
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
        }
    }

    question?.let { text ->
        AlertDialog(
            onDismissRequest = { viewModel.confirmation.answer(false) },
            title = { Text("Please confirm") },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmation.answer(true) }) { Text("Yes") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.confirmation.answer(false) }) { Text("No") }
            }
        )
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isUser) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            val linkColor = if (isUser) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.primary

            Text(
                text = formatMarkdown(message.text, linkColor),
                modifier = Modifier.padding(12.dp),
                color = if (isUser) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

private fun formatMarkdown(input: String, linkColor: Color): AnnotatedString = buildAnnotatedString {
    val normalized = input.lines().joinToString("\n") { line ->
        val trimmed = line.trimStart()
        if (trimmed.startsWith("* ")) {
            val indent = line.substring(0, line.length - trimmed.length)
            "$indent• ${trimmed.substring(2)}"
        } else {
            line
        }
    }

    val tokenRegex = Regex("""\[([^\]]+)\]\((https?://[^\s)]+)\)|(https?://[^\s<>\[\]()]+)|\*\*(.+?)\*\*|\*(.+?)\*""")
    var lastIndex = 0
    for (match in tokenRegex.findAll(normalized)) {
        if (match.range.first > lastIndex) {
            append(normalized.substring(lastIndex, match.range.first))
        }
        val mdLabel = match.groups[1]?.value
        val mdUrl = match.groups[2]?.value
        val rawUrl = match.groups[3]?.value
        val boldText = match.groups[4]?.value
        val italicText = match.groups[5]?.value

        when {
            mdLabel != null && mdUrl != null -> {
                withLink(
                    LinkAnnotation.Url(
                        url = mdUrl,
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    )
                ) {
                    append(mdLabel)
                }
            }
            rawUrl != null -> {
                val cleanUrl = rawUrl.trimEnd('.', ',', ';', ':', '!', '?')
                val trailing = rawUrl.substring(cleanUrl.length)
                withLink(
                    LinkAnnotation.Url(
                        url = cleanUrl,
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    )
                ) {
                    append(cleanUrl)
                }
                if (trailing.isNotEmpty()) {
                    append(trailing)
                }
            }
            boldText != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(boldText)
            }
            italicText != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                append(italicText)
            }
        }
        lastIndex = match.range.last + 1
    }
    if (lastIndex < normalized.length) {
        append(normalized.substring(lastIndex))
    }
}
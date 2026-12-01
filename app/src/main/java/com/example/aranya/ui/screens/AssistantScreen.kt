package com.example.aranya.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.aranya.data.model.ChatMessage
import com.example.aranya.data.model.MessageSender
import com.example.aranya.data.repository.AssistantModelStatus
import com.example.aranya.data.repository.AssistantRepository
import com.example.aranya.data.repository.ModelStatusType
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.theme.aranyaColors
import kotlinx.coroutines.launch

private val AVAILABLE_REGIONS = listOf(
    "Himalayas",
    "Western Ghats",
    "Thar Desert",
    "Andaman Islands"
)

@Composable
fun AssistantScreen(
    assistantRepository: AssistantRepository,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    initialRegion: String = "Himalayas",
    pendingPrompt: String? = null,
    onConsumePendingPrompt: () -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    val conversation by assistantRepository.conversation.collectAsState()
    val isProcessing by assistantRepository.isProcessing.collectAsState()
    val modelStatus by assistantRepository.modelStatus.collectAsState()
    val listState = rememberLazyListState()

    var inputMessage by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf(initialRegion) }
    var showRegionMenu by remember { mutableStateOf(false) }

    LaunchedEffect(initialRegion) {
        if (initialRegion in AVAILABLE_REGIONS) {
            selectedRegion = initialRegion
        }
    }

    LaunchedEffect(pendingPrompt) {
        val prompt = pendingPrompt?.trim()
        if (!prompt.isNullOrEmpty()) {
            val targetRegion = if (initialRegion in AVAILABLE_REGIONS) initialRegion else selectedRegion
            selectedRegion = targetRegion
            onConsumePendingPrompt()
            if (!isProcessing) {
                assistantRepository.sendUserMessage(prompt, targetRegion)
            } else {
                inputMessage = prompt
            }
        }
    }

    val suggestedPrompts = remember(selectedRegion) {
        assistantRepository.getSuggestedPrompts(selectedRegion)
    }

    val lastMessageTextLength = conversation.lastOrNull()?.text?.length ?: 0

    LaunchedEffect(conversation.size) {
        if (conversation.isNotEmpty()) {
            listState.animateScrollToItem(conversation.lastIndex)
        }
    }
    LaunchedEffect(lastMessageTextLength) {
        if (conversation.isNotEmpty() && isProcessing) {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            if (lastVisible >= conversation.lastIndex - 1) {
                listState.scrollToItem(conversation.lastIndex)
            }
        }
    }

    fun submitMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || isProcessing) return
        inputMessage = ""
        coroutineScope.launch {
            assistantRepository.sendUserMessage(trimmed, selectedRegion)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Minimal Top Bar
        AranyaTopBar(
            title = "Assistant",
            offlineStatusText = modelStatus.label,
            showBackButton = false,
            showSettingsButton = true,
            onSettingsClick = onNavigateToSettings,
            extraActions = {
                if (conversation.isNotEmpty()) {
                    IconButton(onClick = { assistantRepository.clearChat() }) {
                        Icon(
                            imageVector = AranyaIcons.Refresh,
                            contentDescription = "New conversation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        )

        // Quiet Region Selector & Model Indicator Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.aranyaColors.sandTintSoft)
                        .clickable { showRegionMenu = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AranyaIcons.LocationOn,
                        contentDescription = "Selected region",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = selectedRegion,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = AranyaIcons.ChevronDown,
                        contentDescription = "Change region",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }

                DropdownMenu(
                    expanded = showRegionMenu,
                    onDismissRequest = { showRegionMenu = false },
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    AVAILABLE_REGIONS.forEach { region ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = region,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (region == selectedRegion) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (region == selectedRegion) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            },
                            onClick = {
                                selectedRegion = region
                                showRegionMenu = false
                            }
                        )
                    }
                }
            }

            InlineModelStatus(status = modelStatus)
        }

        HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

        // Conversation Canvas or Quiet Empty State
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (conversation.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    item {
                        Text(
                            text = "OFFLINE COMPANION · ${selectedRegion.uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.aranyaColors.textMuted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Ask anything about your journey.",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.aranyaColors.headingColor
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Grounded in your downloaded regional guides and processed locally on-device. Live weather and road closures aren't available offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(26.dp))

                        Text(
                            text = "SUGGESTED PROMPTS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.aranyaColors.textMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                    }

                    itemsIndexed(suggestedPrompts, key = { _, p -> p }) { _, prompt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isProcessing) {
                                    submitMessage(prompt)
                                }
                                .padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Icon(
                                imageVector = AranyaIcons.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(conversation, key = { it.id }) { msg ->
                        val isLastAssistant =
                            msg.sender == MessageSender.ASSISTANT &&
                                msg.id == conversation.lastOrNull()?.id
                        JournalMessageItem(
                            message = msg,
                            isStreaming = isProcessing && isLastAssistant
                        )
                    }

                    if (isProcessing && conversation.lastOrNull()?.sender == MessageSender.USER) {
                        item(key = "loading_indicator") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Reading local field guide...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Calm Bottom Input Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = inputMessage,
                        onValueChange = { inputMessage = it },
                        placeholder = {
                            Text(
                                text = if (isProcessing) "Generating response..." else "Ask about $selectedRegion...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.aranyaColors.textMuted
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.aranyaColors.sandTintSoft,
                            unfocusedContainerColor = MaterialTheme.aranyaColors.sandTintSoft,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        minLines = 1,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = { submitMessage(inputMessage) }
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    val canSend = inputMessage.isNotBlank() && !isProcessing
                    Box(
                        modifier = Modifier
                            .padding(bottom = 3.dp)
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    isProcessing -> MaterialTheme.aranyaColors.safetyHeroBg
                                    canSend -> MaterialTheme.aranyaColors.brandGreen
                                    else -> MaterialTheme.aranyaColors.sandTint
                                }
                            )
                            .clickable(enabled = isProcessing || canSend) {
                                if (isProcessing) {
                                    assistantRepository.stopGeneration()
                                } else {
                                    submitMessage(inputMessage)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isProcessing) AranyaIcons.Stop else AranyaIcons.Send,
                            contentDescription = if (isProcessing) "Stop generation" else "Send message",
                            tint = if (isProcessing || canSend) Color.White else MaterialTheme.aranyaColors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineModelStatus(status: AssistantModelStatus) {
    val dotColor = when (status.type) {
        ModelStatusType.READY -> MaterialTheme.aranyaColors.success
        ModelStatusType.INITIALIZING -> MaterialTheme.aranyaColors.warning
        ModelStatusType.FALLBACK -> MaterialTheme.aranyaColors.sage
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        if (status.type == ModelStatusType.INITIALIZING) {
            CircularProgressIndicator(
                modifier = Modifier.size(9.dp),
                color = dotColor,
                strokeWidth = 1.5.dp
            )
        } else {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = when (status.type) {
                ModelStatusType.READY -> "On-device ready"
                ModelStatusType.INITIALIZING -> "Preparing model"
                ModelStatusType.FALLBACK -> "Offline guide"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun JournalMessageItem(
    message: ChatMessage,
    isStreaming: Boolean
) {
    val isUser = message.sender == MessageSender.USER
    val parsed = remember(message.text) {
        if (isUser) ParsedAssistantMessage(answerText = message.text)
        else parseAssistantContent(message.text)
    }
    var showThinking by remember(message.id) { mutableStateOf(false) }

    val boldColor = MaterialTheme.aranyaColors.headingColor
    val codeBgColor = MaterialTheme.aranyaColors.sandTint
    val codeTextColor = MaterialTheme.aranyaColors.headingColor

    if (isUser) {
        // Subtle right-aligned user note in Sand Beige tint
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.aranyaColors.sandTint)
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    } else {
        // Editorial unboxed assistant response directly on canvas
        Column(modifier = Modifier.fillMaxWidth()) {
            if (parsed.thinkingText.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (parsed.answerText.isNotEmpty()) 10.dp else 0.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.aranyaColors.sandTintSoft)
                        .clickable { showThinking = !showThinking }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isStreaming && parsed.isStillThinking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(11.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 1.6.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = if (isStreaming && parsed.isStillThinking) {
                                    "Reasoning..."
                                } else if (showThinking) {
                                    "Hide reasoning"
                                } else {
                                    "Show reasoning"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.aranyaColors.textMuted
                            )
                        }
                        Icon(
                            imageVector = AranyaIcons.ChevronDown,
                            contentDescription = if (showThinking) "Collapse reasoning" else "Expand reasoning",
                            tint = MaterialTheme.aranyaColors.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    AnimatedVisibility(visible = showThinking) {
                        Text(
                            text = parsed.thinkingText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }

            if (isStreaming && parsed.answerText.isEmpty() && parsed.thinkingText.isBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Thinking...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (parsed.answerText.isNotEmpty()) {
                val formattedText = remember(parsed.answerText, boldColor, codeBgColor, codeTextColor) {
                    formatMarkdownText(
                        input = parsed.answerText,
                        boldColor = boldColor,
                        codeBgColor = codeBgColor,
                        codeTextColor = codeTextColor
                    )
                }
                Text(
                    text = formattedText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (message.citations.isNotEmpty() && (!isStreaming || parsed.answerText.isNotEmpty())) {
                Spacer(modifier = Modifier.height(10.dp))
                message.citations.forEach { citation ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(32.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Source · ${citation.section}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = citation.snippet,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class ParsedAssistantMessage(
    val thinkingText: String = "",
    val answerText: String = "",
    val isStillThinking: Boolean = false
)

private fun parseAssistantContent(raw: String): ParsedAssistantMessage {
    val startIdx = raw.indexOf("<think>")
    if (startIdx == -1) {
        return ParsedAssistantMessage(answerText = raw.trimStart())
    }
    val beforeThink = raw.substring(0, startIdx).trim()
    val endIdx = raw.indexOf("</think>", startIdx + 7)
    return if (endIdx == -1) {
        val thinking = raw.substring(startIdx + 7).trim()
        ParsedAssistantMessage(
            thinkingText = thinking,
            answerText = beforeThink,
            isStillThinking = true
        )
    } else {
        val thinking = raw.substring(startIdx + 7, endIdx).trim()
        val afterThink = raw.substring(endIdx + 8).trimStart()
        val combinedAnswer = listOf(beforeThink, afterThink)
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
        ParsedAssistantMessage(
            thinkingText = thinking,
            answerText = combinedAnswer,
            isStillThinking = false
        )
    }
}

private fun formatMarkdownText(
    input: String,
    boldColor: Color,
    codeBgColor: Color,
    codeTextColor: Color
): AnnotatedString {
    val normalizedLines = input.lines().map { line ->
        val trimmed = line.trimStart()
        when {
            trimmed.startsWith("### ") -> "**${trimmed.removePrefix("### ")}**"
            trimmed.startsWith("## ") -> "**${trimmed.removePrefix("## ")}**"
            trimmed.startsWith("# ") -> "**${trimmed.removePrefix("# ")}**"
            trimmed.startsWith("- ") -> "• ${trimmed.removePrefix("- ")}"
            trimmed.startsWith("* ") -> "• ${trimmed.removePrefix("* ")}"
            else -> line
        }
    }.joinToString("\n")

    return buildAnnotatedString {
        var i = 0
        val len = normalizedLines.length
        while (i < len) {
            when {
                normalizedLines.startsWith("**", i) -> {
                    val end = normalizedLines.indexOf("**", i + 2)
                    if (end != -1) {
                        val content = normalizedLines.substring(i + 2, end)
                        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = boldColor))
                        append(content)
                        pop()
                        i = end + 2
                    } else {
                        append("**")
                        i += 2
                    }
                }
                normalizedLines[i] == '`' -> {
                    val end = normalizedLines.indexOf('`', i + 1)
                    if (end != -1 && !normalizedLines.substring(i + 1, end).contains('\n')) {
                        val content = normalizedLines.substring(i + 1, end)
                        pushStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                background = codeBgColor,
                                color = codeTextColor
                            )
                        )
                        append(" $content ")
                        pop()
                        i = end + 1
                    } else {
                        append('`')
                        i += 1
                    }
                }
                normalizedLines[i] == '*' && i + 1 < len && normalizedLines[i + 1] != ' ' -> {
                    val end = normalizedLines.indexOf('*', i + 1)
                    if (end != -1 && !normalizedLines.substring(i + 1, end).contains('\n')) {
                        val content = normalizedLines.substring(i + 1, end)
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        append(content)
                        pop()
                        i = end + 1
                    } else {
                        append('*')
                        i += 1
                    }
                }
                else -> {
                    append(normalizedLines[i])
                    i++
                }
            }
        }
    }
}

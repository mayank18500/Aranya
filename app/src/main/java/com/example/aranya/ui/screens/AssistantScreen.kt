package com.example.aranya.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.sp
import com.example.aranya.data.model.ChatMessage
import com.example.aranya.data.model.MessageSender
import com.example.aranya.data.repository.AssistantModelStatus
import com.example.aranya.data.repository.AssistantRepository
import com.example.aranya.data.repository.ModelStatusType
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.theme.SerifFamily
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
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val conversation by assistantRepository.conversation.collectAsState()
    val isProcessing by assistantRepository.isProcessing.collectAsState()
    val modelStatus by assistantRepository.modelStatus.collectAsState()
    val listState = rememberLazyListState()

    var inputMessage by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf(AVAILABLE_REGIONS.first()) }
    var showRegionMenu by remember { mutableStateOf(false) }

    val suggestedPrompts = remember(selectedRegion) {
        assistantRepository.getSuggestedPrompts(selectedRegion)
    }

    val lastMessageTextLength = conversation.lastOrNull()?.text?.length ?: 0

    // Animate on new messages; snap smoothly while tokens stream if user is near bottom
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
        // Unified Top Brand Header
        AranyaTopBar(
            subtitle = "ASK ARANYA · OFFLINE ASSISTANT",
            showBackButton = false,
            showSettingsButton = true,
            onSettingsClick = onNavigateToSettings,
            extraActions = {
                if (conversation.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { assistantRepository.clearChat() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AranyaIcons.Refresh,
                            contentDescription = "New conversation",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        )

        // Region Selector & Live Model Status Pills Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showRegionMenu = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.aranyaColors.headingGreen
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = AranyaIcons.ChevronDown,
                            contentDescription = "Change region",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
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
                                    fontSize = 13.sp,
                                    fontWeight = if (region == selectedRegion) FontWeight.Bold else FontWeight.Normal,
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

            ModelStatusPill(status = modelStatus)
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Center Content Area: Either Initial Suggestions or Conversation
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (conversation.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.aranyaColors.brandGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Sparkle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "OFFLINE KNOWLEDGE · ${selectedRegion.uppercase()}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.3.sp,
                            color = MaterialTheme.aranyaColors.sage
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "What can I help you\nprepare for?",
                            fontFamily = SerifFamily,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.aranyaColors.headingGreen,
                            lineHeight = 34.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Answers run locally on your device. Live weather, road closures, and real-time conditions aren't available offline.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    items(suggestedPrompts, key = { it }) { prompt ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !isProcessing) {
                                    submitMessage(prompt)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = prompt,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = AranyaIcons.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(conversation, key = { it.id }) { msg ->
                        val isLastAssistant =
                            msg.sender == MessageSender.ASSISTANT &&
                                msg.id == conversation.lastOrNull()?.id
                        ChatBubbleItem(
                            message = msg,
                            isStreaming = isProcessing && isLastAssistant
                        )
                    }

                    // Show spinner when processing in fallback/mock mode (before assistant message exists)
                    if (isProcessing && conversation.lastOrNull()?.sender == MessageSender.USER) {
                        item(key = "loading_indicator") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Generating offline response...",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Message Input Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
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
                            text = if (isProcessing) "Generating response..." else "Ask about your trip...",
                            fontSize = 14.sp,
                            color = MaterialTheme.aranyaColors.textMuted
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.aranyaColors.mintTintLight,
                        unfocusedContainerColor = MaterialTheme.aranyaColors.mintTintLight,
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

                // Action Button: Stop when generating, Send when idle
                val canSend = inputMessage.isNotBlank() && !isProcessing
                Box(
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isProcessing -> MaterialTheme.aranyaColors.safetyHeroBg
                                canSend -> MaterialTheme.aranyaColors.brandGreen
                                else -> MaterialTheme.aranyaColors.mintTint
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
                        tint = if (isProcessing || canSend) Color.White else MaterialTheme.aranyaColors.sage,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelStatusPill(status: AssistantModelStatus) {
    val (bgColor, dotColor, textColor) = when (status.type) {
        ModelStatusType.READY -> Triple(
            MaterialTheme.aranyaColors.mintTint,
            MaterialTheme.aranyaColors.success,
            MaterialTheme.colorScheme.primary
        )
        ModelStatusType.INITIALIZING -> Triple(
            MaterialTheme.aranyaColors.warningBg,
            MaterialTheme.aranyaColors.warning,
            MaterialTheme.aranyaColors.warning
        )
        ModelStatusType.FALLBACK -> Triple(
            MaterialTheme.aranyaColors.mintTintLight,
            MaterialTheme.aranyaColors.sage,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (status.type == ModelStatusType.INITIALIZING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(8.dp),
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
                text = status.label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    isStreaming: Boolean
) {
    val isUser = message.sender == MessageSender.USER
    val parsed = remember(message.text) {
        if (isUser) ParsedAssistantMessage(answerText = message.text)
        else parseAssistantContent(message.text)
    }
    var showThinking by remember(message.id) { mutableStateOf(false) }

    val boldColor = MaterialTheme.aranyaColors.headingGreen
    val codeBgColor = MaterialTheme.aranyaColors.mintTint
    val codeTextColor = MaterialTheme.aranyaColors.headingGreen

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) MaterialTheme.aranyaColors.brandGreen else MaterialTheme.colorScheme.surface,
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(if (isUser) 0.82f else 0.94f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!isUser && parsed.thinkingText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.aranyaColors.mintTintLight,
                        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.mintTint),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (parsed.answerText.isNotEmpty()) 10.dp else 0.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showThinking = !showThinking }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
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
                                            "Thinking..."
                                        } else if (showThinking) {
                                            "Hide reasoning"
                                        } else {
                                            "Show reasoning"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.aranyaColors.sage
                                    )
                                }
                                Icon(
                                    imageVector = AranyaIcons.ChevronDown,
                                    contentDescription = if (showThinking) "Collapse reasoning" else "Expand reasoning",
                                    tint = MaterialTheme.aranyaColors.sage,
                                    modifier = Modifier.size(14.dp)
                                )
                            }

                            AnimatedVisibility(visible = showThinking) {
                                Text(
                                    text = parsed.thinkingText,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (!isUser && isStreaming && parsed.answerText.isEmpty() && parsed.thinkingText.isBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Thinking...",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (parsed.answerText.isNotEmpty()) {
                    val formattedText = remember(parsed.answerText, isUser, boldColor, codeBgColor, codeTextColor) {
                        if (isUser) AnnotatedString(parsed.answerText)
                        else formatMarkdownText(
                            input = parsed.answerText,
                            boldColor = boldColor,
                            codeBgColor = codeBgColor,
                            codeTextColor = codeTextColor
                        )
                    }
                    Text(
                        text = formattedText,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }

                // Grounding / Citation badge
                if (message.citations.isNotEmpty() && (!isStreaming || parsed.answerText.isNotEmpty())) {
                    Spacer(modifier = Modifier.height(10.dp))
                    message.citations.forEach { citation ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.aranyaColors.mintTintLight,
                            border = BorderStroke(1.dp, MaterialTheme.aranyaColors.mintTint),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "Grounding: ${citation.section}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = citation.snippet,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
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
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor))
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

package com.example.aranya.ui.screens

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aranya.data.model.ChatMessage
import com.example.aranya.data.model.MessageSender
import com.example.aranya.data.repository.AssistantRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.theme.AranyaCardBorder
import com.example.aranya.ui.theme.AranyaForestGreen
import com.example.aranya.ui.theme.AranyaForestGreenDark
import com.example.aranya.ui.theme.AranyaMintTint
import com.example.aranya.ui.theme.AranyaMintTintLight
import com.example.aranya.ui.theme.AranyaSage
import com.example.aranya.ui.theme.AranyaSuccess
import com.example.aranya.ui.theme.AranyaSurface
import com.example.aranya.ui.theme.AranyaTextMuted
import com.example.aranya.ui.theme.AranyaTextPrimary
import com.example.aranya.ui.theme.AranyaTextSecondary
import com.example.aranya.ui.theme.SerifFamily
import kotlinx.coroutines.launch

@Composable
fun AssistantScreen(
    assistantRepository: AssistantRepository,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val conversation by assistantRepository.conversation.collectAsState()
    val isProcessing by assistantRepository.isProcessing.collectAsState()
    val listState = rememberLazyListState()

    var inputMessage by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf("Himalayas") }

    val suggestedPrompts = remember(selectedRegion) {
        assistantRepository.getSuggestedPrompts(selectedRegion)
    }

    LaunchedEffect(conversation.size) {
        if (conversation.isNotEmpty()) {
            listState.animateScrollToItem(conversation.size - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(AranyaForestGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AranyaIcons.Leaf,
                        contentDescription = "Aranya Logo",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Aranya",
                    fontFamily = SerifFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AranyaForestGreenDark
                )
            }

            Text(
                text = "Ask Aranya",
                fontFamily = SerifFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = AranyaForestGreenDark
            )

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AranyaSurface)
                    .border(1.dp, AranyaCardBorder, CircleShape)
                    .clickable(onClick = onNavigateToSettings),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AranyaIcons.SettingsGear,
                    contentDescription = "Settings",
                    tint = AranyaTextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Region and Mode Status Pills Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Location indicator pill
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AranyaSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AranyaIcons.LocationOn,
                        contentDescription = null,
                        tint = AranyaForestGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$selectedRegion >",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AranyaForestGreenDark
                    )
                }
            }

            // Offline mode indicator pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(AranyaMintTint)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(AranyaSuccess)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Offline mode",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AranyaForestGreen
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Center Content Area: Either Initial Suggestions or Conversation
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (conversation.isEmpty()) {
                // Initial prompt hero state matching Figma image
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        Spacer(modifier = Modifier.height(14.dp))

                        // Large sparkles badge
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(AranyaForestGreen),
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
                            text = "DOWNLOADED KNOWLEDGE · ${selectedRegion.uppercase()}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.3.sp,
                            color = AranyaSage
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "What can I help you\nprepare for?",
                            fontFamily = SerifFamily,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = AranyaForestGreenDark,
                            lineHeight = 34.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Answers use your installed regional pack. I won't claim to know live weather, closures, or conditions while offline.",
                            fontSize = 12.sp,
                            color = AranyaTextSecondary,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )

                        Spacer(modifier = Modifier.height(28.dp))
                    }

                    // Suggested quick prompt cards
                    items(suggestedPrompts) { prompt ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AranyaSurface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    coroutineScope.launch {
                                        assistantRepository.sendUserMessage(prompt, selectedRegion)
                                    }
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
                                    color = AranyaTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = AranyaIcons.ArrowForward,
                                    contentDescription = null,
                                    tint = AranyaForestGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Active Chat Conversation
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(conversation) { msg ->
                        ChatBubbleItem(message = msg)
                    }

                    if (isProcessing) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = AranyaForestGreen,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Extracting verified regional knowledge...",
                                    fontSize = 12.sp,
                                    color = AranyaTextSecondary
                                )
                            }
                        }
                    }

                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Clear conversation",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AranyaTextMuted,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { assistantRepository.clearChat() }
                                    .padding(6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Message Input Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = AranyaSurface,
            shadowElevation = 8.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputMessage,
                    onValueChange = { inputMessage = it },
                    placeholder = {
                        Text(
                            text = "Ask about your trip...",
                            fontSize = 14.sp,
                            color = AranyaTextMuted
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AranyaMintTintLight,
                        unfocusedContainerColor = AranyaMintTintLight,
                        focusedBorderColor = AranyaForestGreen,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                // Send Button in green circle
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (inputMessage.isNotBlank()) AranyaForestGreen else AranyaMintTint
                        )
                        .clickable(enabled = inputMessage.isNotBlank()) {
                            val textToSend = inputMessage.trim()
                            inputMessage = ""
                            coroutineScope.launch {
                                assistantRepository.sendUserMessage(textToSend, selectedRegion)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AranyaIcons.Send,
                        contentDescription = "Send",
                        tint = if (inputMessage.isNotBlank()) Color.White else AranyaSage,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(message: ChatMessage) {
    val isUser = message.sender == MessageSender.USER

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
            color = if (isUser) AranyaForestGreen else AranyaSurface,
            border = if (isUser) null else androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(if (isUser) 0.82f else 0.94f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = message.text,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = if (isUser) Color.White else AranyaTextPrimary
                )

                // If citations exist (grounded RAG chunks)
                if (message.citations.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    message.citations.forEach { citation ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AranyaMintTintLight,
                            border = androidx.compose.foundation.BorderStroke(1.dp, AranyaMintTint),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "Grounding: ${citation.section}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AranyaForestGreen
                                )
                                Text(
                                    text = citation.snippet,
                                    fontSize = 10.sp,
                                    color = AranyaTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

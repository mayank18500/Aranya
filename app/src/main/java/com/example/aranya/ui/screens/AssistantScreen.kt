package com.example.aranya.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.example.aranya.data.model.ChatMessage
import com.example.aranya.data.model.ChatAttachment
import com.example.aranya.data.model.MessageSender
import com.example.aranya.data.model.ModelInstallState
import com.example.aranya.data.model.OnDeviceModelUiState
import com.example.aranya.data.repository.AssistantModelStatus
import com.example.aranya.data.repository.AssistantRepository
import com.example.aranya.data.repository.DownloadTriggerResult
import com.example.aranya.data.repository.ModelRepository
import com.example.aranya.data.repository.ModelStatusType
import com.example.aranya.data.repository.displayName
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.theme.aranyaColors
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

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
    modelRepository: ModelRepository? = null,
    onNavigateToOfflineModels: () -> Unit = {},
    initialRegion: String = "Himalayas",
    pendingPrompt: String? = null,
    onConsumePendingPrompt: () -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    val conversation by assistantRepository.conversation.collectAsState()
    val isProcessing by assistantRepository.isProcessing.collectAsState()
    val modelStatus by assistantRepository.modelStatus.collectAsState()
    val aiModels by (modelRepository?.models?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val textModelState = aiModels.firstOrNull { !it.spec.isVision }
    val visionModelState = aiModels.firstOrNull { it.spec.isVision }
    val listState = rememberLazyListState()

    var inputMessage by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf(initialRegion) }
    var showRegionMenu by remember { mutableStateOf(false) }
    var selectedAttachment by remember { mutableStateOf<ChatAttachment?>(null) }
    var attachmentError by remember { mutableStateOf<String?>(null) }
    var showVisionModelDialog by remember { mutableStateOf(false) }
    var wifiConfirmModel by remember { mutableStateOf<OnDeviceModelUiState?>(null) }
    var storageWarningMessage by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    var pendingDownloadRequest by remember { mutableStateOf<Pair<OnDeviceModelUiState, Boolean>?>(null) }
    var askedNotificationPermission by remember { mutableStateOf(false) }

    fun startDownloadNow(target: OnDeviceModelUiState, bypassWifi: Boolean) {
        val repo = modelRepository ?: return
        when (repo.startDownload(target.spec.id, bypassWifiCheck = bypassWifi)) {
            DownloadTriggerResult.STARTED -> Unit
            DownloadTriggerResult.NEEDS_WIFI_CONFIRMATION -> {
                wifiConfirmModel = target
            }
            DownloadTriggerResult.INSUFFICIENT_STORAGE -> {
                storageWarningMessage =
                    "Not enough free storage on this device to download ${target.spec.title}."
            }
            DownloadTriggerResult.ALREADY_DOWNLOADING -> Unit
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        val pending = pendingDownloadRequest
        pendingDownloadRequest = null
        if (pending != null) {
            startDownloadNow(pending.first, pending.second)
        }
    }

    fun triggerModelDownload(target: OnDeviceModelUiState, bypassWifi: Boolean) {
        val shouldAskNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedNotificationPermission &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (shouldAskNotification) {
            askedNotificationPermission = true
            pendingDownloadRequest = target to bypassWifi
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startDownloadNow(target, bypassWifi)
        }
    }
    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) selectedAttachment = ChatAttachment(uri.toString(), context.displayName(uri), context.contentResolver.getType(uri) ?: "image/*")
    }
    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = context.displayName(uri)
            val mime = context.contentResolver.getType(uri) ?: ""
            val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
            if (extension in setOf("pdf", "txt") || mime in setOf("application/pdf", "text/plain")) {
                selectedAttachment = ChatAttachment(uri.toString(), name, if (extension == "pdf" || mime == "application/pdf") "application/pdf" else "text/plain")
                attachmentError = null
            } else attachmentError = "Choose a PDF or TXT document."
        }
    }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraCapture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        val uri = pendingCameraUri
        if (captured && uri != null) selectedAttachment = ChatAttachment(uri.toString(), "Camera photo.jpg", "image/jpeg")
        else uri?.let { context.contentResolver.delete(it, null, null) }
        pendingCameraUri = null
    }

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
        val attachment = selectedAttachment
        if ((trimmed.isEmpty() && attachment == null) || isProcessing) return
        inputMessage = ""
        selectedAttachment = null
        attachmentError = null
        coroutineScope.launch {
            assistantRepository.sendUserMessage(trimmed.ifBlank { "Please inspect this attachment and tell me what is important." }, selectedRegion, attachment)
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

                        if (textModelState != null && textModelState.status != ModelInstallState.INSTALLED) {
                            Spacer(modifier = Modifier.height(18.dp))
                            InlineTextModelSetupCard(
                                modelState = textModelState,
                                onDownloadClick = { triggerModelDownload(textModelState, bypassWifi = false) },
                                onCancelClick = { modelRepository?.cancelDownload(textModelState.spec.id) },
                                onManageModels = onNavigateToOfflineModels
                            )
                        }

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
                if (conversation.isNotEmpty() &&
                    textModelState != null &&
                    (textModelState.status.isActiveTransfer || textModelState.status == ModelInstallState.PAUSED)
                ) {
                    val activeDownload = textModelState
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val stageLabel = when (activeDownload.status) {
                                ModelInstallState.PREPARING -> "Preparing ${activeDownload.spec.title}..."
                                ModelInstallState.PAUSED -> "Paused ${activeDownload.spec.title} · ${(activeDownload.progress * 100).toInt()}%"
                                ModelInstallState.VERIFYING -> "Verifying ${activeDownload.spec.title}..."
                                ModelInstallState.INITIALIZING -> "Initializing ${activeDownload.spec.title}..."
                                else -> "Downloading ${activeDownload.spec.title} · ${(activeDownload.progress * 100).toInt()}%"
                            }
                            Text(
                                text = stageLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            if (activeDownload.status == ModelInstallState.PAUSED) {
                                Text(
                                    text = "Resume",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { triggerModelDownload(activeDownload, bypassWifi = false) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            } else if (activeDownload.status == ModelInstallState.DOWNLOADING) {
                                Text(
                                    text = "Pause",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { modelRepository?.pauseDownload(activeDownload.spec.id) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { modelRepository?.cancelDownload(activeDownload.spec.id) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        if (activeDownload.status == ModelInstallState.PREPARING ||
                            activeDownload.status == ModelInstallState.VERIFYING ||
                            activeDownload.status == ModelInstallState.INITIALIZING
                        ) {
                            LinearProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.aranyaColors.sandTint,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        } else {
                            LinearProgressIndicator(
                                progress = { activeDownload.progress },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.aranyaColors.sandTint,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }
                if (isProcessing && conversation.lastOrNull()?.sender != MessageSender.USER) {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 1.8.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Preparing your request offline…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                selectedAttachment?.let { attachment ->
                    AttachmentChip(
                        attachment = attachment,
                        onRemove = { selectedAttachment = null },
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                    )
                }
                attachmentError?.let { error ->
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IconButton(
                        enabled = !isProcessing,
                        onClick = {
                            attachmentError = null
                            if (visionModelState != null && visionModelState.status != ModelInstallState.INSTALLED) {
                                showVisionModelDialog = true
                                return@IconButton
                            }
                            val file = File(context.cacheDir, "assistant/capture_${System.currentTimeMillis()}.jpg")
                            try {
                                file.parentFile?.mkdirs()
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                                pendingCameraUri = uri
                                cameraCapture.launch(uri)
                            } catch (_: ActivityNotFoundException) {
                                attachmentError = "No camera app is available on this device."
                            } catch (_: Exception) {
                                attachmentError = "The camera could not be opened."
                            }
                        }
                    ) { Icon(AranyaIcons.Camera, contentDescription = "Take photo", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    IconButton(enabled = !isProcessing, onClick = {
                        attachmentError = null
                        if (visionModelState != null && visionModelState.status != ModelInstallState.INSTALLED) {
                            showVisionModelDialog = true
                            return@IconButton
                        }
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Icon(AranyaIcons.Gallery, contentDescription = "Choose photo", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    IconButton(enabled = !isProcessing, onClick = {
                        attachmentError = null
                        documentPicker.launch(arrayOf("application/pdf", "text/plain"))
                    }) { Icon(AranyaIcons.Document, contentDescription = "Choose PDF or TXT", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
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

                    val canSend = (inputMessage.isNotBlank() || selectedAttachment != null) && !isProcessing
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

    if (showVisionModelDialog && visionModelState != null) {
        val displayTotal = if (visionModelState.totalBytes > 0L) {
            visionModelState.totalBytes
        } else {
            visionModelState.spec.approxSizeMb.toLong() * 1024L * 1024L
        }
        val inTransferOrPaused =
            visionModelState.status.isActiveTransfer || visionModelState.status == ModelInstallState.PAUSED
        AlertDialog(
            onDismissRequest = { showVisionModelDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = when (visionModelState.status) {
                        ModelInstallState.PREPARING -> "Preparing ${visionModelState.spec.title}"
                        ModelInstallState.DOWNLOADING -> "Downloading ${visionModelState.spec.title}"
                        ModelInstallState.PAUSED -> "${visionModelState.spec.title} paused"
                        ModelInstallState.VERIFYING -> "Verifying ${visionModelState.spec.title}"
                        ModelInstallState.INITIALIZING -> "Initializing ${visionModelState.spec.title}"
                        else -> "Vision model required"
                    },
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column {
                    if (inTransferOrPaused) {
                        Text(
                            text = when (visionModelState.status) {
                                ModelInstallState.PREPARING -> "Connecting to model repository..."
                                ModelInstallState.VERIFYING -> "Verifying downloaded model file..."
                                ModelInstallState.INITIALIZING -> "Loading model into LiteRT-LM runtime..."
                                ModelInstallState.PAUSED -> "Paused at ${formatModelBytes(visionModelState.downloadedBytes)} / ${formatModelBytes(displayTotal)} (${(visionModelState.progress * 100).toInt()}%)"
                                else -> "${formatModelBytes(visionModelState.downloadedBytes)} / ${formatModelBytes(displayTotal)} (${(visionModelState.progress * 100).toInt()}%)"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (visionModelState.status == ModelInstallState.DOWNLOADING ||
                            visionModelState.status == ModelInstallState.PAUSED
                        ) {
                            LinearProgressIndicator(
                                progress = { visionModelState.progress },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.aranyaColors.sandTint,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        } else {
                            LinearProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.aranyaColors.sandTint,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }
                    } else {
                        Text(
                            text = "Camera and photo questions run offline with ${visionModelState.spec.title} (~2.6 GB). Download it to your device to inspect trail photos.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (visionModelState.status == ModelInstallState.ERROR && visionModelState.errorMessage != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = visionModelState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.aranyaColors.danger
                            )
                        }
                    }
                }
            },
            confirmButton = {
                when {
                    visionModelState.status == ModelInstallState.PAUSED -> {
                        TextButton(
                            onClick = { triggerModelDownload(visionModelState, bypassWifi = false) }
                        ) {
                            Text(
                                text = "Resume",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    visionModelState.status.isActiveTransfer -> {
                        TextButton(onClick = { showVisionModelDialog = false }) {
                            Text("Hide", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    else -> {
                        TextButton(
                            onClick = { triggerModelDownload(visionModelState, bypassWifi = false) }
                        ) {
                            Text(
                                text = if (visionModelState.status == ModelInstallState.ERROR) {
                                    "Retry (~2.6 GB)"
                                } else {
                                    "Download (~2.6 GB)"
                                },
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            dismissButton = {
                if (inTransferOrPaused) {
                    TextButton(
                        onClick = {
                            modelRepository?.cancelDownload(visionModelState.spec.id)
                            showVisionModelDialog = false
                        }
                    ) {
                        Text("Cancel download", color = MaterialTheme.aranyaColors.danger)
                    }
                } else {
                    TextButton(
                        onClick = {
                            showVisionModelDialog = false
                            onNavigateToOfflineModels()
                        }
                    ) {
                        Text("Manage models", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        )
    }

    wifiConfirmModel?.let { target ->
        AlertDialog(
            onDismissRequest = { wifiConfirmModel = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Download on mobile data?",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                val sizeLabel = if (target.spec.approxSizeMb >= 1024) {
                    String.format(Locale.US, "%.1f GB", target.spec.approxSizeMb / 1024f)
                } else {
                    "${target.spec.approxSizeMb} MB"
                }
                Text(
                    text = "Wi-Fi-only downloads are enabled in Settings. ${target.spec.title} is about $sizeLabel.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        wifiConfirmModel = null
                        triggerModelDownload(target, bypassWifi = true)
                    }
                ) {
                    Text(
                        text = "Download anyway",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { wifiConfirmModel = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    storageWarningMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { storageWarningMessage = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text("Not enough storage", style = MaterialTheme.typography.headlineMedium)
            },
            text = {
                Text(msg, style = MaterialTheme.typography.bodyMedium)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        storageWarningMessage = null
                        onNavigateToOfflineModels()
                    }
                ) {
                    Text("Manage storage", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { storageWarningMessage = null }) {
                    Text("Close", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }
}

@Composable
private fun InlineTextModelSetupCard(
    modelState: OnDeviceModelUiState,
    onDownloadClick: () -> Unit,
    onCancelClick: () -> Unit,
    onManageModels: () -> Unit
) {
    val displayTotal = if (modelState.totalBytes > 0L) {
        modelState.totalBytes
    } else {
        modelState.spec.approxSizeMb.toLong() * 1024L * 1024L
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.aranyaColors.sandTintSoft,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ON-DEVICE AI MODEL",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.aranyaColors.textMuted
                )
                Text(
                    text = "All models →",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onManageModels)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${modelState.spec.title} (~${modelState.spec.approxSizeMb} MB)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.aranyaColors.headingColor
            )
            Spacer(modifier = Modifier.height(3.dp))
            when (modelState.status) {
                ModelInstallState.PREPARING,
                ModelInstallState.VERIFYING,
                ModelInstallState.INITIALIZING -> {
                    Text(
                        text = when (modelState.status) {
                            ModelInstallState.PREPARING -> "Preparing download..."
                            ModelInstallState.VERIFYING -> "Verifying model file..."
                            else -> "Initializing model on LiteRT-LM..."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.aranyaColors.sandTint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                }
                ModelInstallState.DOWNLOADING -> {
                    Text(
                        text = "Downloading ${formatModelBytes(modelState.downloadedBytes)} / ${formatModelBytes(displayTotal)} (${(modelState.progress * 100).toInt()}%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { modelState.progress },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.aranyaColors.sandTint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Continues in background if you switch apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.aranyaColors.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onCancelClick) {
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                ModelInstallState.PAUSED -> {
                    Text(
                        text = "Paused · ${formatModelBytes(modelState.downloadedBytes)} / ${formatModelBytes(displayTotal)} (${(modelState.progress * 100).toInt()}%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.aranyaColors.warning
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.aranyaColors.brandGreen)
                                .clickable(onClick = onDownloadClick)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Play,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Resume",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                        TextButton(onClick = onCancelClick) {
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                ModelInstallState.ERROR -> {
                    Text(
                        text = modelState.errorMessage ?: "Download failed. Tap Retry to continue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.aranyaColors.danger
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDownloadClick)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AranyaIcons.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Retry download",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                else -> {
                    Text(
                        text = "Download directly inside Aranya for offline AI chat and PDF/TXT reading.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.aranyaColors.brandGreen)
                            .clickable(onClick = onDownloadClick)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AranyaIcons.Download,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Download model",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

private fun formatModelBytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.0f MB", mb)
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
                Column {
                    if (message.attachmentUri != null) {
                        if (message.attachmentMimeType?.startsWith("image/") == true) {
                            AttachmentImage(message.attachmentUri, Modifier.fillMaxWidth().heightIn(max = 210.dp).clip(RoundedCornerShape(10.dp)))
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(AranyaIcons.Document, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text(message.attachmentName ?: "Document", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(message.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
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

@Composable
private fun AttachmentChip(attachment: ChatAttachment, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.aranyaColors.sandTintSoft).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (attachment.mimeType.startsWith("image/")) AttachmentImage(attachment.uri, Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)))
        else Icon(AranyaIcons.Document, contentDescription = null, modifier = Modifier.padding(horizontal = 12.dp).size(32.dp), tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(attachment.displayName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (attachment.mimeType.startsWith("image/")) "Image ready" else "${attachment.mimeType.substringAfter('/').uppercase()} · ready", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onRemove) { Icon(AranyaIcons.Close, contentDescription = "Remove attachment") }
    }
}

@Composable
private fun AttachmentImage(uri: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val parsed = uri.toUri()
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 900) sample *= 2
                val options = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.RGB_565 }
                context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, options) }
            }.getOrNull()
        }
    }
    if (bitmap != null) androidx.compose.foundation.Image(bitmap!!.asImageBitmap(), contentDescription = "Attached image", modifier = modifier)
    else Box(modifier.background(MaterialTheme.aranyaColors.sandTint), contentAlignment = Alignment.Center) { Text("Image", style = MaterialTheme.typography.labelSmall) }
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

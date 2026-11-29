package com.example.ui.ai

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AreaPhoto
import com.example.ui.components.ImageUtils
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "PhotoAiDialog"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PhotoAiDialog(
    photo: AreaPhoto,
    onDismiss: () -> Unit,
    onAppendNotes: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0 = AI Intelligence, 1 = In-App Web Search
    var customQuestion by remember { mutableStateOf("") }
    var lastSubmittedQuestion by remember { mutableStateOf<String?>(null) }
    var aiResponseText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var isAppended by remember { mutableStateOf(false) }
    var responseSource by remember { mutableStateOf<String?>(null) }

    // In-App Web Search state
    val defaultSearchQuery = remember(photo) {
        photo.caption.ifBlank { photo.category }.trim()
    }
    var webSearchQuery by remember { mutableStateOf(defaultSearchQuery) }
    var currentWebUrl by remember {
        mutableStateOf("https://www.google.com/search?q=" + Uri.encode(defaultSearchQuery))
    }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var isWebLoading by remember { mutableStateOf(false) }

    val bitmap: Bitmap? = remember(photo.imageBase64) {
        if (photo.imageBase64.isNotBlank()) ImageUtils.base64ToBitmap(photo.imageBase64) else null
    }

    fun executeInAppSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        webSearchQuery = trimmed
        currentWebUrl = "https://www.google.com/search?q=" + Uri.encode(trimmed)
        webViewInstance?.loadUrl(currentWebUrl)
        selectedTabIndex = 1 // Switch to In-App Web Search tab
    }

    fun askAi(promptText: String) {
        val trimmed = promptText.trim()
        if (trimmed.isBlank()) return

        lastSubmittedQuestion = trimmed
        isLoading = true
        aiResponseText = ""
        isAppended = false
        responseSource = null
        selectedTabIndex = 0 // Show AI Intelligence tab

        // Also prepare the in-app web search query in parallel
        webSearchQuery = trimmed
        currentWebUrl = "https://www.google.com/search?q=" + Uri.encode(webSearchQuery)
        webViewInstance?.loadUrl(currentWebUrl)

        coroutineScope.launch {
            var cloudSucceeded = false
            try {
                // Tier 1: Multimodal Firebase AI Logic with Gemini 3.8 Flash streaming
                val model = Firebase.ai.generativeModel("gemini-3.8-flash")
                val fullPrompt = buildString {
                    append("You are Gemini, a world-class AI search engine and universal intelligent assistant. ")
                    append("Answer the user's question directly, accurately, and comprehensively on ANY topic whatever the user asks (including science, health/medicine, history, coding, recipes, general knowledge, math, everyday questions, etc.).\n\n")
                    append("User Question: $trimmed\n\n")
                    append("Photo Context (optional reference): Caption='${photo.caption}', Area='${photo.area}', Category='${photo.category}'")
                    if (photo.notes.isNotBlank()) append(", Notes='${photo.notes}'")
                    append(".\nImportant instructions: If the user's question relates to the attached photo or item, inspect the photo details carefully. If the user's question is a general question (unrelated to the photo), answer the general question thoroughly, brilliantly, and directly as Gemini without forcing any reference to the photo!\n")
                    append("Format your answer with clear markdown headings, bullet points, and helpful formatting.")
                }

                val accumulated = StringBuilder()
                withTimeout(35_000L) {
                    val multimodalContent = content {
                        if (bitmap != null) {
                            image(bitmap)
                        }
                        text(fullPrompt)
                    }
                    model.generateContentStream(multimodalContent).collect { chunk ->
                        val part = chunk.text.orEmpty()
                        if (part.isNotEmpty()) {
                            accumulated.append(part)
                            aiResponseText = accumulated.toString()
                            responseSource = "Gemini Multimodal Cloud"
                            cloudSucceeded = true
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Firebase AI generation timed out, using fallback", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Firebase AI note: ${e.localizedMessage}")
            }

            // Tier 2: Resilient Deep-Knowledge On-Device Engine
            if (!cloudSucceeded || aiResponseText.isBlank()) {
                val smartAnswer = PhotoLensAiEngine.generatePhotoAnalysis(trimmed, photo)
                aiResponseText = smartAnswer
                responseSource = "HomeKeep Smart Assistant"
            }
            isLoading = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.93f)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Gemini AI & Search Engine",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${photo.area} • ${photo.category.ifBlank { "General" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_photo_ai_dialog")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Top Mode Tabs (AI vs In-App Web Search)
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI Knowledge", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        },
                        modifier = Modifier.testTag("tab_ai_knowledge")
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Search In App", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        },
                        modifier = Modifier.testTag("tab_in_app_web_search")
                    )
                }

                // TAB 0: AI KNOWLEDGE VIEW
                if (selectedTabIndex == 0) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(14.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Photo Snapshot Preview Card
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = "Photo thumbnail",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = photo.caption.ifBlank { "${photo.area} Item" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (photo.notes.isNotBlank()) {
                                        Text(
                                            text = photo.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))
                                    FilledTonalButton(
                                        onClick = {
                                            val query = photo.caption.ifBlank { photo.category }.trim()
                                            executeInAppSearch(query)
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(28.dp).testTag("quick_search_in_app_button")
                                    ) {
                                        Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Search Web In App", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Quick 1-Tap Inquiry Chips
                        Text(
                            text = "Quick Topics:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val quickPrompts = listOf(
                                "🔍 Identify & analyze item" to "Identify what is in this photo, check specifications and key characteristics",
                                "📖 Find user manual & specs" to "How do I find the user manual, model number and technical specifications?",
                                "🔧 Troubleshooting & repairs" to "What are common troubleshooting issues, fixes, and error codes?",
                                "🛒 Replacement parts & pricing" to "Where to buy replacement parts, filters, and price ranges?",
                                "🧹 Cleaning & maintenance" to "What are safe cleaning routines, descaling steps, and products to use?",
                                "🎨 Paint & finish guide" to "Guide for paint color matching, sheen selection and wall touch-ups"
                            )

                            quickPrompts.forEach { (label, fullQuery) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                                    modifier = Modifier
                                        .clickable {
                                            customQuestion = label.substringAfter(" ")
                                            askAi(fullQuery)
                                        }
                                        .padding(vertical = 2.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // AI Output Card
                        if (isLoading) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(32.dp), color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Analyzing visual data & gathering actionable intelligence...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else if (aiResponseText.isNotBlank()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("photo_ai_response_card"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        responseSource?.let { src ->
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                            ) {
                                                Text(
                                                    text = "⚡ $src",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            IconButton(
                                                onClick = {
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    clipboard.setPrimaryClip(ClipData.newPlainText("Photo AI Guidance", aiResponseText))
                                                    Toast.makeText(context, "Copied to clipboard!", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ContentCopy,
                                                    contentDescription = "Copy text",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    lastSubmittedQuestion?.let { q ->
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Q: $q",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    SelectionContainer {
                                        Text(
                                            text = aiResponseText,
                                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Action Buttons
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                onAppendNotes(aiResponseText)
                                                isAppended = true
                                                Toast.makeText(context, "Saved to photo notes!", Toast.LENGTH_SHORT).show()
                                            },
                                            enabled = !isAppended,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("append_to_photo_notes_button"),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isAppended) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary
                                            )
                                        ) {
                                            Icon(
                                                imageVector = if (isAppended) Icons.Default.Check else Icons.AutoMirrored.Filled.PlaylistAdd,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (isAppended) "Saved to Notes" else "Save to Notes", fontSize = 12.sp)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                val q = lastSubmittedQuestion ?: photo.caption.ifBlank { photo.category }
                                                executeInAppSearch(q)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("switch_to_in_app_search_button"),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Search In App", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        } else {
                            // Initial State Card
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QuestionAnswer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Ask AI or Search Information In App",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Search manuals, specifications, model numbers, parts, maintenance tips, or any custom query right here without leaving the app.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                // TAB 1: IN-APP WEB SEARCH EMBEDDED BROWSER
                if (selectedTabIndex == 1) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        // In-App Browser Control Bar
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (webViewInstance?.canGoBack() == true) {
                                                webViewInstance?.goBack()
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                                    }

                                    IconButton(
                                        onClick = {
                                            if (webViewInstance?.canGoForward() == true) {
                                                webViewInstance?.goForward()
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward", modifier = Modifier.size(18.dp))
                                    }

                                    IconButton(
                                        onClick = { webViewInstance?.reload() },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Reload", modifier = Modifier.size(18.dp))
                                    }

                                    // Search Bar in browser
                                    OutlinedTextField(
                                        value = webSearchQuery,
                                        onValueChange = { webSearchQuery = it },
                                        placeholder = { Text("Search information in app...", fontSize = 12.sp) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("in_app_web_search_field"),
                                        shape = RoundedCornerShape(10.dp),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = {
                                            if (webSearchQuery.isNotBlank()) {
                                                currentWebUrl = if (webSearchQuery.startsWith("http://") || webSearchQuery.startsWith("https://")) {
                                                    webSearchQuery
                                                } else {
                                                    "https://www.google.com/search?q=" + Uri.encode(webSearchQuery)
                                                }
                                                webViewInstance?.loadUrl(currentWebUrl)
                                            }
                                        })
                                    )

                                    IconButton(
                                        onClick = {
                                            if (webSearchQuery.isNotBlank()) {
                                                currentWebUrl = "https://www.google.com/search?q=" + Uri.encode(webSearchQuery)
                                                webViewInstance?.loadUrl(currentWebUrl)
                                            }
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }

                                // Quick in-app search keyword pills
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val baseItem = photo.caption.ifBlank { photo.category }.trim()
                                    val shortcuts = listOf(
                                        "Search Item" to baseItem,
                                        "Uses & Info" to "$baseItem uses".trim(),
                                        "Reviews" to "$baseItem reviews".trim(),
                                        "Images" to "$baseItem images".trim(),
                                        "Manual / Specs" to "$baseItem manual specs".trim()
                                    )
                                    shortcuts.forEach { (name, query) ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                            modifier = Modifier.clickable {
                                                webSearchQuery = query
                                                currentWebUrl = "https://www.google.com/search?q=" + Uri.encode(query)
                                                webViewInstance?.loadUrl(currentWebUrl)
                                            }
                                        ) {
                                            Text(
                                                text = name,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Embedded WebView Container
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        settings.apply {
                                            javaScriptEnabled = true
                                            domStorageEnabled = true
                                            loadWithOverviewMode = true
                                            useWideViewPort = true
                                            builtInZoomControls = true
                                            displayZoomControls = false
                                            setSupportZoom(true)
                                        }
                                        webViewClient = object : WebViewClient() {
                                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                                isWebLoading = true
                                                super.onPageStarted(view, url, favicon)
                                            }

                                            override fun onPageFinished(view: WebView?, url: String?) {
                                                isWebLoading = false
                                                super.onPageFinished(view, url)
                                            }

                                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                                // Stay inside the in-app WebView
                                                return false
                                            }
                                        }
                                        webChromeClient = WebChromeClient()
                                        loadUrl(currentWebUrl)
                                        webViewInstance = this
                                    }
                                },
                                update = { webView ->
                                    webViewInstance = webView
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("in_app_web_view")
                            )

                            if (isWebLoading) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(6.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Loading in-app search results...", fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                }
                            }
                        }

                        // Bottom bar in Web View to save current info to Photo Notes
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        val currentUrl = webViewInstance?.url ?: currentWebUrl
                                        val infoToSave = "🌐 In-App Search Reference:\nQuery: $webSearchQuery\nURL: $currentUrl"
                                        onAppendNotes(infoToSave)
                                        Toast.makeText(context, "Saved link to photo notes!", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).testTag("save_web_info_to_notes_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save Page/Link to Notes", fontSize = 12.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        selectedTabIndex = 0
                                        customQuestion = webSearchQuery
                                        askAi(webSearchQuery)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ask AI This Query", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Bottom Query Input Row (Always visible in AI tab)
                if (selectedTabIndex == 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customQuestion,
                                onValueChange = { customQuestion = it },
                                placeholder = { Text("Ask Gemini any question or search...", fontSize = 13.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("photo_ai_query_input"),
                                shape = RoundedCornerShape(14.dp),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = {
                                    if (customQuestion.isNotBlank()) {
                                        askAi(customQuestion)
                                    }
                                })
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            IconButton(
                                onClick = {
                                    if (customQuestion.isNotBlank()) {
                                        askAi(customQuestion)
                                    }
                                },
                                enabled = customQuestion.isNotBlank() && !isLoading,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (customQuestion.isNotBlank() && !isLoading) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .testTag("send_photo_ai_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Search & Ask AI",
                                    tint = if (customQuestion.isNotBlank() && !isLoading) Color.White else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.AiChatMessageDoc
import com.example.model.AiGlobalSettingsDoc
import com.example.model.Course
import com.example.model.LearningAnalyticsDoc
import com.example.ui.components.SyntaxHighlightedCodeBlock
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralHeart
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VioletGem

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiTeacherScreen(
    strings: AppStrings,
    lang: String,
    userGems: Long,
    currentCourse: Course,
    chatHistory: List<AiChatMessageDoc>,
    streamingReply: String?,
    aiChatBusy: Boolean,
    analytics: LearningAnalyticsDoc,
    aiSettings: AiGlobalSettingsDoc,
    onSendChat: (message: String, codeSnippet: String, course: Course) -> Unit,
    onClearChat: () -> Unit
) {
    var showSmartSummary by remember { mutableStateOf(false) }
    var messageInput by remember { mutableStateOf("") }
    var codeSnippetInput by remember { mutableStateOf("") }
    var showCodeField by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val totalItems = chatHistory.size + (if (streamingReply != null) 1 else 0)
    LaunchedEffect(totalItems) {
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    val quickPrompts = remember(lang, currentCourse.id) {
        when (lang) {
            "bn" -> listOf(
                "${currentCourse.languageKey} একদম শুরু থেকে বুঝিয়ে দিন",
                "লুপ (Loop) কীভাবে কাজ করে উদাহরণসহ বলুন",
                "একটি সহজ প্র্যাকটিস উদাহরণ দিন",
                "আমার কোডের ভুল খুঁজে ঠিক করে দিন"
            )
            "hi" -> listOf(
                "${currentCourse.languageKey} बिल्कुल शुरुआत से समझाएँ",
                "लूप (Loop) उदाहरण के साथ समझाएँ",
                "एक आसान प्रैक्टिस उदाहरण दें",
                "मेरे कोड की गलती सुधारें"
            )
            else -> listOf(
                "Explain ${currentCourse.languageKey} fundamentals step-by-step",
                "Explain loops and functions with a short example",
                "Give me a quick coding practice prompt",
                "Review and debug my code snippet"
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // Top Lingo Assistant Header with Gems/Coins Balance
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(VioletGem.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VioletGem)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = strings.aiTeacherTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${currentCourse.title.get(lang)} • 1 Gem / reply",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VioletGem.copy(alpha = 0.14f),
                                modifier = Modifier.testTag("assistant_gems_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Diamond,
                                        contentDescription = strings.gemsLabel,
                                        tint = VioletGem,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "$userGems",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = VioletGem,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Surface(
                                onClick = { showSmartSummary = !showSmartSummary },
                                shape = RoundedCornerShape(12.dp),
                                color = CyanSecondary.copy(alpha = 0.14f),
                                modifier = Modifier.testTag("toggle_smart_coach_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Psychology,
                                        contentDescription = strings.smartLearningTitle,
                                        tint = CyanSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${analytics.averageAccuracyPct}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CyanSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showSmartSummary) {
                        SmartLearningCoachBanner(
                            strings = strings,
                            analytics = analytics,
                            onAskAboutTopic = { weakTopic ->
                                messageInput = when (lang) {
                                    "bn" -> "$weakTopic বিষয়টি সহজ উদাহরণসহ ধাপে ধাপে বুঝিয়ে দিন।"
                                    "hi" -> "$weakTopic को आसान उदाहरण के साथ चरण-दर-चरण समझाएँ।"
                                    else -> "Explain $weakTopic clearly with a simple example."
                                }
                                showSmartSummary = false
                            }
                        )
                    }
                }
            }

            if (!aiSettings.aiEnabled) {
                Surface(
                    color = CoralHeart.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Lingo Assistant is temporarily paused by Administrator.",
                        color = CoralHeart,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else if (userGems < 1L) {
                Surface(
                    color = AmberGold.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = when (lang) {
                            "bn" -> "অ্যাসিস্ট্যান্ট ব্যবহার করতে কমপক্ষে ১টি জেম প্রয়োজন। লেসন বা দৈনিক মিশন শেষ করে জেম অর্জন করুন!"
                            "hi" -> "असिस्टेंट का उपयोग करने के लिए कम से कम 1 जेम चाहिए। पाठ या दैनिक मिशन पूरा करके जेम्स कमाएँ!"
                            else -> "You need at least 1 Gem to ask Lingo Assistant. Complete lessons or daily missions to earn more Gems!"
                        },
                        color = AmberGold,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Quick prompt strip & Clear button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickPrompts) { qp ->
                        AssistChip(
                            onClick = { messageInput = qp },
                            label = { Text(qp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
                if (chatHistory.isNotEmpty()) {
                    IconButton(onClick = onClearChat, modifier = Modifier.testTag("ai_clear_chat_btn")) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Clear Chat", tint = CoralHeart)
                    }
                }
            }

            // Chat Message Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (chatHistory.isEmpty() && streamingReply == null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = when (lang) {
                                        "bn" -> "লিঙ্গো অ্যাসিস্ট্যান্টকে যেকোনো কোডিং প্রশ্ন করুন!"
                                        "hi" -> "लिंगो असिस्टेंट से कोई भी कोडिंग प्रश्न पूछें!"
                                        else -> "Ask Lingo Assistant anything!"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary
                                )
                                Text(
                                    text = when (lang) {
                                        "bn" -> "প্রতিটি উত্তরে আপনার ব্যালেন্স থেকে ১টি জেম (কয়েন) ব্যবহার হবে। বাংলা, ইংরেজি বা হিন্দিতে প্রশ্ন করুন এবং নিচের কোড বাটন দিয়ে কোড যোগ করুন।"
                                        "hi" -> "प्रत्येक उत्तर में आपके बैलेंस से 1 जेम (कॉइन) उपयोग होगा। हिन्दी, अंग्रेजी या बंगाली में पूछें और नीचे दिए कोड बटन से कोड जोड़ें।"
                                        else -> "Each reply uses 1 Gem from your balance. Ask in English, বাংলা, or हिन्दी, and attach a code snippet below for line-by-line debugging."
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                items(chatHistory, key = { it.id.ifBlank { "${it.role}_${it.messageText.hashCode()}" } }) { msg ->
                    ChatBubbleItem(
                        assistantLabel = strings.aiTeacherTitle,
                        isUser = msg.role == "user",
                        text = msg.messageText,
                        codeSnippet = msg.codeSnippet,
                        isStreaming = false
                    )
                }

                if (streamingReply != null) {
                    item(key = "streaming_reply") {
                        ChatBubbleItem(
                            assistantLabel = strings.aiTeacherTitle,
                            isUser = false,
                            text = streamingReply.ifBlank { "Thinking..." },
                            codeSnippet = "",
                            isStreaming = true
                        )
                    }
                }
            }

            // Optional Code Attachment Box
            AnimatedVisibility(visible = showCodeField) {
                OutlinedTextField(
                    value = codeSnippetInput,
                    onValueChange = { codeSnippetInput = it },
                    label = { Text("Attach code snippet (optional)") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("ai_chat_code_input")
                )
            }

            // Input Composer
            Surface(
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { showCodeField = !showCodeField },
                        modifier = Modifier.testTag("ai_chat_attach_code_btn")
                    ) {
                        Icon(
                            Icons.Filled.Code,
                            contentDescription = "Attach Code",
                            tint = if (showCodeField || codeSnippetInput.isNotBlank()) CyanSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        placeholder = { Text("Ask Lingo Assistant (1 Gem)...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_chat_message_input")
                    )
                    Button(
                        onClick = {
                            val outgoing = messageInput
                            val snippet = codeSnippetInput
                            messageInput = ""
                            codeSnippetInput = ""
                            showCodeField = false
                            onSendChat(outgoing, snippet, currentCourse)
                        },
                        enabled = aiSettings.aiEnabled && !aiChatBusy && messageInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color(0xFF022C22)),
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_chat_send_btn")
                    ) {
                        if (aiChatBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color(0xFF022C22))
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmartLearningCoachBanner(
    strings: AppStrings,
    analytics: LearningAnalyticsDoc,
    onAskAboutTopic: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.smartLearningTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Pace: ${analytics.learningPace.replace("_", " ")} • ${analytics.masteredTopics.size} mastered",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary
                )
            }
            if (analytics.weakTopics.isNotEmpty()) {
                Text("Focus areas (tap to ask Assistant):", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    analytics.weakTopics.take(6).forEach { topic ->
                        AssistChip(
                            onClick = { onAskAboutTopic(topic) },
                            label = { Text(topic, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    assistantLabel: String,
    isUser: Boolean,
    text: String,
    codeSnippet: String,
    isStreaming: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) EmeraldPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isUser) {
                    Text(
                        text = if (isStreaming) "$assistantLabel • Typing..." else assistantLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = VioletGem,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(text = text, style = MaterialTheme.typography.bodyMedium)
                if (codeSnippet.isNotBlank()) {
                    SyntaxHighlightedCodeBlock(code = codeSnippet)
                }
            }
        }
    }
}

package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.AiTeacherService
import com.example.i18n.AppStrings
import com.example.model.AiConnectionStatus
import com.example.model.AiGlobalSettingsDoc
import com.example.model.AiUsageLogDoc
import com.example.model.Course
import com.example.model.UserProfile
import com.example.ui.theme.CoralHeart
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.VioletGem

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    strings: AppStrings,
    courses: List<Course>,
    adminUsers: List<UserProfile>,
    onLoadUsers: () -> Unit,
    onToggleSuspend: (String, Boolean) -> Unit,
    onCreateCourse: (id: String, title: String, subtitle: String, level: String, langKey: String) -> Unit,
    onAddLesson: (
        courseId: String,
        unitTitle: String,
        title: String,
        intro: String,
        explanation: String,
        codeExample: String,
        expectedOutput: String,
        xpReward: Int,
        questionPrompt: String,
        optionsCsv: String,
        correctAnswer: String,
        hint: String,
        questionExplanation: String
    ) -> Unit,
    onPublishAnnouncement: (title: String, message: String, badgeLabel: String) -> Unit,
    aiSettings: AiGlobalSettingsDoc = AiGlobalSettingsDoc(),
    aiUsageLogs: List<AiUsageLogDoc> = emptyList(),
    aiConnectionStatus: AiConnectionStatus = AiConnectionStatus.Idle,
    onLoadAiUsageLogs: () -> Unit = {},
    onSaveAiSettings: (
        model: String,
        enabled: Boolean,
        lessonLimit: Long,
        chatLimit: Long,
        quizLimit: Long,
        adaptiveDifficulty: Boolean
    ) -> Unit = { _, _, _, _, _, _ -> },
    onTestAiConnection: (model: String) -> Unit = {}
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onLoadUsers()
        onLoadAiUsageLogs()
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = EmeraldPrimary)
                Spacer(Modifier.width(8.dp))
                Text(strings.adminPanelTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }

            ScrollableTabRow(selectedTabIndex = tabIndex, edgePadding = 12.dp) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Users") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Courses") })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Lessons") })
                Tab(selected = tabIndex == 3, onClick = { tabIndex = 3 }, text = { Text("Broadcast") })
                Tab(
                    selected = tabIndex == 4,
                    onClick = {
                        tabIndex = 4
                        onLoadAiUsageLogs()
                    },
                    text = { Text(strings.aiControlTab) },
                    modifier = Modifier.testTag("admin_tab_ai_control")
                )
            }

            when (tabIndex) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    label = { Text("Search users by name or email") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onLoadUsers) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh users")
                                }
                            }
                        }
                        val filtered = adminUsers.filter {
                            searchQuery.isBlank() ||
                                it.displayName.contains(searchQuery, ignoreCase = true) ||
                                it.email.contains(searchQuery, ignoreCase = true) ||
                                it.username.contains(searchQuery, ignoreCase = true)
                        }
                        items(filtered, key = { it.userId }) { u ->
                            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${u.displayName} (@${u.username})", style = MaterialTheme.typography.titleSmall)
                                        Text("${u.email} • ${u.xp} XP • ${u.streakDays}d streak", style = MaterialTheme.typography.bodySmall)
                                    }
                                    OutlinedButton(
                                        onClick = { onToggleSuspend(u.userId, !u.isSuspended) }
                                    ) {
                                        Text(
                                            text = if (u.isSuspended) "Reactivate" else "Suspend",
                                            color = if (u.isSuspended) EmeraldPrimary else CoralHeart
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    var cId by remember { mutableStateOf("rust_beg") }
                    var cTitle by remember { mutableStateOf("") }
                    var cSubtitle by remember { mutableStateOf("") }
                    var cLevel by remember { mutableStateOf("beginner") }
                    var cLang by remember { mutableStateOf("rust") }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text("Publish New Course", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(value = cId, onValueChange = { cId = it }, label = { Text("Course ID (slug)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = cTitle, onValueChange = { cTitle = it }, label = { Text("Course Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = cSubtitle, onValueChange = { cSubtitle = it }, label = { Text("Subtitle") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = cLang, onValueChange = { cLang = it }, label = { Text("Language Key (e.g. python, rust)") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("beginner", "intermediate", "advanced").forEach { lvl ->
                                    FilterChip(selected = cLevel == lvl, onClick = { cLevel = lvl }, label = { Text(lvl) })
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    onCreateCourse(cId, cTitle, cSubtitle, cLevel, cLang)
                                    cTitle = ""
                                    cSubtitle = ""
                                },
                                enabled = cId.isNotBlank() && cTitle.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().testTag("admin_create_course_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Create & Publish Course")
                            }
                        }
                    }
                }

                2 -> {
                    var targetCourseId by remember { mutableStateOf(courses.firstOrNull()?.id ?: "python_beg") }
                    var unitTitle by remember { mutableStateOf("Unit: Bonus Challenges") }
                    var lTitle by remember { mutableStateOf("") }
                    var lIntro by remember { mutableStateOf("") }
                    var lCode by remember { mutableStateOf("print('Bonus!')") }
                    var lOut by remember { mutableStateOf("Bonus!") }
                    var qPrompt by remember { mutableStateOf("") }
                    var qOptions by remember { mutableStateOf("Option A, Option B, Option C") }
                    var qCorrect by remember { mutableStateOf("Option A") }
                    var qHint by remember { mutableStateOf("Review the code example.") }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Text("Add Lesson & Question to Course", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(value = targetCourseId, onValueChange = { targetCourseId = it }, label = { Text("Target Course ID (e.g. python_beg)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = unitTitle, onValueChange = { unitTitle = it }, label = { Text("Unit Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = lTitle, onValueChange = { lTitle = it }, label = { Text("Lesson Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = lIntro, onValueChange = { lIntro = it }, label = { Text("Lesson Intro & Explanation") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = lCode, onValueChange = { lCode = it }, label = { Text("Code Example") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = lOut, onValueChange = { lOut = it }, label = { Text("Expected Output") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = qPrompt, onValueChange = { qPrompt = it }, label = { Text("Quiz Question Prompt") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = qOptions, onValueChange = { qOptions = it }, label = { Text("Options (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = qCorrect, onValueChange = { qCorrect = it }, label = { Text("Correct Answer") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = qHint, onValueChange = { qHint = it }, label = { Text("Hint") }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    onAddLesson(
                                        targetCourseId, unitTitle, lTitle, lIntro, lIntro,
                                        lCode, lOut, 20, qPrompt, qOptions, qCorrect, qHint,
                                        "Check how the example runs."
                                    )
                                    lTitle = ""
                                    qPrompt = ""
                                },
                                enabled = lTitle.isNotBlank() && qPrompt.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().testTag("admin_add_lesson_btn")
                            ) {
                                Text("Publish Lesson & Quiz")
                            }
                        }
                    }
                }

                3 -> {
                    var annTitle by remember { mutableStateOf("") }
                    var annBody by remember { mutableStateOf("") }
                    var annBadge by remember { mutableStateOf("WEEKLY CHALLENGE") }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Broadcast Platform Announcement", style = MaterialTheme.typography.titleMedium)
                                    OutlinedTextField(value = annBadge, onValueChange = { annBadge = it }, label = { Text("Badge Label") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = annBody, onValueChange = { annBody = it }, label = { Text("Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                                    Button(
                                        onClick = {
                                            onPublishAnnouncement(annTitle, annBody, annBadge)
                                            annTitle = ""
                                            annBody = ""
                                        },
                                        enabled = annTitle.isNotBlank() && annBody.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().testTag("admin_publish_announcement_btn")
                                    ) {
                                        Icon(Icons.Filled.Campaign, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Publish Announcement")
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    var selectedModel by remember(aiSettings.defaultModel) {
                        mutableStateOf(aiSettings.defaultModel.ifBlank { AiTeacherService.DEFAULT_MODEL })
                    }
                    var aiEnabled by remember(aiSettings.aiEnabled) { mutableStateOf(aiSettings.aiEnabled) }
                    var adaptiveDifficulty by remember(aiSettings.adaptiveDifficultyEnabled) {
                        mutableStateOf(aiSettings.adaptiveDifficultyEnabled)
                    }
                    var lessonLimit by remember(aiSettings.dailyLessonLimitPerUser) {
                        mutableStateOf(aiSettings.dailyLessonLimitPerUser.toString())
                    }
                    var chatLimit by remember(aiSettings.dailyChatLimitPerUser) {
                        mutableStateOf(aiSettings.dailyChatLimitPerUser.toString())
                    }
                    var quizLimit by remember(aiSettings.dailyQuizLimitPerUser) {
                        mutableStateOf(aiSettings.dailyQuizLimitPerUser.toString())
                    }

                    val successCount = aiUsageLogs.count { it.success }
                    val avgLatency = if (aiUsageLogs.isNotEmpty()) aiUsageLogs.map { it.latencyMs }.average().toLong() else 0L

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VioletGem)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Firebase AI Logic (Gemini) Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = "Provider: Firebase AI Logic + App Check (zero embedded client API key)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Enable AI Teacher Platform-Wide", style = MaterialTheme.typography.bodyMedium)
                                        Switch(
                                            checked = aiEnabled,
                                            onCheckedChange = { aiEnabled = it },
                                            modifier = Modifier.testTag("admin_ai_enabled_switch")
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Adaptive Smart Difficulty", style = MaterialTheme.typography.bodyMedium)
                                        Switch(
                                            checked = adaptiveDifficulty,
                                            onCheckedChange = { adaptiveDifficulty = it },
                                            modifier = Modifier.testTag("admin_ai_adaptive_switch")
                                        )
                                    }

                                    Text("Active Gemini Model", style = MaterialTheme.typography.labelLarge)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AiTeacherService.SUPPORTED_MODELS.forEach { m ->
                                            FilterChip(
                                                selected = selectedModel == m,
                                                onClick = { selectedModel = m },
                                                label = { Text(m) }
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = lessonLimit,
                                            onValueChange = { lessonLimit = it.filter { ch -> ch.isDigit() } },
                                            label = { Text("Lessons/Day") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = chatLimit,
                                            onValueChange = { chatLimit = it.filter { ch -> ch.isDigit() } },
                                            label = { Text("Chats/Day") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = quizLimit,
                                            onValueChange = { quizLimit = it.filter { ch -> ch.isDigit() } },
                                            label = { Text("Quizzes/Day") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = {
                                                onSaveAiSettings(
                                                    selectedModel,
                                                    aiEnabled,
                                                    lessonLimit.toLongOrNull() ?: 15L,
                                                    chatLimit.toLongOrNull() ?: 40L,
                                                    quizLimit.toLongOrNull() ?: 20L,
                                                    adaptiveDifficulty
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("admin_save_ai_settings_btn")
                                        ) {
                                            Text("Save AI Config")
                                        }
                                        OutlinedButton(
                                            onClick = { onTestAiConnection(selectedModel) },
                                            enabled = aiConnectionStatus !is AiConnectionStatus.Testing,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("admin_test_ai_connection_btn")
                                        ) {
                                            if (aiConnectionStatus is AiConnectionStatus.Testing) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                Spacer(Modifier.width(6.dp))
                                                Text("Testing...")
                                            } else {
                                                Text("Test Connection")
                                            }
                                        }
                                    }

                                    when (val st = aiConnectionStatus) {
                                        is AiConnectionStatus.Verified -> {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = EmeraldPrimary.copy(alpha = 0.14f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldPrimary)
                                                    Spacer(Modifier.width(8.dp))
                                                    Column {
                                                        Text(
                                                            text = "Connected (${st.model} • ${st.latencyMs} ms)",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = EmeraldPrimary
                                                        )
                                                        Text(st.reply, style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                            }
                                        }
                                        is AiConnectionStatus.Failed -> {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = CoralHeart.copy(alpha = 0.14f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Filled.Error, contentDescription = null, tint = CoralHeart)
                                                    Spacer(Modifier.width(8.dp))
                                                    Column {
                                                        Text("Connection Failed (${st.model})", style = MaterialTheme.typography.titleSmall, color = CoralHeart)
                                                        Text(st.error, style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                            }
                                        }
                                        else -> Unit
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("API Usage Telemetry (${aiUsageLogs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Success: $successCount/${aiUsageLogs.size} • Avg latency: ${avgLatency}ms",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CyanSecondary
                                    )
                                }
                                IconButton(onClick = onLoadAiUsageLogs) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh telemetry")
                                }
                            }
                        }

                        items(aiUsageLogs, key = { it.id.ifBlank { "${it.feature}_${it.latencyMs}_${it.userId}" } }) { log ->
                            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (log.success) Icons.Filled.CheckCircle else Icons.Filled.Error,
                                        contentDescription = null,
                                        tint = if (log.success) EmeraldPrimary else CoralHeart
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${log.feature} • ${log.modelUsed} • ${log.latencyMs}ms",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Course: ${log.courseId} (${log.languageCode}) • ~${log.estimatedTokens} tokens",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if (log.errorMessage.isNotBlank()) {
                                            Text(log.errorMessage, style = MaterialTheme.typography.labelSmall, color = CoralHeart)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

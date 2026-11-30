package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.curriculum.CurriculumCatalog
import com.example.i18n.AppStrings
import com.example.model.AnnouncementDoc
import com.example.model.Course
import com.example.model.CourseLevel
import com.example.model.DailyMissionDef
import com.example.model.LearningAnalyticsDoc
import com.example.model.Lesson
import com.example.model.LessonProgress
import com.example.model.MissionProgress
import com.example.model.UserProfile
import com.example.ui.components.CoursePickerBottomSheet
import com.example.ui.components.StatBadge
import com.example.ui.components.StructuredLanguagePathCard
import com.example.ui.components.buildLanguageTracks
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralHeart
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.VioletGem

@Composable
fun DashboardScreen(
    profile: UserProfile,
    strings: AppStrings,
    courses: List<Course>,
    currentCourse: Course,
    progressMap: Map<String, LessonProgress>,
    missionProgress: MissionProgress,
    announcements: List<AnnouncementDoc>,
    onSelectCourse: (Course) -> Unit,
    onContinueLearning: (Lesson) -> Unit,
    onOpenPath: () -> Unit,
    onOpenPlayground: () -> Unit,
    onClaimMission: (DailyMissionDef) -> Unit,
    onOpenCoursePath: (Course) -> Unit = { course ->
        onSelectCourse(course)
        onOpenPath()
    },
    onStartCourseLesson: (Course, Lesson) -> Unit = { course, lesson ->
        onSelectCourse(course)
        onContinueLearning(lesson)
    },
    analytics: LearningAnalyticsDoc? = null,
    aiEnabled: Boolean = true,
    onOpenAiTeacher: () -> Unit = {}
) {
    var showCoursePicker by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedLevel by remember { mutableStateOf<CourseLevel?>(null) }
    var selectedTrackId by remember { mutableStateOf<String?>(null) }

    val lang = profile.interfaceLanguage
    val allLessons = currentCourse.allLessons
    val completedCount = allLessons.count { progressMap[it.id]?.completed == true }
    val nextLesson = allLessons.firstOrNull { progressMap[it.id]?.completed != true } ?: allLessons.firstOrNull()
    val courseProgressFraction = if (allLessons.isEmpty()) 0f else completedCount.toFloat() / allLessons.size.toFloat()
    val dailyGoalFraction = (profile.dailyXpEarned.toFloat() / profile.dailyGoalXp.coerceAtLeast(10L).toFloat()).coerceIn(0f, 1f)

    val allTracks = remember(courses) { buildLanguageTracks(courses) }
    val filteredTracks = remember(allTracks, searchQuery, selectedLevel, selectedTrackId, lang) {
        val query = searchQuery.trim().lowercase()
        allTracks.mapNotNull { track ->
            if (selectedTrackId != null && track.id != selectedTrackId) return@mapNotNull null
            val matchingCourses = track.courses.filter { course ->
                val matchesLevel = selectedLevel == null || course.level == selectedLevel
                val matchesQuery = query.isEmpty() ||
                    course.title.get(lang).lowercase().contains(query) ||
                    course.title.en.lowercase().contains(query) ||
                    course.subtitle.get(lang).lowercase().contains(query) ||
                    course.languageKey.lowercase().contains(query) ||
                    track.title.get(lang).lowercase().contains(query) ||
                    track.badgeCode.lowercase().contains(query)
                matchesLevel && matchesQuery
            }
            if (matchingCourses.isEmpty()) null else track.copy(courses = matchingCourses)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Gamification Top Stats Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBadge(
                        icon = Icons.Filled.LocalFireDepartment,
                        tint = AmberGold,
                        value = "${profile.streakDays}d",
                        label = strings.streakLabel,
                        modifier = Modifier.weight(1f)
                    )
                    StatBadge(
                        icon = Icons.Filled.Bolt,
                        tint = EmeraldPrimary,
                        value = "${profile.xp}",
                        label = "XP",
                        modifier = Modifier.weight(1f)
                    )
                    StatBadge(
                        icon = Icons.Filled.Diamond,
                        tint = VioletGem,
                        value = "${profile.gems}",
                        label = strings.gemsLabel,
                        modifier = Modifier.weight(1f)
                    )
                    StatBadge(
                        icon = Icons.Filled.Favorite,
                        tint = CoralHeart,
                        value = "${profile.hearts}/${profile.maxHearts}",
                        label = strings.heartsLabel,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. Hero Banner with Active Course & Quick Actions
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_learning_banner),
                            contentDescription = "CodeLingo hero banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xE60B1120), Color(0x990B1120))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${strings.welcomeBack} ${profile.displayName.substringBefore(" ")}!",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${currentCourse.title.get(lang)} • ${currentCourse.level.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = EmeraldPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Surface(
                                    onClick = { showCoursePicker = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF1E293B),
                                    modifier = Modifier.testTag("switch_course_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.SwapHoriz, contentDescription = strings.switchCourse, tint = CyanSecondary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.switchCourse, color = Color.White, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { if (nextLesson != null) onContinueLearning(nextLesson) else onOpenPath() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = Color(0xFF022C22)
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("continue_learning_button")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.continueLearning, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onOpenPlayground,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("quick_playground_button")
                                ) {
                                    Icon(Icons.Filled.Terminal, contentDescription = null, tint = CyanSecondary)
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.navPlayground, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Daily Goal & Course Progress Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(strings.dailyGoal, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${profile.dailyXpEarned} / ${profile.dailyGoalXp} XP",
                                style = MaterialTheme.typography.titleLarge,
                                color = EmeraldPrimary
                            )
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { dailyGoalFraction },
                                color = EmeraldPrimary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenPath() }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(strings.recentProgress, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "$completedCount / ${allLessons.size}",
                                style = MaterialTheme.typography.titleLarge,
                                color = CyanSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { courseProgressFraction },
                                color = CyanSecondary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            }

            // 4. Recommended Next Lesson Card
            if (nextLesson != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onContinueLearning(nextLesson) }
                            .testTag("recommended_lesson_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.recommendedNext, style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary)
                                Text(nextLesson.title.get(lang), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "+${nextLesson.xpReward} XP • +${nextLesson.gemsReward} Gems",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 4B. AI Coding Teacher & Smart Learning Card
            if (aiEnabled) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = VioletGem.copy(alpha = 0.13f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VioletGem)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.aiTeacherTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (analytics != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = CyanSecondary.copy(alpha = 0.18f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Psychology, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "${analytics.averageAccuracyPct}% • ${analytics.learningPace.replace("_", " ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CyanSecondary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            val focusHint = analytics?.weakTopics?.takeIf { it.isNotEmpty() }?.let {
                                "Focus areas detected: ${it.take(3).joinToString(", ")}"
                            } ?: "Get instant step-by-step coding guidance and bug explanations (1 Gem per help)."
                            Text(
                                text = focusHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onOpenAiTeacher,
                                colors = ButtonDefaults.buttonColors(containerColor = VioletGem, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("dashboard_open_ai_teacher_btn")
                            ) {
                                Text(strings.aiTeacherTitle, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 5. Structured Learning Paths Explorer (Python, JavaScript, Web, C++, SQL, AI...)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Route, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.structuredPathsTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldPrimary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${courses.size} Courses",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search Python, JavaScript, React, SQL...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search tracks") },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_path_search")
                    )

                    // Language Track Quick Pills
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedTrackId == null,
                                onClick = { selectedTrackId = null },
                                label = { Text("All Tracks (${allTracks.size})") },
                                modifier = Modifier.testTag("track_filter_all")
                            )
                        }
                        items(allTracks, key = { it.id }) { track ->
                            FilterChip(
                                selected = selectedTrackId == track.id,
                                onClick = {
                                    selectedTrackId = if (selectedTrackId == track.id) null else track.id
                                },
                                label = { Text("${track.badgeCode} • ${track.courses.size}") },
                                modifier = Modifier.testTag("track_filter_${track.id}")
                            )
                        }
                    }

                    // Skill Level Filter Chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedLevel == null,
                                onClick = { selectedLevel = null },
                                label = { Text("All Levels") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedLevel == CourseLevel.BEGINNER,
                                onClick = {
                                    selectedLevel = if (selectedLevel == CourseLevel.BEGINNER) null else CourseLevel.BEGINNER
                                },
                                label = { Text(strings.beginnerCourses) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedLevel == CourseLevel.INTERMEDIATE,
                                onClick = {
                                    selectedLevel = if (selectedLevel == CourseLevel.INTERMEDIATE) null else CourseLevel.INTERMEDIATE
                                },
                                label = { Text(strings.intermediateCourses) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedLevel == CourseLevel.ADVANCED,
                                onClick = {
                                    selectedLevel = if (selectedLevel == CourseLevel.ADVANCED) null else CourseLevel.ADVANCED
                                },
                                label = { Text(strings.advancedCourses) }
                            )
                        }
                    }
                }
            }

            if (filteredTracks.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No matching learning paths",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Try clearing your search or level filter to view all ${courses.size} courses.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = {
                                searchQuery = ""
                                selectedLevel = null
                                selectedTrackId = null
                            }) {
                                Text("Reset Filters")
                            }
                        }
                    }
                }
            } else {
                items(filteredTracks, key = { it.id }) { track ->
                    val shouldExpand = track.courses.any { it.id == currentCourse.id } ||
                        track.id == "track_python" ||
                        track.id == "track_javascript" ||
                        selectedTrackId != null ||
                        searchQuery.isNotBlank()

                    StructuredLanguagePathCard(
                        track = track,
                        lang = lang,
                        strings = strings,
                        currentCourseId = currentCourse.id,
                        progressMap = progressMap,
                        initiallyExpanded = shouldExpand,
                        onSelectCourse = onSelectCourse,
                        onOpenCoursePath = onOpenCoursePath,
                        onStartCourseLesson = onStartCourseLesson
                    )
                }
            }

            // 6. Daily Missions
            item {
                Text(strings.dailyMissions, style = MaterialTheme.typography.titleLarge)
            }
            items(CurriculumCatalog.dailyMissions, key = { it.id }) { mission ->
                val currentVal = when (mission.id) {
                    "m_lessons_3" -> missionProgress.lessonsToday.toInt()
                    "m_xp_50" -> missionProgress.xpToday.toInt()
                    "m_questions_5" -> missionProgress.questionsToday.toInt()
                    else -> missionProgress.debugToday.toInt()
                }
                val isDone = currentVal >= mission.target
                val isClaimed = mission.id in missionProgress.claimedMissionIds
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mission.title.get(lang), style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (currentVal.toFloat() / mission.target.toFloat()).coerceIn(0f, 1f) },
                                color = if (isDone) EmeraldPrimary else AmberGold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "$currentVal/${mission.target} • +${mission.xpReward} XP, +${mission.gemReward} Gems",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        if (isClaimed) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Claimed", tint = EmeraldPrimary)
                        } else if (isDone) {
                            Button(
                                onClick = { onClaimMission(mission) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("claim_${mission.id}")
                            ) {
                                Text("Claim")
                            }
                        }
                    }
                }
            }

            // 7. Announcements
            if (announcements.isNotEmpty()) {
                item {
                    Text(strings.announcements, style = MaterialTheme.typography.titleLarge)
                }
                items(announcements, key = { it.id }) { ann ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Surface(
                                color = CyanSecondary,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = ann.badgeLabel,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(ann.title, style = MaterialTheme.typography.titleMedium)
                            Text(ann.message, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (showCoursePicker) {
        CoursePickerBottomSheet(
            courses = courses,
            currentCourseId = currentCourse.id,
            lang = lang,
            strings = strings,
            onSelectCourse = onSelectCourse,
            onDismiss = { showCoursePicker = false }
        )
    }
}

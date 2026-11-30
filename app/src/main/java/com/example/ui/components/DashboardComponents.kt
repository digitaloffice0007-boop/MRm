package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.Course
import com.example.model.CourseLevel
import com.example.model.Lesson
import com.example.model.LessonNodeType
import com.example.model.LessonProgress
import com.example.model.LocalizedText
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldPrimary

data class LanguageTrackGroup(
    val id: String,
    val badgeCode: String,
    val title: LocalizedText,
    val tagline: LocalizedText,
    val accentColorHex: Long,
    val courses: List<Course>
)

fun buildLanguageTracks(courses: List<Course>): List<LanguageTrackGroup> {
    val levelOrder = mapOf(
        CourseLevel.BEGINNER to 0,
        CourseLevel.INTERMEDIATE to 1,
        CourseLevel.ADVANCED to 2
    )

    fun sorted(list: List<Course>): List<Course> =
        list.sortedBy { levelOrder[it.level] ?: 3 }

    val pythonIds = setOf("python_beg", "py_oop_int", "adv_py_adv", "django_fastapi_adv")
    val jsIds = setOf("js_beg", "js_dom_int", "react_int", "node_int", "adv_js_adv", "ts_adv", "react_adv", "nextjs_adv")
    val webIds = setOf("html_beg", "css_beg", "adv_css_int")
    val systemsIds = setOf("c_beg", "cpp_beg", "java_beg", "php_beg", "ds_int", "algo_int")
    val dataBackendIds = setOf("sql_beg", "dbfund_int", "api_int", "backend_arch_adv", "sysdesign_adv", "dbopt_adv")
    val specializedIds = setOf("cybersec_adv", "swe_adv", "aiml_adv")
    val knownBuiltInIds = pythonIds + jsIds + webIds + systemsIds + dataBackendIds + specializedIds

    val assigned = mutableSetOf<String>()

    fun takeMatching(predicate: (Course) -> Boolean): List<Course> {
        val matched = courses.filter { it.id !in assigned && predicate(it) }
        matched.forEach { assigned.add(it.id) }
        return sorted(matched)
    }

    val pythonCourses = takeMatching {
        it.id in pythonIds || (it.id !in knownBuiltInIds && it.languageKey == "python")
    }
    val jsCourses = takeMatching {
        it.id in jsIds || (it.id !in knownBuiltInIds && it.languageKey in setOf("javascript", "typescript"))
    }
    val webCourses = takeMatching {
        it.id in webIds || (it.id !in knownBuiltInIds && it.languageKey in setOf("html", "css"))
    }
    val systemsCourses = takeMatching {
        it.id in systemsIds || (it.id !in knownBuiltInIds && it.languageKey in setOf("c", "cpp", "java", "php"))
    }
    val dataBackendCourses = takeMatching {
        it.id in dataBackendIds || (it.id !in knownBuiltInIds && it.languageKey == "sql")
    }
    val specializedCourses = takeMatching { true }

    return listOfNotNull(
        pythonCourses.takeIf { it.isNotEmpty() }?.let {
            LanguageTrackGroup(
                id = "track_python",
                badgeCode = "PY",
                title = LocalizedText("Python Learning Path", "পাইথন লার্নিং পাথ", "पायथन लर्निंग पाथ"),
                tagline = LocalizedText(
                    "Syntax & logic → OOP → Async Python → Django / FastAPI",
                    "সিনট্যাক্স → OOP → অ্যাডভান্সড Python → Django / FastAPI",
                    "सिंटैक्स → OOP → एडवांस्ड Python → Django / FastAPI"
                ),
                accentColorHex = 0xFF10B981,
                courses = it
            )
        },
        jsCourses.takeIf { it.isNotEmpty() }?.let {
            LanguageTrackGroup(
                id = "track_javascript",
                badgeCode = "JS",
                title = LocalizedText("JavaScript & TypeScript Path", "জাভাস্ক্রিপ্ট ও TypeScript পাথ", "जावास्क्रिप्ट और TypeScript पाथ"),
                tagline = LocalizedText(
                    "JS Core → DOM & React → Node.js → TypeScript & Next.js",
                    "JS বেসিক → DOM ও React → Node.js → TypeScript ও Next.js",
                    "JS कोर → DOM व React → Node.js → TypeScript व Next.js"
                ),
                accentColorHex = 0xFFF59E0B,
                courses = it
            )
        },
        webCourses.takeIf { it.isNotEmpty() }?.let {
            LanguageTrackGroup(
                id = "track_web",
                badgeCode = "WEB",
                title = LocalizedText("HTML & CSS Design Path", "HTML ও CSS ডিজাইন পাথ", "HTML और CSS डिज़ाइन पाथ"),
                tagline = LocalizedText(
                    "Semantic HTML → Box Model & Flexbox → CSS Grid & Animations",
                    "HTML ট্যাগ → Flexbox → CSS Grid ও অ্যানিমেশন",
                    "HTML टैग्स → Flexbox → CSS Grid और एनिमेशन"
                ),
                accentColorHex = 0xFF06B6D4,
                courses = it
            )
        },
        systemsCourses.takeIf { it.isNotEmpty() }?.let {
            LanguageTrackGroup(
                id = "track_systems",
                badgeCode = "C++",
                title = LocalizedText("C, C++, Java & Algorithms Path", "C, C++, Java ও অ্যালগরিদম", "C, C++, Java और एल्गोरिद्म"),
                tagline = LocalizedText(
                    "C/C++ & Java → PHP → Data Structures → Algorithms",
                    "C/C++ ও Java → PHP → ডেটা স্ট্রাকচার → অ্যালগরিদম",
                    "C/C++ व Java → PHP → डेटा स्ट्रक्चर → एल्गोरिद्म"
                ),
                accentColorHex = 0xFF3B82F6,
                courses = it
            )
        },
        dataBackendCourses.takeIf { it.isNotEmpty() }?.let {
            LanguageTrackGroup(
                id = "track_sql_backend",
                badgeCode = "SQL",
                title = LocalizedText("SQL, APIs & System Design Path", "SQL, API ও সিস্টেম ডিজাইন", "SQL, API और सिस्टम डिज़ाइन"),
                tagline = LocalizedText(
                    "SQL Queries → DB Fundamentals → APIs → System Design",
                    "SQL কুয়েরি → ডেটাবেজ → API → সিস্টেম ডিজাইন",
                    "SQL क्वेरी → डेटाबेस → API → सिस्टम डिज़ाइन"
                ),
                accentColorHex = 0xFF14B8A6,
                courses = it
            )
        },
        specializedCourses.takeIf { it.isNotEmpty() }?.let {
            LanguageTrackGroup(
                id = "track_ai_sec",
                badgeCode = "AI",
                title = LocalizedText("AI, Security & Engineering Path", "AI, সাইবার সিকিউরিটি ও SWE", "AI, साइबर सुरक्षा और SWE"),
                tagline = LocalizedText(
                    "Cybersecurity → Software Engineering → AI & ML Fundamentals",
                    "সাইবার সিকিউরিটি → সফটওয়্যার ইঞ্জিনিয়ারিং → AI ও ML",
                    "साइबर सुरक्षा → सॉफ्टवेयर इंजीनियरिंग → AI व ML"
                ),
                accentColorHex = 0xFF8B5CF6,
                courses = it
            )
        }
    )
}

@Composable
fun StatBadge(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(value, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
fun StructuredLanguagePathCard(
    track: LanguageTrackGroup,
    lang: String,
    strings: AppStrings,
    currentCourseId: String,
    progressMap: Map<String, LessonProgress>,
    initiallyExpanded: Boolean,
    onSelectCourse: (Course) -> Unit,
    onOpenCoursePath: (Course) -> Unit,
    onStartCourseLesson: (Course, Lesson) -> Unit
) {
    var isExpanded by remember(track.id, initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    var expandedCourseId by remember(track.id, currentCourseId) {
        mutableStateOf(
            track.courses.find { it.id == currentCourseId }?.id ?: track.courses.firstOrNull()?.id
        )
    }

    val accent = Color(track.accentColorHex)
    val allTrackLessons = remember(track) { track.courses.flatMap { it.allLessons } }
    val completedLessons = allTrackLessons.count { progressMap[it.id]?.completed == true }
    val totalLessons = allTrackLessons.size
    val totalTrackXp = allTrackLessons.sumOf { it.xpReward }
    val trackFraction = if (totalLessons == 0) 0f else completedLessons.toFloat() / totalLessons.toFloat()
    val hasActiveCourse = track.courses.any { it.id == currentCourseId }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (hasActiveCourse) BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (hasActiveCourse) 3.dp else 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("track_card_${track.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Track Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = track.badgeCode,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = track.title.get(lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (hasActiveCourse) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = track.tagline.get(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier.testTag("toggle_${track.id}")
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse track" else "Expand track"
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Track Progress Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${track.courses.size} courses • $completedLessons/$totalLessons lessons",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$totalTrackXp XP",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { trackFraction },
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(6.dp))
            )

            // Expandable Structured Course Progression & Unit/Lesson Nodes
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    track.courses.forEachIndexed { index, course ->
                        val isCourseSelected = course.id == currentCourseId
                        val isCoursePreviewOpen = course.id == expandedCourseId
                        val courseLessons = course.allLessons
                        val courseDone = courseLessons.count { progressMap[it.id]?.completed == true }
                        val courseFinished = courseLessons.isNotEmpty() && courseDone == courseLessons.size
                        val courseAccent = Color(course.accentColorHex)

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCourseSelected) {
                                courseAccent.copy(alpha = 0.12f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = if (isCourseSelected) {
                                BorderStroke(1.dp, courseAccent.copy(alpha = 0.55f))
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("path_course_item_${course.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedCourseId = if (isCoursePreviewOpen) null else course.id
                                        }
                                        .heightIn(min = 48.dp)
                                ) {
                                    // Step Badge
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(if (courseFinished) EmeraldPrimary else courseAccent)
                                    ) {
                                        if (courseFinished) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = "Completed",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "${index + 1}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = course.title.get(lang),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            LevelPill(level = course.level)
                                        }
                                        Text(
                                            text = "$courseDone/${courseLessons.size} lessons • ${course.units.size} unit${if (course.units.size == 1) "" else "s"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(
                                        onClick = { onOpenCoursePath(course) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("open_path_${course.id}")
                                    ) {
                                        Text(
                                            text = strings.viewFullPath,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = courseAccent,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = courseAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                // Inline Unit & Lesson Nodes Preview
                                AnimatedVisibility(visible = isCoursePreviewOpen) {
                                    val firstIncompleteIdx = courseLessons.indexOfFirst {
                                        progressMap[it.id]?.completed != true
                                    }.let { if (it == -1 && courseLessons.isNotEmpty()) courseLessons.size else it }

                                    Column(
                                        modifier = Modifier.padding(top = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        course.units.forEach { unit ->
                                            Text(
                                                text = unit.title.get(lang),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = courseAccent,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                            )
                                            unit.lessons.forEach { lesson ->
                                                val globalIdx = courseLessons.indexOfFirst { it.id == lesson.id }
                                                val isCompleted = progressMap[lesson.id]?.completed == true
                                                val isUnlocked = isCompleted || globalIdx <= firstIncompleteIdx
                                                val isCurrent = !isCompleted && globalIdx == firstIncompleteIdx

                                                InlineLessonNodeRow(
                                                    lesson = lesson,
                                                    lang = lang,
                                                    accent = courseAccent,
                                                    isCompleted = isCompleted,
                                                    isUnlocked = isUnlocked,
                                                    isCurrent = isCurrent,
                                                    onClick = {
                                                        if (isUnlocked) {
                                                            onSelectCourse(course)
                                                            onStartCourseLesson(course, lesson)
                                                        } else {
                                                            onOpenCoursePath(course)
                                                        }
                                                    }
                                                )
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
}

@Composable
private fun LevelPill(level: CourseLevel) {
    val (bg, fg, text) = when (level) {
        CourseLevel.BEGINNER -> Triple(EmeraldPrimary.copy(alpha = 0.16f), EmeraldPrimary, "BEG")
        CourseLevel.INTERMEDIATE -> Triple(CyanSecondary.copy(alpha = 0.16f), CyanSecondary, "INT")
        CourseLevel.ADVANCED -> Triple(AmberGold.copy(alpha = 0.16f), AmberGold, "ADV")
    }
    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun InlineLessonNodeRow(
    lesson: Lesson,
    lang: String,
    accent: Color,
    isCompleted: Boolean,
    isUnlocked: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val nodeIcon = when {
        isCompleted -> Icons.Filled.Check
        !isUnlocked -> Icons.Filled.Lock
        lesson.nodeType == LessonNodeType.BOSS -> Icons.Filled.EmojiEvents
        lesson.nodeType == LessonNodeType.CHECKPOINT -> Icons.Filled.Flag
        lesson.nodeType == LessonNodeType.REVIEW -> Icons.Filled.Refresh
        else -> Icons.Filled.PlayArrow
    }
    val badgeColor = when {
        isCompleted -> EmeraldPrimary
        isCurrent -> accent
        isUnlocked -> CyanSecondary
        else -> MaterialTheme.colorScheme.outline
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isCurrent) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = if (isCurrent) BorderStroke(1.dp, accent.copy(alpha = 0.5f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("dashboard_lesson_${lesson.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.2f))
            ) {
                Icon(
                    imageVector = nodeIcon,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lesson.title.get(lang),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "+${lesson.xpReward} XP • ${lesson.questions.size} exercises",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isCurrent) {
                Surface(shape = RoundedCornerShape(8.dp), color = accent) {
                    Text(
                        text = "START",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoursePickerBottomSheet(
    courses: List<Course>,
    currentCourseId: String,
    lang: String,
    strings: AppStrings,
    onSelectCourse: (Course) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        var levelFilter by remember { mutableStateOf<CourseLevel?>(null) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(strings.switchCourse, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = levelFilter == null,
                        onClick = { levelFilter = null },
                        label = { Text("All (${courses.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = levelFilter == CourseLevel.BEGINNER,
                        onClick = { levelFilter = CourseLevel.BEGINNER },
                        label = { Text(strings.beginnerCourses) }
                    )
                }
                item {
                    FilterChip(
                        selected = levelFilter == CourseLevel.INTERMEDIATE,
                        onClick = { levelFilter = CourseLevel.INTERMEDIATE },
                        label = { Text(strings.intermediateCourses) }
                    )
                }
                item {
                    FilterChip(
                        selected = levelFilter == CourseLevel.ADVANCED,
                        onClick = { levelFilter = CourseLevel.ADVANCED },
                        label = { Text(strings.advancedCourses) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            val filtered = courses.filter { levelFilter == null || it.level == levelFilter }
            LazyColumn(
                modifier = Modifier.height(420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { course ->
                    val isSelected = course.id == currentCourseId
                    Card(
                        onClick = {
                            onSelectCourse(course)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_course_${course.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(course.accentColorHex))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(course.title.get(lang), style = MaterialTheme.typography.titleMedium)
                                Text(course.subtitle.get(lang), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            }
                            Text(
                                text = "${course.allLessons.size}L",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

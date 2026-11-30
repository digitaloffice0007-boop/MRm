package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.Course
import com.example.model.Lesson
import com.example.model.LessonNodeType
import com.example.model.LessonProgress
import com.example.model.UserProfile
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.VioletGem
import kotlin.math.sin

@Composable
fun LearningPathScreen(
    profile: UserProfile,
    strings: AppStrings,
    course: Course,
    progressMap: Map<String, LessonProgress>,
    onStartLesson: (Lesson) -> Unit,
    onLockedClick: (String) -> Unit,
    aiGeneratingLesson: Boolean = false
) {
    val lang = profile.interfaceLanguage
    val allLessons = course.allLessons
    val firstIncompleteIndex = allLessons.indexOfFirst { progressMap[it.id]?.completed != true }
        .let { if (it == -1 && allLessons.isNotEmpty()) allLessons.size else it }

    val pulseTransition = rememberInfiniteTransition(label = "nodePulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val doneCount = allLessons.count { progressMap[it.id]?.completed == true }
                val pct = if (allLessons.isEmpty()) 0f else doneCount.toFloat() / allLessons.size
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(course.accentColorHex).copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = course.title.get(lang),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = course.subtitle.get(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { pct },
                            color = Color(course.accentColorHex),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "$doneCount / ${allLessons.size} ${strings.completedLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(course.accentColorHex)
                        )
                    }
                }
            }

            course.units.forEach { unit ->
                item(key = "header_${unit.id}") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(unit.title.get(lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(unit.description.get(lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                itemsIndexed(unit.lessons, key = { _, lesson -> lesson.id }) { _, lesson ->
                    val globalIndex = allLessons.indexOfFirst { it.id == lesson.id }
                    val isCompleted = progressMap[lesson.id]?.completed == true
                    val isUnlocked = isCompleted || globalIndex <= firstIncompleteIndex
                    val isCurrent = !isCompleted && globalIndex == firstIncompleteIndex

                    val horizontalOffsetDp = (sin(globalIndex * 1.15) * 54.0).dp

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Winding path connector behind node
                        if (globalIndex < allLessons.lastIndex) {
                            val nextOffsetDp = (sin((globalIndex + 1) * 1.15) * 54.0).dp
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .offset(y = 38.dp)
                            ) {
                                val startX = center.x + horizontalOffsetDp.toPx()
                                val endX = center.x + nextOffsetDp.toPx()
                                drawLine(
                                    color = if (isCompleted) EmeraldPrimary else Color(0xFF475569).copy(alpha = 0.4f),
                                    start = Offset(startX, 0f),
                                    end = Offset(endX, size.height),
                                    strokeWidth = 6f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset(x = horizontalOffsetDp)
                                .testTag("path_node_${lesson.id}")
                        ) {
                            val nodeBg = when {
                                isCompleted -> EmeraldPrimary
                                isCurrent && lesson.nodeType == LessonNodeType.BOSS -> AmberGold
                                isCurrent -> CyanSecondary
                                isUnlocked -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }

                            val nodeIcon = when {
                                !isUnlocked -> Icons.Filled.Lock
                                isCompleted -> Icons.Filled.Check
                                lesson.nodeType == LessonNodeType.BOSS -> Icons.Filled.EmojiEvents
                                lesson.nodeType == LessonNodeType.CHECKPOINT -> Icons.Filled.Flag
                                lesson.nodeType == LessonNodeType.REVIEW -> Icons.Filled.Refresh
                                else -> Icons.Filled.PlayArrow
                            }

                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .scale(if (isCurrent) pulseScale else 1f)
                                    .clip(CircleShape)
                                    .background(nodeBg)
                                    .clickable {
                                        if (isUnlocked) onStartLesson(lesson)
                                        else onLockedClick(strings.lockedLabel)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = nodeIcon,
                                    contentDescription = lesson.title.get(lang),
                                    tint = if (isUnlocked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp)
                                )
                            }

                            Spacer(Modifier.height(6.dp))

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (lesson.nodeType == LessonNodeType.BOSS) {
                                        Icon(
                                            Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = AmberGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = lesson.title.get(lang),
                                        style = MaterialTheme.typography.labelLarge,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            Text(
                                text = if (isCompleted) "${strings.completedLabel} • +${lesson.xpReward} XP"
                                else if (isCurrent) "${strings.startLesson} • +${lesson.xpReward} XP"
                                else "+${lesson.xpReward} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) CyanSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (aiGeneratingLesson) {
                item(key = "path_preparing_next") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = VioletGem.copy(alpha = 0.12f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VioletGem)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Preparing upcoming lessons...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VioletGem
                            )
                        }
                    }
                }
            }
        }
    }
}

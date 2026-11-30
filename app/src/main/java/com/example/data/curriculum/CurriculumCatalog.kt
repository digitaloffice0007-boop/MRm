package com.example.data.curriculum

import com.example.model.BadgeDefinition
import com.example.model.Course
import com.example.model.CourseLevel
import com.example.model.CourseUnit
import com.example.model.CustomCourseDoc
import com.example.model.CustomLessonDoc
import com.example.model.DailyMissionDef
import com.example.model.ExerciseQuestion
import com.example.model.ExerciseType
import com.example.model.Lesson
import com.example.model.LessonNodeType
import com.example.model.LocalizedText

object CurriculumCatalog {

    val builtInCourses: List<Course> =
        BeginnerCurriculum.courses + IntermediateCurriculum.courses + AdvancedCurriculum.courses

    fun mergeWithAdminCourses(
        customCourses: List<CustomCourseDoc>,
        customLessonsByCourse: Map<String, List<CustomLessonDoc>>
    ): List<Course> {
        val baseMap = builtInCourses.associateBy { it.id }.toMutableMap()

        // Append admin lessons to built-in or custom courses
        customCourses.forEach { doc ->
            val level = when (doc.level) {
                "intermediate" -> CourseLevel.INTERMEDIATE
                "advanced" -> CourseLevel.ADVANCED
                else -> CourseLevel.BEGINNER
            }
            val lessons = customLessonsByCourse[doc.courseId].orEmpty().mapIndexed { idx, lDoc ->
                mapCustomLesson(doc.courseId, lDoc, idx)
            }
            val existing = baseMap[doc.courseId]
            if (existing != null) {
                if (lessons.isNotEmpty()) {
                    val extraUnit = CourseUnit(
                        id = "${doc.courseId}_admin_unit",
                        title = LocalizedText("Admin Bonus Unit", "অ্যাডমিন বোনাস ইউনিট", "एडमिन बोनस यूनिट"),
                        description = LocalizedText("Curated lessons from instructors", "ইন্সট্রাক্টরদের বিশেষ পাঠ", "प्रशिक्षकों के विशेष पाठ"),
                        lessons = lessons
                    )
                    baseMap[doc.courseId] = existing.copy(units = existing.units + extraUnit)
                }
            } else {
                baseMap[doc.courseId] = Course(
                    id = doc.courseId,
                    title = LocalizedText(doc.title),
                    subtitle = LocalizedText(doc.subtitle.ifBlank { "Custom Admin Track" }),
                    level = level,
                    languageKey = doc.languageKey,
                    accentColorHex = 0xFF8B5CF6,
                    units = if (lessons.isEmpty()) {
                        emptyList()
                    } else {
                        listOf(
                            CourseUnit(
                                id = "${doc.courseId}_u1",
                                title = LocalizedText(lessons.first().title.en),
                                description = LocalizedText(doc.subtitle),
                                lessons = lessons
                            )
                        )
                    },
                    isCustomFromAdmin = true
                )
            }
        }
        return baseMap.values.toList()
    }

    private fun mapCustomLesson(courseId: String, doc: CustomLessonDoc, idx: Int): Lesson {
        val qs = doc.questions.mapIndexedNotNull { qIdx, qMap ->
            val prompt = qMap["prompt"] as? String ?: return@mapIndexedNotNull null
            val options = (qMap["options"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val correct = qMap["correctAnswer"] as? String ?: options.firstOrNull().orEmpty()
            val hint = qMap["hint"] as? String ?: "Check the lesson example."
            val exp = qMap["explanation"] as? String ?: "Review the concept."
            val xp = (qMap["xpReward"] as? Number)?.toInt() ?: 10
            ExerciseQuestion(
                id = "${doc.id}_q$qIdx",
                type = ExerciseType.MULTIPLE_CHOICE,
                prompt = LocalizedText(prompt),
                options = options,
                correctAnswer = correct,
                hint = LocalizedText(hint),
                explanation = LocalizedText(exp),
                xpReward = xp
            )
        }
        return Lesson(
            id = doc.id.ifBlank { "${courseId}_custom_$idx" },
            courseId = courseId,
            unitId = "${courseId}_admin_unit",
            orderIndex = doc.orderIndex.toInt(),
            nodeType = if (doc.isBoss) LessonNodeType.BOSS else LessonNodeType.STANDARD,
            title = LocalizedText(doc.title),
            intro = LocalizedText(doc.intro.ifBlank { doc.title }),
            explanation = LocalizedText(doc.explanation.ifBlank { doc.intro }),
            stepByStep = listOf(LocalizedText(doc.explanation.ifBlank { "Follow the example code." })),
            codeExample = doc.codeExample.ifBlank { "# Example" },
            expectedOutput = doc.expectedOutput,
            xpReward = doc.xpReward.toInt(),
            gemsReward = 8,
            questions = qs
        )
    }

    val badges: List<BadgeDefinition> = listOf(
        BadgeDefinition("first_lesson", LocalizedText("First Spark", "প্রথম স্ফুলিঙ্গ", "पहली चिंगारी"), LocalizedText("Complete your very first coding lesson"), "bolt", 10),
        BadgeDefinition("first_100_xp", LocalizedText("Centurion", "১০০ XP অর্জন", "100 XP विजेता"), LocalizedText("Earn 100 total XP"), "star", 10),
        BadgeDefinition("streak_7", LocalizedText("Week Warrior", "৭ দিনের স্ট্রিক", "7-दिन स्ट्रीक"), LocalizedText("Maintain a 7-day learning streak"), "flame", 20),
        BadgeDefinition("streak_30", LocalizedText("Unstoppable", "৩০ দিনের স্ট্রিক", "30-दिन स्ट्रीक"), LocalizedText("Maintain a 30-day learning streak"), "crown", 50),
        BadgeDefinition("perfect_lesson", LocalizedText("Perfectionist", "নিখুঁত পাঠ", "परफेक्ट पाठ"), LocalizedText("Finish a lesson with 100% accuracy"), "verified", 10),
        BadgeDefinition("first_course", LocalizedText("Graduate", "প্রথম কোর্স সম্পন্ন", "कोर्स स्नातक"), LocalizedText("Complete an entire programming course"), "school", 30),
        BadgeDefinition("coding_champion", LocalizedText("Code Champion", "কোডিং চ্যাম্পিয়ন", "कोडिंग चैंपियन"), LocalizedText("Reach 500 total XP"), "trophy", 25),
        BadgeDefinition("debugging_expert", LocalizedText("Bug Hunter", "ডিবাগিং বিশেষজ্ঞ", "बग हंटर"), LocalizedText("Solve 3 debugging challenges"), "bug", 15),
        BadgeDefinition("weekly_winner", LocalizedText("League Climber", "লিগ বিজয়ী", "लीग विजेता"), LocalizedText("Reach Silver League or higher"), "medal", 20)
    )

    val dailyMissions: List<DailyMissionDef> = listOf(
        DailyMissionDef("m_lessons_3", LocalizedText("Complete 3 lessons today", "আজ ৩টি পাঠ শেষ করুন", "आज 3 पाठ पूरे करें"), target = 3, gemReward = 15, xpReward = 20),
        DailyMissionDef("m_xp_50", LocalizedText("Earn 50 XP today", "আজ ৫০ XP অর্জন করুন", "आज 50 XP अर्जित करें"), target = 50, gemReward = 15, xpReward = 25),
        DailyMissionDef("m_questions_5", LocalizedText("Solve 5 coding questions", "৫টি কোডিং প্রশ্ন সমাধান করুন", "5 कोडिंग प्रश्न हल करें"), target = 5, gemReward = 10, xpReward = 15),
        DailyMissionDef("m_debug_1", LocalizedText("Solve 1 debugging challenge", "১টি ডিবাগিং চ্যালেঞ্জ সমাধান করুন", "1 डीबगिंग चैलेंज हल करें"), target = 1, gemReward = 12, xpReward = 15)
    )
}

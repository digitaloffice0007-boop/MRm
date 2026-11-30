package com.example

import com.example.data.curriculum.CurriculumCatalog
import com.example.model.CourseLevel
import com.example.ui.components.buildLanguageTracks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardTracksUnitTest {

    @Test
    fun buildLanguageTracks_groupsAll30CoursesIntoOrderedTracks() {
        val courses = CurriculumCatalog.builtInCourses
        val tracks = buildLanguageTracks(courses)

        assertTrue(tracks.size >= 5)
        assertEquals(courses.size, tracks.sumOf { it.courses.size })

        val pythonTrack = tracks.first { it.id == "track_python" }
        assertEquals("PY", pythonTrack.badgeCode)
        assertEquals(
            listOf(CourseLevel.BEGINNER, CourseLevel.INTERMEDIATE, CourseLevel.ADVANCED, CourseLevel.ADVANCED),
            pythonTrack.courses.map { it.level }
        )

        val jsTrack = tracks.first { it.id == "track_javascript" }
        assertEquals("JS", jsTrack.badgeCode)
        assertEquals("js_beg", jsTrack.courses.first().id)
        assertTrue(jsTrack.courses.any { it.id == "react_int" })
        assertTrue(jsTrack.courses.any { it.id == "ts_adv" })
    }
}

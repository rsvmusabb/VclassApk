package com.vclass.app.data.remote

import android.util.Log
import com.vclass.app.data.model.*
import com.vclass.app.viewmodel.GradeItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.text.SimpleDateFormat
import java.util.*

object VClassScraper {

    private const val TAG = "VClassScraper"
    private const val BASE_URL = VClassSessionManager.BASE_URL

    /**
     * Parse daftar mata kuliah aktif mahasiswa dari https://v-class.gunadarma.ac.id/my/
     */
    suspend fun fetchDashboardCourses(): Result<List<Course>> = withContext(Dispatchers.IO) {
        try {
            val html = VClassSessionManager.getHtml("$BASE_URL/my/")
            val doc = Jsoup.parse(html)
            val courses = mutableListOf<Course>()
            val seenIds = mutableSetOf<Int>()

            // 1. Cek course cards di Moodle dashboard
            val courseLinks = doc.select("a[href*='/course/view.php?id=']")
            for (link in courseLinks) {
                val href = link.attr("href")
                val idMatch = Regex("""id=(\d+)""").find(href) ?: continue
                val courseId = idMatch.groupValues[1].toIntOrNull() ?: continue

                if (courseId !in seenIds && courseId > 1) { // 1 is usually site home
                    seenIds.add(courseId)

                    val fullName = link.select(".coursename, .multiline, .course-title").text().ifBlank {
                        link.text().trim()
                    }

                    if (fullName.isNotBlank() && !fullName.equals("Dashboard", ignoreCase = true) && !fullName.equals("Home", ignoreCase = true)) {
                        courses.add(
                            Course(
                                id = courseId,
                                fullname = fullName,
                                shortname = fullName.take(20),
                                displayname = fullName
                            )
                        )
                    }
                }
            }

            // 2. Fallback cek menu My courses di sidebar
            if (courses.isEmpty()) {
                val navItems = doc.select(".nav-item a[href*='course/view.php?id='], .block_myoverview a[href*='course/view.php?id=']")
                for (item in navItems) {
                    val href = item.attr("href")
                    val idMatch = Regex("""id=(\d+)""").find(href) ?: continue
                    val courseId = idMatch.groupValues[1].toIntOrNull() ?: continue
                    if (courseId !in seenIds) {
                        seenIds.add(courseId)
                        val name = item.text().trim()
                        if (name.isNotBlank()) {
                            courses.add(Course(id = courseId, fullname = name, shortname = name.take(20)))
                        }
                    }
                }
            }

            Log.d(TAG, "Scraped ${courses.size} courses from /my/")
            Result.success(courses)
        } catch (e: Exception) {
            Log.e(TAG, "Error scraping courses: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Parse kalender dan semua deadline tugas yang aktif dari
     * https://v-class.gunadarma.ac.id/calendar/view.php?view=upcoming
     */
    suspend fun fetchUpcomingEvents(): Result<CalendarEventsResponse> = withContext(Dispatchers.IO) {
        try {
            val html = VClassSessionManager.getHtml("$BASE_URL/calendar/view.php?view=upcoming")
            val doc = Jsoup.parse(html)
            val events = mutableListOf<CalendarEvent>()

            val eventCards = doc.select(".event, .eventlist .card")
            for ((index, card) in eventCards.withIndex()) {
                val titleEl = card.select("h3.name, .card-title, .eventname a").firstOrNull()
                val title = titleEl?.text()?.trim() ?: continue

                val dateEl = card.select(".col-11, .date, .card-subtitle").firstOrNull()
                val dateStr = dateEl?.text()?.trim().orEmpty()

                // Parse link tugas / kuis jika ada
                val actionLink = card.select("a.card-link, .description a, h3.name a").firstOrNull()?.attr("href").orEmpty()
                val courseLink = card.select("a[href*='course/view.php?id=']").firstOrNull()?.attr("href").orEmpty()

                val courseId = Regex("""id=(\d+)""").find(courseLink)?.groupValues?.get(1)?.toIntOrNull()
                val eventId = Regex("""id=(\d+)""").find(actionLink)?.groupValues?.get(1)?.toIntOrNull() ?: (10000 + index)

                val timeStart = parseMoodleDateToTimestamp(dateStr)

                // Cek tipe modul (assign / quiz)
                val moduleName = when {
                    actionLink.contains("/mod/assign/") -> "assign"
                    actionLink.contains("/mod/quiz/") -> "quiz"
                    actionLink.contains("/mod/forum/") -> "forum"
                    else -> "other"
                }

                events.add(
                    CalendarEvent(
                        id = eventId,
                        name = title,
                        description = if (dateStr.isNotBlank()) "Batas Waktu: $dateStr" else null,
                        courseid = courseId,
                        course = if (courseId != null) EventCourse(id = courseId, fullname = "", shortname = "") else null,
                        modulename = moduleName,
                        timestart = timeStart
                    )
                )
            }

            Log.d(TAG, "Scraped ${events.size} upcoming events from calendar")
            Result.success(CalendarEventsResponse(events = events))
        } catch (e: Exception) {
            Log.e(TAG, "Error scraping upcoming events: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Parse seluruh materi, tugas, dan kuis per topik di mata kuliah:
     * https://v-class.gunadarma.ac.id/course/view.php?id={courseId}
     */
    suspend fun fetchCourseSections(courseId: Int): Result<List<CourseSection>> = withContext(Dispatchers.IO) {
        try {
            val html = VClassSessionManager.getHtml("$BASE_URL/course/view.php?id=$courseId")
            val doc = Jsoup.parse(html)
            val sections = mutableListOf<CourseSection>()

            val sectionElements = doc.select("li.section.main, .topics .section, .weeks .section")
            for ((secIndex, secEl) in sectionElements.withIndex()) {
                val secTitle = secEl.select(".sectionname, .section-title, h3").firstOrNull()?.text()?.trim()
                    ?: "Topik ${secIndex + 1}"

                val modules = mutableListOf<CourseModule>()
                val activityElements = secEl.select("li.activity")

                for (actEl in activityElements) {
                    val actLink = actEl.select("a.aalink, .activityinstance a").firstOrNull() ?: continue
                    val actName = actLink.select(".instancename").firstOrNull()?.text()?.trim() ?: actLink.text().trim()
                    val actUrl = actLink.attr("href")

                    val cmIdMatch = Regex("""id=(\d+)""").find(actUrl)
                    val cmId = cmIdMatch?.groupValues?.get(1)?.toIntOrNull() ?: continue

                    // Tentukan jenis modul
                    val modName = when {
                        actEl.hasClass("modtype_assign") || actUrl.contains("/mod/assign/") -> "assign"
                        actEl.hasClass("modtype_quiz") || actUrl.contains("/mod/quiz/") -> "quiz"
                        actEl.hasClass("modtype_resource") || actUrl.contains("/mod/resource/") -> "resource"
                        actEl.hasClass("modtype_forum") || actUrl.contains("/mod/forum/") -> "forum"
                        actEl.hasClass("modtype_url") || actUrl.contains("/mod/url/") -> "url"
                        actEl.hasClass("modtype_page") || actUrl.contains("/mod/page/") -> "page"
                        else -> "generic"
                    }

                    modules.add(
                        CourseModule(
                            id = cmId,
                            name = actName,
                            modname = modName,
                            url = actUrl,
                            courseid = courseId
                        )
                    )
                }

                sections.add(
                    CourseSection(
                        id = secIndex,
                        name = secTitle,
                        modules = modules
                    )
                )
            }

            Log.d(TAG, "Scraped ${sections.size} sections for course $courseId")
            Result.success(sections)
        } catch (e: Exception) {
            Log.e(TAG, "Error scraping course sections: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Parse tabel nilai mahasiswa:
     * https://v-class.gunadarma.ac.id/grade/report/user/index.php?id={courseId}
     */
    suspend fun fetchCourseGrades(courseId: Int, courseName: String = ""): Result<List<GradeItem>> = withContext(Dispatchers.IO) {
        try {
            val html = VClassSessionManager.getHtml("$BASE_URL/grade/report/user/index.php?id=$courseId")
            val doc = Jsoup.parse(html)
            val gradeItems = mutableListOf<GradeItem>()

            val rows = doc.select("table.user-grades tbody tr, table.generaltable tbody tr")
            for (row in rows) {
                val itemHeader = row.select("th.item, td.item, .column-itemname").firstOrNull()?.text()?.trim() ?: continue
                if (itemHeader.isBlank() || itemHeader.equals("Course total", ignoreCase = true)) continue

                val gradeVal = row.select("td.grade, .column-grade").firstOrNull()?.text()?.trim().orEmpty()
                val rangeVal = row.select("td.range, .column-range").firstOrNull()?.text()?.trim().orEmpty()
                val percentageVal = row.select("td.percentage, .column-percentage").firstOrNull()?.text()?.trim().orEmpty()
                val feedbackVal = row.select("td.feedback, .column-feedback").firstOrNull()?.text()?.trim().orEmpty()

                gradeItems.add(
                    GradeItem(
                        courseName = courseName,
                        itemName = itemHeader,
                        grade = gradeVal.ifBlank { "-" },
                        weight = rangeVal.ifBlank { "-" },
                        percentage = percentageVal.ifBlank { "-" },
                        feedback = feedbackVal.ifBlank { null }
                    )
                )
            }

            Result.success(gradeItems)
        } catch (e: Exception) {
            Log.e(TAG, "Error scraping grades for course $courseId: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun parseMoodleDateToTimestamp(dateStr: String): Long {
        if (dateStr.isBlank()) return System.currentTimeMillis() + (3 * 86400 * 1000L) // Default 3 days

        val formats = listOf(
            SimpleDateFormat("EEEE, d MMMM yyyy, HH:mm", Locale("id")),
            SimpleDateFormat("d MMMM yyyy, HH:mm", Locale("id")),
            SimpleDateFormat("EEEE, d MMMM yyyy, h:mm a", Locale.ENGLISH),
            SimpleDateFormat("d MMMM yyyy, h:mm a", Locale.ENGLISH),
            SimpleDateFormat("dd/MM/yyyy, HH:mm", Locale.getDefault())
        )

        for (fmt in formats) {
            try {
                val parsed = fmt.parse(dateStr.trim())
                if (parsed != null) return parsed.time
            } catch (_: Exception) {}
        }

        return System.currentTimeMillis() + (2 * 86400 * 1000L)
    }
}

package com.vclass.app.data.repository

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.vclass.app.data.api.RetrofitClient
import com.vclass.app.data.model.*
import com.vclass.app.data.remote.VClassScraper
import com.vclass.app.data.remote.VClassSessionManager
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.ResponseBody
import android.util.Log
import java.io.File

class MoodleRepository {

    private val api = RetrofitClient.apiService
    private val gson = Gson()
    private val token: String get() = sessionToken
    private var userId = 0

    companion object {
        @Volatile
        private var _sessionToken: String = ""
        
        val sessionToken: String get() = _sessionToken
        
        internal fun setSessionToken(value: String) { _sessionToken = value }
        internal fun getSessionToken(): String = _sessionToken
    }

    suspend fun login(username: String, password: String): Result<String> {
        return try {
            // 1. Prioritaskan Web Session login (bekerja untuk semua akun mahasiswa Gunadarma)
            val sessionResult = VClassSessionManager.login(username, password)
            if (sessionResult.isSuccess) {
                val sess = sessionResult.getOrThrow()
                _sessionToken = sess
                return Result.success(sess)
            }

            // 2. Fallback ke API Moodle token.php jika akun memiliki izin web service
            val response = api.createToken(username = username, password = password)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && !body.token.isNullOrBlank()) {
                    _sessionToken = body.token
                    Result.success(body.token)
                } else {
                    Result.failure(Exception(sessionResult.exceptionOrNull()?.message ?: body?.error ?: "Login gagal"))
                }
            } else {
                Result.failure(sessionResult.exceptionOrNull() ?: Exception("Login gagal: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun useToken(savedToken: String) {
        _sessionToken = savedToken
    }

    private suspend fun ensureUserId() {
        if (userId <= 0) {
            for (attempt in 0 until 3) {
                try {
                    val result = getSiteInfo()
                    if (result.isSuccess) {
                        val info = result.getOrNull()
                        if (info != null && info.userid > 0) {
                            userId = info.userid
                            return
                        }
                    }
                } catch (_: Exception) { }
                if (attempt < 2) kotlinx.coroutines.delay(1000L * (attempt + 1))
            }
        }
    }

    // ========== COURSES ==========
    suspend fun getUserCourses(): Result<List<Course>> {
        // Coba scraper halaman /my/ terlebih dahulu
        val scraped = VClassScraper.fetchDashboardCourses()
        if (scraped.isSuccess && scraped.getOrNull()?.isNotEmpty() == true) {
            return scraped
        }

        // Fallback ke REST API jika token tersedia
        return try {
            if (token.isBlank()) {
                return if (scraped.isSuccess) scraped else Result.failure(Exception("Silakan login terlebih dahulu"))
            }
            ensureUserId()
            val response = api.getUserCoursesRaw(token, userId = userId)
            if (response.isSuccessful) {
                val rawBody = response.body()?.string().orEmpty()
                val json = JsonParser.parseString(rawBody)

                if (json.isJsonArray) {
                    val type = object : TypeToken<List<Course>>() {}.type
                    Result.success(gson.fromJson(json, type))
                } else {
                    val moodleError = gson.fromJson(json, MoodleError::class.java)
                    Result.failure(Exception(moodleError.message ?: "Moodle returned an unexpected response"))
                }
            } else {
                if (scraped.isSuccess) scraped else Result.failure(Exception("Failed to get courses: ${response.code()}"))
            }
        } catch (e: Exception) {
            if (scraped.isSuccess) scraped else Result.failure(e)
        }
    }

    // ========== COURSE CONTENTS ==========
    suspend fun getCourseContents(courseId: Int): Result<CourseContentsResponse> {
        val scraped = VClassScraper.fetchCourseSections(courseId)
        if (scraped.isSuccess && scraped.getOrNull()?.isNotEmpty() == true) {
            return scraped
        }

        return try {
            val response = api.getCourseContents(token, courseId = courseId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: emptyList())
            } else {
                if (scraped.isSuccess) scraped else Result.failure(Exception("Failed to get course contents: ${response.code()}"))
            }
        } catch (e: Exception) {
            if (scraped.isSuccess) scraped else Result.failure(e)
        }
    }

    // ========== ASSIGNMENTS ==========
    suspend fun getAssignments(courseIds: List<Int>): Result<AssignmentsResponse> {
        return try {
            val courseIdsMap = courseIds.mapIndexed { index, id -> "courseids[$index]" to id }.toMap()
            val response = api.getAssignments(token, courseIds = courseIdsMap)
            if (response.isSuccessful) {
                Result.success(response.body() ?: AssignmentsResponse())
            } else {
                Result.failure(Exception("Failed to get assignments: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== SUBMISSION STATUS ==========
    suspend fun getSubmissionStatus(assignId: Int): Result<SubmissionStatusResponse> {
        return try {
            ensureUserId()
            val response = api.getSubmissionStatus(token, assignId = assignId, userId = userId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: SubmissionStatusResponse())
            } else {
                Result.failure(Exception("Failed to get submission status: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== UPLOAD FILE ==========
    suspend fun uploadFile(file: File): Result<UploadedFile> {
        return try {
            val requestFile = file.asRequestBody("application/octet-stream".toMediaTypeOrNull())
            val body = MultipartBody.Part.createFormData("file", file.name, requestFile)
            val response = api.uploadFile(body, token)
            if (response.isSuccessful) {
                val files = response.body()
                if (!files.isNullOrEmpty()) {
                    Result.success(files[0])
                } else {
                    Result.failure(Exception("Upload returned empty"))
                }
            } else {
                Result.failure(Exception("Upload failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== SUBMIT ASSIGNMENT (save draft with file & optional text) ==========
    suspend fun submitAssignment(
        assignmentId: Int,
        fileManagerId: Int = 0,
        onlineText: String = ""
    ): Result<SaveSubmissionResponse> {
        return try {
            val response = api.saveSubmission(
                token = token,
                assignmentId = assignmentId,
                fileManagerId = fileManagerId,
                onlinetext = onlineText
            )
            if (response.isSuccessful) {
                val body = response.body()
                // Check for warnings/errors in response
                val warnings = body?.warnings
                if (warnings != null && warnings.isNotEmpty()) {
                    val errorMsg = warnings.joinToString("; ") { it.message }
                    Result.failure(Exception("Submit warning: $errorMsg"))
                } else {
                    Result.success(body ?: SaveSubmissionResponse())
                }
            } else {
                Result.failure(Exception("Submit failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== SUBMIT FOR GRADING (final submit) ==========
    suspend fun submitForGrading(assignmentId: Int): Result<SaveSubmissionResponse> {
        return try {
            val response = api.submitForGrading(
                token = token,
                assignmentId = assignmentId
            )
            if (response.isSuccessful) {
                val body = response.body()
                val warnings = body?.warnings
                if (warnings != null && warnings.isNotEmpty()) {
                    val errorMsg = warnings.joinToString("; ") { it.message }
                    Result.failure(Exception("Submit warning: $errorMsg"))
                } else {
                    Result.success(body ?: SaveSubmissionResponse())
                }
            } else {
                Result.failure(Exception("Submit for grading failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== REVERT / UNSUBMIT (back to draft) ==========
    suspend fun revertSubmissionToDraft(assignmentId: Int): Result<RevertSubmissionResponse> {
        return try {
            ensureUserId()
            val response = api.revertSubmissionToDraft(
                token = token,
                assignmentId = assignmentId,
                userId = userId
            )
            if (response.isSuccessful) {
                val body = response.body()
                val warnings = body?.warnings
                if (warnings != null && warnings.isNotEmpty()) {
                    val errorMsg = warnings.joinToString("; ") { it.message }
                    Result.failure(Exception("Revert warning: $errorMsg"))
                } else {
                    Result.success(body ?: RevertSubmissionResponse())
                }
            } else {
                Result.failure(Exception("Revert failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== FORUM: GET DISCUSSIONS ==========
    suspend fun getForumDiscussions(forumId: Int): Result<ForumDiscussionsResponse> {
        return try {
            val response = api.getForumDiscussions(token, forumId = forumId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: ForumDiscussionsResponse())
            } else {
                Result.failure(Exception("Failed to get discussions: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== FORUM: GET DISCUSSION POSTS ==========
    suspend fun getDiscussionPosts(discussionId: Int): Result<DiscussionPostsResponse> {
        return try {
                Log.d("ForumDebug", "=== getDiscussionPosts START (discussionId=$discussionId) ===")

                // Strategy 1: Try legacy API first (flat list with ALL posts including replies)
                val legacyResponse = api.getLegacyForumDiscussionPosts(token, discussionId = discussionId)
                Log.d("ForumDebug", "Legacy API response: isSuccessful=${legacyResponse.isSuccessful}, code=${legacyResponse.code()}")

                if (legacyResponse.isSuccessful) {
                    val legacyBody = legacyResponse.body()
                    val legacyPostCount = legacyBody?.posts?.size ?: 0
                    Log.d("ForumDebug", "Legacy API posts count: $legacyPostCount")

                    if (legacyBody != null && legacyPostCount > 0) {
                        Log.d("ForumDebug", "Legacy API returned $legacyPostCount posts - using this")
                        return Result.success(legacyBody)
                    }
                    Log.d("ForumDebug", "Legacy API returned empty/null posts, trying main API...")
                } else {
                    Log.d("ForumDebug", "Legacy API failed with code: ${legacyResponse.code()}")
                }

                // Strategy 2: Fallback to main API with manual JSON parsing for deeply nested children
                Log.d("ForumDebug", "Trying main API (mod_forum_get_discussion_posts)...")
                val response = api.getForumDiscussionPostsRaw(token, discussionId = discussionId)
                Log.d("ForumDebug", "Main API response: isSuccessful=${response.isSuccessful}, code=${response.code()}")

                if (response.isSuccessful) {
                    val rawBody = response.body()?.string().orEmpty()
                    Log.d("ForumDebug", "Main API raw body length: ${rawBody.length}")
                    Log.d("ForumDebug", "Main API raw body (first 500): ${rawBody.take(500)}")

                    if (rawBody.isBlank()) {
                        Log.d("ForumDebug", "Main API returned empty body, returning empty result")
                        return Result.success(DiscussionPostsResponse())
                    }

                    val json = JsonParser.parseString(rawBody)

                    if (json.isJsonObject) {
                        val obj = json.asJsonObject

                        // Check for Moodle error response
                        if (obj.has("exception")) {
                            Log.d("ForumDebug", "Main API returned exception: ${obj.get("message")?.asString ?: "unknown error"}")
                            return Result.success(DiscussionPostsResponse())
                        }

                        val allPosts = mutableListOf<DiscussionPost>()

                        // Log all top-level keys in the response
                        Log.d("ForumDebug", "Main API JSON keys: ${obj.keySet()}")

                        // Parse top-level posts and recursively extract ALL nested children
                        val postsArray = obj.getAsJsonArray("posts")
                        Log.d("ForumDebug", "Main API posts array size: ${postsArray?.size() ?: 0}")

                        if (postsArray != null) {
                            for (element in postsArray) {
                                extractPostAndChildrenRecursive(element.asJsonObject, allPosts)
                            }
                        }

                        val warnings = obj.getAsJsonArray("warnings")?.map {
                            gson.fromJson(it, Warning::class.java)
                        }

                        Log.d("ForumDebug", "Total posts after recursive extraction: ${allPosts.size}")
                        Result.success(
                            DiscussionPostsResponse(
                                posts = allPosts,
                                warnings = warnings
                            )
                        )
                    } else {
                        Log.d("ForumDebug", "Main API response is not JsonObject, type: ${json.javaClass.simpleName}")
                        Result.success(DiscussionPostsResponse())
                    }
                } else {
                    Log.d("ForumDebug", "Main API failed with code: ${response.code()}")
                    Result.success(DiscussionPostsResponse())
                }
        } catch (e: Exception) {
            Log.e("ForumDebug", "Error in getDiscussionPosts: ${e.message}", e)
            return Result.failure(e)
        }
    }

    /**
     * Recursively extract a post and ALL its children/grandchildren into a flat list.
     * Moodle can nest replies multiple levels deep.
     */
    private fun extractPostAndChildrenRecursive(obj: JsonObject, result: MutableList<DiscussionPost>) {
        // Parse the current post
        val post = parseDiscussionPost(obj)
        result.add(post)

        // Recursively parse children at any depth
        val children = obj.getAsJsonArray("children")
        if (children != null) {
            for (element in children) {
                if (element.isJsonObject) {
                    extractPostAndChildrenRecursive(element.asJsonObject, result)
                }
            }
        }
    }

    private fun parseDiscussionPost(obj: JsonObject): DiscussionPost {
        return DiscussionPost(
            id = obj.get("id")?.asInt ?: 0,
            parentid = obj.get("parentid")?.asInt,
            userid = obj.get("userid")?.asInt,
            fullname = obj.get("fullname")?.asString,
            userfullname = obj.get("userfullname")?.asString,
            subject = obj.get("subject")?.asString,
            message = obj.get("message")?.asString,
            created = obj.get("created")?.asLong,
            modified = obj.get("modified")?.asLong,
            canreply = obj.get("canreply")?.asBoolean,
            unread = obj.get("unread")?.asBoolean,
            isprivatereply = obj.get("isprivatereply")?.asBoolean,
            profileimageurl = obj.get("profileimageurl")?.asString,
            children = null // flattened, no nested children
        )
    }

    // ========== FORUM: ADD REPLY ==========
    suspend fun addDiscussionReply(postId: Int, message: String): Result<AddPostResponse> {
        return try {
            val response = api.addDiscussionPost(
                token = token,
                postId = postId,
                message = message
            )
            if (response.isSuccessful) {
                Result.success(response.body() ?: AddPostResponse())
            } else {
                Result.failure(Exception("Failed to reply: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== FORUM: NEW DISCUSSION ==========
    suspend fun addNewDiscussion(forumId: Int, subject: String, message: String): Result<AddDiscussionResponse> {
        return try {
            val response = api.addNewDiscussion(
                token = token,
                forumId = forumId,
                subject = subject,
                message = message
            )
            if (response.isSuccessful) {
                Result.success(response.body() ?: AddDiscussionResponse())
            } else {
                Result.failure(Exception("Failed to create discussion: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== QUIZ: GET USER ATTEMPTS ==========
    suspend fun getQuizUserAttempts(quizId: Int): Result<QuizAttemptsResponse> {
        return try {
            ensureUserId()
            val response = api.getQuizUserAttempts(token, quizId = quizId, userId = userId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: QuizAttemptsResponse())
            } else {
                Result.failure(Exception("Failed to get quiz attempts: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== QUIZ: START ATTEMPT ==========
    suspend fun startQuizAttempt(quizId: Int): Result<QuizAttemptResponse> {
        return try {
            val response = api.startQuizAttempt(token, quizId = quizId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: QuizAttemptResponse())
            } else {
                Result.failure(Exception("Failed to start quiz: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== QUIZ: GET ATTEMPT DATA (for active in-progress quiz) ==========
    suspend fun getQuizAttemptData(attemptId: Int, page: Int = 0): Result<QuizAttemptDataResponse> {
        return try {
            val response = api.getQuizAttemptData(token, attemptId = attemptId, page = page)
            if (response.isSuccessful) {
                Result.success(response.body() ?: QuizAttemptDataResponse())
            } else {
                Result.failure(Exception("Failed to get quiz attempt data: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== QUIZ: GET ATTEMPT REVIEW ==========
    suspend fun getQuizAttemptReview(attemptId: Int): Result<QuizAttemptReviewResponse> {
        return try {
            val response = api.getQuizAttemptReview(token, attemptId = attemptId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: QuizAttemptReviewResponse())
            } else {
                Result.failure(Exception("Failed to get attempt review: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== QUIZ: PROCESS ATTEMPT (batch submission) ==========
    suspend fun processQuizAttemptBatch(
        attemptId: Int,
        answers: Map<String, String>,
        finish: Boolean = true,
        timeup: Boolean = false
    ): Result<ProcessAttemptResponse> {
        return try {
            val response = api.processQuizAttemptBatch(
                token = token,
                attemptId = attemptId,
                finishAttempt = if (finish) 1 else 0,
                timeup = if (timeup) 1 else 0,
                data = answers
            )
            if (response.isSuccessful) {
                Result.success(response.body() ?: ProcessAttemptResponse())
            } else {
                Result.failure(Exception("Failed to process attempt: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== QUIZ: PROCESS ATTEMPT (single field) ==========
    suspend fun processQuizAttempt(attemptId: Int, dataName: String, dataValue: String, finish: Boolean = true): Result<ProcessAttemptResponse> {
        return try {
            val response = api.processQuizAttempt(
                token = token,
                attemptId = attemptId,
                dataName = dataName,
                dataValue = dataValue,
                finishAttempt = if (finish) 1 else 0
            )
            if (response.isSuccessful) {
                Result.success(response.body() ?: ProcessAttemptResponse())
            } else {
                Result.failure(Exception("Failed to process attempt: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== QUIZ: GET ACCESS INFO ==========
    suspend fun getQuizAccessInfo(quizId: Int): Result<QuizAccessResponse> {
        return try {
            val response = api.getQuizAccessInformation(token, quizId = quizId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: QuizAccessResponse())
            } else {
                Result.failure(Exception("Failed to get quiz access: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== FORUMS ==========
    suspend fun getForums(courseIds: List<Int>): Result<List<Forum>> {
        return try {
            val courseIdsMap = courseIds.mapIndexed { index, id -> "courseids[$index]" to id }.toMap()
            val response = api.getForums(token, courseIds = courseIdsMap)
            if (response.isSuccessful) {
                Result.success(response.body() ?: emptyList())
            } else {
                Result.failure(Exception("Failed to get forums: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== CALENDAR ==========
    suspend fun getCalendarEvents(): Result<CalendarEventsResponse> {
        val scraped = VClassScraper.fetchUpcomingEvents()
        if (scraped.isSuccess && scraped.getOrNull()?.events?.isNotEmpty() == true) {
            return scraped
        }

        return try {
            val response = api.getCalendarEvents(token)
            if (response.isSuccessful) {
                Result.success(response.body() ?: CalendarEventsResponse())
            } else {
                if (scraped.isSuccess) scraped else Result.failure(Exception("Failed to get calendar events: ${response.code()}"))
            }
        } catch (e: Exception) {
            if (scraped.isSuccess) scraped else Result.failure(e)
        }
    }

    // ========== GRADES ==========
    suspend fun getGrades(courseId: Int, courseName: String = ""): Result<GradesTableResponse> {
        // 1. Coba REST API jika token tersedia
        if (token.isNotBlank()) {
            try {
                ensureUserId()
                val response = api.getGrades(token, courseId = courseId, userId = userId)
                if (response.isSuccessful && response.body()?.tables?.isNotEmpty() == true) {
                    return Result.success(response.body() ?: GradesTableResponse())
                }
            } catch (e: Exception) {
                Log.w("MoodleRepo", "API getGrades failed: ${e.message}, trying scraper fallback")
            }
        }

        // 2. Fallback ke Scraper web session (bekerja untuk semua akun mahasiswa Gunadarma)
        val scraped = VClassScraper.fetchCourseGrades(courseId, courseName)
        if (scraped.isSuccess) {
            val items = scraped.getOrNull().orEmpty()
            val tableData = items.map { item: com.vclass.app.viewmodel.GradeItem ->
                GradeTableData(
                    itemname = GradeCell(content = item.itemName),
                    grade = GradeCell(content = item.grade),
                    range = GradeCell(content = item.weight),
                    percentage = GradeCell(content = item.percentage),
                    feedback = item.feedback?.let { fb -> GradeCell(content = fb) }
                )
            }
            val fakeTable = GradeTable(
                courseid = courseId,
                userid = userId,
                userfullname = "",
                maxdepth = 1,
                tabledata = tableData
            )
            return Result.success(GradesTableResponse(tables = listOf(fakeTable)))
        }

        return Result.failure(scraped.exceptionOrNull() ?: Exception("Gagal mengambil nilai"))
    }

    // ========== SITE INFO ==========
    suspend fun getSiteInfo(): Result<SiteInfo> {
        val sessionMgr = VClassSessionManager
        if (sessionMgr.isLoggedIn) {
            val user = sessionMgr.currentUsername
            val fullName = sessionMgr.currentFullName.ifBlank { user }
            val uid = if (sessionMgr.currentUserId > 0) sessionMgr.currentUserId else 1
            userId = uid
            return Result.success(
                SiteInfo(
                    sitename = "Virtual Class Universitas Gunadarma",
                    username = user,
                    firstname = fullName.split(" ").firstOrNull() ?: user,
                    lastname = fullName.split(" ").drop(1).joinToString(" "),
                    fullname = fullName,
                    userid = uid,
                    siteurl = VClassSessionManager.BASE_URL
                )
            )
        }

        return try {
            if (token.isBlank()) {
                return Result.failure(Exception("Silakan login terlebih dahulu"))
            }
            val response = api.getSiteInfo(token)
            if (response.isSuccessful) {
                val siteInfo = response.body()
                if (siteInfo != null && siteInfo.userid > 0 && siteInfo.fullname.isNotBlank()) {
                    Result.success(siteInfo)
                } else {
                    Result.failure(Exception("Sesi login berakhir. Silakan login ulang."))
                }
            } else {
                Result.failure(Exception("Failed to get site info: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== ALL GRADES ==========
    suspend fun getAllGrades(): Result<GradesTableResponse> {
        return try {
            ensureUserId()
            val response = api.getAllGrades(token, userId = userId)
            if (response.isSuccessful) {
                Result.success(response.body() ?: GradesTableResponse())
            } else {
                Result.failure(Exception("Failed to get all grades: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== QUIZ: FETCH SAVED ANSWERS (for resume) ==========
    suspend fun fetchSavedAnswers(attemptId: Int): Result<Map<Int, String>> {
        return try {
            val response = api.getQuizAttemptReview(token, attemptId = attemptId)
            if (response.isSuccessful) {
                val review = response.body()
                val answers = mutableMapOf<Int, String>()
                review?.questions?.forEach { question ->
                    val slot = question.slot ?: return@forEach
                    // Check options for saved answer data
                    question.options?.forEach { option ->
                        val name = option["name"] as? String ?: return@forEach
                        val value = option["value"] as? String ?: return@forEach
                        if (name.contains(slot.toString() + "_") || name.contains("q" + attemptId + ":" + slot)) {
                            if (value.isNotBlank() && value != "0" && value != "false") {
                                answers[slot] = value
                            }
                        }
                    }
                    // Check html for pre-filled input values
                    val html = question.html.orEmpty()
                    val pat = Regex("\\bname=[\"']([^\":]*:" + slot + "[^\"']*)[\"'][^>]*value=[\"']([^\"']*)[\"']")
                    pat.findAll(html).forEach { match ->
                        val savedValue = match.groupValues[2]
                        if (savedValue.isNotBlank() && savedValue != "0") {
                            answers[slot] = savedValue
                        }
                    }
                }
                Result.success(answers)
            } else {
                Result.failure(Exception("Failed to fetch saved answers: " + response.code()))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

}

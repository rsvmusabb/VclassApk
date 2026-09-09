package com.vclass.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vclass.app.data.local.VClassDatabase
import com.vclass.app.data.model.*
import com.vclass.app.ui.components.forumPostingClosed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import com.vclass.app.data.repository.MoodleRepository
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

// ========== UI STATE ==========
data class DashboardUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val courses: List<Course> = emptyList(),
    val assignments: List<Assignment> = emptyList(),
    val calendarEvents: List<CalendarEvent> = emptyList(),
    val submissionStatuses: Map<Int, SubmissionStatusResponse> = emptyMap(),
    val announcements: List<ForumDiscussion> = emptyList(),
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val isOffline: Boolean = false,
    val unreadCount: Int = 0
)

data class CourseDetailUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val course: Course? = null,
    val sections: List<CourseSection> = emptyList(),
    val assignments: List<Assignment> = emptyList(),
    val forums: List<Forum> = emptyList(),
    val submissionStatuses: Map<Int, SubmissionStatusResponse> = emptyMap(),
    val errorMessage: String? = null
)

data class GradesUiState(
    val isLoading: Boolean = true,
    val grades: List<GradeItem> = emptyList(),
    val errorMessage: String? = null
)

data class QuizDetailUiState(
    val isLoading: Boolean = true,
    val attempts: List<QuizAttemptInfo> = emptyList(),
    val accessInfo: QuizAccessResponse? = null,
    val errorMessage: String? = null
)

data class ProfileUiState(
    val isLoading: Boolean = true,
    val siteInfo: SiteInfo? = null,
    val errorMessage: String? = null
)

data class GradeItem(
    val courseName: String,
    val itemName: String,
    val grade: String?,
    val weight: String?,
    val percentage: String?,
    val feedback: String?
)

// ========== VIEWMODEL ==========
class VClassViewModel(application: Application) : AndroidViewModel(application) {

    val repository = MoodleRepository()
    private val db = VClassDatabase.getInstance(application)
    private val dao = db.dao()

    // Dashboard state
    private val _dashboardState = MutableStateFlow(DashboardUiState())
    val dashboardState: StateFlow<DashboardUiState> = _dashboardState.asStateFlow()

    // Course detail state
    private val _courseDetailState = MutableStateFlow(CourseDetailUiState())
    val courseDetailState: StateFlow<CourseDetailUiState> = _courseDetailState.asStateFlow()

    // Selected assignment for detail view
    private val _selectedAssignment = MutableStateFlow<Assignment?>(null)
    val selectedAssignment: StateFlow<Assignment?> = _selectedAssignment.asStateFlow()

    // Counter to force re-fetch even when same assignment is re-selected
    private val _selectionCounter = MutableStateFlow(0)
    val selectionCounter: StateFlow<Int> = _selectionCounter.asStateFlow()

    private val _selectedSubmissionStatus = MutableStateFlow<SubmissionStatusResponse?>(null)
    val selectedSubmissionStatus: StateFlow<SubmissionStatusResponse?> = _selectedSubmissionStatus.asStateFlow()

    // Grades state
    private val _gradesState = MutableStateFlow(GradesUiState())
    val gradesState: StateFlow<GradesUiState> = _gradesState.asStateFlow()

    // Quiz detail state
    private val _quizDetailState = MutableStateFlow(QuizDetailUiState())
    val quizDetailState: StateFlow<QuizDetailUiState> = _quizDetailState.asStateFlow()

    // Profile state
    private val _profileState = MutableStateFlow(ProfileUiState())
    val profileState: StateFlow<ProfileUiState> = _profileState.asStateFlow()

    // Quiz/forum modules for Dashboard are exposed as observable StateFlows below
    // (declared after their backing MutableStateFlows to keep init order valid).

    // Quiz attempts cache: quizId -> list of attempts
    private val _quizAttemptsMap = MutableStateFlow<Map<Int, List<QuizAttemptInfo>>>(emptyMap())
    val quizAttempts: StateFlow<Map<Int, List<QuizAttemptInfo>>> = _quizAttemptsMap.asStateFlow()

    // Quiz access info cache: quizId -> access info
    private val _quizAccessInfoMap = MutableStateFlow<Map<Int, QuizAccessResponse>>(emptyMap())
    val quizAccessInfo: StateFlow<Map<Int, QuizAccessResponse>> = _quizAccessInfoMap.asStateFlow()

    // Internal caches populated during loadDashboard
    private val _courseModulesForDashboard = MutableStateFlow<List<CourseModule>>(emptyList())
    private val _forumModulesForDashboard = MutableStateFlow<List<Forum>>(emptyList())

    // Observable so Compose recomposes when modules finish loading (was a plain getter -> stale UI).
    val activeQuizModules: StateFlow<List<CourseModule>> =
        _courseModulesForDashboard
            .map { mods -> mods.filter { it.modname == "quiz" } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val activeForumModules: StateFlow<List<Forum>> =
        _forumModulesForDashboard
            .map { forums -> forums.filter { forumPostingClosed(it).not() } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Dark mode
    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // Job for periodic submission status refresh
    private var submissionRefreshJob: Job? = null

    init {
        // Start periodic submission status refresh for selected assignment
        startSubmissionStatusRefresh()
    }

    fun initLoadIfLoggedIn() {
        android.util.Log.d("VClassVM", "initLoadIfLoggedIn called, token=${MoodleRepository.sessionToken.take(10)}...")
        if (MoodleRepository.sessionToken.isNotBlank()) {
            android.util.Log.d("VClassVM", "Token found, loading dashboard...")
            loadDashboard()
        } else {
            android.util.Log.d("VClassVM", "No token, skip dashboard load")
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Stop the refresh job when ViewModel is cleared
        submissionRefreshJob?.cancel()
    }

    fun setDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
    }

    // ========== DASHBOARD ==========
    fun loadDashboard(isRefresh: Boolean = false) {
        android.util.Log.d("VClassVM", "loadDashboard called, token=${MoodleRepository.sessionToken.take(10)}...")
        viewModelScope.launch {
            if (isRefresh) {
                _dashboardState.value = _dashboardState.value.copy(isRefreshing = true)
            } else {
                _dashboardState.value = DashboardUiState(isLoading = true)
                android.util.Log.d("VClassVM", "Set isLoading=true")
            }

            // Step 1: Get courses
            android.util.Log.d("VClassVM", "Fetching user courses...")
            val coursesResult = repository.getUserCourses()
            android.util.Log.d("VClassVM", "getUserCourses result: isSuccess=${coursesResult.isSuccess}, isFailure=${coursesResult.isFailure}")
            if (coursesResult.isFailure) {
                android.util.Log.e("VClassVM", "getUserCourses failed: ${coursesResult.exceptionOrNull()?.message}")
                val cachedCourses: List<com.vclass.app.data.local.CourseEntity> = try {
                    dao.getAllCourses().firstOrNull() ?: emptyList()
                } catch (_: Exception) {
                    emptyList()
                }
                val courses = mutableListOf<Course>()
                for (entity in cachedCourses) {
                    courses.add(
                        Course(
                            id = entity.id,
                            shortname = entity.shortname,
                            fullname = entity.fullname,
                            displayname = entity.displayname ?: "",
                            progress = entity.progress,
                            completed = entity.completed,
                            startdate = entity.startdate,
                            enddate = entity.enddate,
                            lastaccess = entity.lastaccess
                        )
                    )
                }
                _dashboardState.value = _dashboardState.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    isOffline = true,
                    errorMessage = coursesResult.exceptionOrNull()?.message
                )
                return@launch
            }
            // FIX: Use getOrNull() instead of getOrDefault() to avoid overload ambiguity
            val courses = coursesResult.getOrNull() ?: emptyList()
            val courseIds = mutableListOf<Int>()
            for (course in courses) {
                courseIds.add(course.id)
            }

            // Cache courses (use withContext for suspend DAO functions)
            withContext(Dispatchers.IO) {
                dao.insertCourses(courses.map { course ->
                    com.vclass.app.data.local.CourseEntity(
                        id = course.id,
                        shortname = course.shortname,
                        fullname = course.fullname,
                        displayname = course.displayname,
                        progress = course.progress,
                        completed = course.completed,
                        startdate = course.startdate,
                        enddate = course.enddate,
                        lastaccess = course.lastaccess
                    )
                })
            }

            // Step 2: Get assignments for all courses
            val assignmentsResult = repository.getAssignments(courseIds)
            val allAssignments = mutableListOf<Assignment>()
            val assignmentsResponse = assignmentsResult.getOrNull() ?: AssignmentsResponse()
            assignmentsResponse.courses?.forEach { courseWithAssignments ->
                courseWithAssignments.assignments?.forEach { assignment ->
                    allAssignments.add(assignment)
                }
            }

            // Cache assignments
            withContext(Dispatchers.IO) {
                dao.insertAssignments(allAssignments.map { assignment ->
                    com.vclass.app.data.local.AssignmentEntity(
                        id = assignment.id,
                        cmid = assignment.cmid,
                        courseId = assignment.course,
                        name = assignment.name,
                        duedate = assignment.duedate,
                        allowsubmissionsfromdate = assignment.allowsubmissionsfromdate,
                        grade = assignment.grade,
                        intro = assignment.intro,
                        submissionStatus = null
                    )
                })
            }

            // Step 3: Get calendar events
            val calendarResult = repository.getCalendarEvents()
            val events = mutableListOf<CalendarEvent>()
            val calendarResponse = calendarResult.getOrNull() ?: CalendarEventsResponse()
            events.addAll(calendarResponse.events ?: emptyList())

            // Step 4-5c: parallelized network calls for better latency
            val statuses = mutableMapOf<Int, SubmissionStatusResponse>()
            var unreadCount = 0
            val announcements = mutableListOf<ForumDiscussion>()
            val allQuizModules = mutableListOf<CourseModule>()
            val allForumModules = mutableListOf<Forum>()

            coroutineScope {
                // Fetch submission statuses for all assignments
                val statusDeferred = allAssignments.map { assignment ->
                    async { repository.getSubmissionStatus(assignment.id) }
                }
                val statusResults = statusDeferred.awaitAll()
                for (i in statusResults.indices) {
                    val statusResult = statusResults[i]
                    if (statusResult.isSuccess) {
                        val status = statusResult.getOrNull() ?: SubmissionStatusResponse()
                        val assignmentId = allAssignments[i].id
                        statuses[assignmentId] = status
                        if (status.lastattempt?.submission?.status != "submitted") {
                            unreadCount++
                        }
                        withContext(Dispatchers.IO) {
                            dao.updateSubmissionStatus(
                                assignmentId = assignmentId,
                                status = status.lastattempt?.submission?.status ?: "none"
                            )
                        }
                    }
                }

                try {
                    val forumsResult = repository.getForums(courseIds)
                    if (forumsResult.isSuccess) {
                        val forums = forumsResult.getOrNull() ?: emptyList()
                        allForumModules.addAll(forums)
                        val discussionDeferred = mutableListOf<kotlinx.coroutines.Deferred<Result<ForumDiscussionsResponse>>>()
                        for (forum in forums) {
                            if (forum.type == "news") {
                                discussionDeferred.add(async { repository.getForumDiscussions(forum.id) })
                            }
                        }
                        val discussionResults = discussionDeferred.awaitAll()
                        for (discResult in discussionResults) {
                            if (discResult.isSuccess) {
                                val discResp = discResult.getOrNull() ?: ForumDiscussionsResponse()
                                announcements.addAll(discResp.discussions.orEmpty().take(2))
                            }
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("VClassVM", "Exception ignored", e)
                }

                // Fetch course contents to find quiz modules
                val contentsDeferred = courses.map { course ->
                    async { repository.getCourseContents(course.id) }
                }
                val contentsResults = contentsDeferred.awaitAll()
                for (contentsResult in contentsResults) {
                    if (contentsResult.isSuccess) {
                        val sections = contentsResult.getOrNull() ?: emptyList()
                        for (section in sections) {
                            section.modules?.forEach { module ->
                                if (module.modname == "quiz") {
                                    allQuizModules.add(module)
                                }
                            }
                        }
                    }
                }

                // Fetch quiz attempts and access info
                val quizAttempts = mutableMapOf<Int, List<QuizAttemptInfo>>()
                val quizAccess = mutableMapOf<Int, QuizAccessResponse>()
                val quizMetaJobs = mutableListOf<kotlinx.coroutines.Job>() // Use Job + launch, not Deferred<Unit>
                for (quizMod in allQuizModules) {
                    val qId = quizMod.instance ?: quizMod.id
                    quizMetaJobs.add(launch { 
                        repository.getQuizUserAttempts(qId).onSuccess { resp ->
                            quizAttempts[quizMod.id] = resp.attempts ?: emptyList()
                        }
                    })
                    quizMetaJobs.add(launch {
                        repository.getQuizAccessInfo(qId).onSuccess { resp ->
                            quizAccess[quizMod.id] = resp
                        }
                    })
                }
                _quizAttemptsMap.value = quizAttempts
                _quizAccessInfoMap.value = quizAccess
            }

            _courseModulesForDashboard.value = allQuizModules
            _forumModulesForDashboard.value = allForumModules

            _dashboardState.value = DashboardUiState(
                isLoading = false,
                isRefreshing = false,
                courses = courses,
                assignments = allAssignments,
                calendarEvents = events,
                submissionStatuses = statuses,
                announcements = announcements,
                isOffline = false,
                unreadCount = unreadCount
            )
        }
    }

    // ========== SEARCH ==========
    fun searchAssignments(query: String) {
        _dashboardState.value = _dashboardState.value.copy(searchQuery = query)
    }

    fun getFilteredAssignments(): List<Assignment> {
        val state = _dashboardState.value
        val query = state.searchQuery.lowercase()
        return if (query.isBlank()) {
            state.assignments
        } else {
            state.assignments.filter {
                it.name.lowercase().contains(query)
            }
        }
    }

    // ========== COURSE DETAIL ==========
    fun loadCourseDetail(course: Course, isRefresh: Boolean = false) {
        viewModelScope.launch {
            if (isRefresh) {
                _courseDetailState.value = _courseDetailState.value.copy(isRefreshing = true)
            } else {
                _courseDetailState.value = CourseDetailUiState(isLoading = true, course = course)
            }

            val courseId = course.id

            val contentsResult = repository.getCourseContents(courseId)
            val sections = contentsResult.getOrNull() ?: emptyList()

            val assignmentsResult = repository.getAssignments(listOf(courseId))
            val assignments = mutableListOf<Assignment>()
            val assignmentsResp = assignmentsResult.getOrNull() ?: AssignmentsResponse()
            assignmentsResp.courses?.forEach { cwa ->
                cwa.assignments?.forEach { asgn ->
                    assignments.add(asgn)
                }
            }

            val forumsResult = repository.getForums(listOf(courseId))
            val forums = forumsResult.getOrNull() ?: emptyList()

            // Cache forums
            withContext(Dispatchers.IO) {
                dao.insertForums(forums.map { forum ->
                    com.vclass.app.data.local.ForumEntity(
                        id = forum.id,
                        courseId = forum.course,
                        type = forum.type,
                        name = forum.name,
                        intro = forum.intro,
                        duedate = forum.duedate,
                        numdiscussions = forum.numdiscussions
                    )
                })
            }

            val statuses = mutableMapOf<Int, SubmissionStatusResponse>()
            for (assignment in assignments) {
                val statusResult = repository.getSubmissionStatus(assignment.id)
                if (statusResult.isSuccess) {
                    statuses[assignment.id] = statusResult.getOrNull() ?: SubmissionStatusResponse()
                }
            }

            _courseDetailState.value = CourseDetailUiState(
                isLoading = false,
                isRefreshing = false,
                course = course,
                sections = sections,
                assignments = assignments,
                forums = forums,
                submissionStatuses = statuses
            )
        }
    }

    // ========== ASSIGNMENT DETAIL ==========
    fun selectAssignment(assignment: Assignment) {
        _selectedAssignment.value = assignment
        _selectionCounter.value = _selectionCounter.value + 1
        // Always fetch fresh status from server when selecting an assignment
        fetchAndSyncSubmissionStatus(assignment.id)
        // Restart refresh job for the newly selected assignment
        restartSubmissionStatusRefresh()
    }

    fun clearSelectedAssignment() {
        _selectedAssignment.value = null
        _selectedSubmissionStatus.value = null
        // Stop refresh when no assignment is selected
        submissionRefreshJob?.cancel()
    }

    // ========== SUBMISSION STATUS REFRESH ==========
    private fun startSubmissionStatusRefresh() {
        // Cancel any existing job and wait for it to finish
        submissionRefreshJob?.cancel()
        
        // Start new job for periodic refresh (every 10 seconds for timely updates)
        submissionRefreshJob = viewModelScope.launch {
            submissionRefreshJob?.join()
            while (isActive) {
                delay(10000) // 10 seconds
                val currentAssignment = _selectedAssignment.value
                if (currentAssignment != null) {
                    refreshSubmissionStatus(currentAssignment.id)
                }
            }
        }
    }

    private fun restartSubmissionStatusRefresh() {
        startSubmissionStatusRefresh()
    }

    private fun refreshSubmissionStatus(assignmentId: Int) {
        viewModelScope.launch {
            val result = repository.getSubmissionStatus(assignmentId)
            if (result.isSuccess) {
                val newStatus = result.getOrNull() ?: return@launch
                _selectedSubmissionStatus.value = newStatus

                // Sync to dashboard state
                val currentDashboard = _dashboardState.value
                val updatedDashboardStatuses = currentDashboard.submissionStatuses.toMutableMap()
                updatedDashboardStatuses[assignmentId] = newStatus
                // Recalculate unread count
                var unreadCount = 0
                for (a in currentDashboard.assignments) {
                    val s = updatedDashboardStatuses[a.id]
                    if (s?.lastattempt?.submission?.status != "submitted") {
                        unreadCount++
                    }
                }
                _dashboardState.value = currentDashboard.copy(
                    submissionStatuses = updatedDashboardStatuses,
                    unreadCount = unreadCount
                )

                // Sync to course detail state
                val currentCourseDetail = _courseDetailState.value
                if (currentCourseDetail.assignments.any { it.id == assignmentId }) {
                    val updatedCourseStatuses = currentCourseDetail.submissionStatuses.toMutableMap()
                    updatedCourseStatuses[assignmentId] = newStatus
                    _courseDetailState.value = currentCourseDetail.copy(
                        submissionStatuses = updatedCourseStatuses
                    )
                }
            }
        }
    }

    // Manual refresh function that can be called from UI
    fun refreshSelectedSubmissionStatus() {
        val assignmentId = _selectedAssignment.value?.id
        if (assignmentId != null) {
            refreshSubmissionStatus(assignmentId)
        }
    }

    /**
     * Fetch fresh submission status for a single assignment from server.
     * Used when opening the detail sheet to guarantee latest state.
     */
    fun fetchAndSyncSubmissionStatus(assignmentId: Int) {
        refreshSubmissionStatus(assignmentId)
    }

    // ========== REVERT / UNSUBMIT ==========
    fun revertSubmission(assignmentId: Int, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.revertSubmissionToDraft(assignmentId)
            if (result.isSuccess) {
                // Refresh status after revert
                fetchAndSyncSubmissionStatus(assignmentId)
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.message)
            }
        }
    }

    // ========== GRADES ==========
    fun loadGrades(courses: List<Course>) {
        viewModelScope.launch {
            _gradesState.value = GradesUiState(isLoading = true)
            val grades = mutableListOf<GradeItem>()
            for (course in courses) {
                val scraped = com.vclass.app.data.remote.VClassScraper.fetchCourseGrades(course.id, course.shortname)
                if (scraped.isSuccess && scraped.getOrNull()?.isNotEmpty() == true) {
                    grades.addAll(scraped.getOrNull()!!)
                    continue
                }

                val result = repository.getGrades(course.id)
                result.onSuccess { response ->
                    response.tables?.forEach { table ->
                        table.tabledata?.forEach { row ->
                            val itemName = row.itemname?.content ?: ""
                            if (itemName.isNotBlank() && itemName != "Course total") {
                                grades.add(
                                    GradeItem(
                                        courseName = course.shortname,
                                        itemName = itemName,
                                        grade = row.grade?.content,
                                        weight = row.weight?.content,
                                        percentage = row.percentage?.content,
                                        feedback = row.feedback?.content
                                    )
                                )
                            }
                        }
                    }
                }
            }
            _gradesState.value = GradesUiState(isLoading = false, grades = grades)
        }
    }

    // ========== QUIZ ==========
    fun loadQuizDetail(quizId: Int) {
        viewModelScope.launch {
            _quizDetailState.value = QuizDetailUiState(isLoading = true)
            coroutineScope {
                val accessDeferred = async { repository.getQuizAccessInfo(quizId) }
                val attemptsDeferred = async { repository.getQuizUserAttempts(quizId) }

                val accessResult = accessDeferred.await()
                val attemptsResult = attemptsDeferred.await()

                if (attemptsResult.isSuccess) {
                    val attempts = attemptsResult.getOrNull() ?: QuizAttemptsResponse()
                    _quizDetailState.value = QuizDetailUiState(
                        isLoading = false,
                        attempts = attempts.attempts ?: emptyList(),
                        accessInfo = accessResult.getOrNull()
                    )
                } else {
                    _quizDetailState.value = QuizDetailUiState(
                        isLoading = false,
                        errorMessage = attemptsResult.exceptionOrNull()?.message
                    )
                }
            }
        }
    }

    // ========== PROFILE ==========
    fun loadProfile() {
        viewModelScope.launch {
            _profileState.value = ProfileUiState(isLoading = true)
            val result = repository.getSiteInfo()
            result.onSuccess { info ->
                _profileState.value = ProfileUiState(
                    isLoading = false,
                    siteInfo = info
                )
            }.onFailure { e ->
                _profileState.value = ProfileUiState(
                    isLoading = false,
                    errorMessage = e.message
                )
            }
        }
    }
}
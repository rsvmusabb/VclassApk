package com.vclass.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vclass.app.data.model.*
import com.vclass.app.ui.theme.*
import com.vclass.app.viewmodel.VClassViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizListScreen(
    viewModel: VClassViewModel,
    onBack: () -> Unit,
    onQuizClick: (CourseModule) -> Unit = {}
) {
    val quizAttemptsMap by viewModel.quizAttempts.collectAsState()
    val quizAccessInfoMap by viewModel.quizAccessInfo.collectAsState()
    val allQuizModules by viewModel.activeQuizModules.collectAsState()

    val activeQuizzes = remember(allQuizModules, quizAttemptsMap, quizAccessInfoMap) {
        allQuizModules.filter { quiz ->
            val attempts = quizAttemptsMap[quiz.id] ?: emptyList()
            val access = quizAccessInfoMap[quiz.id]
            val canAttempt = access?.canattempt ?: true
            val notFullyDone = attempts.none { it.state == "finished" }
            canAttempt && notFullyDone
        }.sortedByDescending { quiz ->
            val attempts = quizAttemptsMap[quiz.id] ?: emptyList()
            attempts.maxOfOrNull { it.timemodified ?: it.timestart ?: 0L } ?: 0L
        }
    }

    val finishedQuizzes = remember(allQuizModules, quizAttemptsMap) {
        allQuizModules.filter { quiz ->
            val attempts = quizAttemptsMap[quiz.id] ?: emptyList()
            attempts.any { it.state == "finished" }
        }.sortedByDescending { quiz ->
            val attempts = quizAttemptsMap[quiz.id] ?: emptyList()
            attempts.filter { it.state == "finished" }
                .maxOfOrNull { it.timefinish ?: it.timemodified ?: 0L } ?: 0L
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quiz", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Active quizzes
            if (activeQuizzes.isNotEmpty()) {
                item {
                    Text(
                        "Perlu Dikerjakan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = WarningOrange
                    )
                }
                items(activeQuizzes) { quiz ->
                    val attempts = quizAttemptsMap[quiz.id] ?: emptyList()
                    val lastAttempt = attempts.maxByOrNull { it.timemodified ?: it.timestart ?: 0L }
                    val isInProgress = lastAttempt?.state == "inprogress"
                    DashboardQuizCard(
                        quiz = quiz,
                        isDone = false,
                        isInProgress = isInProgress,
                        attemptCount = attempts.size,
                        lastAttemptTime = lastAttempt?.timestart,
                        onClick = {
                            viewModel.loadQuizDetail(quiz.instance ?: quiz.id)
                            onQuizClick(quiz)
                        }
                    )
                }
                item { SectionDivider() }
            }

            // Finished quizzes
            if (finishedQuizzes.isNotEmpty()) {
                item {
                    Text(
                        "Selesai",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SuccessGreen
                    )
                }
                items(finishedQuizzes) { quiz ->
                    val attempts = quizAttemptsMap[quiz.id] ?: emptyList()
                    val finishedAttempt = attempts.filter { it.state == "finished" }
                        .maxByOrNull { it.timefinish ?: 0L }
                    DashboardQuizCard(
                        quiz = quiz,
                        isDone = true,
                        isInProgress = false,
                        attemptCount = attempts.size,
                        lastAttemptTime = finishedAttempt?.timefinish,
                        onClick = {
                            viewModel.loadQuizDetail(quiz.instance ?: quiz.id)
                            onQuizClick(quiz)
                        }
                    )
                }
            }

            // Empty state
            if (activeQuizzes.isEmpty() && finishedQuizzes.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Quiz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Belum ada quiz",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

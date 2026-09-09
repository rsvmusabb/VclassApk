package com.vclass.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vclass.app.data.model.*
import com.vclass.app.ui.components.*
import com.vclass.app.ui.theme.*
import com.vclass.app.viewmodel.VClassViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentScreen(
    viewModel: VClassViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.dashboardState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val now = System.currentTimeMillis() / 1000

    // Keep overdue-but-unsubmitted tasks visible (previously they vanished from both tabs).
    val unsubmitted = remember(state.assignments, state.submissionStatuses) {
        state.assignments.filter { a ->
            val s = state.submissionStatuses[a.id]
            val isSubmitted = s?.lastattempt?.submission?.status == "submitted"
            !isSubmitted
        }.sortedByDescending { it.timemodified ?: it.duedate ?: 0L }
    }

    val submitted = remember(state.assignments, state.submissionStatuses) {
        state.assignments.filter { a ->
            val s = state.submissionStatuses[a.id]
            s?.lastattempt?.submission?.status == "submitted"
        }.sortedByDescending { a ->
            val s = state.submissionStatuses[a.id]
            s?.lastattempt?.submission?.timemodified ?: 0L
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tugas", fontWeight = FontWeight.Bold) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Tab row
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = GunadarmaBlue
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Belum Submit",
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == 0) GunadarmaBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (unsubmitted.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                PastelPillBadge(
                                    text = "${unsubmitted.size}",
                                    bgColor = PastelOrangeBg,
                                    textColor = PastelOrangeText
                                )
                            }
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Sudah Submit",
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == 1) GunadarmaBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (submitted.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                PastelPillBadge(
                                    text = "${submitted.size}",
                                    bgColor = PastelGreenBg,
                                    textColor = PastelGreenText
                                )
                            }
                        }
                    }
                )
            }

            when (selectedTab) {
                0 -> {
                    if (unsubmitted.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "Semua tugas sudah dikerjakan! 🎉",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SuccessGreen
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Urgent section (< 1 hour)
                            val urgent = unsubmitted.filter { a ->
                                (a.duedate ?: 0L) > 0 && (a.duedate ?: 0L) - now <= 3600L && (a.duedate ?: 0L) > now
                            }
                            if (urgent.isNotEmpty()) {
                                item {
                                    Text(
                                        "🚨 Deadline Mendekat (< 1 jam)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ErrorRed
                                    )
                                }
                                items(urgent) { assignment ->
                                    val course = state.courses.find { it.id == assignment.course }
                                    AssignmentCard(
                                        assignment = assignment,
                                        courseName = course?.shortname ?: "",
                                        submissionStatus = state.submissionStatuses[assignment.id],
                                        onClick = { viewModel.selectAssignment(assignment) },
                                        isUrgent = true
                                    )
                                }
                            }

                            // Near deadline (< 24 hours)
                            val near = unsubmitted.filter { a ->
                                (a.duedate ?: 0L) > 0 &&
                                (a.duedate ?: 0L) - now > 3600L &&
                                (a.duedate ?: 0L) - now <= 86400L
                            }
                            if (near.isNotEmpty()) {
                                item {
                                    Text(
                                        "⏰ Deadline Besok",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = WarningOrange,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                                items(near) { assignment ->
                                    val course = state.courses.find { it.id == assignment.course }
                                    AssignmentCard(
                                        assignment = assignment,
                                        courseName = course?.shortname ?: "",
                                        submissionStatus = state.submissionStatuses[assignment.id],
                                        onClick = { viewModel.selectAssignment(assignment) }
                                    )
                                }
                            }

                            // Later / no deadline
                            val later = unsubmitted.filter { a ->
                                !urgent.contains(a) && !near.contains(a)
                            }
                            if (later.isNotEmpty()) {
                                item {
                                    Text(
                                        "📋 Mendatang",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                                items(later) { assignment ->
                                    val course = state.courses.find { it.id == assignment.course }
                                    AssignmentCard(
                                        assignment = assignment,
                                        courseName = course?.shortname ?: "",
                                        submissionStatus = state.submissionStatuses[assignment.id],
                                        onClick = { viewModel.selectAssignment(assignment) }
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (submitted.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Assignment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "Belum ada tugas yang disubmit",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(submitted) { assignment ->
                                val course = state.courses.find { it.id == assignment.course }
                                AssignmentCard(
                                    assignment = assignment,
                                    courseName = course?.shortname ?: "",
                                    submissionStatus = state.submissionStatuses[assignment.id],
                                    onClick = { viewModel.selectAssignment(assignment) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

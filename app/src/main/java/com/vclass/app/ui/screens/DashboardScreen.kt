package com.vclass.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vclass.app.data.model.*
import com.vclass.app.ui.components.*
import com.vclass.app.ui.theme.*
import com.vclass.app.viewmodel.VClassViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: VClassViewModel,
    onNavigate: (String) -> Unit
) {
    val state by viewModel.dashboardState.collectAsState()
    val quizAttemptsMap by viewModel.quizAttempts.collectAsState()
    val activeQuizModules by viewModel.activeQuizModules.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()
    val now = System.currentTimeMillis() / 1000

    // Top 5 urgent items
    val topAssignments = remember(state.assignments, state.submissionStatuses) {
        state.assignments.filter { a ->
            val s = state.submissionStatuses[a.id]
            s?.lastattempt?.submission?.status != "submitted"
        }.sortedByDescending { it.timemodified ?: it.duedate ?: 0L }.take(5)
    }

    val topQuizzes = remember(activeQuizModules, quizAttemptsMap) {
        activeQuizModules.filter { quiz ->
            val attempts = quizAttemptsMap[quiz.id] ?: emptyList()
            attempts.none { it.state == "finished" }
        }.sortedByDescending { quiz ->
            val attempts = quizAttemptsMap[quiz.id] ?: emptyList()
            attempts.maxOfOrNull { it.timemodified ?: 0L } ?: 0L
        }.take(3)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadDashboard(isRefresh = true) },
            state = pullRefreshState,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header (Modern clean SaaS greeting)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Halo, Mahasiswa 👋",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "V-Class Gunadarma",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { onNavigate("settings") },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .size(42.dp)
                        ) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "Pengaturan",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Quick Access Section (Matching reference square/card layout)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Akses Cepat",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Top 3 Quick Cards (Tugas, Quiz, Matkul)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickAccessCard(
                                title = "Tugas Aktif",
                                subtitle = "${topAssignments.size} menunggu",
                                icon = Icons.AutoMirrored.Filled.Assignment,
                                iconBg = PastelYellowBg,
                                iconColor = PastelYellowText,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate("assignments") }
                            )
                            QuickAccessCard(
                                title = "Kuis Aktif",
                                subtitle = "${topQuizzes.size} tersedia",
                                icon = Icons.Default.Quiz,
                                iconBg = PastelBlueBg,
                                iconColor = GunadarmaBlue,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate("quizzes") }
                            )
                        }

                        // Bottom Quick Actions (Matkul, Kalender, Nilai)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionChip(
                                label = "Mata Kuliah",
                                icon = Icons.Default.School,
                                iconBg = PastelGreenBg,
                                iconColor = PastelGreenText,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate("courses") }
                            )
                            QuickActionChip(
                                label = "Kalender",
                                icon = Icons.Default.CalendarMonth,
                                iconBg = PastelPurpleBg,
                                iconColor = PastelPurpleText,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate("calendar") }
                            )
                            QuickActionChip(
                                label = "Nilai",
                                icon = Icons.Default.Grade,
                                iconBg = PastelOrangeBg,
                                iconColor = PastelOrangeText,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate("grades") }
                            )
                        }

                        // Row 2: Campus Services (BAAK & StudentSite)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionChip(
                                label = "Info BAAK",
                                icon = Icons.Default.AccountBalance,
                                iconBg = PastelBlueBg,
                                iconColor = GunadarmaBlue,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate("baak") }
                            )
                            QuickActionChip(
                                label = "StudentSite",
                                icon = Icons.Default.School,
                                iconBg = PastelPurpleBg,
                                iconColor = PastelPurpleText,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate("studentsite") }
                            )
                            QuickActionChip(
                                label = "Cari Jadwal",
                                icon = Icons.Default.Search,
                                iconBg = PastelYellowBg,
                                iconColor = PastelYellowText,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate("baak") }
                            )
                        }
                    }
                }

                // Banner Card (Inspired by reference "Upgrade your account!" card)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(PastelBlueBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Sync,
                                    contentDescription = null,
                                    tint = GunadarmaBlue,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Google Calendar Sync",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Sinkronkan tugas & jadwal kuliah ke Google Calendar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onNavigate("calendar") },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = GunadarmaBlue),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Buka",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // BAAK Campus Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(PastelPurpleBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = PastelPurpleText,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Portal BAAK Gunadarma",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Pengumuman kampus, cari jadwal kuliah, ujian & loket",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onNavigate("baak") },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = GunadarmaBlue),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Akses",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // UG StudentSite Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(PastelOrangeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.School,
                                    contentDescription = null,
                                    tint = PastelOrangeText,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "UG StudentSite v4.0",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Nilai DNS, Rangkuman, Tagihan VA Bank & Aktivasi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onNavigate("studentsite") },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = GunadarmaBlue),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Buka",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Recent Assignments (Matching reference "Recent" list style)
                if (topAssignments.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Tugas Terbaru",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                PastelPillBadge(
                                    text = "${topAssignments.size}",
                                    bgColor = PastelBlueBg,
                                    textColor = GunadarmaBlue
                                )
                            }
                            TextButton(onClick = { onNavigate("assignments") }) {
                                Text("Lihat Semua", color = GunadarmaBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    items(topAssignments) { assignment ->
                        val course = state.courses.find { it.id == assignment.course }
                        val isUrgent = (assignment.duedate ?: 0L) > 0 && (assignment.duedate ?: 0L) - now <= 86400L && (assignment.duedate ?: 0L) > now
                        AssignmentCard(
                            assignment = assignment,
                            courseName = course?.shortname ?: "",
                            submissionStatus = state.submissionStatuses[assignment.id],
                            onClick = { viewModel.selectAssignment(assignment) },
                            isUrgent = isUrgent
                        )
                    }
                }

                // Active Quizzes Section
                if (topQuizzes.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Kuis Aktif",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                PastelPillBadge(
                                    text = "${topQuizzes.size}",
                                    bgColor = PastelYellowBg,
                                    textColor = PastelYellowText
                                )
                            }
                            TextButton(onClick = { onNavigate("quizzes") }) {
                                Text("Lihat Semua", color = GunadarmaBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    items(topQuizzes) { quiz ->
                        val attempts = quizAttemptsMap[quiz.id] ?: emptyList()
                        val lastAttempt = attempts.maxByOrNull { it.timemodified ?: 0L }
                        DashboardQuizCard(
                            quiz = quiz,
                            isDone = false,
                            isInProgress = lastAttempt?.state == "inprogress",
                            attemptCount = attempts.size,
                            lastAttemptTime = lastAttempt?.timestart,
                            onClick = { onNavigate("quizzes") }
                        )
                    }
                }

                // Empty state if all clear
                if (topAssignments.isEmpty() && topQuizzes.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = PastelGreenBg),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, PastelGreenText.copy(alpha = 0.2f))
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = PastelGreenText,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    "Semua tugas & kuis beres! 🎉",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PastelGreenText
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Tidak ada tanggungan tugas mendesak saat ini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

// ========== QUICK ACCESS CARD (Square-ish with pastel icon box) ==========
@Composable
fun QuickAccessCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ========== QUICK ACTION CHIP ==========
@Composable
fun QuickActionChip(
    label: String,
    icon: ImageVector,
    iconBg: Color,
    iconColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ========== DASHBOARD QUIZ CARD ==========
@Composable
fun DashboardQuizCard(
    quiz: CourseModule,
    isDone: Boolean,
    isInProgress: Boolean,
    attemptCount: Int,
    lastAttemptTime: Long?,
    onClick: () -> Unit
) {
    val (badgeBg, badgeText, statusLabel, iconBg, iconColor) = when {
        isDone -> Quintuple(PastelGreenBg, PastelGreenText, "Selesai", PastelGreenBg, SuccessGreen)
        isInProgress -> Quintuple(PastelOrangeBg, PastelOrangeText, "Sedang Dikerjakan", PastelOrangeBg, PastelOrangeText)
        attemptCount > 0 -> Quintuple(PastelYellowBg, PastelYellowText, "Belum Selesai", PastelYellowBg, PastelYellowText)
        else -> Quintuple(PastelBlueBg, PastelBlueText, "Belum Dikerjakan", PastelBlueBg, GunadarmaBlue)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isDone) Icons.Default.CheckCircle else Icons.Default.Quiz,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = quiz.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isDone && lastAttemptTime != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "Selesai ${lastAttemptTime.toTimeAgo()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SuccessGreen
                    )
                } else if (isInProgress) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "Dikerjakan ${lastAttemptTime?.toTimeAgo() ?: ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarningOrange
                    )
                } else if (attemptCount > 0) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "$attemptCount attempt, belum selesai",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarningOrange
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            PastelPillBadge(
                text = statusLabel,
                bgColor = badgeBg,
                textColor = badgeText
            )
        }
    }
}

@Composable
fun AnnouncementCard(announcement: ForumDiscussion) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PastelOrangeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Campaign,
                    contentDescription = null,
                    tint = PastelOrangeText,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = announcement.subject ?: announcement.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = announcement.userfullname ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Backward-compatible QuickStatCard & MenuButton
@Composable
fun QuickStatCard(
    title: String,
    count: Int,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    QuickAccessCard(
        title = title,
        subtitle = "$count aktif",
        icon = icon,
        iconBg = PastelBlueBg,
        iconColor = GunadarmaBlue,
        modifier = modifier,
        onClick = onClick
    )
}

@Composable
fun MenuButton(
    label: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    QuickActionChip(
        label = label,
        icon = icon,
        iconBg = PastelBlueBg,
        iconColor = GunadarmaBlue,
        modifier = modifier,
        onClick = onClick
    )
}

// ==============================
// SECTION DIVIDER
// ==============================
@Composable
fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    )
}

// ==============================
// TIME HELPERS
// ==============================
fun Long.toTimeAgo(): String {
    if (this <= 0L) return "—"
    val now = System.currentTimeMillis() / 1000
    val diff = now - this
    return when {
        diff < 60 -> "Baru saja"
        diff < 3600 -> "${diff / 60} menit lalu"
        diff < 86400 -> "${diff / 3600} jam lalu"
        diff < 604800 -> "${diff / 86400} hari lalu"
        diff < 2592000 -> "${diff / 604800} minggu lalu"
        else -> "${diff / 2592000} bulan lalu"
    }
}

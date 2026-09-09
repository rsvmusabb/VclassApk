package com.vclass.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vclass.app.data.model.*
import com.vclass.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

import androidx.compose.foundation.BorderStroke

// ========== HELPER ==========
fun Long.toFormattedDate(): String {
    if (this == 0L) return "No due date"
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
    return sdf.format(Date(this * 1000))
}

fun Long.toRelativeTime(): String {
    if (this == 0L) return "No deadline"
    val now = System.currentTimeMillis() / 1000
    val diff = this - now
    return when {
        diff < 0 -> "Overdue"
        diff < 3600 -> "${diff / 60} menit lagi"
        diff < 86400 -> "${diff / 3600} jam lagi"
        diff < 604800 -> "${diff / 86400} hari lagi"
        else -> "${diff / 604800} minggu lagi"
    }
}

// ========== PASTEL PILL BADGE ==========
@Composable
fun PastelPillBadge(
    text: String,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ========== COURSE CARD ==========
@Composable
fun CourseCard(
    course: Course,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PastelBlueBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.School,
                    contentDescription = null,
                    tint = GunadarmaBlue,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.shortname,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (course.progress != null) {
                    val progressValue = course.progress.toFloat().coerceIn(0f, 100f)
                    LinearProgressIndicator(
                        progress = { progressValue / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = SuccessGreen,
                        trackColor = PastelGreenBg
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Progress: ${progressValue.toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = course.fullname.ifEmpty { "Mata Kuliah Aktif" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ========== ASSIGNMENT CARD (Recent List Style) ==========
@Composable
fun AssignmentCard(
    assignment: Assignment,
    courseName: String = "",
    submissionStatus: SubmissionStatusResponse? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isUrgent: Boolean = false
) {
    val isSubmitted = submissionStatus?.lastattempt?.submission?.status == "submitted"
    val isGraded = submissionStatus?.lastattempt?.graded == true
    val isOverdue = assignment.duedate != null && assignment.duedate > 0 &&
        assignment.duedate < System.currentTimeMillis() / 1000

    val (badgeBg, badgeText, statusLabel, iconBg, iconColor) = when {
        isGraded -> Quintuple(PastelGreenBg, PastelGreenText, "Dinilai", PastelGreenBg, SuccessGreen)
        isSubmitted -> Quintuple(PastelGreenBg, PastelGreenText, "Terkumpul", PastelGreenBg, SuccessGreen)
        isOverdue -> Quintuple(PastelRedBg, PastelRedText, "Terlewat", PastelRedBg, ErrorRed)
        isUrgent -> Quintuple(PastelRedBg, PastelRedText, "Mendesak", PastelRedBg, ErrorRed)
        else -> Quintuple(PastelBlueBg, PastelBlueText, "Belum Kumpul", PastelBlueBg, GunadarmaBlue)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isUrgent) PastelRedBg.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, if (isUrgent) PastelRedText.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // File / Assignment Pastel Icon (like reference recent item icon)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Description,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = assignment.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (courseName.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = courseName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = if (isUrgent || isOverdue) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = assignment.duedate?.toRelativeTime() ?: "No deadline",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUrgent || isOverdue) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant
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

// Helper data class for 5-tuple
data class Quintuple<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)

// ========== EVENT CARD ==========
@Composable
fun EventCard(
    event: CalendarEvent,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PastelPurpleBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Event,
                    contentDescription = null,
                    tint = PastelPurpleText,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (event.course?.fullname != null) {
                    Text(
                        text = event.course.fullname,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = event.timestart.toRelativeTime(),
                    style = MaterialTheme.typography.labelSmall,
                    color = GunadarmaBlue,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ========== FORUM CARD ==========
@Composable
fun ForumCard(
    forum: Forum,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNews = forum.type == "news"
    val iconBg = if (isNews) PastelOrangeBg else PastelBlueBg
    val iconColor = if (isNews) PastelOrangeText else GunadarmaBlue

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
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
                    if (isNews) Icons.Default.Campaign else Icons.Default.Forum,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = forum.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${forum.numdiscussions ?: 0} diskusi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ========== GRADE CARD ==========
@Composable
fun GradeCard(
    itemName: String,
    grade: String?,
    weight: String?,
    percentage: String?,
    feedback: String?,
    modifier: Modifier = Modifier
) {
    val (gradeBg, gradeColor) = when {
        grade == null -> Pair(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        grade.replace(",", ".").toDoubleOrNull()?.let { it >= 70 } == true -> Pair(PastelGreenBg, PastelGreenText)
        grade.replace(",", ".").toDoubleOrNull()?.let { it >= 50 } == true -> Pair(PastelYellowBg, PastelYellowText)
        else -> Pair(PastelRedBg, PastelRedText)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = itemName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!feedback.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            PastelPillBadge(
                text = grade ?: "-",
                bgColor = gradeBg,
                textColor = gradeColor
            )
        }
    }
}

// ========== LOADING ==========
@Composable
fun LoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            Text("Loading...", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ========== ERROR ==========
@Composable
fun ErrorScreen(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Retry")
            }
        }
    }
}

// ========== EMPTY STATE ==========
@Composable
fun EmptyState(
    message: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ========== FORUM HELPERS ==========

fun forumPostingClosed(forum: Forum): Boolean {
    val currentTime = System.currentTimeMillis() / 1000
    val cutoff = forum.cutoffdate ?: 0L
    val due = forum.duedate ?: 0L
    return (cutoff > 0 && currentTime > cutoff) || (due > 0 && currentTime > due)
}

fun flattenDiscussionPosts(posts: List<DiscussionPost>): List<DiscussionPost> {
    val result = mutableListOf<DiscussionPost>()
    for (post in posts) {
        result.add(post)
        // Children can be List<Int> (IDs) or List<DiscussionPost> (objects) from API
        // Only process if it contains DiscussionPost objects
        post.children?.filterIsInstance<DiscussionPost>()?.let { childPosts ->
            if (childPosts.isNotEmpty()) {
                result.addAll(flattenDiscussionPosts(childPosts))
            }
        }
    }
    return result
}

// NOTE: ForumDiscussion.toStarterPost() lives in ForumDetailScreen.kt (the canonical,
// de-dup-correct version using id = firstpost). The duplicate that used to be here
// (id = -id) caused duplicated/incorrectly-attributed starter posts and was removed.

@Composable
fun ForumReplyWarningCard(replyCount: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = ErrorRed.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Reply belum terbaca",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ErrorRed
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "V-Class mencatat ada $replyCount reply, tapi endpoint forum Moodle tidak mengirim isi reply ke app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

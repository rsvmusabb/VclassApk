package com.vclass.app.ui.screens

import android.text.Html
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vclass.app.data.model.*
import com.vclass.app.ui.components.*
import com.vclass.app.ui.theme.*
import com.vclass.app.viewmodel.VClassViewModel
import kotlinx.coroutines.launch

/**
 * QuizAttemptScreen — Kerjakan quiz langsung di dalam app.
 * Menampilkan soal per halaman, navigasi antar soal, dan submit jawaban.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizAttemptScreen(
    viewModel: VClassViewModel,
    attempt: QuizAttemptInfo,
    quizName: String,
    savedAnswers: MutableMap<Int, String> = mutableMapOf(),
    onFinish: () -> Unit
) {
    var questions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    var answers by remember(attempt.id) { mutableStateOf<MutableMap<Int, String>>(savedAnswers) }
    var currentPage by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var showConfirmFinish by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val attemptId = attempt.id

    // Group questions by page
    val questionsByPage = remember(questions) {
        questions.groupBy { it.page ?: 1 }.toSortedMap()
    }
    val pageNumbers = remember(questionsByPage) { questionsByPage.keys.toList() }
    val totalPages = pageNumbers.size

    // Fetch questions: try getQuizAttemptData first, fallback to getQuizAttemptReview
    LaunchedEffect(attemptId) {
        isLoading = true
        errorMessage = null
        val dataResult = viewModel.repository.getQuizAttemptData(attemptId, page = 0)
        if (dataResult.isSuccess && !dataResult.getOrNull()?.questions.isNullOrEmpty()) {
            questions = dataResult.getOrNull()?.questions ?: emptyList()
            isLoading = false
        } else {
            // Fallback for finished attempt review
            viewModel.repository.getQuizAttemptReview(attemptId).onSuccess { review ->
                questions = review.questions ?: emptyList()
                isLoading = false
            }.onFailure { e ->
                errorMessage = dataResult.exceptionOrNull()?.message ?: e.message ?: "Gagal memuat soal kuis"
                isLoading = false
            }
        }
    }

    // Confirm finish dialog
    if (showConfirmFinish) {
        AlertDialog(
            onDismissRequest = { showConfirmFinish = false },
            title = { Text("Selesaikan Quiz?") },
            text = {
                val answered = answers.size
                val total = questions.size
                Text(
                    "Kamu sudah menjawab $answered dari $total soal.\n\n" +
                    "Pastikan semua jawaban sudah benar sebelum menyelesaikan quiz."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmFinish = false
                        isSubmitting = true
                        coroutineScope.launch {
                            // Build batch payload containing all answered questions and sequence checks
                            val payloadMap = mutableMapOf<String, String>()
                            var dataIndex = 0

                            answers.forEach { (questionSlot, answerValue) ->
                                val question = questions.find { it.slot == questionSlot }
                                if (question != null) {
                                    val pairs = buildQuizAnswerPayload(question, attemptId, questionSlot, answerValue)
                                    for ((name, value) in pairs) {
                                        payloadMap["data[$dataIndex][name]"] = name
                                        payloadMap["data[$dataIndex][value]"] = value
                                        dataIndex++
                                    }
                                }
                            }

                            // Finish attempt and save answers atomically in one request
                            viewModel.repository.processQuizAttemptBatch(
                                attemptId = attemptId,
                                answers = payloadMap,
                                finish = true
                            ).onSuccess {
                                isSubmitting = false
                                onFinish()
                            }.onFailure { e ->
                                isSubmitting = false
                                errorMessage = "Gagal menyelesaikan quiz: ${e.message}"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                    enabled = !isSubmitting
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Ya, Selesaikan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmFinish = false }) {
                    Text("Batal")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = quizName,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Halaman ${currentPage + 1} / $totalPages",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onFinish) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Keluar"
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = { showConfirmFinish = true }
                    ) {
                        Text(
                            "Selesai",
                            color = GunadarmaBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            if (totalPages > 1) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    NavigationBarItem(
                        icon = {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous")
                        },
                        label = { Text("Previous") },
                        selected = false,
                        onClick = {
                            if (currentPage > 0) {
                                currentPage--
                            }
                        },
                        enabled = currentPage > 0
                    )
                    // Page indicator dots
                    Box(
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${currentPage + 1} / $totalPages",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    NavigationBarItem(
                        icon = {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next")
                        },
                        label = { Text("Next") },
                        selected = false,
                        onClick = {
                            if (currentPage < totalPages - 1) {
                                currentPage++
                            }
                        },
                        enabled = currentPage < totalPages - 1
                    )
                }
            }
        }
    ) { padding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = GunadarmaBlue)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Memuat soal quiz...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            errorMessage != null -> {
                ErrorScreen(
                    message = errorMessage!!,
                    onRetry = {
                        isLoading = true
                        errorMessage = null
                    }
                )
            }
            questions.isEmpty() -> {
                EmptyState(
                    "Tidak ada soal dalam quiz ini",
                    modifier = Modifier.padding(padding)
                )
            }
            else -> {
                val currentPageNumber = pageNumbers.getOrNull(currentPage) ?: 1
                val pageQuestions = questionsByPage[currentPageNumber] ?: emptyList()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Question number indicator
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Soal ${pageQuestions.firstOrNull()?.slot ?: ""} - ${pageQuestions.lastOrNull()?.slot ?: ""}",
                                style = MaterialTheme.typography.labelLarge,
                                color = GunadarmaBlue,
                                fontWeight = FontWeight.Bold
                            )
                            val answeredCount = answers.size
                            Text(
                                "$answeredCount / ${questions.size} terjawab",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (answeredCount == questions.size)
                                    SuccessGreen else WarningOrange
                            )
                        }
                    }

                    itemsIndexed(pageQuestions) { index, question ->
                        // Use the GLOBAL index so multi-page quizzes don't reuse slot numbers
                        // across pages (which collided in the shared `answers` map).
                        val slot = question.slot ?: (questions.indexOf(question).takeIf { it >= 0 }?.plus(1) ?: (index + 1))
                        QuizQuestionCard(
                            question = question,
                            questionNumber = slot,
                            selectedAnswer = answers[slot],
                            onAnswerSelected = { answer ->
                                answers = answers.toMutableMap().apply {
                                    put(slot, answer)
                                }
                            }
                        )
                    }

                    // Bottom submit button
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { showConfirmFinish = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GunadarmaBlue)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Selesaikan Quiz")
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

/**
 * Card untuk menampilkan satu soal quiz
 */
@Composable
fun QuizQuestionCard(
    question: QuizQuestion,
    questionNumber: Int,
    selectedAnswer: String?,
    onAnswerSelected: (String) -> Unit
) {
    val questionText = remember(question.html) {
        cleanQuizQuestionHtml(question.html.orEmpty())
    }
    val questionType = question.type?.lowercase() ?: "multichoice"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Question header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "Soal $questionNumber",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = GunadarmaBlue
                )
                if (!question.maxmark.isNullOrBlank()) {
                    Text(
                        text = "[${question.maxmark} poin]",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Question text
            Text(
                text = questionText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Answer options based on question type
            when (questionType) {
                "multichoice" -> {
                    // Extract choices from question HTML or show text input
                    QuizMultipleChoiceOptions(
                        question = question,
                        selectedAnswer = selectedAnswer,
                        onAnswerSelected = onAnswerSelected
                    )
                }
                "truefalse" -> {
                    QuizTrueFalseOptions(
                        selectedAnswer = selectedAnswer,
                        onAnswerSelected = onAnswerSelected
                    )
                }
                "shortanswer" -> {
                    QuizShortAnswerInput(
                        selectedAnswer = selectedAnswer,
                        onAnswerSelected = onAnswerSelected
                    )
                }
                "essay" -> {
                    QuizEssayInput(
                        selectedAnswer = selectedAnswer,
                        onAnswerSelected = onAnswerSelected
                    )
                }
                else -> {
                    // Generic text input for unsupported types
                    QuizShortAnswerInput(
                        selectedAnswer = selectedAnswer,
                        onAnswerSelected = onAnswerSelected
                    )
                }
            }
        }
    }
}

/**
 * Multiple choice options — try to extract from HTML, fallback to text input
 */
@Composable
fun QuizMultipleChoiceOptions(
    question: QuizQuestion,
    selectedAnswer: String?,
    onAnswerSelected: (String) -> Unit
) {
    // Try to extract choices from the question HTML
    val choices = remember(question.html) {
        extractChoicesFromHtml(question.html.orEmpty())
    }

    if (choices.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.forEach { (key, text) ->
                val isSelected = selectedAnswer == key
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) GunadarmaBlue else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .background(
                            if (isSelected) GunadarmaBlue.copy(alpha = 0.08f)
                            else Color.Transparent
                        )
                        .selectable(
                            selected = isSelected,
                            onClick = { onAnswerSelected(key) }
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = { onAnswerSelected(key) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = GunadarmaBlue
                        )
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    } else {
        // Fallback: text input
        QuizShortAnswerInput(
            selectedAnswer = selectedAnswer,
            onAnswerSelected = onAnswerSelected
        )
    }
}

/**
 * True/False options
 */
@Composable
fun QuizTrueFalseOptions(
    selectedAnswer: String?,
    onAnswerSelected: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("true" to "Benar", "false" to "Salah").forEach { (value, label) ->
            val isSelected = selectedAnswer == value
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) GunadarmaBlue else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .background(
                        if (isSelected) GunadarmaBlue.copy(alpha = 0.08f)
                        else Color.Transparent
                    )
                    .clickable { onAnswerSelected(value) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = { onAnswerSelected(value) },
                    colors = RadioButtonDefaults.colors(selectedColor = GunadarmaBlue)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

/**
 * Short answer text input
 */
@Composable
fun QuizShortAnswerInput(
    selectedAnswer: String?,
    onAnswerSelected: (String) -> Unit
) {
    var text by remember { mutableStateOf(selectedAnswer ?: "") }

    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            onAnswerSelected(it)
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Jawaban") },
        placeholder = { Text("Ketik jawaban kamu di sini...") },
        shape = RoundedCornerShape(8.dp),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GunadarmaBlue,
            focusedLabelColor = GunadarmaBlue
        )
    )
}

/**
 * Essay / long text input
 */
@Composable
fun QuizEssayInput(
    selectedAnswer: String?,
    onAnswerSelected: (String) -> Unit
) {
    var text by remember { mutableStateOf(selectedAnswer ?: "") }

    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            onAnswerSelected(it)
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp),
        label = { Text("Jawaban") },
        placeholder = { Text("Tulis jawaban kamu di sini...") },
        shape = RoundedCornerShape(8.dp),
        maxLines = 10,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GunadarmaBlue,
            focusedLabelColor = GunadarmaBlue
        )
    )
}

/**
 * Extract multiple choice options from Moodle quiz HTML
 */
fun extractChoicesFromHtml(html: String): Map<String, String> {
    val choices = mutableMapOf<String, String>()

    // 1. Try matching option blocks (r0, r1, answer container)
    val optionBlockPattern = Regex(
        """(?i)<(?:div|span|li)[^>]*class=["'][^"']*\b(?:answer|r\d+)\b[^"']*["'][^>]*>(.*?)</(?:div|span|li)>""",
        RegexOption.DOT_MATCHES_ALL
    )
    var index = 0
    optionBlockPattern.findAll(html).forEach { match ->
        val block = match.groupValues[1]
        val labelMatch = Regex("""(?i)<label[^>]*>(.*?)</label>""", RegexOption.DOT_MATCHES_ALL).find(block)
        val text = Html.fromHtml(labelMatch?.groupValues?.get(1) ?: block, Html.FROM_HTML_MODE_COMPACT)
            .toString()
            .trim()
        if (text.isNotBlank()) {
            val valMatch = Regex("""(?i)<input[^>]*value=["']([^"']*)["']""").find(block)
            val choiceValue = valMatch?.groupValues?.get(1)?.takeIf { it.isNotBlank() } ?: index.toString()
            choices[choiceValue] = text
            index++
        }
    }

    // 2. Fallback: search for input + label directly
    if (choices.isEmpty()) {
        val radioPattern = Regex(
            """(?i)<input[^>]*type=["'](?:radio|checkbox)["'][^>]*value=["']([^"']*)["'][^>]*/?>.*?<label[^>]*>(.*?)</label>""",
            RegexOption.DOT_MATCHES_ALL
        )
        radioPattern.findAll(html).forEach { match ->
            val value = match.groupValues[1]
            val text = Html.fromHtml(match.groupValues[2], Html.FROM_HTML_MODE_COMPACT)
                .toString()
                .trim()
            if (text.isNotBlank() && value.isNotBlank()) {
                choices[value] = text
            }
        }
    }

    // 3. Fallback: generic class r0/r1
    if (choices.isEmpty()) {
        val genericPattern = Regex(
            """(?i)(?:class=["'][^"']*\b(?:answer|r\d+)\b[^"']*["'][^>]*>).*?<label[^>]*>(.*?)</label>""",
            RegexOption.DOT_MATCHES_ALL
        )
        var fallbackIdx = 0
        genericPattern.findAll(html).forEach { match ->
            val text = Html.fromHtml(match.groupValues[1], Html.FROM_HTML_MODE_COMPACT)
                .toString()
                .trim()
            if (text.isNotBlank()) {
                choices[fallbackIdx.toString()] = text
                fallbackIdx++
            }
        }
    }

    return choices
}

/**
 * Clean HTML for question display (remove input elements, keep text)
 */
fun cleanQuizQuestionHtml(html: String): String {
    if (html.isBlank()) return ""

    val cleaned = html
        .replace(Regex("(?is)<script\\b.*?</script>"), "")
        .replace(Regex("(?is)<style\\b.*?</style>"), "")
        .replace(Regex("(?is)<input\\b[^>]*>"), "")
        .replace(Regex("(?is)<select\\b.*?</select>"), "")
        .replace(Regex("(?is)<textarea\\b[^>]*>.*?</textarea>"), "")
        .replace(Regex("(?is)<div[^>]*class=[\"'][^\"']*questionflag[^\"']*[\"'][^>]*>.*?</div>"), "")
        .replace(Regex("(?is)<h4[^>]*class=\"[^\"]*accesshide[^\"]*\".*?</h4>"), "")

    return Html.fromHtml(cleaned, Html.FROM_HTML_MODE_COMPACT)
        .toString()
        .replace("\uFFFC", "")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
}

private fun buildQuizAnswerPayload(
    question: QuizQuestion,
    attemptId: Int,
    questionSlot: Int,
    answerValue: String
): List<Pair<String, String>> {
    val options = question.options.orEmpty()
    val html = question.html.orEmpty()

    // 1. Sequence check
    var sequenceName = options
        .mapNotNull { it["name"] as? String }
        .firstOrNull { it.contains(":sequencecheck") }
    var sequenceValue = options
        .firstNotNullOfOrNull { opt ->
            val name = opt["name"] as? String ?: return@firstNotNullOfOrNull null
            if (name == sequenceName) {
                (opt["value"] as? String) ?: opt["value"]?.toString()
            } else null
        }

    // Fallback extract sequence from html
    if (sequenceName == null) {
        val seqMatch = Regex("""(?i)name=["']([^"']*:sequencecheck)["'][^>]*value=["']([^"']*)["']""").find(html)
        if (seqMatch != null) {
            sequenceName = seqMatch.groupValues[1]
            sequenceValue = seqMatch.groupValues[2]
        }
    }
    if (sequenceName == null) {
        sequenceName = "q${attemptId}:${questionSlot}_:sequencecheck"
        sequenceValue = question.sequencecheck?.toString() ?: "1"
    }

    // 2. Answer field name
    var answerName = options
        .mapNotNull { it["name"] as? String }
        .firstOrNull { name ->
            name.contains("q$attemptId:$questionSlot") && !name.contains(":sequencecheck")
        }

    // Fallback extract answer input name from html
    if (answerName == null) {
        val ansMatch = Regex("""(?i)name=["'](q\d+:\d+_[^"']+)["']""").find(html)
        if (ansMatch != null) {
            val foundName = ansMatch.groupValues[1]
            if (!foundName.contains(":sequencecheck")) {
                answerName = foundName
            }
        }
    }
    if (answerName == null) {
        answerName = "q${attemptId}:${questionSlot}_answer"
    }

    return listOf(
        sequenceName to (sequenceValue ?: "1"),
        answerName to answerValue
    )
}

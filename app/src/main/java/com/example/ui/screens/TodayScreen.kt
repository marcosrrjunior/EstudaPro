package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FlashcardModel
import com.example.data.FsrsEngine
import com.example.data.PdfDocumentModel
import com.example.data.QuestionPracticeModel
import com.example.data.StudyActivity
import com.example.data.StudySessionModel
import com.example.data.StudyTargetModel
import com.example.data.SubjectModel
import com.example.data.UserPreferencesModel
import com.example.data.formatDurationClock
import com.example.data.formatHoursShort
import com.example.data.todayDayKey
import com.example.ui.TimerState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FocoBrandMark
import com.example.ui.components.FunctionTag
import com.example.ui.components.PaperCard
import com.example.ui.components.SubjectDotBadge
import com.example.ui.theme.EstudaProThemeDefaults
import com.example.ui.theme.FnContentBrand
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun TodayScreen(
    displayName: String,
    timer: TimerState,
    subjects: List<SubjectModel>,
    pdfs: List<PdfDocumentModel>,
    flashcards: List<FlashcardModel>,
    sessions: List<StudySessionModel>,
    questions: List<QuestionPracticeModel>,
    targets: List<StudyTargetModel>,
    preferences: UserPreferencesModel,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSetTimerConfig: (String?, StudyActivity, Boolean) -> Unit,
    onSaveTimerSession: (String) -> Unit,
    onAddManualSession: (String?, StudyActivity, Int, String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onAddQuestions: (String?, String, Int, Int, Int, Int, Int, String) -> Unit,
    onOpenPdf: (PdfDocumentModel) -> Unit,
    onGoToFlashcards: () -> Unit,
    onGoToNotebooks: () -> Unit,
    onGoToTutor: () -> Unit,
    onGoToTargets: () -> Unit
) {
    val fn = EstudaProThemeDefaults.colors
    val todayKey = remember { todayDayKey() }
    val todayMs = remember(sessions, todayKey) {
        sessions.filter { it.dayKey == todayKey }.sumOf { it.durationMs }
    }
    val dueCards = remember(flashcards, preferences.retention) {
        val now = System.currentTimeMillis()
        flashcards.count { FsrsEngine.isDue(it.toMemory(), preferences.retention.toInt(), now) }
    }
    val todayQuestions = remember(questions, todayKey) {
        questions.filter { it.dayKey == todayKey }.sumOf { it.total }
    }
    val activeTargets = remember(targets) { targets.count { !it.completed } }
    val latestPdf = remember(pdfs) { pdfs.maxByOrNull { it.updatedAt?.toDate()?.time ?: 0L } }
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }

    var showSaveTimerDialog by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var showQuestionsDialog by remember { mutableStateOf(false) }

    val firstName = remember(displayName) {
        displayName.trim().substringBefore(" ").ifBlank { "Estudante" }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Olá, $firstName",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = SimpleDateFormat("EEEE, d 'de' MMMM", Locale("pt", "BR"))
                            .format(Date())
                            .replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FocoBrandMark(size = 40.dp, containerColor = FnContentBrand)
            }
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMiniCard(
                    label = "Hoje",
                    value = formatHoursShort(todayMs),
                    accent = fn.study,
                    container = fn.studyContainer,
                    modifier = Modifier.weight(1f)
                )
                KpiMiniCard(
                    label = "Revisões",
                    value = "$dueCards",
                    accent = fn.practice,
                    container = fn.practiceContainer,
                    onClick = onGoToFlashcards,
                    modifier = Modifier.weight(1f)
                )
                KpiMiniCard(
                    label = "Questões",
                    value = "$todayQuestions",
                    accent = fn.analysis,
                    container = fn.analysisContainer,
                    modifier = Modifier.weight(1f)
                )
                KpiMiniCard(
                    label = "Metas",
                    value = "$activeTargets",
                    accent = fn.planning,
                    container = fn.planningContainer,
                    onClick = onGoToTargets,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Study Timer Card
        item {
            StudyTimerCard(
                timer = timer,
                subjects = subjects,
                pomodoroMinutes = preferences.pomodoroMinutes.toInt(),
                onToggle = onToggleTimer,
                onReset = onResetTimer,
                onSetConfig = onSetTimerConfig,
                onSaveClick = { showSaveTimerDialog = true }
            )
        }

        // Resume Last PDF banner
        if (latestPdf != null) {
            item {
                val pct = ((latestPdf.currentPage.toFloat() / latestPdf.totalPages.coerceAtLeast(1L)) * 100f)
                    .toInt().coerceIn(0, 100)
                PaperCard(
                    onClick = { onOpenPdf(latestPdf) },
                    borderColor = fn.content.copy(alpha = 0.28f),
                    containerColor = fn.contentContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(fn.content.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Description,
                                contentDescription = null,
                                tint = fn.content
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CONTINUAR LEITURA",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = fn.content
                            )
                            Text(
                                text = latestPdf.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Página ${latestPdf.currentPage} de ${latestPdf.totalPages} • $pct%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Abrir",
                            style = MaterialTheme.typography.labelLarge,
                            color = fn.content
                        )
                    }
                }
            }
        }

        // Quick Actions
        item {
            Text(
                text = "Acesso rápido",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Outlined.Layers,
                    label = "Revisar\n$dueCards cartões",
                    accent = fn.practice,
                    container = fn.practiceContainer,
                    onClick = onGoToFlashcards,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Outlined.Book,
                    label = "Cadernos\neditoriais",
                    accent = fn.content,
                    container = fn.contentContainer,
                    onClick = onGoToNotebooks,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Outlined.AutoAwesome,
                    label = "Tutor\nsocrático",
                    accent = fn.analysis,
                    container = fn.analysisContainer,
                    onClick = onGoToTutor,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Weekly Chart
        item {
            WeeklyStudyChartCard(sessions = sessions, questions = questions)
        }

        // Manual Log buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showManualDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_manual_session_btn")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sessão manual", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showQuestionsDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_questions_btn")
                ) {
                    Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Questões", maxLines = 1)
                }
            }
        }

        // Recent Sessions
        item {
            Text(
                text = "Sessões recentes",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (sessions.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Outlined.Timer,
                    title = "Nenhuma sessão registrada",
                    description = "Use o cronômetro acima ou registre uma sessão manual para acompanhar sua evolução.",
                    accent = fn.study,
                    container = fn.studyContainer
                )
            }
        } else {
            items(
                items = sessions.sortedByDescending { it.startedAtMs }.take(8),
                key = { it.id }
            ) { session ->
                val activity = StudyActivity.fromWire(session.activity)
                val subject = session.subjectId?.let { subjectMap[it] }
                PaperCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FunctionTag(
                                    label = activity.label,
                                    accent = fn.study,
                                    container = fn.studyContainer
                                )
                                if (subject != null) {
                                    SubjectDotBadge(name = subject.name, hexColor = subject.color)
                                }
                            }
                            if (session.notes.isNotBlank()) {
                                Text(
                                    text = session.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${session.dayKey} • ${formatHoursShort(session.durationMs)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { onDeleteSession(session.id) }) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = "Remover sessão",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showSaveTimerDialog) {
        SaveTimerDialog(
            elapsedMs = timer.elapsedMs,
            onDismiss = { showSaveTimerDialog = false },
            onSave = { notes ->
                onSaveTimerSession(notes)
                showSaveTimerDialog = false
            }
        )
    }

    if (showManualDialog) {
        ManualSessionDialog(
            subjects = subjects,
            onDismiss = { showManualDialog = false },
            onSave = { subjId, act, mins, notes ->
                onAddManualSession(subjId, act, mins, notes)
                showManualDialog = false
            }
        )
    }

    if (showQuestionsDialog) {
        QuestionPracticeDialog(
            subjects = subjects,
            onDismiss = { showQuestionsDialog = false },
            onSave = { subjId, board, total, correct, wrong, blank, mins, notes ->
                onAddQuestions(subjId, board, total, correct, wrong, blank, mins, notes)
                showQuestionsDialog = false
            }
        )
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    PaperCard(
        modifier = modifier,
        onClick = onClick,
        containerColor = container.copy(alpha = 0.55f),
        borderColor = accent.copy(alpha = 0.22f),
        contentPadding = 10.dp
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun StudyTimerCard(
    timer: TimerState,
    subjects: List<SubjectModel>,
    pomodoroMinutes: Int,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onSetConfig: (String?, StudyActivity, Boolean) -> Unit,
    onSaveClick: () -> Unit
) {
    val fn = EstudaProThemeDefaults.colors
    val statusText = when {
        timer.running -> "Em estudo"
        timer.elapsedMs > 0L -> "Pausado"
        else -> "Pronto para iniciar"
    }
    val statusColor = when {
        timer.running -> fn.study
        timer.elapsedMs > 0L -> fn.planning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    PaperCard(
        borderColor = if (timer.running) fn.study.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelLarge,
                    color = statusColor
                )
            }
            FilterChip(
                selected = timer.pomodoroMode,
                onClick = { onSetConfig(timer.subjectId, timer.activity, !timer.pomodoroMode) },
                label = { Text("Pomodoro ${pomodoroMinutes}m") }
            )
        }

        Spacer(Modifier.height(6.dp))

        val displayedMs = if (timer.pomodoroMode) {
            (pomodoroMinutes * 60_000L - timer.elapsedMs).coerceAtLeast(0L)
        } else {
            timer.elapsedMs
        }
        Text(
            text = formatDurationClock(displayedMs),
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(10.dp))

        // Activity chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudyActivity.entries) { act ->
                FilterChip(
                    selected = timer.activity == act,
                    onClick = { onSetConfig(timer.subjectId, act, timer.pomodoroMode) },
                    label = { Text(act.label) }
                )
            }
        }

        if (subjects.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = timer.subjectId == null,
                        onClick = { onSetConfig(null, timer.activity, timer.pomodoroMode) },
                        label = { Text("Geral") }
                    )
                }
                items(subjects, key = { it.id }) { subject ->
                    FilterChip(
                        selected = timer.subjectId == subject.id,
                        onClick = { onSetConfig(subject.id, timer.activity, timer.pomodoroMode) },
                        label = { Text(subject.name, maxLines = 1) }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onToggle,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (timer.running) fn.planning else fn.study
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("timer_toggle_button")
            ) {
                Icon(
                    imageVector = if (timer.running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (timer.running) "Pausar" else if (timer.elapsedMs > 0L) "Retomar" else "Iniciar")
            }
            if (timer.elapsedMs > 0L) {
                OutlinedButton(
                    onClick = onSaveClick,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("timer_save_button")
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Salvar")
                }
                IconButton(
                    onClick = onReset,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Zerar cronômetro")
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PaperCard(
        modifier = modifier,
        onClick = onClick,
        containerColor = container.copy(alpha = 0.6f),
        borderColor = accent.copy(alpha = 0.25f),
        contentPadding = 12.dp
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2
        )
    }
}

@Composable
private fun WeeklyStudyChartCard(
    sessions: List<StudySessionModel>,
    questions: List<QuestionPracticeModel>
) {
    val fn = EstudaProThemeDefaults.colors
    val dayFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val labelFmt = remember { SimpleDateFormat("EE", Locale("pt", "BR")) }
    val daysData = remember(sessions) {
        val cal = Calendar.getInstance()
        val totalsByDay = sessions.groupBy { it.dayKey }.mapValues { entry ->
            entry.value.sumOf { it.durationMs } / 60_000f
        }
        (6 downTo 0).map { offset ->
            cal.time = Date()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            val key = dayFmt.format(cal.time)
            val short = labelFmt.format(cal.time).replace(".", "").take(3).replaceFirstChar { it.uppercase() }
            short to (totalsByDay[key] ?: 0f)
        }
    }
    val maxMinutes = remember(daysData) { (daysData.maxOfOrNull { it.second } ?: 0f).coerceAtLeast(30f) }
    val totalCorrect = remember(questions) { questions.sumOf { it.correct } }
    val totalAnswered = remember(questions) { questions.sumOf { it.correct + it.wrong } }
    val accuracyText = if (totalAnswered > 0L) {
        "${((totalCorrect * 100.0) / totalAnswered).toInt()}% de acerto"
    } else {
        "Sem questões ainda"
    }

    PaperCard(contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Últimos 7 dias", style = MaterialTheme.typography.titleMedium)
            FunctionTag(label = accuracyText, accent = fn.analysis, container = fn.analysisContainer)
        }
        Spacer(Modifier.height(14.dp))
        val barColor = fn.analysis
        val trackColor = MaterialTheme.colorScheme.surfaceVariant
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        ) {
            val count = daysData.size
            val spacing = 12.dp.toPx()
            val barWidth = (size.width - spacing * (count - 1)) / count
            daysData.forEachIndexed { idx, pair ->
                val x = idx * (barWidth + spacing)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                val ratio = (pair.second / maxMinutes).coerceIn(0f, 1f)
                val barHeight = (size.height * ratio).coerceAtLeast(if (pair.second > 0f) 10f else 0f)
                if (barHeight > 0f) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            daysData.forEach { (label, mins) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${mins.toInt()}m",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SaveTimerDialog(
    elapsedMs: Long,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var notes by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar sessão") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Duração contada: ${formatDurationClock(elapsedMs)}",
                    style = MaterialTheme.typography.titleSmall
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(notes) }) { Text("Salvar sessão") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun ManualSessionDialog(
    subjects: List<SubjectModel>,
    onDismiss: () -> Unit,
    onSave: (String?, StudyActivity, Int, String) -> Unit
) {
    var minutesText by remember { mutableStateOf("45") }
    var notes by remember { mutableStateOf("") }
    var selectedActivity by remember { mutableStateOf(StudyActivity.THEORY) }
    var selectedSubjectId by remember { mutableStateOf<String?>(subjects.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar sessão manual") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter { c -> c.isDigit() } },
                    label = { Text("Duração (minutos)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StudyActivity.entries) { act ->
                        FilterChip(
                            selected = selectedActivity == act,
                            onClick = { selectedActivity = act },
                            label = { Text(act.label) }
                        )
                    }
                }
                if (subjects.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedSubjectId == null,
                                onClick = { selectedSubjectId = null },
                                label = { Text("Geral") }
                            )
                        }
                        items(subjects, key = { it.id }) { s ->
                            FilterChip(
                                selected = selectedSubjectId == s.id,
                                onClick = { selectedSubjectId = s.id },
                                label = { Text(s.name, maxLines = 1) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("O que você estudou?") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = minutesText.toIntOrNull()?.coerceIn(1, 1440) ?: 30
                    onSave(selectedSubjectId, selectedActivity, mins, notes)
                }
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun QuestionPracticeDialog(
    subjects: List<SubjectModel>,
    onDismiss: () -> Unit,
    onSave: (String?, String, Int, Int, Int, Int, Int, String) -> Unit
) {
    var board by remember { mutableStateOf("CEBRASPE") }
    var correctText by remember { mutableStateOf("0") }
    var wrongText by remember { mutableStateOf("0") }
    var blankText by remember { mutableStateOf("0") }
    var minutesText by remember { mutableStateOf("20") }
    var notes by remember { mutableStateOf("") }
    var selectedSubjectId by remember { mutableStateOf<String?>(subjects.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar questões") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = board,
                    onValueChange = { board = it },
                    label = { Text("Banca (ex.: FGV, CEBRASPE)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = correctText,
                        onValueChange = { correctText = it.filter(Char::isDigit) },
                        label = { Text("Acertos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = wrongText,
                        onValueChange = { wrongText = it.filter(Char::isDigit) },
                        label = { Text("Erros") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = blankText,
                        onValueChange = { blankText = it.filter(Char::isDigit) },
                        label = { Text("Branco") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter(Char::isDigit) },
                    label = { Text("Tempo (minutos)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (subjects.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedSubjectId == null,
                                onClick = { selectedSubjectId = null },
                                label = { Text("Geral") }
                            )
                        }
                        items(subjects, key = { it.id }) { s ->
                            FilterChip(
                                selected = selectedSubjectId == s.id,
                                onClick = { selectedSubjectId = s.id },
                                label = { Text(s.name, maxLines = 1) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val c = correctText.toIntOrNull() ?: 0
                    val w = wrongText.toIntOrNull() ?: 0
                    val b = blankText.toIntOrNull() ?: 0
                    val total = (c + w + b).coerceAtLeast(1)
                    val mins = minutesText.toIntOrNull() ?: 0
                    onSave(selectedSubjectId, board, total, c, w, b, mins, notes)
                }
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

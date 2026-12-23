package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.QuestionPracticeModel
import com.example.data.SUBJECT_COLORS
import com.example.data.SocraticLevel
import com.example.data.StudySessionModel
import com.example.data.StudyTargetModel
import com.example.data.SubjectModel
import com.example.data.TargetUnit
import com.example.data.UserPreferencesModel
import com.example.data.formatHoursShort
import com.example.data.parseHexColor
import com.example.ui.TutorChatMessage
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FunctionTag
import com.example.ui.components.PaperCard
import com.example.ui.components.SubjectDotBadge
import com.example.ui.theme.EstudaProThemeDefaults

enum class MoreSubScreen {
    HUB, TUTOR, SUBJECTS, TARGETS, ANALYSIS, SETTINGS
}

@Composable
fun MoreHubScreen(
    activeSubScreen: MoreSubScreen,
    onSelectSubScreen: (MoreSubScreen) -> Unit,
    userEmail: String,
    userDisplayName: String,
    subjects: List<SubjectModel>,
    targets: List<StudyTargetModel>,
    sessions: List<StudySessionModel>,
    questions: List<QuestionPracticeModel>,
    preferences: UserPreferencesModel,
    tutorMessages: List<TutorChatMessage>,
    tutorStreamingText: String,
    tutorLoading: Boolean,
    tutorError: String?,
    tutorLevel: SocraticLevel,
    tutorSourceContext: String,
    onSetTutorLevel: (SocraticLevel) -> Unit,
    onSetTutorContext: (String) -> Unit,
    onSendTutorMessage: (String) -> Unit,
    onClearTutorChat: () -> Unit,
    onAddSubject: (String, String, Long, Long) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onAddTarget: (String?, String, TargetUnit, Double, String, String) -> Unit,
    onUpdateTargetProgress: (StudyTargetModel, Double) -> Unit,
    onDeleteTarget: (String) -> Unit,
    onSavePreferences: (UserPreferencesModel) -> Unit,
    onSignOut: () -> Unit
) {
    when (activeSubScreen) {
        MoreSubScreen.TUTOR -> {
            TutorScreen(
                messages = tutorMessages,
                streamingText = tutorStreamingText,
                loading = tutorLoading,
                error = tutorError,
                level = tutorLevel,
                sourceContext = tutorSourceContext,
                onBack = { onSelectSubScreen(MoreSubScreen.HUB) },
                onSetLevel = onSetTutorLevel,
                onSetContext = onSetTutorContext,
                onSend = onSendTutorMessage,
                onClear = onClearTutorChat
            )
            return
        }
        MoreSubScreen.SUBJECTS -> {
            SubjectsScreen(
                subjects = subjects,
                onBack = { onSelectSubScreen(MoreSubScreen.HUB) },
                onAdd = onAddSubject,
                onDelete = onDeleteSubject
            )
            return
        }
        MoreSubScreen.TARGETS -> {
            TargetsScreen(
                targets = targets,
                subjects = subjects,
                onBack = { onSelectSubScreen(MoreSubScreen.HUB) },
                onAdd = onAddTarget,
                onUpdateProgress = onUpdateTargetProgress,
                onDelete = onDeleteTarget
            )
            return
        }
        MoreSubScreen.ANALYSIS -> {
            AnalysisScreen(
                subjects = subjects,
                sessions = sessions,
                questions = questions,
                onBack = { onSelectSubScreen(MoreSubScreen.HUB) }
            )
            return
        }
        MoreSubScreen.SETTINGS -> {
            SettingsScreen(
                userEmail = userEmail,
                userDisplayName = userDisplayName,
                preferences = preferences,
                onBack = { onSelectSubScreen(MoreSubScreen.HUB) },
                onSavePreferences = onSavePreferences,
                onSignOut = onSignOut
            )
            return
        }
        MoreSubScreen.HUB -> Unit
    }

    val fn = EstudaProThemeDefaults.colors

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Mais", style = MaterialTheme.typography.headlineLarge)
            Text(
                userDisplayName.ifBlank { userEmail },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            HubRowCard(
                icon = Icons.Outlined.AutoAwesome,
                title = "Tutor Socrático (IA)",
                subtitle = "Perguntas guiadas e revisão fundamentada com Gemini",
                accent = fn.analysis,
                container = fn.analysisContainer,
                onClick = { onSelectSubScreen(MoreSubScreen.TUTOR) }
            )
        }
        item {
            HubRowCard(
                icon = Icons.Outlined.School,
                title = "Disciplinas",
                subtitle = "${subjects.size} disciplina(s) cadastrada(s)",
                accent = fn.content,
                container = fn.contentContainer,
                onClick = { onSelectSubScreen(MoreSubScreen.SUBJECTS) }
            )
        }
        item {
            HubRowCard(
                icon = Icons.Outlined.Flag,
                title = "Metas de estudo",
                subtitle = "${targets.count { !it.completed }} ativa(s) • ${targets.count { it.completed }} concluída(s)",
                accent = fn.planning,
                container = fn.planningContainer,
                onClick = { onSelectSubScreen(MoreSubScreen.TARGETS) }
            )
        }
        item {
            HubRowCard(
                icon = Icons.Outlined.Analytics,
                title = "Análise e relatórios",
                subtitle = "${formatHoursShort(sessions.sumOf { it.durationMs })} registradas",
                accent = fn.study,
                container = fn.studyContainer,
                onClick = { onSelectSubScreen(MoreSubScreen.ANALYSIS) }
            )
        }
        item {
            HubRowCard(
                icon = Icons.Outlined.Settings,
                title = "Configurações e conta",
                subtitle = "Tema, Pomodoro, retenção FSRS e logout",
                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                container = MaterialTheme.colorScheme.surfaceVariant,
                onClick = { onSelectSubScreen(MoreSubScreen.SETTINGS) }
            )
        }

        item {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = fn.danger)
                Spacer(Modifier.width(8.dp))
                Text("Sair da conta", color = fn.danger)
            }
        }
    }
}

@Composable
private fun HubRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    container: Color,
    onClick: () -> Unit
) {
    PaperCard(onClick = onClick, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SubScreenTopBar(
    title: String,
    onBack: () -> Unit,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar")
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        action?.invoke()
    }
}

@Composable
private fun TutorScreen(
    messages: List<TutorChatMessage>,
    streamingText: String,
    loading: Boolean,
    error: String?,
    level: SocraticLevel,
    sourceContext: String,
    onBack: () -> Unit,
    onSetLevel: (SocraticLevel) -> Unit,
    onSetContext: (String) -> Unit,
    onSend: (String) -> Unit,
    onClear: () -> Unit
) {
    BackHandler(onBack = onBack)

    val fn = EstudaProThemeDefaults.colors
    var input by remember { mutableStateOf("") }
    var showContextBox by remember { mutableStateOf(sourceContext.isNotBlank()) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText) {
        if (messages.isNotEmpty() || streamingText.isNotBlank()) {
            listState.animateScrollToItem((messages.size + if (streamingText.isNotBlank()) 1 else 0).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "Tutor Socrático",
            onBack = onBack,
            action = {
                IconButton(onClick = onClear) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Nova conversa")
                }
            }
        )

        // Level chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SocraticLevel.entries) { lvl ->
                FilterChip(
                    selected = level == lvl,
                    onClick = { onSetLevel(lvl) },
                    label = { Text(lvl.label) }
                )
            }
            item {
                FilterChip(
                    selected = showContextBox,
                    onClick = { showContextBox = !showContextBox },
                    label = { Text("Trecho base") }
                )
            }
        }

        if (showContextBox) {
            OutlinedTextField(
                value = sourceContext,
                onValueChange = onSetContext,
                label = { Text("Trecho de PDF ou nota de referência") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                maxLines = 3
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamingText.isBlank()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Estude com perguntas guiadas",
                        description = "Cole um artigo de lei, dúvida ou trecho do seu PDF. O tutor testa sua compreensão sem entregar tudo pronto.",
                        accent = fn.analysis,
                        container = fn.analysisContainer
                    )
                    Spacer(Modifier.height(10.dp))
                    val prompts = listOf(
                        "Me faça 3 perguntas difíceis sobre este trecho",
                        "Qual é a exceção mais cobrada em provas?",
                        "Avalie minha explicação com rigor de banca"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        prompts.forEach { p ->
                            PaperCard(onClick = { onSend(p) }, contentPadding = 12.dp) {
                                Text(p, style = MaterialTheme.typography.bodyMedium, color = fn.analysis)
                            }
                        }
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    PaperCard(
                        containerColor = if (msg.fromUser) fn.contentContainer else MaterialTheme.colorScheme.surface,
                        borderColor = if (msg.fromUser) fn.content.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant,
                        contentPadding = 12.dp,
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Text(
                            text = if (msg.fromUser) "Você" else "Tutor IA",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (msg.fromUser) fn.content else fn.analysis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (streamingText.isNotBlank()) {
                item {
                    PaperCard(
                        containerColor = MaterialTheme.colorScheme.surface,
                        borderColor = fn.analysis.copy(alpha = 0.4f),
                        contentPadding = 12.dp,
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Text("Tutor IA", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = fn.analysis)
                        Spacer(Modifier.height(4.dp))
                        Text(streamingText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (loading && streamingText.isBlank()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = fn.analysis)
                        Text("Pensando...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (error != null) {
                item {
                    PaperCard(containerColor = fn.dangerContainer, borderColor = fn.danger.copy(alpha = 0.4f), contentPadding = 12.dp) {
                        Text(error, style = MaterialTheme.typography.bodySmall, color = fn.danger)
                    }
                }
            }
        }

        // Message Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Escreva sua resposta ou dúvida...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tutor_input"),
                maxLines = 4,
                shape = RoundedCornerShape(14.dp)
            )
            IconButton(
                onClick = {
                    val text = input.trim()
                    if (text.isNotEmpty()) {
                        onSend(text)
                        input = ""
                    }
                },
                enabled = !loading && input.isNotBlank(),
                modifier = Modifier.testTag("tutor_send_button")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Enviar", tint = fn.analysis)
            }
        }
    }
}

@Composable
private fun SubjectsScreen(
    subjects: List<SubjectModel>,
    onBack: () -> Unit,
    onAdd: (String, String, Long, Long) -> Unit,
    onDelete: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val fn = EstudaProThemeDefaults.colors
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = fn.content,
                contentColor = Color.White
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Nova disciplina")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            SubScreenTopBar(title = "Disciplinas", onBack = onBack)
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (subjects.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.School,
                            title = "Nenhuma disciplina",
                            description = "Cadastre suas matérias para organizar PDFs, cadernos, flashcards e métricas.",
                            accent = fn.content,
                            container = fn.contentContainer,
                            actionLabel = "Adicionar disciplina",
                            onAction = { showAdd = true }
                        )
                    }
                } else {
                    items(subjects, key = { it.id }) { s ->
                        val color = parseHexColor(s.color)
                        PaperCard(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Dificuldade ${s.difficulty}/5 • Domínio ${s.knowledge}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDelete(s.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Remover", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var color by remember { mutableStateOf(SUBJECT_COLORS.first()) }
        var difficulty by remember { mutableFloatStateOf(3f) }
        var knowledge by remember { mutableFloatStateOf(50f) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Nova disciplina") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nome da disciplina") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SUBJECT_COLORS.forEach { hex ->
                            val c = parseHexColor(hex)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(c.copy(alpha = if (color == hex) 1f else 0.45f))
                                    .clickable { color = hex }
                            )
                        }
                    }
                    Text("Dificuldade: ${difficulty.toInt()}/5", style = MaterialTheme.typography.labelMedium)
                    Slider(value = difficulty, onValueChange = { difficulty = it }, valueRange = 1f..5f, steps = 3)
                    Text("Domínio atual: ${knowledge.toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(value = knowledge, onValueChange = { knowledge = it }, valueRange = 0f..100f)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAdd(name.trim(), color, difficulty.toLong(), knowledge.toLong())
                        showAdd = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun TargetsScreen(
    targets: List<StudyTargetModel>,
    subjects: List<SubjectModel>,
    onBack: () -> Unit,
    onAdd: (String?, String, TargetUnit, Double, String, String) -> Unit,
    onUpdateProgress: (StudyTargetModel, Double) -> Unit,
    onDelete: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val fn = EstudaProThemeDefaults.colors
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = fn.planning,
                contentColor = Color.White
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Nova meta")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            SubScreenTopBar(title = "Metas de estudo", onBack = onBack)
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (targets.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Flag,
                            title = "Nenhuma meta criada",
                            description = "Defina metas de páginas, horas, questões ou cartões para manter ritmo constante.",
                            accent = fn.planning,
                            container = fn.planningContainer,
                            actionLabel = "Criar meta",
                            onAction = { showAdd = true }
                        )
                    }
                } else {
                    items(targets, key = { it.id }) { t ->
                        val unit = TargetUnit.fromWire(t.unit)
                        val ratio = (t.progress / t.target.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                        val subject = t.subjectId?.let { subjectMap[it] }
                        PaperCard(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (t.completed) {
                                            FunctionTag("Concluída", fn.study, fn.studyContainer, icon = Icons.Outlined.CheckCircle)
                                        }
                                        if (subject != null) SubjectDotBadge(subject.name, subject.color)
                                    }
                                    Text(t.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${t.progress.toInt()} de ${t.target.toInt()} ${unit.label}" +
                                            if (t.dueDate.isNotBlank()) " • Prazo ${t.dueDate}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDelete(t.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Remover", modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                color = if (t.completed) fn.study else fn.planning,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = false,
                                    onClick = { onUpdateProgress(t, t.progress + 1) },
                                    label = { Text("+1") }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { onUpdateProgress(t, t.progress + 5) },
                                    label = { Text("+5") }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { onUpdateProgress(t, t.target) },
                                    label = { Text("Concluir") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var targetText by remember { mutableStateOf("20") }
        var dueDate by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf(TargetUnit.PAGES) }
        var subjectId by remember { mutableStateOf<String?>(subjects.firstOrNull()?.id) }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Nova meta") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter { c -> c.isDigit() } },
                        label = { Text("Quantidade alvo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TargetUnit.entries) { u ->
                            FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u.label) })
                        }
                    }
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Prazo (opcional, ex.: 30/12)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val goal = targetText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 10.0
                        onAdd(subjectId, title.trim(), unit, goal, dueDate.trim(), "")
                        showAdd = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("Criar") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun AnalysisScreen(
    subjects: List<SubjectModel>,
    sessions: List<StudySessionModel>,
    questions: List<QuestionPracticeModel>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val fn = EstudaProThemeDefaults.colors
    val totalMs = remember(sessions) { sessions.sumOf { it.durationMs } }
    val totalQ = remember(questions) { questions.sumOf { it.total } }
    val correctQ = remember(questions) { questions.sumOf { it.correct } }
    val wrongQ = remember(questions) { questions.sumOf { it.wrong } }
    val answered = correctQ + wrongQ
    val accuracy = if (answered > 0L) ((correctQ * 100.0) / answered).toInt() else 0

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(title = "Análise e relatórios", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PaperCard(containerColor = fn.studyContainer, borderColor = fn.study.copy(alpha = 0.25f), modifier = Modifier.weight(1f)) {
                        Text("Tempo total", style = MaterialTheme.typography.labelSmall, color = fn.study)
                        Text(formatHoursShort(totalMs), style = MaterialTheme.typography.headlineSmall)
                        Text("${sessions.size} sessão(ões)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    PaperCard(containerColor = fn.analysisContainer, borderColor = fn.analysis.copy(alpha = 0.25f), modifier = Modifier.weight(1f)) {
                        Text("Desempenho", style = MaterialTheme.typography.labelSmall, color = fn.analysis)
                        Text("$accuracy%", style = MaterialTheme.typography.headlineSmall)
                        Text("$correctQ/$answered certas ($totalQ reg.)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                Text("Horas por disciplina", style = MaterialTheme.typography.titleMedium)
            }
            if (subjects.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Analytics,
                        title = "Cadastre disciplinas",
                        description = "Vincule suas sessões a disciplinas para ver o equilíbrio do seu estudo.",
                        accent = fn.analysis,
                        container = fn.analysisContainer
                    )
                }
            } else {
                val maxMs = subjects.maxOfOrNull { s -> sessions.filter { it.subjectId == s.id }.sumOf { it.durationMs } }?.coerceAtLeast(1L) ?: 1L
                items(subjects, key = { it.id }) { s ->
                    val ms = sessions.filter { it.subjectId == s.id }.sumOf { it.durationMs }
                    val ratio = (ms.toFloat() / maxMs).coerceIn(0f, 1f)
                    val color = parseHexColor(s.color)
                    PaperCard(contentPadding = 12.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(s.name, style = MaterialTheme.typography.titleSmall)
                            Text(formatHoursShort(ms), style = MaterialTheme.typography.labelLarge, color = color)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
                            color = color,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    userEmail: String,
    userDisplayName: String,
    preferences: UserPreferencesModel,
    onBack: () -> Unit,
    onSavePreferences: (UserPreferencesModel) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)
    val fn = EstudaProThemeDefaults.colors

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(title = "Configurações", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PaperCard(contentPadding = 14.dp) {
                    Text("Conta conectada", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(userDisplayName.ifBlank { "Estudante" }, style = MaterialTheme.typography.titleMedium)
                    Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                PaperCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.DarkMode, contentDescription = null)
                            Column {
                                Text("Tema escuro", style = MaterialTheme.typography.titleSmall)
                                Text("Conforto visual para leitura noturna", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = preferences.darkMode,
                            onCheckedChange = { onSavePreferences(preferences.copy(darkMode = it)) }
                        )
                    }
                }
            }
            item {
                PaperCard(contentPadding = 14.dp) {
                    Text("Retenção FSRS-6 desejada", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(85L, 90L, 95L).forEach { r ->
                            FilterChip(
                                selected = preferences.retention == r,
                                onClick = { onSavePreferences(preferences.copy(retention = r)) },
                                label = { Text("$r%") }
                            )
                        }
                    }
                }
            }
            item {
                PaperCard(contentPadding = 14.dp) {
                    Text("Ciclo Pomodoro", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(25L, 35L, 50L).forEach { mins ->
                            FilterChip(
                                selected = preferences.pomodoroMinutes == mins,
                                onClick = { onSavePreferences(preferences.copy(pomodoroMinutes = mins)) },
                                label = { Text("${mins} min") }
                            )
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = fn.danger),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Sair da conta", color = Color.White)
                }
            }
        }
    }
}

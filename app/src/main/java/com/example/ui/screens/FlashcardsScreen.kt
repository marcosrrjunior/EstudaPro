package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FlashcardModel
import com.example.data.FsrsEngine
import com.example.data.FsrsGrade
import com.example.data.GeneratedFlashcard
import com.example.data.SubjectModel
import com.example.data.UserPreferencesModel
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FunctionTag
import com.example.ui.components.PaperCard
import com.example.ui.components.SubjectDotBadge
import com.example.ui.theme.EstudaProThemeDefaults

private enum class CardFilter(val label: String) {
    ALL("Todos"),
    DUE("Pendentes"),
    NEW("Novos"),
    HARD("Difíceis")
}

private fun csvCell(raw: String): String {
    val safe = raw.replace("\"", "\"\"")
    return "\"$safe\""
}

@Composable
fun FlashcardsScreen(
    flashcards: List<FlashcardModel>,
    subjects: List<SubjectModel>,
    preferences: UserPreferencesModel,
    generatedCards: List<GeneratedFlashcard>,
    generatingCards: Boolean,
    aiCardsError: String?,
    onAddCard: (String, String, String?) -> Unit,
    onUpdateCard: (String, String, String, String?) -> Unit,
    onReviewCard: (FlashcardModel, FsrsGrade, () -> Unit) -> Unit,
    onDeleteCard: (String) -> Unit,
    onSetRetention: (Long) -> Unit,
    onGenerateAiCards: (String, Int) -> Unit,
    onSaveGeneratedCards: (List<GeneratedFlashcard>, String?) -> Unit,
    onClearGeneratedCards: () -> Unit
) {
    val context = LocalContext.current
    val fn = EstudaProThemeDefaults.colors
    val retention = preferences.retention.toInt()
    val nowMs = remember(flashcards.size, retention) { System.currentTimeMillis() }
    val dueCards = remember(flashcards, retention, nowMs) {
        flashcards.filter { FsrsEngine.isDue(it.toMemory(), retention, nowMs) }
    }

    var reviewing by remember { mutableStateOf(false) }
    var singleReviewCard by remember { mutableStateOf<FlashcardModel?>(null) }
    var filter by remember { mutableStateOf(CardFilter.ALL) }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<FlashcardModel?>(null) }
    var cardToDelete by remember { mutableStateOf<FlashcardModel?>(null) }
    var showAiDialog by remember { mutableStateOf(false) }

    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }

    if (reviewing || singleReviewCard != null) {
        val queue = singleReviewCard?.let { listOf(it) } ?: dueCards.ifEmpty { flashcards }
        ReviewSessionView(
            queue = queue,
            retention = retention,
            onReviewCard = onReviewCard,
            onExit = {
                reviewing = false
                singleReviewCard = null
            }
        )
        return
    }

    val narrowed = searchQuery.isNotBlank() || filter != CardFilter.ALL || selectedSubjectId != null

    val filteredCards = remember(flashcards, filter, selectedSubjectId, searchQuery, retention, nowMs) {
        flashcards.filter { c ->
            val matchSubj = selectedSubjectId == null || c.subjectId == selectedSubjectId
            val matchFilter = when (filter) {
                CardFilter.ALL -> true
                CardFilter.DUE -> FsrsEngine.isDue(c.toMemory(), retention, nowMs)
                CardFilter.NEW -> c.reviewCount == 0L
                CardFilter.HARD -> c.lastGrade == "again" || c.lastGrade == "hard"
            }
            val matchQuery = searchQuery.isBlank() ||
                c.front.contains(searchQuery, ignoreCase = true) ||
                c.back.contains(searchQuery, ignoreCase = true) ||
                c.sourceTitle.contains(searchQuery, ignoreCase = true)
            matchSubj && matchFilter && matchQuery
        }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // paper-heading
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Flashcards",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onClearGeneratedCards()
                                showAiDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ai_generate_cards_button")
                        ) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = fn.practice,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("IA", color = fn.practice)
                        }
                        Button(
                            onClick = { showCreateDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = fn.practice),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_flashcard_fab")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Novo", color = Color.White)
                        }
                    }
                }
            }

            // ep-next: Próxima revisão callout card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = fn.practice.copy(alpha = 0.08f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, fn.practice.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = if (dueCards.isNotEmpty()) "${dueCards.size} para revisar hoje" else "Revisões em dia",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${flashcards.size} cartões · ${flashcards.count { it.reviewCount == 0L }} novos · retenção $retention%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { reviewing = true },
                                enabled = flashcards.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = fn.practice),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("start_review_button")
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (dueCards.isNotEmpty()) "Revisar" else "Praticar", color = Color.White)
                            }
                        }
                    }
                }
            }

            // Search bar matching flashcards.tsx
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Buscar flashcards",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(fn.practice),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("flashcard_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Limpar busca",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Queue & Subject filters
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CardFilter.entries) { f ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text(f.label) }
                        )
                    }
                    items(subjects, key = { it.id }) { s ->
                        FilterChip(
                            selected = selectedSubjectId == s.id,
                            onClick = { selectedSubjectId = if (selectedSubjectId == s.id) null else s.id },
                            label = { Text(s.name, maxLines = 1) }
                        )
                    }
                }
            }

            if (filteredCards.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Layers,
                        title = if (narrowed) "Nenhum cartão nesta seleção" else "Você ainda não tem flashcards",
                        description = if (narrowed) {
                            "Tente outra busca ou limpe os filtros para ver todos os cartões."
                        } else {
                            "Crie cartões manualmente, a partir dos seus PDFs ou gere com IA."
                        },
                        accent = fn.practice,
                        container = fn.practiceContainer,
                        actionLabel = if (narrowed) "Limpar filtros" else "Gerar com IA",
                        onAction = if (narrowed) {
                            {
                                searchQuery = ""
                                filter = CardFilter.ALL
                                selectedSubjectId = null
                            }
                        } else {
                            {
                                onClearGeneratedCards()
                                showAiDialog = true
                            }
                        }
                    )
                }
            } else {
                items(filteredCards, key = { it.id }) { card ->
                    val subject = card.subjectId?.let { subjectMap[it] }
                    val memory = card.toMemory()
                    val isDue = FsrsEngine.isDue(memory, retention, nowMs)
                    var menuOpen by remember(card.id) { mutableStateOf(false) }

                    PaperCard(contentPadding = 16.dp, cornerRadius = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FunctionTag(
                                        label = when {
                                            card.reviewCount == 0L -> "Novo"
                                            isDue -> "Pendente"
                                            else -> "Revisado (${card.reviewCount}x)"
                                        },
                                        accent = if (isDue) fn.practice else fn.study,
                                        container = if (isDue) fn.practiceContainer else fn.studyContainer
                                    )
                                    if (subject != null) {
                                        SubjectDotBadge(name = subject.name, hexColor = subject.color)
                                    }
                                }
                                Text(
                                    card.front,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    card.back,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Serif
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (card.sourceTitle.isNotBlank()) {
                                    Text(
                                        text = buildString {
                                            append(card.sourceTitle)
                                            if (card.sourcePage > 0L) append(" · página ${card.sourcePage}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(
                                        Icons.Outlined.MoreVert,
                                        contentDescription = "Mais opções do flashcard",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Revisar") },
                                        leadingIcon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            menuOpen = false
                                            singleReviewCard = card
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Editar cartão") },
                                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            menuOpen = false
                                            editingCard = card
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Excluir cartão", color = fn.danger) },
                                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = fn.danger, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            menuOpen = false
                                            cardToDelete = card
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // v184 exact flashcards-export footer matching exportCards()
            if (flashcards.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        TextButton(
                            onClick = {
                                val csv = buildString {
                                    appendLine("id,pergunta,resposta,disciplina,pdf,pagina,revisoes,ultimo_resultado")
                                    flashcards.forEach { c ->
                                        val subjName = c.subjectId?.let { subjectMap[it]?.name }.orEmpty()
                                        val lastResult = when (c.lastGrade) {
                                            "again" -> "Não lembrei"
                                            "hard", "good", "easy" -> "Lembrei"
                                            else -> ""
                                        }
                                        appendLine(
                                            listOf(
                                                csvCell(c.id),
                                                csvCell(c.front),
                                                csvCell(c.back),
                                                csvCell(subjName),
                                                csvCell(c.sourceTitle),
                                                c.sourcePage.toString(),
                                                c.reviewCount.toString(),
                                                csvCell(lastResult)
                                            ).joinToString(",")
                                        )
                                    }
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "EstudaPro-flashcards.csv")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Exportar cartões em CSV"))
                            },
                            modifier = Modifier.testTag("export_flashcards_csv")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, tint = fn.practice, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exportar cartões em CSV", color = fn.practice)
                        }
                        Text(
                            text = "A busca e a fila selecionada não limitam a exportação.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showCreateDialog) {
        FlashcardEditorDialog(
            title = "Novo flashcard",
            initialFront = "",
            initialBack = "",
            initialSubjectId = subjects.firstOrNull()?.id,
            subjects = subjects,
            onDismiss = { showCreateDialog = false },
            onSave = { f, b, sId ->
                onAddCard(f, b, sId)
                showCreateDialog = false
            }
        )
    }

    if (editingCard != null) {
        val c = editingCard!!
        FlashcardEditorDialog(
            title = "Editar flashcard",
            initialFront = c.front,
            initialBack = c.back,
            initialSubjectId = c.subjectId,
            subjects = subjects,
            onDismiss = { editingCard = null },
            onSave = { f, b, sId ->
                onUpdateCard(c.id, f, b, sId)
                editingCard = null
            }
        )
    }

    if (cardToDelete != null) {
        ConfirmDeleteDialog(
            title = "Excluir flashcard?",
            message = "Este cartão será removido permanentemente.",
            onConfirm = {
                onDeleteCard(cardToDelete!!.id)
                cardToDelete = null
            },
            onDismiss = { cardToDelete = null }
        )
    }

    if (showAiDialog) {
        AiFlashcardGeneratorDialog(
            subjects = subjects,
            generatedCards = generatedCards,
            loading = generatingCards,
            error = aiCardsError,
            onGenerate = onGenerateAiCards,
            onSaveAll = { cards, subjId ->
                onSaveGeneratedCards(cards, subjId)
                showAiDialog = false
            },
            onDismiss = {
                onClearGeneratedCards()
                showAiDialog = false
            }
        )
    }
}

@Composable
private fun ReviewSessionView(
    queue: List<FlashcardModel>,
    retention: Int,
    onReviewCard: (FlashcardModel, FsrsGrade, () -> Unit) -> Unit,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    val fn = EstudaProThemeDefaults.colors
    var index by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    var invertSides by remember { mutableStateOf(false) }
    var rememberedCount by remember { mutableIntStateOf(0) }
    var forgotCount by remember { mutableIntStateOf(0) }

    val finished = index >= queue.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // .paper-review-head
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(onClick = onExit) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Encerrar revisão")
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = if (finished) "Concluído" else "${index + 1} de ${queue.size}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { (index.toFloat() / queue.size.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    color = fn.practice,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
            IconButton(onClick = { invertSides = !invertSides }) {
                Icon(Icons.Outlined.SwapHoriz, contentDescription = "Inverter frente e verso")
            }
        }

        Spacer(Modifier.height(16.dp))

        if (finished) {
            val total = (rememberedCount + forgotCount).coerceAtLeast(1)
            val pct = (rememberedCount * 100) / total
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStatePanel(
                    icon = Icons.Outlined.CheckCircle,
                    title = "Revisão concluída!",
                    description = "Você revisou ${queue.size} cartão(ões) com $pct% de retenção nesta rodada ($rememberedCount lembrado(s), $forgotCount para reforço).",
                    accent = fn.study,
                    container = fn.studyContainer,
                    actionLabel = "Voltar aos flashcards",
                    onAction = onExit
                )
            }
        } else {
            val card = queue[index]
            val promptText = if (invertSides) card.back else card.front
            val answerText = if (invertSides) card.front else card.back
            val memory = card.toMemory()
            val nowMs = remember(card.id, index) { System.currentTimeMillis() }

            // .paper-question card (centered editorial card with serif answer & 56.dp divider)
            Surface(
                onClick = { flipped = !flipped },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 780.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = if (flipped) "Pergunta e resposta" else "Pergunta",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = promptText,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        AnimatedContent(targetState = flipped, label = "card_reveal") { isRevealed ->
                            if (isRevealed) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(18.dp)
                                ) {
                                    // Signature 56.dp horizontal divider from paper.css
                                    Box(
                                        modifier = Modifier
                                            .width(56.dp)
                                            .height(2.dp)
                                            .clip(RoundedCornerShape(1.dp))
                                            .background(fn.practice.copy(alpha = 0.45f))
                                    )
                                    Text(
                                        text = answerText,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                                            fontWeight = FontWeight.Normal
                                        ),
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            } else {
                                Text(
                                    text = "Toque no cartão para revelar a resposta",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            if (!flipped) {
                Button(
                    onClick = { flipped = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = fn.practice),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .height(52.dp)
                ) {
                    Text("Mostrar resposta", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
            } else {
                // Exact 2x2 pastel FSRS rating buttons from paper.css!
                val grades = FsrsGrade.entries
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    grades.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { grade ->
                                val preview = FsrsEngine.previewLabel(memory, grade, retention, nowMs)
                                val (bg, fg) = when (grade) {
                                    FsrsGrade.AGAIN -> fn.ratingAgainBg to fn.ratingAgainText
                                    FsrsGrade.HARD -> fn.ratingHardBg to fn.ratingHardText
                                    FsrsGrade.GOOD -> fn.ratingGoodBg to fn.ratingGoodText
                                    FsrsGrade.EASY -> fn.ratingEasyBg to fn.ratingEasyText
                                }
                                Surface(
                                    onClick = {
                                        if (grade == FsrsGrade.AGAIN) forgotCount++ else rememberedCount++
                                        onReviewCard(card, grade) {
                                            flipped = false
                                            index++
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = bg,
                                    tonalElevation = 0.dp,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(66.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            text = grade.label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = fg
                                        )
                                        Text(
                                            text = preview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = fg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashcardEditorDialog(
    title: String,
    initialFront: String,
    initialBack: String,
    initialSubjectId: String?,
    subjects: List<SubjectModel>,
    onDismiss: () -> Unit,
    onSave: (String, String, String?) -> Unit
) {
    var front by remember { mutableStateOf(initialFront) }
    var back by remember { mutableStateOf(initialBack) }
    var selectedSubjectId by remember { mutableStateOf(initialSubjectId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text("Frente (pergunta)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it },
                    label = { Text("Verso (resposta)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 5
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
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(front, back, selectedSubjectId) },
                enabled = front.isNotBlank() && back.isNotBlank()
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun AiFlashcardGeneratorDialog(
    subjects: List<SubjectModel>,
    generatedCards: List<GeneratedFlashcard>,
    loading: Boolean,
    error: String?,
    onGenerate: (String, Int) -> Unit,
    onSaveAll: (List<GeneratedFlashcard>, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val fn = EstudaProThemeDefaults.colors
    var sourceText by remember { mutableStateOf("") }
    var count by remember { mutableIntStateOf(5) }
    var selectedSubjectId by remember { mutableStateOf<String?>(subjects.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gerar flashcards com IA") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = sourceText,
                    onValueChange = { sourceText = it },
                    label = { Text("Cole o trecho da lei, doutrina ou resumo") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    maxLines = 8
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Qtd.:", style = MaterialTheme.typography.labelMedium)
                    listOf(3, 5, 8).forEach { n ->
                        FilterChip(
                            selected = count == n,
                            onClick = { count = n },
                            label = { Text("$n") }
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
                if (loading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = fn.practice)
                        Text("Gerando cartões com Gemini...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (error != null) {
                    Text(error, style = MaterialTheme.typography.bodySmall, color = fn.danger)
                }
                if (generatedCards.isNotEmpty()) {
                    Text(
                        "${generatedCards.size} cartões gerados:",
                        style = MaterialTheme.typography.labelLarge,
                        color = fn.study
                    )
                    generatedCards.forEach { card ->
                        PaperCard(contentPadding = 10.dp) {
                            Text(card.front, style = MaterialTheme.typography.labelLarge)
                            Text(
                                card.back,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (generatedCards.isNotEmpty()) {
                Button(
                    onClick = { onSaveAll(generatedCards, selectedSubjectId) },
                    colors = ButtonDefaults.buttonColors(containerColor = fn.study)
                ) { Text("Salvar todos") }
            } else {
                Button(
                    onClick = { onGenerate(sourceText, count) },
                    enabled = !loading && sourceText.trim().length >= 20,
                    colors = ButtonDefaults.buttonColors(containerColor = fn.practice)
                ) { Text("Gerar cartões") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

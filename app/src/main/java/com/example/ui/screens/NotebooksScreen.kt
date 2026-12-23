package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FolderTone
import com.example.data.FsrsGrade
import com.example.data.InkColor
import com.example.data.NotebookModel
import com.example.data.NotebookNoteModel
import com.example.data.SubjectModel
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FunctionTag
import com.example.ui.components.InkColorPickerRow
import com.example.ui.components.PaperCard
import com.example.ui.components.SubjectDotBadge
import com.example.ui.theme.EstudaProThemeDefaults

@Composable
fun NotebooksScreen(
    notebooks: List<NotebookModel>,
    notes: List<NotebookNoteModel>,
    subjects: List<SubjectModel>,
    onAddNotebook: (String, String, String?, FolderTone) -> Unit,
    onDeleteNotebook: (String) -> Unit,
    onAddNote: (String, String, String, String?, InkColor, Int) -> Unit,
    onGradeNote: (NotebookNoteModel, FsrsGrade) -> Unit,
    onDeleteNote: (String) -> Unit,
    onCreateFlashcardFromNote: (NotebookNoteModel) -> Unit,
    onOpenTutorWithText: (String) -> Unit
) {
    var activeNotebookId by remember { mutableStateOf<String?>(null) }
    val activeNotebook = remember(activeNotebookId, notebooks) {
        notebooks.firstOrNull { it.id == activeNotebookId }
    }

    if (activeNotebook != null) {
        NotebookDetailView(
            notebook = activeNotebook,
            notes = notes.filter { it.notebookId == activeNotebook.id },
            onBack = { activeNotebookId = null },
            onAddNote = { quote, comment, section, color, page ->
                onAddNote(activeNotebook.id, quote, comment, section, color, page)
            },
            onGradeNote = onGradeNote,
            onDeleteNote = onDeleteNote,
            onCreateFlashcardFromNote = onCreateFlashcardFromNote,
            onOpenTutorWithText = onOpenTutorWithText
        )
        return
    }

    val fn = EstudaProThemeDefaults.colors
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    var showCreateDialog by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<NotebookModel?>(null) }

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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Cadernos",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = fn.study),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_notebook_fab")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Novo", color = Color.White)
                    }
                }
            }

            if (notebooks.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Book,
                        title = "Nenhum caderno criado",
                        description = "Agrupe seus grifos, súmulas e comentários por matéria em cadernos de revisão editorial.",
                        accent = fn.study,
                        container = fn.studyContainer,
                        actionLabel = "Criar caderno",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(notebooks, key = { it.id }) { nb ->
                    val tone = FolderTone.fromWire(nb.tone)
                    val nbNotesCount = notes.count { it.notebookId == nb.id }
                    val subject = nb.subjectId?.let { subjectMap[it] }
                    PaperCard(onClick = { activeNotebookId = nb.id }, contentPadding = 16.dp, cornerRadius = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tone.color)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    nb.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (nb.description.isNotBlank()) {
                                    Text(
                                        nb.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (nbNotesCount == 1) "1 grifo" else "$nbNotesCount grifos",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = fn.study
                                    )
                                    if (subject != null) {
                                        SubjectDotBadge(name = subject.name, hexColor = subject.color)
                                    }
                                }
                            }
                            IconButton(onClick = { toDelete = nb }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "Excluir caderno",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showCreateDialog) {
        CreateNotebookDialog(
            subjects = subjects,
            onDismiss = { showCreateDialog = false },
            onSave = { title, desc, subjId, tone ->
                onAddNotebook(title, desc, subjId, tone)
                showCreateDialog = false
            }
        )
    }

    if (toDelete != null) {
        ConfirmDeleteDialog(
            title = "Excluir caderno?",
            message = "O caderno \"${toDelete!!.title}\" será removido.",
            onConfirm = {
                onDeleteNotebook(toDelete!!.id)
                toDelete = null
            },
            onDismiss = { toDelete = null }
        )
    }
}

private enum class NotebookViewMode(val label: String) {
    HIGHLIGHTS("Grifos"),
    SUMMARY("Resumo"),
    REVIEW("Revisão")
}

@Composable
private fun NotebookDetailView(
    notebook: NotebookModel,
    notes: List<NotebookNoteModel>,
    onBack: () -> Unit,
    onAddNote: (String, String, String?, InkColor, Int) -> Unit,
    onGradeNote: (NotebookNoteModel, FsrsGrade) -> Unit,
    onDeleteNote: (String) -> Unit,
    onCreateFlashcardFromNote: (NotebookNoteModel) -> Unit,
    onOpenTutorWithText: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val fn = EstudaProThemeDefaults.colors
    val tone = FolderTone.fromWire(notebook.tone)
    var showAddNote by remember { mutableStateOf(false) }
    var filterColor by remember { mutableStateOf<InkColor?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(NotebookViewMode.HIGHLIGHTS) }

    val filteredEmpty = filterColor != null || searchQuery.isNotBlank()

    val filteredNotes = remember(notes, filterColor, searchQuery) {
        notes.filter { n ->
            val matchColor = filterColor == null || InkColor.fromWire(n.color) == filterColor
            val matchQuery = searchQuery.isBlank() ||
                n.quote.contains(searchQuery, ignoreCase = true) ||
                n.comment.contains(searchQuery, ignoreCase = true) ||
                (n.section?.contains(searchQuery, ignoreCase = true) == true)
            matchColor && matchQuery
        }.sortedBy { it.page }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ed-top bar matching components/estudapro/notebooks.tsx
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    notebook.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${notes.size} trecho(s) neste caderno",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { showAddNote = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Adicionar nota", tint = fn.study)
            }
            IconButton(
                onClick = {
                    val markdown = buildString {
                        appendLine("# ${notebook.title}")
                        if (notebook.description.isNotBlank()) appendLine(notebook.description)
                        appendLine()
                        notes.forEach { n ->
                            if (!n.section.isNullOrBlank()) appendLine("## ${n.section}")
                            appendLine("> ${n.quote}")
                            if (n.comment.isNotBlank()) appendLine("Nota: ${n.comment}")
                            appendLine()
                        }
                    }
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, notebook.title)
                        putExtra(Intent.EXTRA_TEXT, markdown)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Exportar caderno"))
                }
            ) {
                Icon(Icons.Outlined.Share, contentDescription = "Exportar resumo")
            }
        }

        // Exact .nb-modes segmented switch: Grifos | Resumo | Revisão
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NotebookViewMode.entries.forEach { m ->
                val selected = mode == m
                androidx.compose.material3.Surface(
                    onClick = { mode = m },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) fn.studyContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = m.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) fn.study else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (mode == NotebookViewMode.HIGHLIGHTS) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                    .height(48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Buscar nos grifos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(fn.study),
                            modifier = Modifier.fillMaxWidth()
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
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filterColor == null,
                        onClick = { filterColor = null },
                        label = { Text("Todas") }
                    )
                }
                items(InkColor.entries) { color ->
                    FilterChip(
                        selected = filterColor == color,
                        onClick = { filterColor = if (filterColor == color) null else color },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(color.fill)
                            )
                        },
                        label = { Text(color.label) }
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredNotes.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Book,
                        title = if (filteredEmpty) "Nenhum grifo encontrado" else "Este caderno está vazio",
                        description = if (filteredEmpty) {
                            "Tente outra busca ou limpe os filtros para ver os grifos."
                        } else {
                            "Adicione citações, súmulas ou comentários com cores semânticas para revisar com FSRS."
                        },
                        accent = tone.color,
                        container = tone.color.copy(alpha = 0.12f),
                        actionLabel = if (filteredEmpty) "Limpar filtros" else "Adicionar nota",
                        onAction = {
                            if (filteredEmpty) {
                                filterColor = null
                                searchQuery = ""
                            } else {
                                showAddNote = true
                            }
                        }
                    )
                }
            } else if (mode == NotebookViewMode.SUMMARY) {
                // Editorial prose reading mode (Georgia/Serif continuous summary)
                item {
                    PaperCard(contentPadding = 22.dp, cornerRadius = 18.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = notebook.title,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            filteredNotes.forEach { note ->
                                val ink = InkColor.fromWire(note.color)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (!note.section.isNullOrBlank()) {
                                        Text(
                                            text = note.section,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = fn.study
                                        )
                                    }
                                    Row {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(28.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(ink.fill)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = note.quote,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = androidx.compose.ui.text.font.FontFamily.Serif
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (note.comment.isNotBlank()) {
                                        Text(
                                            text = note.comment,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(start = 15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                items(filteredNotes, key = { it.id }) { note ->
                    val ink = InkColor.fromWire(note.color)
                    val grade = FsrsGrade.fromWire(note.lastGrade)
                    PaperCard(
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentPadding = 16.dp,
                        cornerRadius = 16.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(ink.fill)
                                )
                                Text(
                                    text = buildString {
                                        append(note.section?.takeIf { it.isNotBlank() } ?: ink.label)
                                        if (note.page > 0L) append(" · p. ${note.page}")
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ink.ink
                                )
                                if (grade != null) {
                                    FunctionTag(
                                        label = grade.label,
                                        accent = ink.ink,
                                        container = ink.fill.copy(alpha = 0.18f)
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "Remover nota",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (note.quote.isNotBlank()) {
                            Row(modifier = Modifier.padding(vertical = 6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(ink.fill)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = note.quote,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Serif
                                    )
                                )
                            }
                        }

                        if (note.comment.isNotBlank()) {
                            Text(
                                text = note.comment,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        if (mode == NotebookViewMode.REVIEW) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FsrsGrade.entries.forEach { g ->
                                    val (bg, fg) = when (g) {
                                        FsrsGrade.AGAIN -> fn.ratingAgainBg to fn.ratingAgainText
                                        FsrsGrade.HARD -> fn.ratingHardBg to fn.ratingHardText
                                        FsrsGrade.GOOD -> fn.ratingGoodBg to fn.ratingGoodText
                                        FsrsGrade.EASY -> fn.ratingEasyBg to fn.ratingEasyText
                                    }
                                    androidx.compose.material3.Surface(
                                        onClick = { onGradeNote(note, g) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (grade == g) fg else bg,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = g.label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (grade == g) Color.White else fg
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = { onCreateFlashcardFromNote(note) },
                                        leadingIcon = { Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                        label = { Text("Flashcard") }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = { onOpenTutorWithText("${note.quote}\n${note.comment}".trim()) },
                                        leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                        label = { Text("Tutor") }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showAddNote) {
        AddNoteDialog(
            onDismiss = { showAddNote = false },
            onSave = { quote, comment, section, color, page ->
                onAddNote(quote, comment, section, color, page)
                showAddNote = false
            }
        )
    }
}

@Composable
private fun CreateNotebookDialog(
    subjects: List<SubjectModel>,
    onDismiss: () -> Unit,
    onSave: (String, String, String?, FolderTone) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedTone by remember { mutableStateOf(FolderTone.TEAL) }
    var selectedSubjectId by remember { mutableStateOf<String?>(subjects.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo caderno") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FolderTone.entries.forEach { tone ->
                        val active = selectedTone == tone
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(tone.color.copy(alpha = if (active) 1f else 0.45f))
                                .clickable { selectedTone = tone }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onSave(title.trim(), description.trim(), selectedSubjectId, selectedTone) },
                enabled = title.isNotBlank()
            ) { Text("Criar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun AddNoteDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String?, InkColor, Int) -> Unit
) {
    var quote by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("") }
    var pageText by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(InkColor.YELLOW) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova nota") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InkColorPickerRow(selected = selectedColor, onSelect = { selectedColor = it })
                OutlinedTextField(
                    value = section,
                    onValueChange = { section = it },
                    label = { Text("Seção / Tema (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pageText,
                    onValueChange = { pageText = it.filter(Char::isDigit) },
                    label = { Text("Página de referência (opcional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = quote,
                    onValueChange = { quote = it },
                    label = { Text("Trecho / Citação") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Comentário / Resumo") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = pageText.toIntOrNull() ?: 0
                    onSave(quote, comment, section.ifBlank { null }, selectedColor, p)
                },
                enabled = quote.isNotBlank() || comment.isNotBlank()
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

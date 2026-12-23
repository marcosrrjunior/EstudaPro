package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FolderTone
import com.example.data.PdfDocumentModel
import com.example.data.PdfFileStore
import com.example.data.PdfFolderModel
import com.example.data.SubjectModel
import com.example.data.formatBytes
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SubjectDotBadge
import com.example.ui.theme.EstudaProThemeDefaults

private val pdfCoverCache = LruCache<String, Bitmap>(24)

private const val SCOPE_ALL = "__ALL__"
private const val SCOPE_UNFILED = "__UNFILED__"

/**
 * Renders PDF page 1 thumbnail with fallback typographic book cover
 * matching components/estudapro/paper-cover.tsx
 */
@Composable
private fun PaperCover(
    pdf: PdfDocumentModel,
    pdfFileStore: PdfFileStore,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(pdf.id, pdf.localFileName) {
        mutableStateOf(pdfCoverCache.get(pdf.id))
    }

    LaunchedEffect(pdf.id, pdf.localFileName) {
        if (bitmap == null && pdf.localFileName.isNotBlank()) {
            val result = pdfFileStore.renderPage(pdf.localFileName, 0, targetWidthPx = 420)
            result.getOrNull()?.let { rendered ->
                pdfCoverCache.put(pdf.id, rendered)
                bitmap = rendered
            }
        }
    }

    val tone = remember(pdf.id) {
        val tones = FolderTone.entries
        val idx = (pdf.id.hashCode() and 0x7FFFFFFF) % tones.size
        tones[idx].color
    }

    Surface(
        modifier = modifier
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(10.dp), ambientColor = Color.Black.copy(alpha = 0.08f))
            .clip(RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        color = if (bitmap != null) Color.White else tone.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "Capa de ${pdf.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tone.copy(alpha = 0.10f))
                    .padding(10.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .width(24.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(tone)
                )
                Text(
                    text = pdf.title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Faithful mirror of EstudaPro v184 components/estudapro/pdf-reader.tsx
 */
@Composable
fun PdfLibraryScreen(
    pdfs: List<PdfDocumentModel>,
    folders: List<PdfFolderModel>,
    subjects: List<SubjectModel>,
    pdfFileStore: PdfFileStore,
    onImportPdf: (Uri, String?, String?) -> Unit,
    onOpenPdf: (PdfDocumentModel) -> Unit,
    onToggleFavorite: (PdfDocumentModel) -> Unit,
    onUpdatePdfMeta: (pdfId: String, title: String, subjectId: String?, folderId: String?) -> Unit,
    onDeletePdf: (PdfDocumentModel) -> Unit,
    onAddFolder: (String, FolderTone) -> Unit,
    onDeleteFolder: (String) -> Unit
) {
    val fn = EstudaProThemeDefaults.colors
    var searchQuery by remember { mutableStateOf("") }
    var folderScope by remember { mutableStateOf(SCOPE_ALL) }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var filtersOpen by remember { mutableStateOf(false) }
    var sortByName by remember { mutableStateOf(false) }
    var gridMode by remember { mutableStateOf(true) }
    var showCreateFolder by remember { mutableStateOf(false) }
    var pdfToDelete by remember { mutableStateOf<PdfDocumentModel?>(null) }
    var pdfToEdit by remember { mutableStateOf<PdfDocumentModel?>(null) }
    var pdfToMove by remember { mutableStateOf<PdfDocumentModel?>(null) }
    var aboutExpanded by remember { mutableStateOf(false) }

    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    val folderMap = remember(folders) { folders.associateBy { it.id } }

    val activeFolderId: String? = when (folderScope) {
        SCOPE_ALL, SCOPE_UNFILED -> null
        else -> folderScope
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportPdf(uri, selectedSubjectId ?: subjects.firstOrNull()?.id, activeFolderId)
        }
    }

    val isFiltering = searchQuery.isNotBlank() ||
        folderScope != SCOPE_ALL ||
        selectedSubjectId != null ||
        favoritesOnly
    val filterCount = (if (selectedSubjectId != null) 1 else 0) +
        (if (favoritesOnly) 1 else 0) +
        (if (sortByName) 1 else 0)

    fun clearFilters() {
        searchQuery = ""
        folderScope = SCOPE_ALL
        selectedSubjectId = null
        favoritesOnly = false
    }

    val filteredPdfs = remember(pdfs, searchQuery, folderScope, selectedSubjectId, favoritesOnly, sortByName) {
        pdfs.filter { pdf ->
            val matchesQuery = searchQuery.isBlank() ||
                pdf.title.contains(searchQuery, ignoreCase = true) ||
                pdf.originalName.contains(searchQuery, ignoreCase = true)
            val matchesFolder = when (folderScope) {
                SCOPE_ALL -> true
                SCOPE_UNFILED -> pdf.folderId.isNullOrBlank()
                else -> pdf.folderId == folderScope
            }
            val matchesSubject = selectedSubjectId == null || pdf.subjectId == selectedSubjectId
            val matchesFav = !favoritesOnly || pdf.favorite
            matchesQuery && matchesFolder && matchesSubject && matchesFav
        }.let { list ->
            if (sortByName) list.sortedBy { it.title.lowercase() }
            else list.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
        }
    }

    val resumePdf = remember(pdfs) {
        pdfs.maxByOrNull { it.updatedAt?.toDate()?.time ?: 0L }
    }

    val unfiledCount = remember(pdfs) { pdfs.count { it.folderId.isNullOrBlank() } }
    val folderCounts = remember(pdfs) {
        pdfs.filter { !it.folderId.isNullOrBlank() }.groupingBy { it.folderId!! }.eachCount()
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
                .widthIn(max = 1100.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. paper-heading: Title + Adicionar PDF button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Meus PDFs",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Button(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = fn.content),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_pdf_button")
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Adicionar PDF", color = Color.White, maxLines = 1)
                    }
                }
            }

            // 2. library-toolbar: Search + Filters toggle + Grid/List switch
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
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
                                        text = "Buscar PDFs",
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
                                    cursorBrush = SolidColor(fn.content),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("pdf_search_clear")
                                ) {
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

                    // Filter toggle button
                    Surface(
                        onClick = { filtersOpen = !filtersOpen },
                        shape = RoundedCornerShape(12.dp),
                        color = if (filtersOpen || filterCount > 0) fn.contentContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (filtersOpen || filterCount > 0) fn.content else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pdf_filters_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Tune,
                                contentDescription = "Filtros",
                                tint = if (filtersOpen || filterCount > 0) fn.content else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            if (filterCount > 0) {
                                Text(
                                    text = "$filterCount",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = fn.content
                                )
                            }
                        }
                    }

                    // Grid/List switch matching .paper-switch
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(if (gridMode) fn.contentContainer else Color.Transparent)
                                    .clickable { gridMode = true }
                                    .testTag("pdf_view_grid"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.GridView,
                                    contentDescription = "Grade",
                                    tint = if (gridMode) fn.content else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(if (!gridMode) fn.contentContainer else Color.Transparent)
                                    .clickable { gridMode = false }
                                    .testTag("pdf_view_list"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.ViewList,
                                    contentDescription = "Lista",
                                    tint = if (!gridMode) fn.content else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Expandable filters row
            item {
                AnimatedVisibility(visible = filtersOpen) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = favoritesOnly,
                                onClick = { favoritesOnly = !favoritesOnly },
                                label = { Text("Favoritos") },
                                leadingIcon = {
                                    Icon(
                                        if (favoritesOnly) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                        item {
                            FilterChip(
                                selected = sortByName,
                                onClick = { sortByName = !sortByName },
                                label = { Text(if (sortByName) "Nome (A–Z)" else "Mais recentes") }
                            )
                        }
                        items(subjects, key = { it.id }) { subject ->
                            FilterChip(
                                selected = selectedSubjectId == subject.id,
                                onClick = {
                                    selectedSubjectId = if (selectedSubjectId == subject.id) null else subject.id
                                },
                                label = { Text(subject.name, maxLines = 1) }
                            )
                        }
                    }
                }
            }

            // 3. paper-resume: "Continuar lendo" card
            if (!isFiltering && resumePdf != null) {
                val subject = resumePdf.subjectId?.let { subjectMap[it] }
                val pct = if (resumePdf.totalPages > 0L) {
                    ((resumePdf.currentPage * 100f) / resumePdf.totalPages).toInt().coerceIn(0, 100)
                } else 0
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Continuar lendo",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Surface(
                            onClick = { onOpenPdf(resumePdf) },
                            shape = RoundedCornerShape(18.dp),
                            color = fn.content.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, fn.content.copy(alpha = 0.16f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("resume_pdf_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                PaperCover(
                                    pdf = resumePdf,
                                    pdfFileStore = pdfFileStore,
                                    modifier = Modifier
                                        .width(58.dp)
                                        .height(80.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (subject != null) {
                                        Text(
                                            text = subject.name,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = fn.content,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = resumePdf.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Página ${resumePdf.currentPage} de ${resumePdf.totalPages}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        LinearProgressIndicator(
                                            progress = { pct / 100f },
                                            color = fn.content,
                                            trackColor = fn.content.copy(alpha = 0.18f),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                        )
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = "Continuar leitura",
                                    tint = fn.content,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Pastas row (Todos + Sem pasta + named folders matching v184 pdf-reader.tsx)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Pastas",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { showCreateFolder = true },
                            modifier = Modifier.testTag("create_folder_button")
                        ) {
                            Icon(Icons.Outlined.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Nova pasta")
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            FolderPillCard(
                                name = "Todos",
                                count = pdfs.size,
                                tone = fn.content,
                                selected = folderScope == SCOPE_ALL,
                                onClick = { folderScope = SCOPE_ALL }
                            )
                        }
                        if (folders.isNotEmpty()) {
                            item {
                                FolderPillCard(
                                    name = "Sem pasta",
                                    count = unfiledCount,
                                    tone = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selected = folderScope == SCOPE_UNFILED,
                                    onClick = {
                                        folderScope = if (folderScope == SCOPE_UNFILED) SCOPE_ALL else SCOPE_UNFILED
                                    }
                                )
                            }
                        }
                        items(folders, key = { it.id }) { folder ->
                            FolderPillCard(
                                name = folder.name,
                                count = folderCounts[folder.id] ?: 0,
                                tone = FolderTone.fromWire(folder.tone).color,
                                selected = folderScope == folder.id,
                                onClick = {
                                    folderScope = if (folderScope == folder.id) SCOPE_ALL else folder.id
                                }
                            )
                        }
                    }
                }
            }

            // 5. v184 exact library-results bar (ONLY shown when filtering && rows.isNotEmpty())
            if (isFiltering && filteredPdfs.isNotEmpty()) {
                item {
                    val summary = buildString {
                        append(if (filteredPdfs.size == 1) "1 documento" else "${filteredPdfs.size} documentos")
                        selectedSubjectId?.let { id ->
                            append(" · ")
                            append(subjectMap[id]?.name ?: "Disciplina")
                        }
                        if (favoritesOnly) append(" · Favoritos")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = ::clearFilters) {
                            Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Limpar filtros", color = fn.content)
                        }
                    }
                }
            } else {
                // Non-filtering section heading
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Documentos",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${filteredPdfs.size}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 6. Document Grid / List / Empty State (exact v184 copy + Limpar filtros action)
            if (filteredPdfs.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = if (isFiltering) Icons.Outlined.Search else Icons.Outlined.MenuBook,
                        title = when {
                            isFiltering && favoritesOnly && searchQuery.isBlank() && selectedSubjectId == null ->
                                "Nenhum favorito nesta localização"
                            isFiltering -> "Nenhum documento encontrado"
                            pdfs.isNotEmpty() -> "Nenhum documento aqui"
                            else -> "Seu próximo estudo pode começar em uma página"
                        },
                        description = when {
                            isFiltering -> "Tente outra busca ou limpe os filtros para ver os documentos."
                            pdfs.isNotEmpty() -> "Adicione um PDF nesta pasta ou use Todos para mover arquivos existentes."
                            else -> "Adicione uma apostila, edital ou outro material em PDF. Seus arquivos e sua posição de leitura ficam salvos."
                        },
                        accent = fn.content,
                        container = fn.contentContainer,
                        actionLabel = when {
                            isFiltering -> "Limpar filtros"
                            pdfs.isEmpty() -> "Adicionar meu primeiro PDF"
                            else -> null
                        },
                        onAction = when {
                            isFiltering -> ::clearFilters
                            pdfs.isEmpty() -> {
                                { pdfPicker.launch(arrayOf("application/pdf")) }
                            }
                            else -> null
                        }
                    )
                }
            } else if (gridMode) {
                val rows = filteredPdfs.chunked(2)
                items(rows) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        pair.forEach { pdf ->
                            PdfCoverGridItem(
                                pdf = pdf,
                                subject = pdf.subjectId?.let { subjectMap[it] },
                                folder = pdf.folderId?.let { folderMap[it] },
                                pdfFileStore = pdfFileStore,
                                onOpen = { onOpenPdf(pdf) },
                                onToggleFavorite = { onToggleFavorite(pdf) },
                                onMove = { pdfToMove = pdf },
                                onEdit = { pdfToEdit = pdf },
                                onDelete = { pdfToDelete = pdf },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(filteredPdfs, key = { it.id }) { pdf ->
                    PdfListRowItem(
                        pdf = pdf,
                        subject = pdf.subjectId?.let { subjectMap[it] },
                        folder = pdf.folderId?.let { folderMap[it] },
                        onOpen = { onOpenPdf(pdf) },
                        onToggleFavorite = { onToggleFavorite(pdf) },
                        onMove = { pdfToMove = pdf },
                        onEdit = { pdfToEdit = pdf },
                        onDelete = { pdfToDelete = pdf }
                    )
                }
            }

            // 7. v184 library-footnote
            item {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Biblioteca privada · até 20 MB por PDF",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { aboutExpanded = !aboutExpanded }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sobre a leitura",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = fn.content
                            )
                            Icon(
                                if (aboutExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = fn.content,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    AnimatedVisibility(visible = aboutExpanded) {
                        Text(
                            text = "A posição indica a última página aberta, não a conclusão do conteúdo. Desfazer/refazer mantém até 50 ações por abertura do leitor. O cronômetro acompanha a leitura e pausa automaticamente na inatividade.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                        )
                    }
                }
            }
        }
    }

    if (showCreateFolder) {
        CreateFolderDialog(
            onDismiss = { showCreateFolder = false },
            onCreate = { name, tone ->
                onAddFolder(name, tone)
                showCreateFolder = false
            }
        )
    }

    pdfToEdit?.let { target ->
        EditPdfMetadataDialog(
            pdf = target,
            subjects = subjects,
            onDismiss = { pdfToEdit = null },
            onSave = { newTitle, newSubjectId ->
                onUpdatePdfMeta(target.id, newTitle, newSubjectId, target.folderId)
                pdfToEdit = null
            }
        )
    }

    pdfToMove?.let { target ->
        MovePdfFolderDialog(
            pdf = target,
            folders = folders,
            onDismiss = { pdfToMove = null },
            onMove = { newFolderId ->
                onUpdatePdfMeta(target.id, target.title, target.subjectId, newFolderId)
                pdfToMove = null
            }
        )
    }

    pdfToDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Excluir PDF?",
            message = "O arquivo \"${target.title}\" será removido desta biblioteca.",
            onConfirm = {
                onDeletePdf(target)
                pdfToDelete = null
            },
            onDismiss = { pdfToDelete = null }
        )
    }
}

@Composable
private fun FolderPillCard(
    name: String,
    count: Int,
    tone: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) tone.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) tone else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Outlined.Folder,
                contentDescription = null,
                tint = tone,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = if (count == 1) "1 arquivo" else "$count arquivos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PdfMenuButton(
    pdf: PdfDocumentModel,
    onToggleFavorite: () -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val fn = EstudaProThemeDefaults.colors
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Outlined.MoreVert,
                contentDescription = "Opções de ${pdf.title}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(if (pdf.favorite) "Desfavoritar" else "Favoritar") },
                leadingIcon = {
                    Icon(
                        if (pdf.favorite) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = if (pdf.favorite) fn.content else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    expanded = false
                    onToggleFavorite()
                }
            )
            DropdownMenuItem(
                text = { Text("Mover para pasta") },
                leadingIcon = {
                    Icon(
                        Icons.AutoMirrored.Outlined.DriveFileMove,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    expanded = false
                    onMove()
                }
            )
            DropdownMenuItem(
                text = { Text("Editar informações") },
                leadingIcon = {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                onClick = {
                    expanded = false
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text("Excluir PDF", color = fn.danger) },
                leadingIcon = {
                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = fn.danger, modifier = Modifier.size(18.dp))
                },
                onClick = {
                    expanded = false
                    onDelete()
                }
            )
        }
    }
}

@Composable
private fun PdfCoverGridItem(
    pdf: PdfDocumentModel,
    subject: SubjectModel?,
    folder: PdfFolderModel?,
    pdfFileStore: PdfFileStore,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fn = EstudaProThemeDefaults.colors
    val pct = if (pdf.totalPages > 0L) {
        ((pdf.currentPage * 100f) / pdf.totalPages).toInt().coerceIn(0, 100)
    } else 0

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PaperCover(
            pdf = pdf,
            pdfFileStore = pdfFileStore,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LinearProgressIndicator(
                progress = { pct / 100f },
                color = fn.content,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (pdf.favorite) {
                        Icon(
                            Icons.Outlined.Star,
                            contentDescription = "Favorito",
                            tint = fn.content,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = pdf.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (subject != null) {
                    SubjectDotBadge(name = subject.name, hexColor = subject.color)
                }
                Text(
                    text = buildString {
                        append(if (pdf.totalPages > 0L) "p. ${pdf.currentPage}/${pdf.totalPages}" else "Não aberto")
                        folder?.let {
                            append(" · ")
                            append(it.name)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PdfMenuButton(
                pdf = pdf,
                onToggleFavorite = onToggleFavorite,
                onMove = onMove,
                onEdit = onEdit,
                onDelete = onDelete
            )
        }
    }
}

@Composable
private fun PdfListRowItem(
    pdf: PdfDocumentModel,
    subject: SubjectModel?,
    folder: PdfFolderModel?,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val fn = EstudaProThemeDefaults.colors
    val pct = if (pdf.totalPages > 0L) {
        ((pdf.currentPage * 100f) / pdf.totalPages).toInt().coerceIn(0, 100)
    } else 0
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(fn.contentContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Description, contentDescription = null, tint = fn.content, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (pdf.favorite) {
                        Icon(
                            Icons.Outlined.Star,
                            contentDescription = "Favorito",
                            tint = fn.content,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = pdf.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = listOfNotNull(
                        subject?.name,
                        folder?.name,
                        formatBytes(pdf.bytes),
                        "$pct% · p. ${pdf.currentPage}/${pdf.totalPages}"
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PdfMenuButton(
                pdf = pdf,
                onToggleFavorite = onToggleFavorite,
                onMove = onMove,
                onEdit = onEdit,
                onDelete = onDelete
            )
        }
    }
}

@Composable
private fun EditPdfMetadataDialog(
    pdf: PdfDocumentModel,
    subjects: List<SubjectModel>,
    onDismiss: () -> Unit,
    onSave: (String, String?) -> Unit
) {
    var title by remember { mutableStateOf(pdf.title) }
    var subjectId by remember { mutableStateOf(pdf.subjectId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar informações") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (subjects.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Disciplina", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = subjectId == null,
                                    onClick = { subjectId = null },
                                    label = { Text("Sem disciplina") }
                                )
                            }
                            items(subjects, key = { it.id }) { s ->
                                FilterChip(
                                    selected = subjectId == s.id,
                                    onClick = { subjectId = s.id },
                                    label = { Text(s.name, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onSave(title.trim(), subjectId) },
                enabled = title.isNotBlank()
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun MovePdfFolderDialog(
    pdf: PdfDocumentModel,
    folders: List<PdfFolderModel>,
    onDismiss: () -> Unit,
    onMove: (String?) -> Unit
) {
    var selected by remember { mutableStateOf(pdf.folderId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mover para pasta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { selected = null },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected == null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Sem pasta",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                    )
                }
                folders.forEach { folder ->
                    val active = selected == folder.id
                    Surface(
                        onClick = { selected = folder.id },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) FolderTone.fromWire(folder.tone).color.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = null,
                                tint = FolderTone.fromWire(folder.tone).color,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(text = folder.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onMove(selected) }) { Text("Mover") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun CreateFolderDialog(
    onDismiss: () -> Unit,
    onCreate: (String, FolderTone) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var tone by remember { mutableStateOf(FolderTone.BLUE) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova pasta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome da pasta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FolderTone.entries) { item ->
                        FilterChip(
                            selected = tone == item,
                            onClick = { tone = item },
                            label = { Text(item.wire.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onCreate(name.trim(), tone) },
                enabled = name.isNotBlank()
            ) {
                Text("Criar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

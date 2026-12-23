package com.example.ui.screens

import android.graphics.Bitmap
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixOff
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Rotate90DegreesCw
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnnotationKind
import com.example.data.InkColor
import com.example.data.PdfAnnotationModel
import com.example.data.PdfDocumentModel
import com.example.data.PdfFileStore
import com.example.data.formatDurationClock
import com.example.ui.components.FocoBrandMark
import com.example.ui.components.InkColorPickerRow
import com.example.ui.components.PaperCard
import com.example.ui.theme.EstudaProThemeDefaults
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.hypot

private enum class ReaderTool(val label: String) {
    SELECT("Ler e selecionar"),
    HIGHLIGHT("Marca-texto"),
    UNDERLINE("Sublinhar"),
    INK("Caneta"),
    ERASE("Borracha"),
    NOTE("Caixa de texto")
}

private enum class TimerState {
    RUNNING,
    IDLE,
    MANUAL_PAUSE,
    DIALOG_PAUSE
}

private data class UndoAction(
    val isAdd: Boolean,
    val page: Int,
    val kind: AnnotationKind,
    val color: InkColor,
    val strokeWidth: Double,
    val text: String?,
    val comment: String?,
    val pointsData: String?,
    val annotationId: String? = null
)

private fun parsePoints(data: String?): List<Offset> {
    if (data.isNullOrBlank()) return emptyList()
    return data.split(";").mapNotNull { pair ->
        val parts = pair.split(",")
        if (parts.size == 2) {
            val x = parts[0].toFloatOrNull()
            val y = parts[1].toFloatOrNull()
            if (x != null && y != null) Offset(x, y) else null
        } else null
    }
}

private fun encodePoints(points: List<Offset>): String {
    return points.joinToString(";") { p ->
        val rx = (p.x * 10000).toInt() / 10000f
        val ry = (p.y * 10000).toInt() / 10000f
        "$rx,$ry"
    }
}

private fun isNearStroke(hit: Offset, pointsData: String?, threshold: Float = 0.055f): Boolean {
    val pts = parsePoints(pointsData)
    return pts.any { p -> hypot(p.x - hit.x, p.y - hit.y) <= threshold }
}

/**
 * Faithful mirror of EstudaPro v184:
 *   components/estudapro/pdf-document-reader.tsx
 *   components/estudapro/pdf-continuous.tsx
 *   components/estudapro/pdf-reading-timer.tsx
 *   components/estudapro/pdf-clean.css
 *   components/estudapro/feedback.css
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    pdf: PdfDocumentModel,
    annotations: List<PdfAnnotationModel>,
    pdfFileStore: PdfFileStore,
    controlsHiddenInitially: Boolean,
    reduceTransparency: Boolean,
    onBack: () -> Unit,
    onProgressChanged: (page: Int, totalPages: Int) -> Unit,
    onAddAnnotation: (
        page: Int,
        kind: AnnotationKind,
        color: InkColor,
        strokeWidth: Double,
        text: String?,
        comment: String?,
        pointsData: String?
    ) -> Unit,
    onDeleteAnnotation: (annotationId: String) -> Unit,
    onSaveReadingSession: (durationMs: Long, notes: String) -> Unit,
    onCreateFlashcardFromText: (text: String, page: Int) -> Unit,
    onOpenTutorWithText: (text: String) -> Unit
) {
    BackHandler(onBack = onBack)

    val fn = EstudaProThemeDefaults.colors
    val scope = rememberCoroutineScope()
    val totalPages = pdf.totalPages.toInt().coerceAtLeast(1)
    val initialPageIndex = (pdf.currentPage.toInt() - 1).coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialPageIndex)

    // Continuous page bitmap cache (10 pages LRU for smooth vertical scrolling)
    val pageCache = remember(pdf.id, pdf.localFileName) { LruCache<Int, Bitmap>(10) }
    var aspectRatioEstimate by remember(pdf.id) { mutableFloatStateOf(0.707f) }

    // Visible current page tracked reactively from LazyColumn scroll position
    val currentPage by remember(totalPages) {
        derivedStateOf {
            val layout = listState.layoutInfo
            val visible = layout.visibleItemsInfo
            if (visible.isEmpty()) initialPageIndex + 1
            else {
                val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
                val closest = visible.minByOrNull { info ->
                    kotlin.math.abs((info.offset + info.size / 2) - viewportCenter)
                }
                ((closest?.index ?: 0) + 1).coerceIn(1, totalPages)
            }
        }
    }

    // Persist reading progress smoothly as user scrolls
    LaunchedEffect(listState) {
        snapshotFlow { currentPage }
            .distinctUntilChanged()
            .collect { page ->
                onProgressChanged(page, totalPages)
            }
    }

    // Quiet reading mode by default (matches v184 pdf-document-reader.tsx)
    var annotating by remember { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf(ReaderTool.SELECT) }
    var selectedInk by remember { mutableStateOf(InkColor.YELLOW) }
    var strokeWidthDp by remember { mutableFloatStateOf(4f) }
    var showColorPopover by remember { mutableStateOf(false) }

    var controlsVisible by remember { mutableStateOf(!controlsHiddenInitially) }
    var immersive by remember { mutableStateOf(false) }
    var zoomFactor by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var rotationDeg by remember { mutableIntStateOf(0) }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showStudySheet by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showReadingTimerDialog by remember { mutableStateOf(false) }

    // Save indicator pill ("Salvo" fades out after 2s, exact feedback.css animation)
    var savedPulseTick by remember { mutableIntStateOf(0) }
    var showSavedBadge by remember { mutableStateOf(false) }
    LaunchedEffect(savedPulseTick) {
        if (savedPulseTick > 0) {
            showSavedBadge = true
            delay(2100L)
            showSavedBadge = false
        }
    }
    val savedAlpha by animateFloatAsState(
        targetValue = if (showSavedBadge) 1f else 0f,
        animationSpec = tween(durationMillis = if (showSavedBadge) 140 else 320),
        label = "saved_fade"
    )

    // Local Undo/Redo stack (up to 50 actions matching v184 footer note)
    val undoStack = remember(pdf.id) { mutableStateListOf<UndoAction>() }
    val redoStack = remember(pdf.id) { mutableStateListOf<UndoAction>() }

    // Reading timer with real inactivity pause matching v184 pdf-reading-timer.tsx
    var readingElapsedMs by remember(pdf.id) { mutableLongStateOf(0L) }
    var timerState by remember(pdf.id) { mutableStateOf(TimerState.RUNNING) }
    var idleMinutes by remember(pdf.id) { mutableIntStateOf(5) }
    var lastInteractionMs by remember(pdf.id) { mutableLongStateOf(System.currentTimeMillis()) }

    fun touchActivity() {
        lastInteractionMs = System.currentTimeMillis()
        if (timerState == TimerState.IDLE) {
            timerState = TimerState.RUNNING
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) touchActivity()
    }

    LaunchedEffect(timerState, idleMinutes) {
        while (timerState == TimerState.RUNNING) {
            delay(1000L)
            readingElapsedMs += 1000L
            if (idleMinutes > 0 && System.currentTimeMillis() - lastInteractionMs >= idleMinutes * 60_000L) {
                timerState = TimerState.IDLE
            }
        }
    }

    // Auto-hide bottom floating controls after 2s if controlsHiddenInitially is enabled
    LaunchedEffect(controlsVisible, controlsHiddenInitially, showJumpDialog, annotating) {
        if (controlsHiddenInitially && controlsVisible && !showJumpDialog && !annotating) {
            delay(2200L)
            controlsVisible = false
        }
    }

    val pdfAnnotations = remember(annotations, pdf.id) {
        annotations.filter { it.pdfId == pdf.id }
    }
    val currentPageAnnotations = remember(pdfAnnotations, currentPage) {
        pdfAnnotations.filter { it.page.toInt() == currentPage }
    }

    val drawingEnabled = annotating && (
        activeTool == ReaderTool.HIGHLIGHT ||
            activeTool == ReaderTool.UNDERLINE ||
            activeTool == ReaderTool.INK ||
            activeTool == ReaderTool.ERASE
        )

    // Reduce transparency preference honored cleanly (v184 data-reduce-transparency)
    val glassSurface = if (reduceTransparency) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
    }
    val glassBorder = MaterialTheme.colorScheme.outlineVariant

    fun jumpToPage(page: Int) {
        val target = page.coerceIn(1, totalPages)
        touchActivity()
        scope.launch {
            listState.animateScrollToItem(target - 1)
        }
    }

    fun recordAndAddAnnotation(
        page: Int,
        kind: AnnotationKind,
        color: InkColor,
        strokeWidth: Double,
        text: String?,
        comment: String?,
        pointsData: String?
    ) {
        touchActivity()
        onAddAnnotation(page, kind, color, strokeWidth, text, comment, pointsData)
        undoStack.add(UndoAction(true, page, kind, color, strokeWidth, text, comment, pointsData))
        if (undoStack.size > 50) undoStack.removeAt(0)
        redoStack.clear()
        savedPulseTick++
    }

    fun recordAndDeleteAnnotation(ann: PdfAnnotationModel) {
        touchActivity()
        onDeleteAnnotation(ann.id)
        undoStack.add(
            UndoAction(
                isAdd = false,
                page = ann.page.toInt(),
                kind = AnnotationKind.fromWire(ann.kind),
                color = InkColor.fromWire(ann.color),
                strokeWidth = ann.strokeWidth,
                text = ann.text,
                comment = ann.comment,
                pointsData = ann.pointsData,
                annotationId = ann.id
            )
        )
        if (undoStack.size > 50) undoStack.removeAt(0)
        redoStack.clear()
        savedPulseTick++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 1. Quiet flat single-row header (.pdf-native-heading)
        AnimatedVisibility(visible = !immersive) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("reader_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Voltar aos meus PDFs",
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        FocoBrandMark(
                            size = 24.dp,
                            modifier = Modifier.padding(end = 8.dp)
                        )

                        Text(
                            text = pdf.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        // v184 saved indicator (fades out after 2s)
                        if (savedAlpha > 0.01f) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = "Salvo",
                                tint = fn.study,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(16.dp)
                                    .alpha(savedAlpha)
                            )
                        }

                        // v184 reading timer pill (teal transparent when running, amber pill when paused/idle)
                        val isRunning = timerState == TimerState.RUNNING
                        Surface(
                            onClick = {
                                if (timerState == TimerState.RUNNING) {
                                    timerState = TimerState.DIALOG_PAUSE
                                }
                                showReadingTimerDialog = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isRunning) Color.Transparent else fn.warnBg,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("reader_timer_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRunning) Icons.Outlined.Timer else Icons.Outlined.Pause,
                                    contentDescription = if (isRunning) "Em leitura" else "Leitura pausada",
                                    tint = if (isRunning) fn.study else fn.warnInk,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = formatDurationClock(readingElapsedMs).removePrefix("00:"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isRunning) MaterialTheme.colorScheme.onSurfaceVariant else fn.warnInk
                                )
                            }
                        }

                        // Pen icon toggles floating annotation capsule
                        IconButton(
                            onClick = {
                                touchActivity()
                                annotating = !annotating
                                showColorPopover = false
                                if (!annotating) activeTool = ReaderTool.SELECT
                                else if (activeTool == ReaderTool.SELECT) activeTool = ReaderTool.HIGHLIGHT
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (annotating) fn.contentContainer else Color.Transparent)
                                .testTag("reader_annotate_toggle")
                        ) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = if (annotating) "Ativar modo leitura" else "Mostrar ferramentas de anotação",
                                tint = if (annotating) fn.content else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Study panel icon (Marcações / Notas)
                        IconButton(
                            onClick = {
                                touchActivity()
                                showStudySheet = true
                            },
                            modifier = Modifier.testTag("reader_study_panel_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.FormatListBulleted,
                                contentDescription = "Painel de estudo (${pdfAnnotations.size})",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        // More ⋮ menu
                        Box {
                            IconButton(
                                onClick = { showMoreMenu = true },
                                modifier = Modifier.testTag("reader_more_menu_button")
                            ) {
                                Icon(
                                    Icons.Outlined.MoreVert,
                                    contentDescription = "Mais opções do documento",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Modo imersivo") },
                                    leadingIcon = { Icon(Icons.Outlined.OpenInFull, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showMoreMenu = false
                                        annotating = false
                                        showColorPopover = false
                                        activeTool = ReaderTool.SELECT
                                        immersive = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Girar página 90°") },
                                    leadingIcon = { Icon(Icons.Outlined.Rotate90DegreesCw, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showMoreMenu = false
                                        rotationDeg = (rotationDeg + 90) % 360
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (controlsVisible) "Ocultar páginas e zoom" else "Mostrar páginas e zoom") },
                                    leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showMoreMenu = false
                                        controlsVisible = !controlsVisible
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Nova nota na página $currentPage") },
                                    leadingIcon = { Icon(Icons.Outlined.Comment, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showMoreMenu = false
                                        showNoteDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Ir para página...") },
                                    leadingIcon = { Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showMoreMenu = false
                                        showJumpDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        // 2. Full-bleed Continuous Document Stage (.pdf-continuous)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(drawingEnabled) {
                    if (!drawingEnabled) {
                        detectTapGestures(
                            onTap = {
                                touchActivity()
                                if (showColorPopover) showColorPopover = false
                                else controlsVisible = !controlsVisible
                            },
                            onDoubleTap = {
                                touchActivity()
                                if (zoomFactor > 1.15f) {
                                    zoomFactor = 1f
                                    panOffset = Offset.Zero
                                } else {
                                    zoomFactor = 1.75f
                                }
                            }
                        )
                    }
                }
                .pointerInput(drawingEnabled) {
                    if (!drawingEnabled) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (zoom != 1f || zoomFactor > 1.02f) {
                                touchActivity()
                                val nextZoom = (zoomFactor * zoom).coerceIn(1f, 2.6f)
                                zoomFactor = nextZoom
                                panOffset = if (nextZoom > 1.02f) {
                                    Offset(
                                        (panOffset.x + pan.x).coerceIn(-680f, 680f),
                                        (panOffset.y + pan.y).coerceIn(-900f, 900f)
                                    )
                                } else {
                                    Offset.Zero
                                }
                            }
                        }
                    }
                }
        ) {
            LazyColumn(
                state = listState,
                userScrollEnabled = !drawingEnabled && zoomFactor <= 1.02f,
                contentPadding = PaddingValues(
                    start = if (immersive) 0.dp else 8.dp,
                    end = if (immersive) 0.dp else 8.dp,
                    top = if (annotating && !immersive) 72.dp else if (immersive) 0.dp else 10.dp,
                    bottom = if (immersive) 12.dp else 88.dp
                ),
                verticalArrangement = Arrangement.spacedBy(if (immersive) 2.dp else 10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoomFactor
                        scaleY = zoomFactor
                        translationX = panOffset.x
                        translationY = panOffset.y
                    }
            ) {
                items(
                    count = totalPages,
                    key = { index -> "${pdf.id}_page_${index + 1}" }
                ) { pageIndex ->
                    val pageNumber = pageIndex + 1
                    val pageAnns = remember(pdfAnnotations, pageNumber) {
                        pdfAnnotations.filter { it.page.toInt() == pageNumber }
                    }
                    ContinuousPdfPageItem(
                        pdf = pdf,
                        pageIndex = pageIndex,
                        pageNumber = pageNumber,
                        totalPages = totalPages,
                        pdfFileStore = pdfFileStore,
                        cache = pageCache,
                        estimatedRatio = aspectRatioEstimate,
                        onRatioKnown = { ratio ->
                            if (pageIndex == 0) aspectRatioEstimate = ratio
                        },
                        rotationDeg = rotationDeg,
                        immersive = immersive,
                        annotations = pageAnns,
                        drawingEnabled = drawingEnabled,
                        activeTool = activeTool,
                        selectedInk = selectedInk,
                        strokeWidthDp = strokeWidthDp,
                        onAddStroke = { kind, pts ->
                            recordAndAddAnnotation(
                                page = pageNumber,
                                kind = kind,
                                color = selectedInk,
                                strokeWidth = strokeWidthDp.toDouble(),
                                text = null,
                                comment = null,
                                pointsData = encodePoints(pts)
                            )
                        },
                        onEraseAt = { normalizedPt ->
                            val target = pageAnns.lastOrNull { ann ->
                                AnnotationKind.fromWire(ann.kind) != AnnotationKind.TEXT &&
                                    isNearStroke(normalizedPt, ann.pointsData)
                            }
                            if (target != null) {
                                recordAndDeleteAnnotation(target)
                            }
                        }
                    )
                }
            }

            // 3. Floating translucent pill annotation capsule (v184 .pdf-tools-region)
            androidx.compose.animation.AnimatedVisibility(
                visible = annotating && !immersive,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp, start = 8.dp, end = 8.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = glassSurface,
                        border = BorderStroke(1.dp, glassBorder),
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            FloatingToolIcon(
                                icon = Icons.Outlined.PanTool,
                                label = "Ler e selecionar",
                                active = activeTool == ReaderTool.SELECT,
                                activeTint = fn.content,
                                onClick = {
                                    activeTool = ReaderTool.SELECT
                                    showColorPopover = false
                                }
                            )
                            FloatingToolIcon(
                                icon = Icons.Outlined.BorderColor,
                                label = "Marca-texto",
                                active = activeTool == ReaderTool.HIGHLIGHT,
                                activeTint = selectedInk.ink,
                                swatchColor = if (activeTool == ReaderTool.HIGHLIGHT) selectedInk.fill else null,
                                onClick = { activeTool = ReaderTool.HIGHLIGHT }
                            )
                            FloatingToolIcon(
                                icon = Icons.Outlined.FormatUnderlined,
                                label = "Sublinhar",
                                active = activeTool == ReaderTool.UNDERLINE,
                                activeTint = selectedInk.ink,
                                swatchColor = if (activeTool == ReaderTool.UNDERLINE) selectedInk.fill else null,
                                onClick = { activeTool = ReaderTool.UNDERLINE }
                            )
                            FloatingToolIcon(
                                icon = Icons.Outlined.Edit,
                                label = "Caneta",
                                active = activeTool == ReaderTool.INK,
                                activeTint = selectedInk.ink,
                                swatchColor = if (activeTool == ReaderTool.INK) selectedInk.fill else null,
                                onClick = { activeTool = ReaderTool.INK }
                            )
                            FloatingToolIcon(
                                icon = Icons.Outlined.AutoFixOff,
                                label = "Borracha",
                                active = activeTool == ReaderTool.ERASE,
                                activeTint = fn.danger,
                                onClick = {
                                    activeTool = ReaderTool.ERASE
                                    showColorPopover = false
                                }
                            )
                            FloatingToolIcon(
                                icon = Icons.Outlined.TextFields,
                                label = "Nota de texto",
                                active = activeTool == ReaderTool.NOTE,
                                activeTint = fn.content,
                                onClick = { showNoteDialog = true }
                            )

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .width(1.dp)
                                    .height(22.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )

                            // Undo button
                            IconButton(
                                onClick = {
                                    val last = undoStack.removeLastOrNull()
                                    if (last != null) {
                                        redoStack.add(last)
                                        if (last.isAdd) {
                                            val matching = pdfAnnotations.lastOrNull {
                                                it.page.toInt() == last.page && it.pointsData == last.pointsData
                                            } ?: pdfAnnotations.lastOrNull()
                                            if (matching != null) onDeleteAnnotation(matching.id)
                                        } else {
                                            onAddAnnotation(
                                                last.page,
                                                last.kind,
                                                last.color,
                                                last.strokeWidth,
                                                last.text,
                                                last.comment,
                                                last.pointsData
                                            )
                                        }
                                        savedPulseTick++
                                    }
                                },
                                enabled = undoStack.isNotEmpty() || currentPageAnnotations.isNotEmpty()
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Undo,
                                    contentDescription = "Desfazer",
                                    tint = if (undoStack.isNotEmpty() || currentPageAnnotations.isNotEmpty()) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    },
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            // Redo button
                            IconButton(
                                onClick = {
                                    val action = redoStack.removeLastOrNull()
                                    if (action != null) {
                                        undoStack.add(action)
                                        if (action.isAdd) {
                                            onAddAnnotation(
                                                action.page,
                                                action.kind,
                                                action.color,
                                                action.strokeWidth,
                                                action.text,
                                                action.comment,
                                                action.pointsData
                                            )
                                        } else if (action.annotationId != null) {
                                            onDeleteAnnotation(action.annotationId)
                                        }
                                        savedPulseTick++
                                    }
                                },
                                enabled = redoStack.isNotEmpty()
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Redo,
                                    contentDescription = "Refazer",
                                    tint = if (redoStack.isNotEmpty()) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    },
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            // Active color dot button (.pdf-current-color)
                            IconButton(onClick = { showColorPopover = !showColorPopover }) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(selectedInk.fill)
                                        .border(
                                            width = 2.dp,
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = CircleShape
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = Color.Black.copy(alpha = 0.18f),
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    }

                    // Compact color + stroke-width popover
                    AnimatedVisibility(visible = showColorPopover) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = glassSurface,
                            border = BorderStroke(1.dp, glassBorder),
                            shadowElevation = 6.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                InkColorPickerRow(
                                    selected = selectedInk,
                                    onSelect = { selectedInk = it }
                                )
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(22.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                                listOf(2f, 4f, 6f).forEach { w ->
                                    val sel = strokeWidthDp == w
                                    Surface(
                                        onClick = { strokeWidthDp = w },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (sel) fn.contentContainer else Color.Transparent
                                    ) {
                                        Text(
                                            text = "${w.toInt()}px",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (sel) fn.content else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Exit immersive mode floating chip
            androidx.compose.animation.AnimatedVisibility(
                visible = immersive,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Surface(
                    onClick = { immersive = false },
                    shape = RoundedCornerShape(999.dp),
                    color = glassSurface,
                    border = BorderStroke(1.dp, glassBorder),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.CloseFullscreen, contentDescription = "Sair do modo imersivo", modifier = Modifier.size(18.dp))
                        Text("Sair", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // 5. Floating Tutor companion pill (.pdf-tutor-pet)
            androidx.compose.animation.AnimatedVisibility(
                visible = !annotating && !immersive,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 68.dp)
            ) {
                Surface(
                    onClick = {
                        touchActivity()
                        onOpenTutorWithText("Estou lendo \"${pdf.title}\", página $currentPage de $totalPages.")
                    },
                    shape = RoundedCornerShape(28.dp),
                    color = glassSurface,
                    border = BorderStroke(1.dp, glassBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.testTag("reader_tutor_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = "Abrir Tutor",
                            tint = fn.study,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Tutor",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // 6. Floating translucent bottom pill navigation (.pdf-reader-status)
            androidx.compose.animation.AnimatedVisibility(
                visible = controlsVisible && !immersive,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp, start = 10.dp, end = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // ‹ circular pill
                    Surface(
                        onClick = { if (currentPage > 1) jumpToPage(currentPage - 1) },
                        enabled = currentPage > 1,
                        shape = CircleShape,
                        color = glassSurface,
                        border = BorderStroke(1.dp, glassBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Página anterior",
                                tint = if (currentPage > 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Page position pill `1 / N`
                    Surface(
                        onClick = { showJumpDialog = true },
                        shape = RoundedCornerShape(999.dp),
                        color = glassSurface,
                        border = BorderStroke(1.dp, glassBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$currentPage",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "/",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                            Text(
                                text = "$totalPages",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // › circular pill
                    Surface(
                        onClick = { if (currentPage < totalPages) jumpToPage(currentPage + 1) },
                        enabled = currentPage < totalPages,
                        shape = CircleShape,
                        color = glassSurface,
                        border = BorderStroke(1.dp, glassBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = "Próxima página",
                                tint = if (currentPage < totalPages) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Compact Zoom Pill `− 100% +`
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = glassSurface,
                        border = BorderStroke(1.dp, glassBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = "−",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        touchActivity()
                                        val next = (zoomFactor - 0.25f).coerceAtLeast(1f)
                                        zoomFactor = next
                                        if (next <= 1.02f) panOffset = Offset.Zero
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            )
                            Text(
                                text = if (zoomFactor <= 1.02f) "Ajustar" else "${(zoomFactor * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        zoomFactor = 1f
                                        panOffset = Offset.Zero
                                    }
                                    .padding(horizontal = 4.dp, vertical = 10.dp)
                            )
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        touchActivity()
                                        zoomFactor = (zoomFactor + 0.25f).coerceAtMost(2.6f)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Study panel sheet (Marcações + Ações rápidas)
    if (showStudySheet) {
        var sheetTab by remember { mutableIntStateOf(0) }
        ModalBottomSheet(
            onDismissRequest = { showStudySheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Painel de estudo",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    TextButton(onClick = {
                        showStudySheet = false
                        showNoteDialog = true
                    }) {
                        Text("+ Nota", color = fn.content)
                    }
                }

                // Segmented switcher: Esta página | Todas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Página $currentPage (${currentPageAnnotations.size})",
                        "Todas (${pdfAnnotations.size})"
                    ).forEachIndexed { idx, label ->
                        val selected = sheetTab == idx
                        Surface(
                            onClick = { sheetTab = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) fn.contentContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) fn.content else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                val list = if (sheetTab == 0) currentPageAnnotations else pdfAnnotations.sortedBy { it.page }
                if (list.isEmpty()) {
                    Text(
                        text = if (sheetTab == 0) {
                            "Nenhuma marcação nesta página ainda. Toque no ícone de caneta no topo para grifar ou adicionar uma nota."
                        } else {
                            "Você ainda não marcou trechos neste PDF."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(280.dp)
                    ) {
                        items(list, key = { it.id }) { ann ->
                            val ink = InkColor.fromWire(ann.color)
                            val kind = AnnotationKind.fromWire(ann.kind)
                            PaperCard(
                                contentPadding = 12.dp,
                                onClick = {
                                    if (sheetTab == 1) {
                                        showStudySheet = false
                                        jumpToPage(ann.page.toInt())
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(ink.fill)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${kind.label} · ${ink.label} · p. ${ann.page}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = ink.ink
                                        )
                                        if (!ann.text.isNullOrBlank()) {
                                            Text(
                                                text = ann.text,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!ann.comment.isNullOrBlank()) {
                                            Text(
                                                text = ann.comment,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (!ann.text.isNullOrBlank() || !ann.comment.isNullOrBlank()) {
                                        IconButton(onClick = {
                                            val body = listOfNotNull(ann.text, ann.comment).joinToString(" — ")
                                            onCreateFlashcardFromText(body, ann.page.toInt())
                                        }) {
                                            Icon(
                                                Icons.Outlined.Layers,
                                                contentDescription = "Criar flashcard",
                                                tint = fn.practice,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    IconButton(onClick = { recordAndDeleteAnnotation(ann) }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Excluir marcação",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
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

    // Jump to page dialog
    if (showJumpDialog) {
        var pageInput by remember { mutableStateOf("$currentPage") }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("Ir para página") },
            text = {
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { pageInput = it.filter(Char::isDigit) },
                    label = { Text("Número (1 a $totalPages)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val p = pageInput.toIntOrNull()?.coerceIn(1, totalPages) ?: currentPage
                    showJumpDialog = false
                    jumpToPage(p)
                }) { Text("Ir") }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) { Text("Cancelar") }
            }
        )
    }

    // Add note dialog
    if (showNoteDialog) {
        var quote by remember { mutableStateOf("") }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Nova nota · pág. $currentPage") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    InkColorPickerRow(selected = selectedInk, onSelect = { selectedInk = it })
                    OutlinedTextField(
                        value = quote,
                        onValueChange = { quote = it },
                        label = { Text("Trecho em destaque (opcional)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Comentário ou resumo") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        recordAndAddAnnotation(
                            page = currentPage,
                            kind = AnnotationKind.TEXT,
                            color = selectedInk,
                            strokeWidth = strokeWidthDp.toDouble(),
                            text = quote.ifBlank { null },
                            comment = comment.ifBlank { null },
                            pointsData = null
                        )
                        showNoteDialog = false
                    },
                    enabled = quote.isNotBlank() || comment.isNotBlank()
                ) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("Cancelar") }
            }
        )
    }

    // Exact v184 Reading Timer Dialog (components/estudapro/pdf-reading-timer.tsx)
    if (showReadingTimerDialog) {
        var confirmDiscard by remember { mutableStateOf(false) }
        var showHelp by remember { mutableStateOf(false) }
        val statusText = when (timerState) {
            TimerState.DIALOG_PAUSE -> "Pausa durante a configuração"
            TimerState.MANUAL_PAUSE -> "Pausado"
            TimerState.IDLE -> "Inativo"
            TimerState.RUNNING -> "Em leitura"
        }

        fun closeTimerDialog(resumeIfBackground: Boolean = true) {
            if (resumeIfBackground && timerState == TimerState.DIALOG_PAUSE) {
                touchActivity()
                timerState = TimerState.RUNNING
            }
            showReadingTimerDialog = false
        }

        AlertDialog(
            onDismissRequest = { closeTimerDialog() },
            title = {
                Column {
                    Text("Tempo de leitura", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = pdf.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // .pdf-reading-summary
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = fn.study.copy(alpha = 0.09f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatDurationClock(readingElapsedMs),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (timerState == TimerState.MANUAL_PAUSE || timerState == TimerState.IDLE) {
                                    fn.warnInk
                                } else {
                                    fn.study
                                }
                            )
                        }
                    }

                    // Inactivity auto-pause selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Pausa por inatividade",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(2 to "2 min", 5 to "5 min", 10 to "10 min", 0 to "Nunca").forEach { (mins, lbl) ->
                                val selected = idleMinutes == mins
                                Surface(
                                    onClick = { idleMinutes = mins },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) fn.studyContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) fn.study else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) fn.study else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = when (timerState) {
                                TimerState.DIALOG_PAUSE -> "Ao fechar, a contagem será retomada."
                                TimerState.MANUAL_PAUSE -> "Use Retomar leitura para voltar a contar."
                                TimerState.IDLE -> "Interaja com o PDF para retomar a contagem."
                                TimerState.RUNNING -> "Contando automaticamente enquanto você lê."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Expandable help accordion (.pdf-reading-help)
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showHelp = !showHelp }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Como a contagem funciona",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Icon(
                                if (showHelp) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = showHelp) {
                            Text(
                                text = "Rolagem, troca de página, zoom e anotações renovam o prazo. Uma interação retoma a pausa automática; a pausa manual exige Retomar. Você também pode registrar este tempo como sessão de estudo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }

                    // Discard confirmation matching v184
                    if (confirmDiscard) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = fn.warnBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Zerar o tempo de leitura desta sessão?",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = fn.warnInk
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { confirmDiscard = false }) { Text("Manter") }
                                    Button(
                                        onClick = {
                                            readingElapsedMs = 0L
                                            confirmDiscard = false
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = fn.danger)
                                    ) { Text("Descartar tempo", color = Color.White) }
                                }
                            }
                        }
                    } else if (readingElapsedMs > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { confirmDiscard = true }) {
                                Text("Zerar tempo", color = fn.danger)
                            }
                            if (readingElapsedMs >= 60_000L) {
                                TextButton(onClick = {
                                    onSaveReadingSession(
                                        readingElapsedMs,
                                        "Leitura de ${pdf.title} (até pág. $currentPage)"
                                    )
                                    readingElapsedMs = 0L
                                    closeTimerDialog()
                                }) {
                                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Salvar sessão")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    touchActivity()
                    timerState = TimerState.RUNNING
                    showReadingTimerDialog = false
                }) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Retomar leitura")
                }
            },
            dismissButton = {
                if (timerState == TimerState.DIALOG_PAUSE || timerState == TimerState.RUNNING) {
                    OutlinedButton(onClick = {
                        timerState = TimerState.MANUAL_PAUSE
                        showReadingTimerDialog = false
                    }) {
                        Text("Pausar leitura")
                    }
                }
            }
        )
    }
}

@Composable
private fun ContinuousPdfPageItem(
    pdf: PdfDocumentModel,
    pageIndex: Int,
    pageNumber: Int,
    totalPages: Int,
    pdfFileStore: PdfFileStore,
    cache: LruCache<Int, Bitmap>,
    estimatedRatio: Float,
    onRatioKnown: (Float) -> Unit,
    rotationDeg: Int,
    immersive: Boolean,
    annotations: List<PdfAnnotationModel>,
    drawingEnabled: Boolean,
    activeTool: ReaderTool,
    selectedInk: InkColor,
    strokeWidthDp: Float,
    onAddStroke: (AnnotationKind, List<Offset>) -> Unit,
    onEraseAt: (Offset) -> Unit
) {
    var bitmap by remember(pdf.id, pageIndex) { mutableStateOf(cache.get(pageIndex)) }
    var renderError by remember(pdf.id, pageIndex) { mutableStateOf<String?>(null) }
    val activeStroke = remember(pageIndex) { mutableStateListOf<Offset>() }

    LaunchedEffect(pdf.id, pdf.localFileName, pageIndex) {
        if (bitmap == null) {
            val res = pdfFileStore.renderPage(pdf.localFileName, pageIndex, targetWidthPx = 1280)
            res.onSuccess { bmp ->
                cache.put(pageIndex, bmp)
                bitmap = bmp
                val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.45f, 2.0f)
                onRatioKnown(ratio)
            }.onFailure { err ->
                renderError = err.message ?: "Não foi possível renderizar esta página."
            }
        }
    }

    val ratio = bitmap?.let {
        (it.width.toFloat() / it.height.coerceAtLeast(1)).coerceIn(0.45f, 2.0f)
    } ?: estimatedRatio

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .graphicsLayer { rotationZ = rotationDeg.toFloat() }
            .shadow(
                elevation = if (immersive) 0.dp else 2.dp,
                shape = RoundedCornerShape(0.dp),
                ambientColor = Color.Black.copy(alpha = 0.08f)
            )
            .background(Color.White)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "Página $pageNumber de ${pdf.title}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else if (renderError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = renderError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Página $pageNumber",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF566078)
                    )
                }
            }
        }

        // Annotation drawing / eraser canvas layer
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(drawingEnabled, activeTool, selectedInk, strokeWidthDp, pageIndex) {
                    if (!drawingEnabled) return@pointerInput
                    if (activeTool == ReaderTool.ERASE) {
                        detectTapGestures { pos ->
                            onEraseAt(
                                Offset(
                                    (pos.x / size.width).coerceIn(0f, 1f),
                                    (pos.y / size.height).coerceIn(0f, 1f)
                                )
                            )
                        }
                    } else {
                        detectDragGestures(
                            onDragStart = { start ->
                                activeStroke.clear()
                                activeStroke.add(
                                    Offset(
                                        (start.x / size.width).coerceIn(0f, 1f),
                                        (start.y / size.height).coerceIn(0f, 1f)
                                    )
                                )
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                activeStroke.add(
                                    Offset(
                                        (change.position.x / size.width).coerceIn(0f, 1f),
                                        (change.position.y / size.height).coerceIn(0f, 1f)
                                    )
                                )
                            },
                            onDragEnd = {
                                if (activeStroke.size >= 2) {
                                    val kind = when (activeTool) {
                                        ReaderTool.HIGHLIGHT -> AnnotationKind.HIGHLIGHT
                                        ReaderTool.UNDERLINE -> AnnotationKind.UNDERLINE
                                        else -> AnnotationKind.INK
                                    }
                                    onAddStroke(kind, activeStroke.toList())
                                }
                                activeStroke.clear()
                            },
                            onDragCancel = {
                                activeStroke.clear()
                            }
                        )
                    }
                }
        ) {
            fun drawStroke(pts: List<Offset>, kind: AnnotationKind, color: InkColor, widthPx: Float) {
                if (pts.size < 2) return
                val path = Path()
                val first = Offset(pts[0].x * size.width, pts[0].y * size.height)
                path.moveTo(first.x, first.y)
                if (kind == AnnotationKind.UNDERLINE) {
                    val last = Offset(pts.last().x * size.width, first.y)
                    path.lineTo(last.x, last.y)
                } else {
                    for (i in 1 until pts.size) {
                        path.lineTo(pts[i].x * size.width, pts[i].y * size.height)
                    }
                }
                val drawColor = when (kind) {
                    AnnotationKind.HIGHLIGHT -> color.fill.copy(alpha = 0.36f)
                    else -> color.ink.copy(alpha = 0.9f)
                }
                val strokeW = when (kind) {
                    AnnotationKind.HIGHLIGHT -> widthPx * 5.2f
                    AnnotationKind.UNDERLINE -> (widthPx * 1.1f).coerceAtLeast(3f)
                    else -> widthPx * 1.4f
                }
                drawPath(
                    path = path,
                    color = drawColor,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            annotations.forEach { ann ->
                val kind = AnnotationKind.fromWire(ann.kind)
                if (kind != AnnotationKind.TEXT) {
                    drawStroke(
                        pts = parsePoints(ann.pointsData),
                        kind = kind,
                        color = InkColor.fromWire(ann.color),
                        widthPx = ann.strokeWidth.toFloat() * density
                    )
                }
            }

            if (activeStroke.size >= 2) {
                val kind = when (activeTool) {
                    ReaderTool.HIGHLIGHT -> AnnotationKind.HIGHLIGHT
                    ReaderTool.UNDERLINE -> AnnotationKind.UNDERLINE
                    else -> AnnotationKind.INK
                }
                drawStroke(activeStroke, kind, selectedInk, strokeWidthDp * density)
            }
        }

        // Quiet subtle corner page indicator (.pdf-page-number)
        Text(
            text = "$pageNumber / $totalPages",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontFeatureSettings = "tnum"
            ),
            color = Color(0xFF64748B),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.85f))
                .padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun FloatingToolIcon(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeTint: Color,
    swatchColor: Color? = null,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) activeTint.copy(alpha = 0.14f) else Color.Transparent)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeTint else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            if (swatchColor != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(top = 18.dp)
                        .width(12.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(swatchColor)
                )
            }
        }
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.isFirebaseInitialized
import com.example.auth.signOutUser
import com.example.data.EstudaProRepository
import com.example.data.PdfFileStore
import com.example.data.StudyActivity
import com.example.data.UiState
import com.example.data.configureAppCheck
import com.example.ui.EstudaProViewModel
import com.example.ui.components.EstudaProWordmark
import com.example.ui.components.FocoBrandMark
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FlashcardsScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.MoreSubScreen
import com.example.ui.screens.NotebooksScreen
import com.example.ui.screens.PdfLibraryScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.PreferencesScreen
import com.example.ui.theme.EstudaProTheme
import com.example.ui.theme.EstudaProThemeDefaults
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

/**
 * Exact 3 primary reader tabs matching components/estudapro/reader-app.tsx:
 *   1. Meus PDFs (--blue)
 *   2. Flashcards (--violet)
 *   3. Cadernos (--teal)
 */
enum class ReaderTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    PDFS("Meus PDFs", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_pdfs"),
    FLASHCARDS("Flashcards", Icons.Filled.Layers, Icons.Outlined.Layers, "nav_flashcards"),
    NOTEBOOKS("Cadernos", Icons.Filled.EditNote, Icons.Outlined.EditNote, "nav_notebooks")
}

private enum class OverlayView {
    NONE, SETTINGS, SUBJECTS, TUTOR
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent before any UI or ViewModel
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            EstudaProRoot()
        }
    }
}

@Composable
private fun EstudaProRoot() {
    val context = LocalContext.current
    val firebaseReady = remember(context) { isFirebaseInitialized(context) }

    if (!firebaseReady) {
        EstudaProTheme(darkTheme = false) {
            AuthScreen(
                onAuthSuccess = {},
                firebaseUnavailableMessage = "Este APK foi compilado sem o arquivo google-services.json. No GitHub, adicione o secret GOOGLE_SERVICES_JSON em Settings → Secrets and variables → Actions e gere um novo APK."
            )
        }
        return
    }

    var currentUser by remember {
        mutableStateOf<FirebaseUser?>(
            try {
                Firebase.auth.currentUser
            } catch (_: Exception) {
                null
            }
        )
    }
    DisposableEffect(Unit) {
        val auth = try {
            Firebase.auth
        } catch (_: Exception) {
            null
        }
        val listener = FirebaseAuth.AuthStateListener { a -> currentUser = a.currentUser }
        auth?.addAuthStateListener(listener)
        onDispose { auth?.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        EstudaProTheme(darkTheme = false) {
            AuthScreen(onAuthSuccess = {
                currentUser = try {
                    Firebase.auth.currentUser
                } catch (_: Exception) {
                    null
                }
            })
        }
    } else {
        val user = currentUser!!
        key(user.uid) {
            EstudaProAuthenticatedShell(user = user)
        }
    }
}

private fun <T> UiState<List<T>>.orEmpty(): List<T> =
    if (this is UiState.Success) this.data else emptyList()

@Composable
private fun EstudaProAuthenticatedShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: EstudaProViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                EstudaProViewModel(
                    repository = EstudaProRepository(context.applicationContext),
                    pdfFileStore = PdfFileStore(context.applicationContext)
                )
            }
        }
    )

    val preferences by vm.preferencesState.collectAsStateWithLifecycle()
    val subjectsState by vm.subjectsState.collectAsStateWithLifecycle()
    val foldersState by vm.foldersState.collectAsStateWithLifecycle()
    val pdfsState by vm.pdfsState.collectAsStateWithLifecycle()
    val annotationsState by vm.annotationsState.collectAsStateWithLifecycle()
    val notebooksState by vm.notebooksState.collectAsStateWithLifecycle()
    val notebookNotesState by vm.notebookNotesState.collectAsStateWithLifecycle()
    val flashcardsState by vm.flashcardsState.collectAsStateWithLifecycle()
    val sessionsState by vm.sessionsState.collectAsStateWithLifecycle()
    val questionsState by vm.questionsState.collectAsStateWithLifecycle()
    val targetsState by vm.targetsState.collectAsStateWithLifecycle()

    val notice by vm.notice.collectAsStateWithLifecycle()
    val errorBanner by vm.errorBanner.collectAsStateWithLifecycle()

    val tutorMessages by vm.tutorMessages.collectAsStateWithLifecycle()
    val tutorStreamingText by vm.tutorStreamingText.collectAsStateWithLifecycle()
    val tutorLoading by vm.tutorLoading.collectAsStateWithLifecycle()
    val tutorError by vm.tutorError.collectAsStateWithLifecycle()
    val tutorLevel by vm.tutorLevel.collectAsStateWithLifecycle()
    val tutorSourceContext by vm.tutorSourceContext.collectAsStateWithLifecycle()

    val generatedCards by vm.generatedCards.collectAsStateWithLifecycle()
    val generatingCards by vm.generatingCards.collectAsStateWithLifecycle()
    val aiCardsError by vm.aiCardsError.collectAsStateWithLifecycle()

    val subjects = subjectsState.orEmpty()
    val folders = foldersState.orEmpty()
    val pdfs = pdfsState.orEmpty()
    val annotations = annotationsState.orEmpty()
    val notebooks = notebooksState.orEmpty()
    val notebookNotes = notebookNotesState.orEmpty()
    val flashcards = flashcardsState.orEmpty()
    val sessions = sessionsState.orEmpty()
    val questions = questionsState.orEmpty()
    val targets = targetsState.orEmpty()

    var currentTab by remember { mutableStateOf(ReaderTab.PDFS) }
    var overlay by remember { mutableStateOf(OverlayView.NONE) }
    var openPdfId by remember { mutableStateOf<String?>(null) }
    var reduceTransparency by remember { mutableStateOf(false) }
    var lastToastIsError by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(notice, errorBanner) {
        val msg = errorBanner ?: notice
        if (msg != null) {
            lastToastIsError = errorBanner != null
            snackbarHostState.showSnackbar(msg)
            vm.clearMessages()
        }
    }

    EstudaProTheme(darkTheme = preferences.darkMode) {
        val fn = EstudaProThemeDefaults.colors

        val activePdf = remember(openPdfId, pdfs) { pdfs.firstOrNull { it.id == openPdfId } }
        if (activePdf != null) {
            PdfReaderScreen(
                pdf = activePdf,
                annotations = annotations,
                pdfFileStore = vm.pdfFileStore,
                controlsHiddenInitially = preferences.controlsHidden,
                reduceTransparency = reduceTransparency,
                onBack = { openPdfId = null },
                onProgressChanged = { page, total -> vm.updatePdfProgress(activePdf.id, page, total) },
                onAddAnnotation = { page, kind, color, strokeW, text, comment, pointsData ->
                    vm.addAnnotation(activePdf.id, page, kind, color, strokeW, text, comment, pointsData)
                },
                onDeleteAnnotation = { annId -> vm.deleteAnnotation(annId) },
                onSaveReadingSession = { durationMs, notes ->
                    val mins = (durationMs / 60_000L).toInt().coerceAtLeast(1)
                    vm.addManualSession(activePdf.subjectId, StudyActivity.THEORY, mins, notes, source = "pdf:${activePdf.id}")
                },
                onCreateFlashcardFromText = { text, page ->
                    vm.addFlashcard(
                        front = "Explique o trecho da pág. $page de ${activePdf.title}",
                        back = text,
                        subjectId = activePdf.subjectId,
                        pdfId = activePdf.id,
                        sourceTitle = activePdf.title,
                        sourcePage = page,
                        sourceKind = "highlight"
                    )
                },
                onOpenTutorWithText = { text ->
                    vm.setTutorSourceContext(text)
                    openPdfId = null
                    overlay = OverlayView.TUTOR
                }
            )
            return@EstudaProTheme
        }

        fun tabAccent(tab: ReaderTab): Color = when (tab) {
            ReaderTab.PDFS -> fn.content
            ReaderTab.FLASHCARDS -> fn.practice
            ReaderTab.NOTEBOOKS -> fn.study
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 700.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = if (lastToastIsError) fn.alertBg else fn.noticeBg,
                            contentColor = if (lastToastIsError) fn.alertInk else fn.noticeInk,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                },
                topBar = {
                    // Clean white reader-topbar matching reader-app.css + paper.css
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.statusBarsPadding()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // BrandMark + Wordmark
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            overlay = OverlayView.NONE
                                            currentTab = ReaderTab.PDFS
                                        }
                                        .padding(vertical = 4.dp, horizontal = 2.dp)
                                ) {
                                    FocoBrandMark(size = 28.dp)
                                    EstudaProWordmark(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 19.sp
                                    )
                                }

                                if (isWide) {
                                    Spacer(Modifier.weight(1f))
                                    // Centered horizontal route tabs (matches reader-topbar nav)
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ReaderTab.entries.forEach { tab ->
                                            val selected = overlay == OverlayView.NONE && currentTab == tab
                                            val accent = tabAccent(tab)
                                            Surface(
                                                onClick = {
                                                    overlay = OverlayView.NONE
                                                    currentTab = tab
                                                },
                                                shape = RoundedCornerShape(13.dp),
                                                color = if (selected) accent.copy(alpha = 0.12f) else Color.Transparent,
                                                modifier = Modifier
                                                    .height(44.dp)
                                                    .testTag(tab.testTag)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = null,
                                                        tint = accent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = tab.label,
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                        ),
                                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }

                                // Avatar initial on wide screens
                                if (isWide) {
                                    val initial = (user.displayName ?: user.email ?: "E").take(1).uppercase()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = initial,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = (user.displayName ?: user.email ?: "").substringBefore(" "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Settings icon button (exact ep-settings-link in reader-topbar)
                                val settingsActive = overlay == OverlayView.SETTINGS || overlay == OverlayView.SUBJECTS
                                IconButton(
                                    onClick = {
                                        overlay = if (overlay == OverlayView.SETTINGS) OverlayView.NONE else OverlayView.SETTINGS
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (settingsActive) fn.settings.copy(alpha = 0.12f) else Color.Transparent)
                                        .testTag("topbar_settings_button")
                                ) {
                                    Icon(
                                        imageVector = if (settingsActive) Icons.Filled.Settings else Icons.Outlined.Settings,
                                        contentDescription = "Configurações",
                                        tint = if (settingsActive) fn.settings else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                // Sign out icon button (exact LogOut in reader-topbar)
                                IconButton(
                                    onClick = {
                                        signOutUser(credentialManager = credentialManager, scope = scope)
                                    },
                                    modifier = Modifier.testTag("topbar_logout_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                                        contentDescription = "Sair da conta",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                },
                bottomBar = {
                    if (!isWide) {
                        Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                ReaderTab.entries.forEach { tab ->
                                    val selected = overlay == OverlayView.NONE && currentTab == tab
                                    val accent = tabAccent(tab)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            overlay = OverlayView.NONE
                                            currentTab = tab
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                                tint = accent
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = accent,
                                            selectedTextColor = accent,
                                            unselectedIconColor = accent.copy(alpha = 0.72f),
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = accent.copy(alpha = 0.12f)
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (overlay) {
                        OverlayView.SETTINGS -> PreferencesScreen(
                            userEmail = user.email.orEmpty(),
                            userDisplayName = user.displayName.orEmpty(),
                            preferences = preferences,
                            reduceTransparency = reduceTransparency,
                            tutorLevel = tutorLevel,
                            onSavePreferences = vm::savePreferences,
                            onSetReduceTransparency = { reduceTransparency = it },
                            onSetTutorLevel = vm::setTutorLevel,
                            onOpenSubjects = { overlay = OverlayView.SUBJECTS },
                            onOpenTutor = { overlay = OverlayView.TUTOR },
                            onSignOut = {
                                signOutUser(credentialManager = credentialManager, scope = scope)
                            },
                            onBack = { overlay = OverlayView.NONE }
                        )

                        OverlayView.SUBJECTS -> MoreHubScreen(
                            activeSubScreen = MoreSubScreen.SUBJECTS,
                            onSelectSubScreen = { sub ->
                                if (sub == MoreSubScreen.HUB) overlay = OverlayView.SETTINGS
                            },
                            userEmail = user.email.orEmpty(),
                            userDisplayName = user.displayName.orEmpty(),
                            subjects = subjects,
                            targets = targets,
                            sessions = sessions,
                            questions = questions,
                            preferences = preferences,
                            tutorMessages = tutorMessages,
                            tutorStreamingText = tutorStreamingText,
                            tutorLoading = tutorLoading,
                            tutorError = tutorError,
                            tutorLevel = tutorLevel,
                            tutorSourceContext = tutorSourceContext,
                            onSetTutorLevel = vm::setTutorLevel,
                            onSetTutorContext = vm::setTutorSourceContext,
                            onSendTutorMessage = vm::sendTutorMessage,
                            onClearTutorChat = vm::clearTutorChat,
                            onAddSubject = vm::addSubject,
                            onDeleteSubject = vm::deleteSubject,
                            onAddTarget = vm::addTarget,
                            onUpdateTargetProgress = vm::updateTargetProgress,
                            onDeleteTarget = vm::deleteTarget,
                            onSavePreferences = vm::savePreferences,
                            onSignOut = {
                                signOutUser(credentialManager = credentialManager, scope = scope)
                            }
                        )

                        OverlayView.TUTOR -> MoreHubScreen(
                            activeSubScreen = MoreSubScreen.TUTOR,
                            onSelectSubScreen = { sub ->
                                if (sub == MoreSubScreen.HUB) overlay = OverlayView.NONE
                            },
                            userEmail = user.email.orEmpty(),
                            userDisplayName = user.displayName.orEmpty(),
                            subjects = subjects,
                            targets = targets,
                            sessions = sessions,
                            questions = questions,
                            preferences = preferences,
                            tutorMessages = tutorMessages,
                            tutorStreamingText = tutorStreamingText,
                            tutorLoading = tutorLoading,
                            tutorError = tutorError,
                            tutorLevel = tutorLevel,
                            tutorSourceContext = tutorSourceContext,
                            onSetTutorLevel = vm::setTutorLevel,
                            onSetTutorContext = vm::setTutorSourceContext,
                            onSendTutorMessage = vm::sendTutorMessage,
                            onClearTutorChat = vm::clearTutorChat,
                            onAddSubject = vm::addSubject,
                            onDeleteSubject = vm::deleteSubject,
                            onAddTarget = vm::addTarget,
                            onUpdateTargetProgress = vm::updateTargetProgress,
                            onDeleteTarget = vm::deleteTarget,
                            onSavePreferences = vm::savePreferences,
                            onSignOut = {
                                signOutUser(credentialManager = credentialManager, scope = scope)
                            }
                        )

                        OverlayView.NONE -> when (currentTab) {
                            ReaderTab.PDFS -> PdfLibraryScreen(
                                pdfs = pdfs,
                                folders = folders,
                                subjects = subjects,
                                pdfFileStore = vm.pdfFileStore,
                                onImportPdf = vm::importPdf,
                                onOpenPdf = { pdf -> openPdfId = pdf.id },
                                onToggleFavorite = vm::togglePdfFavorite,
                                onUpdatePdfMeta = vm::updatePdfMeta,
                                onDeletePdf = vm::deletePdf,
                                onAddFolder = vm::addFolder,
                                onDeleteFolder = vm::deleteFolder
                            )

                            ReaderTab.FLASHCARDS -> FlashcardsScreen(
                                flashcards = flashcards,
                                subjects = subjects,
                                preferences = preferences,
                                generatedCards = generatedCards,
                                generatingCards = generatingCards,
                                aiCardsError = aiCardsError,
                                onAddCard = { f, b, sId -> vm.addFlashcard(f, b, sId) },
                                onUpdateCard = vm::updateFlashcard,
                                onReviewCard = vm::reviewFlashcard,
                                onDeleteCard = vm::deleteFlashcard,
                                onSetRetention = { r -> vm.savePreferences(preferences.copy(retention = r)) },
                                onGenerateAiCards = vm::generateFlashcards,
                                onSaveGeneratedCards = vm::saveGeneratedCards,
                                onClearGeneratedCards = vm::clearGeneratedCards
                            )

                            ReaderTab.NOTEBOOKS -> NotebooksScreen(
                                notebooks = notebooks,
                                notes = notebookNotes,
                                subjects = subjects,
                                onAddNotebook = vm::addNotebook,
                                onDeleteNotebook = vm::deleteNotebook,
                                onAddNote = { nbId, quote, comment, section, color, page ->
                                    vm.addNotebookNote(nbId, quote, comment, section, color, null, page)
                                },
                                onGradeNote = vm::gradeNotebookNote,
                                onDeleteNote = vm::deleteNotebookNote,
                                onCreateFlashcardFromNote = { note ->
                                    vm.addFlashcard(
                                        front = note.section?.takeIf { it.isNotBlank() }?.let { "Sobre $it:" }
                                            ?: "O que afirma este destaque do caderno?",
                                        back = listOf(note.quote, note.comment).filter { it.isNotBlank() }.joinToString("\n\n"),
                                        sourceTitle = "Caderno",
                                        sourcePage = note.page.toInt(),
                                        sourceKind = "highlight"
                                    )
                                },
                                onOpenTutorWithText = { text ->
                                    vm.setTutorSourceContext(text)
                                    overlay = OverlayView.TUTOR
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

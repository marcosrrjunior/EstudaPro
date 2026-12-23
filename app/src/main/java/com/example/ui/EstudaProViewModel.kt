package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiTutorService
import com.example.data.AnnotationKind
import com.example.data.EstudaProRepository
import com.example.data.FlashcardModel
import com.example.data.FolderTone
import com.example.data.FsrsEngine
import com.example.data.FsrsGrade
import com.example.data.GeneratedFlashcard
import com.example.data.InkColor
import com.example.data.NotebookModel
import com.example.data.NotebookNoteModel
import com.example.data.PdfAnnotationModel
import com.example.data.PdfDocumentModel
import com.example.data.PdfFileStore
import com.example.data.PdfFolderModel
import com.example.data.QuestionPracticeModel
import com.example.data.SocraticLevel
import com.example.data.StudyActivity
import com.example.data.StudySessionModel
import com.example.data.StudyTargetModel
import com.example.data.SubjectModel
import com.example.data.TargetUnit
import com.example.data.UiState
import com.example.data.UserPreferencesModel
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TutorChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String
)

data class TimerState(
    val running: Boolean = false,
    val elapsedMs: Long = 0L,
    val subjectId: String? = null,
    val activity: StudyActivity = StudyActivity.THEORY,
    val pomodoroMode: Boolean = false
)

class EstudaProViewModel(
    private val repository: EstudaProRepository,
    val pdfFileStore: PdfFileStore,
    private val aiService: AiTutorService = AiTutorService()
) : ViewModel() {

    private fun <T> Flow<T>.asUiState(defaultError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.localizedMessage ?: defaultError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val subjectsState: StateFlow<UiState<List<SubjectModel>>> =
        repository.observeSubjects().asUiState("Erro ao carregar disciplinas.")

    val foldersState: StateFlow<UiState<List<PdfFolderModel>>> =
        repository.observeFolders().asUiState("Erro ao carregar pastas.")

    val pdfsState: StateFlow<UiState<List<PdfDocumentModel>>> =
        repository.observePdfs().asUiState("Erro ao carregar PDFs.")

    val annotationsState: StateFlow<UiState<List<PdfAnnotationModel>>> =
        repository.observeAnnotations().asUiState("Erro ao carregar marcações.")

    val notebooksState: StateFlow<UiState<List<NotebookModel>>> =
        repository.observeNotebooks().asUiState("Erro ao carregar cadernos.")

    val notebookNotesState: StateFlow<UiState<List<NotebookNoteModel>>> =
        repository.observeNotebookNotes().asUiState("Erro ao carregar notas.")

    val flashcardsState: StateFlow<UiState<List<FlashcardModel>>> =
        repository.observeFlashcards().asUiState("Erro ao carregar flashcards.")

    val sessionsState: StateFlow<UiState<List<StudySessionModel>>> =
        repository.observeSessions().asUiState("Erro ao carregar sessões.")

    val questionsState: StateFlow<UiState<List<QuestionPracticeModel>>> =
        repository.observeQuestions().asUiState("Erro ao carregar questões.")

    val targetsState: StateFlow<UiState<List<StudyTargetModel>>> =
        repository.observeTargets().asUiState("Erro ao carregar metas.")

    val preferencesState: StateFlow<UserPreferencesModel> =
        repository.observePreferences()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w("EstudaProVM", "Failed to observe preferences: ${error.message}")
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UserPreferencesModel()
            )

    // Feedback banners
    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    fun clearMessages() {
        _notice.value = null
        _errorBanner.value = null
    }

    private fun handleResult(result: Result<*>, successMessage: String? = null) {
        result.fold(
            onSuccess = { if (successMessage != null) _notice.value = successMessage },
            onFailure = { e -> _errorBanner.value = e.localizedMessage ?: "Não foi possível salvar." }
        )
    }

    // --- STUDY TIMER ---
    private val _timer = MutableStateFlow(TimerState())
    val timer: StateFlow<TimerState> = _timer.asStateFlow()
    private var timerJob: Job? = null

    fun setTimerConfig(subjectId: String?, activity: StudyActivity, pomodoroMode: Boolean) {
        _timer.value = _timer.value.copy(
            subjectId = subjectId,
            activity = activity,
            pomodoroMode = pomodoroMode
        )
    }

    fun toggleTimer() {
        val current = _timer.value
        if (current.running) {
            timerJob?.cancel()
            _timer.value = current.copy(running = false)
        } else {
            _timer.value = current.copy(running = true)
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                var lastTick = System.currentTimeMillis()
                while (_timer.value.running) {
                    delay(500L)
                    val now = System.currentTimeMillis()
                    val delta = (now - lastTick).coerceAtLeast(0L)
                    lastTick = now
                    _timer.value = _timer.value.copy(elapsedMs = _timer.value.elapsedMs + delta)
                }
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        _timer.value = _timer.value.copy(running = false, elapsedMs = 0L)
    }

    fun saveTimerSession(notes: String) {
        val snap = _timer.value
        if (snap.elapsedMs < 1000L) {
            _errorBanner.value = "Inicie o cronômetro por pelo menos 1 segundo para registrar."
            return
        }
        timerJob?.cancel()
        viewModelScope.launch {
            val res = repository.addSession(
                subjectId = snap.subjectId,
                activity = snap.activity,
                durationMs = snap.elapsedMs,
                notes = notes,
                source = if (snap.pomodoroMode) "pomodoro" else "timer"
            )
            handleResult(res, "Sessão de estudo salva!")
            if (res.isSuccess) {
                _timer.value = snap.copy(running = false, elapsedMs = 0L)
            }
        }
    }

    // --- MANUAL SESSION & QUESTIONS ---
    fun addManualSession(subjectId: String?, activity: StudyActivity, minutes: Int, notes: String, source: String = "manual") {
        viewModelScope.launch {
            val res = repository.addSession(
                subjectId = subjectId,
                activity = activity,
                durationMs = (minutes.coerceAtLeast(1) * 60_000L),
                notes = notes,
                source = source
            )
            handleResult(res, "Sessão registrada com sucesso!")
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteSession(sessionId), "Sessão removida.")
        }
    }

    fun addQuestionPractice(
        subjectId: String?,
        board: String,
        total: Int,
        correct: Int,
        wrong: Int,
        blank: Int,
        minutes: Int,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.addQuestionPractice(
                subjectId = subjectId,
                board = board,
                total = total,
                correct = correct,
                wrong = wrong,
                blank = blank,
                seconds = minutes.coerceAtLeast(0) * 60,
                notes = notes
            )
            handleResult(res, "Bateria de questões salva!")
        }
    }

    // --- SUBJECTS ---
    fun addSubject(name: String, color: String, difficulty: Long = 3L, knowledge: Long = 50L) {
        viewModelScope.launch {
            handleResult(repository.addSubject(name, color, difficulty, knowledge), "Disciplina criada!")
        }
    }

    fun updateSubject(subjectId: String, name: String, color: String, difficulty: Long, knowledge: Long) {
        viewModelScope.launch {
            handleResult(repository.updateSubject(subjectId, name, color, difficulty, knowledge), "Disciplina atualizada!")
        }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteSubject(subjectId), "Disciplina removida.")
        }
    }

    // --- FOLDERS & PDFs ---
    fun addFolder(name: String, tone: FolderTone) {
        viewModelScope.launch {
            handleResult(repository.addFolder(name, tone), "Pasta criada!")
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteFolder(folderId), "Pasta removida.")
        }
    }

    fun importPdf(uri: Uri, subjectId: String?, folderId: String?) {
        viewModelScope.launch {
            val importResult = pdfFileStore.importFromUri(uri)
            importResult.fold(
                onSuccess = { imported ->
                    val saveRes = repository.addPdf(
                        title = imported.title,
                        originalName = imported.originalName,
                        localFileName = imported.localFileName,
                        bytes = imported.bytes,
                        totalPages = imported.totalPages,
                        subjectId = subjectId,
                        folderId = folderId
                    )
                    if (saveRes.isFailure) {
                        pdfFileStore.deleteFile(imported.localFileName)
                    }
                    handleResult(saveRes, "PDF \"${imported.title}\" adicionado!")
                },
                onFailure = { e ->
                    _errorBanner.value = e.localizedMessage ?: "Não foi possível importar o PDF."
                }
            )
        }
    }

    fun updatePdfProgress(pdfId: String, currentPage: Int, totalPages: Int) {
        viewModelScope.launch {
            repository.updatePdfProgress(pdfId, currentPage, totalPages)
        }
    }

    fun togglePdfFavorite(pdf: PdfDocumentModel) {
        viewModelScope.launch {
            handleResult(repository.togglePdfFavorite(pdf.id, !pdf.favorite))
        }
    }

    fun updatePdfMeta(pdfId: String, title: String, subjectId: String?, folderId: String?) {
        viewModelScope.launch {
            handleResult(repository.updatePdfMeta(pdfId, title, subjectId, folderId), "PDF atualizado!")
        }
    }

    fun deletePdf(pdf: PdfDocumentModel) {
        viewModelScope.launch {
            pdfFileStore.deleteFile(pdf.localFileName)
            handleResult(repository.deletePdf(pdf.id), "PDF removido.")
        }
    }

    fun addAnnotation(
        pdfId: String,
        page: Int,
        kind: AnnotationKind,
        color: InkColor,
        strokeWidth: Double,
        text: String? = null,
        comment: String? = null,
        pointsData: String? = null
    ) {
        viewModelScope.launch {
            handleResult(
                repository.addAnnotation(pdfId, page, kind, color, strokeWidth, text, comment, pointsData)
            )
        }
    }

    fun deleteAnnotation(annotationId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteAnnotation(annotationId), "Marcação removida.")
        }
    }

    // --- NOTEBOOKS ---
    fun addNotebook(title: String, description: String, subjectId: String?, tone: FolderTone) {
        viewModelScope.launch {
            handleResult(repository.addNotebook(title, description, subjectId, tone), "Caderno criado!")
        }
    }

    fun deleteNotebook(notebookId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteNotebook(notebookId), "Caderno excluído.")
        }
    }

    fun addNotebookNote(
        notebookId: String,
        quote: String,
        comment: String,
        section: String?,
        color: InkColor,
        pdfId: String? = null,
        page: Int = 0
    ) {
        viewModelScope.launch {
            handleResult(
                repository.addNotebookNote(notebookId, quote, comment, section, color, pdfId, page),
                "Nota adicionada ao caderno!"
            )
        }
    }

    fun gradeNotebookNote(note: NotebookNoteModel, grade: FsrsGrade) {
        viewModelScope.launch {
            handleResult(repository.gradeNotebookNote(note, grade), "Avaliação \"${grade.label}\" salva.")
        }
    }

    fun deleteNotebookNote(noteId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteNotebookNote(noteId), "Nota removida.")
        }
    }

    // --- FLASHCARDS ---
    fun addFlashcard(
        front: String,
        back: String,
        subjectId: String? = null,
        pdfId: String? = null,
        sourceTitle: String = "",
        sourcePage: Int = 0,
        sourceKind: String = "manual"
    ) {
        viewModelScope.launch {
            handleResult(
                repository.addFlashcard(front, back, subjectId, pdfId, sourceTitle, sourcePage, sourceKind),
                "Flashcard salvo!"
            )
        }
    }

    fun updateFlashcard(cardId: String, front: String, back: String, subjectId: String?) {
        viewModelScope.launch {
            handleResult(repository.updateFlashcardContent(cardId, front, back, subjectId), "Flashcard atualizado!")
        }
    }

    fun reviewFlashcard(card: FlashcardModel, grade: FsrsGrade, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.reviewFlashcard(card, grade)
            if (res.isFailure) {
                handleResult(res)
            } else {
                onDone()
            }
        }
    }

    fun deleteFlashcard(cardId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteFlashcard(cardId), "Flashcard excluído.")
        }
    }

    // --- TARGETS ---
    fun addTarget(subjectId: String?, title: String, unit: TargetUnit, target: Double, dueDate: String, notes: String) {
        viewModelScope.launch {
            handleResult(repository.addTarget(subjectId, title, unit, target, dueDate, notes), "Meta criada!")
        }
    }

    fun updateTargetProgress(targetModel: StudyTargetModel, newProgress: Double) {
        viewModelScope.launch {
            handleResult(repository.updateTargetProgress(targetModel, newProgress), "Progresso atualizado!")
        }
    }

    fun deleteTarget(targetId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteTarget(targetId), "Meta excluída.")
        }
    }

    // --- PREFERENCES ---
    fun savePreferences(prefs: UserPreferencesModel) {
        viewModelScope.launch {
            handleResult(repository.savePreferences(prefs), "Preferências salvas.")
        }
    }

    fun toggleDarkMode() {
        val current = preferencesState.value
        savePreferences(current.copy(darkMode = !current.darkMode))
    }

    // --- AI SOCRATIC TUTOR ---
    private val aiHistory = mutableListOf<Content>()
    private val _tutorMessages = MutableStateFlow<List<TutorChatMessage>>(emptyList())
    val tutorMessages: StateFlow<List<TutorChatMessage>> = _tutorMessages.asStateFlow()

    private val _tutorStreamingText = MutableStateFlow("")
    val tutorStreamingText: StateFlow<String> = _tutorStreamingText.asStateFlow()

    private val _tutorLoading = MutableStateFlow(false)
    val tutorLoading: StateFlow<Boolean> = _tutorLoading.asStateFlow()

    private val _tutorError = MutableStateFlow<String?>(null)
    val tutorError: StateFlow<String?> = _tutorError.asStateFlow()

    private val _tutorLevel = MutableStateFlow(SocraticLevel.ACTIVE)
    val tutorLevel: StateFlow<SocraticLevel> = _tutorLevel.asStateFlow()

    private val _tutorSourceContext = MutableStateFlow("")
    val tutorSourceContext: StateFlow<String> = _tutorSourceContext.asStateFlow()

    fun setTutorLevel(level: SocraticLevel) {
        _tutorLevel.value = level
    }

    fun setTutorSourceContext(contextText: String) {
        _tutorSourceContext.value = contextText
    }

    fun clearTutorChat() {
        aiHistory.clear()
        _tutorMessages.value = emptyList()
        _tutorStreamingText.value = ""
        _tutorError.value = null
    }

    fun sendTutorMessage(message: String) {
        val clean = message.trim()
        if (clean.isEmpty() || _tutorLoading.value) return
        val userEntry = TutorChatMessage(id = "u_${System.currentTimeMillis()}", fromUser = true, text = clean)
        _tutorMessages.value = _tutorMessages.value + userEntry
        _tutorLoading.value = true
        _tutorStreamingText.value = ""
        _tutorError.value = null

        viewModelScope.launch {
            try {
                val reply = aiService.sendTutorMessageStream(
                    history = aiHistory.toList(),
                    userMessage = clean,
                    sourceContext = _tutorSourceContext.value,
                    level = _tutorLevel.value,
                    onPartialText = { partial -> _tutorStreamingText.value = partial }
                )
                if (reply.isNotBlank()) {
                    aiHistory.add(content("user") { text(clean) })
                    aiHistory.add(content("model") { text(reply) })
                    _tutorMessages.value = _tutorMessages.value + TutorChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        fromUser = false,
                        text = reply
                    )
                } else {
                    _tutorError.value = "O tutor não retornou texto. Tente reformular a pergunta."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("EstudaProAI", "Tutor timed out", e)
                _tutorError.value = "Tempo limite esgotado. Tente novamente."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("EstudaProAI", "Tutor error", e)
                _tutorError.value = e.localizedMessage ?: "Falha ao consultar o tutor IA."
            } finally {
                _tutorStreamingText.value = ""
                _tutorLoading.value = false
            }
        }
    }

    // --- AI FLASHCARD GENERATION ---
    private val _generatedCards = MutableStateFlow<List<GeneratedFlashcard>>(emptyList())
    val generatedCards: StateFlow<List<GeneratedFlashcard>> = _generatedCards.asStateFlow()

    private val _generatingCards = MutableStateFlow(false)
    val generatingCards: StateFlow<Boolean> = _generatingCards.asStateFlow()

    private val _aiCardsError = MutableStateFlow<String?>(null)
    val aiCardsError: StateFlow<String?> = _aiCardsError.asStateFlow()

    fun generateFlashcards(sourceText: String, count: Int = 5) {
        if (sourceText.trim().length < 20) {
            _aiCardsError.value = "Cole pelo menos um parágrafo curto para gerar cartões."
            return
        }
        _generatingCards.value = true
        _aiCardsError.value = null
        _generatedCards.value = emptyList()
        viewModelScope.launch {
            try {
                val cards = aiService.generateFlashcardsFromText(sourceText, count)
                if (cards.isEmpty()) {
                    _aiCardsError.value = "Nenhum cartão gerado para este trecho."
                } else {
                    _generatedCards.value = cards
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("EstudaProAI", "Flashcard gen timed out", e)
                _aiCardsError.value = "Tempo limite esgotado ao gerar cartões."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("EstudaProAI", "Flashcard gen failed", e)
                _aiCardsError.value = e.localizedMessage ?: "Erro ao gerar cartões com IA."
            } finally {
                _generatingCards.value = false
            }
        }
    }

    fun clearGeneratedCards() {
        _generatedCards.value = emptyList()
        _aiCardsError.value = null
    }

    fun saveGeneratedCards(cards: List<GeneratedFlashcard>, subjectId: String?) {
        viewModelScope.launch {
            var saved = 0
            cards.forEach { card ->
                val res = repository.addFlashcard(
                    front = card.front,
                    back = card.back,
                    subjectId = subjectId,
                    sourceTitle = "Gerado por IA",
                    sourceKind = "ai"
                )
                if (res.isSuccess) saved++
            }
            _generatedCards.value = emptyList()
            _notice.value = "$saved flashcard(s) salvos na sua coleção!"
        }
    }

    fun dueFlashcardsCount(cards: List<FlashcardModel>): Int {
        val retention = preferencesState.value.retention.toInt()
        val now = System.currentTimeMillis()
        return cards.count { FsrsEngine.isDue(it.toMemory(), retention, now) }
    }
}

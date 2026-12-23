package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Repositório único do EstudaPro sobre Firestore Enterprise (banco nomeado R.string.firestore_database_id).
 * Todas as coleções ficam isoladas sob /users/{uid}/...
 */
class EstudaProRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Você precisa entrar com sua conta Google.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T : Any> observeCollection(
        collectionName: String
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSubjects(): Flow<List<SubjectModel>> = observeCollection("subjects")
    fun observeFolders(): Flow<List<PdfFolderModel>> = observeCollection("folders")
    fun observePdfs(): Flow<List<PdfDocumentModel>> = observeCollection("pdfs")
    fun observeAnnotations(): Flow<List<PdfAnnotationModel>> = observeCollection("annotations")
    fun observeNotebooks(): Flow<List<NotebookModel>> = observeCollection("notebooks")
    fun observeNotebookNotes(): Flow<List<NotebookNoteModel>> = observeCollection("notebookNotes")
    fun observeFlashcards(): Flow<List<FlashcardModel>> = observeCollection("flashcards")
    fun observeSessions(): Flow<List<StudySessionModel>> = observeCollection("sessions")
    fun observeQuestions(): Flow<List<QuestionPracticeModel>> = observeCollection("questions")
    fun observeTargets(): Flow<List<StudyTargetModel>> = observeCollection("targets")

    fun observePreferences(): Flow<UserPreferencesModel> = flow {
        val uid = requireUserId()
        val path = "users/$uid/preferences/default"
        emitAll(
            userDoc(uid).collection("preferences").document("default")
                .snapshots()
                .map { doc ->
                    doc.toObject(UserPreferencesModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: UserPreferencesModel()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    private suspend fun safeWrite(
        op: OperationType,
        path: String,
        block: suspend () -> Unit
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    private fun newDocId(): String = UUID.randomUUID().toString().replace("-", "").take(20)

    // --- SUBJECTS ---
    suspend fun addSubject(name: String, color: String, difficulty: Long = 3L, knowledge: Long = 50L): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = newDocId()
        val path = "users/$uid/subjects/$docId"
        return try {
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Informe o nome da disciplina." }
            val cleanColor = if (color.matches(Regex("^#[0-9a-fA-F]{6}$"))) color else "#2D65E8"
            val payload = mapOf(
                "name" to cleanName,
                "color" to cleanColor,
                "difficulty" to difficulty.coerceIn(1L, 5L),
                "knowledge" to knowledge.coerceIn(0L, 100L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).collection("subjects").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSubject(subjectId: String, name: String, color: String, difficulty: Long, knowledge: Long): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/subjects/$subjectId"
        return safeWrite(OperationType.UPDATE, path) {
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Informe o nome da disciplina." }
            val cleanColor = if (color.matches(Regex("^#[0-9a-fA-F]{6}$"))) color else "#2D65E8"
            userDoc(uid).collection("subjects").document(subjectId).update(
                mapOf(
                    "name" to cleanName,
                    "color" to cleanColor,
                    "difficulty" to difficulty.coerceIn(1L, 5L),
                    "knowledge" to knowledge.coerceIn(0L, 100L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/subjects/$subjectId"
        return safeWrite(OperationType.DELETE, path) {
            userDoc(uid).collection("subjects").document(subjectId).delete().await()
        }
    }

    // --- PDF FOLDERS ---
    suspend fun addFolder(name: String, tone: FolderTone): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = newDocId()
        val path = "users/$uid/folders/$docId"
        return safeWrite(OperationType.CREATE, path) {
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Informe o nome da pasta." }
            userDoc(uid).collection("folders").document(docId).set(
                mapOf(
                    "name" to cleanName,
                    "tone" to tone.wire,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun deleteFolder(folderId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/folders/$folderId"
        return safeWrite(OperationType.DELETE, path) {
            userDoc(uid).collection("folders").document(folderId).delete().await()
        }
    }

    // --- PDF DOCUMENTS ---
    suspend fun addPdf(
        title: String,
        originalName: String,
        localFileName: String,
        bytes: Long,
        totalPages: Int,
        subjectId: String?,
        folderId: String?
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = newDocId()
        val path = "users/$uid/pdfs/$docId"
        return try {
            val payload = mapOf(
                "title" to title.trim().ifBlank { "Documento PDF" }.take(160),
                "originalName" to originalName.take(200),
                "localFileName" to localFileName.take(200),
                "bytes" to bytes.coerceIn(0L, 104_857_600L),
                "subjectId" to subjectId?.takeIf { it.isNotBlank() },
                "folderId" to folderId?.takeIf { it.isNotBlank() },
                "currentPage" to 1L,
                "totalPages" to totalPages.coerceIn(1, 100_000).toLong(),
                "favorite" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("pdfs").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePdfProgress(pdfId: String, currentPage: Int, totalPages: Int): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/pdfs/$pdfId"
        return safeWrite(OperationType.UPDATE, path) {
            val safeTotal = totalPages.coerceIn(1, 100_000)
            val safeCurrent = currentPage.coerceIn(1, safeTotal)
            userDoc(uid).collection("pdfs").document(pdfId).update(
                mapOf(
                    "currentPage" to safeCurrent.toLong(),
                    "totalPages" to safeTotal.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun togglePdfFavorite(pdfId: String, favorite: Boolean): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/pdfs/$pdfId"
        return safeWrite(OperationType.UPDATE, path) {
            userDoc(uid).collection("pdfs").document(pdfId).update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updatePdfMeta(pdfId: String, title: String, subjectId: String?, folderId: String?): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/pdfs/$pdfId"
        return safeWrite(OperationType.UPDATE, path) {
            val cleanTitle = title.trim().take(160)
            require(cleanTitle.isNotEmpty()) { "Informe o título do PDF." }
            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!subjectId.isNullOrBlank()) updates["subjectId"] = subjectId
            if (!folderId.isNullOrBlank()) updates["folderId"] = folderId
            userDoc(uid).collection("pdfs").document(pdfId).update(updates).await()
        }
    }

    suspend fun deletePdf(pdfId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/pdfs/$pdfId"
        return safeWrite(OperationType.DELETE, path) {
            userDoc(uid).collection("pdfs").document(pdfId).delete().await()
        }
    }

    // --- ANNOTATIONS ---
    suspend fun addAnnotation(
        pdfId: String,
        page: Int,
        kind: AnnotationKind,
        color: InkColor,
        strokeWidth: Double,
        text: String? = null,
        comment: String? = null,
        pointsData: String? = null
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = newDocId()
        val path = "users/$uid/annotations/$docId"
        return try {
            val payload = mapOf(
                "pdfId" to pdfId,
                "page" to page.coerceIn(1, 100_000).toLong(),
                "kind" to kind.wire,
                "color" to color.wire,
                "strokeWidth" to strokeWidth.coerceIn(0.5, 40.0),
                "text" to text?.take(2000),
                "comment" to comment?.take(2000),
                "pointsData" to pointsData?.take(20_000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("annotations").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnotation(annotationId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/annotations/$annotationId"
        return safeWrite(OperationType.DELETE, path) {
            userDoc(uid).collection("annotations").document(annotationId).delete().await()
        }
    }

    // --- NOTEBOOKS & NOTES ---
    suspend fun addNotebook(title: String, description: String, subjectId: String?, tone: FolderTone): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = newDocId()
        val path = "users/$uid/notebooks/$docId"
        return try {
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Informe o título do caderno." }
            val payload = mapOf(
                "title" to cleanTitle,
                "description" to description.trim().take(600),
                "subjectId" to subjectId?.takeIf { it.isNotBlank() },
                "tone" to tone.wire,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("notebooks").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotebook(notebookId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/notebooks/$notebookId"
        return safeWrite(OperationType.DELETE, path) {
            userDoc(uid).collection("notebooks").document(notebookId).delete().await()
        }
    }

    suspend fun addNotebookNote(
        notebookId: String,
        quote: String,
        comment: String,
        section: String?,
        color: InkColor,
        pdfId: String? = null,
        page: Int = 0
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = newDocId()
        val path = "users/$uid/notebookNotes/$docId"
        return safeWrite(OperationType.CREATE, path) {
            val payload = mapOf(
                "notebookId" to notebookId,
                "pdfId" to pdfId?.takeIf { it.isNotBlank() },
                "page" to page.coerceIn(0, 100_000).toLong(),
                "section" to section?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                "quote" to quote.trim().take(4000),
                "comment" to comment.trim().take(4000),
                "color" to color.wire,
                "reviewCount" to 0L,
                "lapses" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("notebookNotes").document(docId).set(payload).await()
        }
    }

    suspend fun gradeNotebookNote(note: NotebookNoteModel, grade: FsrsGrade): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/notebookNotes/${note.id}"
        return safeWrite(OperationType.UPDATE, path) {
            val now = System.currentTimeMillis()
            val prevMemory = if (note.stability != null && note.difficulty != null && note.lastReviewedAtMs != null && note.lastGrade != null) {
                FsrsGrade.fromWire(note.lastGrade)?.let {
                    FsrsMemory(note.stability, note.difficulty, note.lastReviewedAtMs, it, note.reviewCount.toInt(), note.lapses.toInt())
                }
            } else null
            val next = FsrsEngine.step(prevMemory, grade, now)
            userDoc(uid).collection("notebookNotes").document(note.id).update(
                mapOf(
                    "lastGrade" to grade.wire,
                    "stability" to next.s,
                    "difficulty" to next.d,
                    "lastReviewedAtMs" to now,
                    "reviewCount" to next.count.toLong(),
                    "lapses" to next.lapses.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun deleteNotebookNote(noteId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/notebookNotes/$noteId"
        return safeWrite(OperationType.DELETE, path) {
            userDoc(uid).collection("notebookNotes").document(noteId).delete().await()
        }
    }

    // --- FLASHCARDS ---
    suspend fun addFlashcard(
        front: String,
        back: String,
        subjectId: String? = null,
        pdfId: String? = null,
        sourceTitle: String = "",
        sourcePage: Int = 0,
        sourceKind: String = "manual"
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = newDocId()
        val path = "users/$uid/flashcards/$docId"
        return safeWrite(OperationType.CREATE, path) {
            val cleanFront = front.trim().take(2000)
            val cleanBack = back.trim().take(4000)
            require(cleanFront.isNotEmpty() && cleanBack.isNotEmpty()) { "Preencha frente e verso do cartão." }
            val safeKind = if (sourceKind in listOf("highlight", "text", "ink", "import", "manual", "ai")) sourceKind else "manual"
            val payload = mapOf(
                "front" to cleanFront,
                "back" to cleanBack,
                "subjectId" to subjectId?.takeIf { it.isNotBlank() },
                "pdfId" to pdfId?.takeIf { it.isNotBlank() },
                "sourceTitle" to sourceTitle.trim().take(160),
                "sourcePage" to sourcePage.coerceIn(0, 100_000).toLong(),
                "sourceKind" to safeKind,
                "reviewCount" to 0L,
                "lapses" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("flashcards").document(docId).set(payload).await()
        }
    }

    suspend fun updateFlashcardContent(cardId: String, front: String, back: String, subjectId: String?): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/flashcards/$cardId"
        return safeWrite(OperationType.UPDATE, path) {
            val cleanFront = front.trim().take(2000)
            val cleanBack = back.trim().take(4000)
            require(cleanFront.isNotEmpty() && cleanBack.isNotEmpty()) { "Preencha frente e verso do cartão." }
            val updates = mutableMapOf<String, Any>(
                "front" to cleanFront,
                "back" to cleanBack,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!subjectId.isNullOrBlank()) updates["subjectId"] = subjectId
            userDoc(uid).collection("flashcards").document(cardId).update(updates).await()
        }
    }

    suspend fun reviewFlashcard(card: FlashcardModel, grade: FsrsGrade): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/flashcards/${card.id}"
        return safeWrite(OperationType.UPDATE, path) {
            val now = System.currentTimeMillis()
            val next = FsrsEngine.step(card.toMemory(), grade, now)
            val resultStr = if (grade == FsrsGrade.AGAIN) "forgot" else "remembered"
            userDoc(uid).collection("flashcards").document(card.id).update(
                mapOf(
                    "stability" to next.s,
                    "difficulty" to next.d,
                    "lastReviewedAtMs" to now,
                    "lastGrade" to grade.wire,
                    "lastResult" to resultStr,
                    "reviewCount" to next.count.toLong(),
                    "lapses" to next.lapses.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun deleteFlashcard(cardId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/flashcards/$cardId"
        return safeWrite(OperationType.DELETE, path) {
            userDoc(uid).collection("flashcards").document(cardId).delete().await()
        }
    }

    // --- STUDY SESSIONS ---
    suspend fun addSession(
        subjectId: String?,
        activity: StudyActivity,
        durationMs: Long,
        notes: String,
        source: String = "timer"
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = newDocId()
        val path = "users/$uid/sessions/$docId"
        return safeWrite(OperationType.CREATE, path) {
            val now = System.currentTimeMillis()
            val safeDuration = durationMs.coerceIn(1000L, 86_400_000L)
            val payload = mapOf(
                "subjectId" to subjectId?.takeIf { it.isNotBlank() },
                "activity" to activity.wire,
                "durationMs" to safeDuration,
                "notes" to notes.trim().take(2000),
                "source" to source.take(200),
                "dayKey" to todayDayKey(now),
                "startedAtMs" to (now - safeDuration).coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("sessions").document(docId).set(payload).await()
        }
    }

    suspend fun deleteSession(sessionId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/sessions/$sessionId"
        return safeWrite(OperationType.DELETE, path) {
            userDoc(uid).collection("sessions").document(sessionId).delete().await()
        }
    }

    // --- QUESTION PRACTICE ---
    suspend fun addQuestionPractice(
        subjectId: String?,
        board: String,
        total: Int,
        correct: Int,
        wrong: Int,
        blank: Int,
        seconds: Int,
        notes: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = newDocId()
        val path = "users/$uid/questions/$docId"
        return safeWrite(OperationType.CREATE, path) {
            val safeTotal = total.coerceIn(1, 1000)
            val safeCorrect = correct.coerceIn(0, safeTotal)
            val safeWrong = wrong.coerceIn(0, safeTotal - safeCorrect)
            val safeBlank = blank.coerceIn(0, safeTotal - safeCorrect - safeWrong)
            val payload = mapOf(
                "subjectId" to subjectId?.takeIf { it.isNotBlank() },
                "board" to board.trim().take(80),
                "total" to safeTotal.toLong(),
                "correct" to safeCorrect.toLong(),
                "wrong" to safeWrong.toLong(),
                "blank" to safeBlank.toLong(),
                "seconds" to seconds.coerceIn(0, 86_400).toLong(),
                "dayKey" to todayDayKey(),
                "notes" to notes.trim().take(1500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("questions").document(docId).set(payload).await()
        }
    }

    // --- STUDY TARGETS ---
    suspend fun addTarget(
        subjectId: String?,
        title: String,
        unit: TargetUnit,
        target: Double,
        dueDate: String,
        notes: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = newDocId()
        val path = "users/$uid/targets/$docId"
        return safeWrite(OperationType.CREATE, path) {
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Informe o título da meta." }
            val payload = mapOf(
                "subjectId" to subjectId?.takeIf { it.isNotBlank() },
                "title" to cleanTitle,
                "unit" to unit.wire,
                "target" to target.coerceIn(0.5, 100_000.0),
                "progress" to 0.0,
                "dueDate" to dueDate.trim().take(20),
                "notes" to notes.trim().take(1500),
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("targets").document(docId).set(payload).await()
        }
    }

    suspend fun updateTargetProgress(targetModel: StudyTargetModel, newProgress: Double): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/targets/${targetModel.id}"
        return safeWrite(OperationType.UPDATE, path) {
            val safeProgress = newProgress.coerceIn(0.0, 100_000.0)
            val completed = safeProgress >= targetModel.target
            userDoc(uid).collection("targets").document(targetModel.id).update(
                mapOf(
                    "progress" to safeProgress,
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun deleteTarget(targetId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/targets/$targetId"
        return safeWrite(OperationType.DELETE, path) {
            userDoc(uid).collection("targets").document(targetId).delete().await()
        }
    }

    // --- PREFERENCES ---
    suspend fun savePreferences(prefs: UserPreferencesModel): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = userDoc(uid).collection("preferences").document("default")
        val path = docRef.path
        return safeWrite(OperationType.WRITE, path) {
            val snapshot = docRef.get().await()
            val retention = prefs.retention.let { if (it in listOf(85L, 90L, 95L)) it else 90L }
            val common = mapOf(
                "retention" to retention,
                "dailyHours" to prefs.dailyHours.coerceIn(0.5, 16.0),
                "weeklyHours" to prefs.weeklyHours.coerceIn(1.0, 112.0),
                "pomodoroMinutes" to prefs.pomodoroMinutes.coerceIn(5L, 180L),
                "breakMinutes" to prefs.breakMinutes.coerceIn(1L, 60L),
                "darkMode" to prefs.darkMode,
                "controlsHidden" to prefs.controlsHidden,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snapshot.exists()) {
                docRef.update(common).await()
            } else {
                docRef.set(common + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
        }
    }
}

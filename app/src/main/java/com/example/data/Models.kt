package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.InkBlueFill
import com.example.ui.theme.InkBlueInk
import com.example.ui.theme.InkBluePaper
import com.example.ui.theme.InkGreenFill
import com.example.ui.theme.InkGreenInk
import com.example.ui.theme.InkGreenPaper
import com.example.ui.theme.InkPinkFill
import com.example.ui.theme.InkPinkInk
import com.example.ui.theme.InkPinkPaper
import com.example.ui.theme.InkPurpleFill
import com.example.ui.theme.InkPurpleInk
import com.example.ui.theme.InkPurplePaper
import com.example.ui.theme.InkYellowFill
import com.example.ui.theme.InkYellowInk
import com.example.ui.theme.InkYellowPaper
import com.example.ui.theme.SubjectAmber
import com.example.ui.theme.SubjectBlue
import com.example.ui.theme.SubjectRose
import com.example.ui.theme.SubjectSlate
import com.example.ui.theme.SubjectTeal
import com.example.ui.theme.SubjectViolet
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StudyActivity(val wire: String, val label: String) {
    THEORY("theory", "Teoria"),
    REVIEW("review", "Revisão"),
    QUESTIONS("questions", "Questões"),
    LAW("law", "Lei seca"),
    CASES("cases", "Jurisprudência"),
    MOCK("mock", "Simulado"),
    OTHER("other", "Outro");

    companion object {
        fun fromWire(value: String?): StudyActivity =
            entries.firstOrNull { it.wire == value } ?: THEORY
    }
}

enum class FolderTone(val wire: String, val color: Color) {
    BLUE("blue", SubjectBlue),
    VIOLET("violet", SubjectViolet),
    TEAL("teal", SubjectTeal),
    AMBER("amber", SubjectAmber),
    ROSE("rose", SubjectRose),
    INDIGO("indigo", Color(0xFF4F46E5));

    companion object {
        fun fromWire(value: String?): FolderTone =
            entries.firstOrNull { it.wire == value } ?: BLUE

        fun stableFor(id: String): FolderTone {
            var hash = 0L
            for (ch in id) {
                hash = (hash * 31L + ch.code.toLong()) and 0xFFFFFFFFL
            }
            return entries[(hash % entries.size).toInt()]
        }
    }
}

enum class InkColor(
    val wire: String,
    val label: String,
    val fill: Color,
    val ink: Color,
    val paper: Color
) {
    YELLOW("yellow", "Amarelo", InkYellowFill, InkYellowInk, InkYellowPaper),
    GREEN("green", "Verde", InkGreenFill, InkGreenInk, InkGreenPaper),
    BLUE("blue", "Azul", InkBlueFill, InkBlueInk, InkBluePaper),
    PINK("pink", "Rosa", InkPinkFill, InkPinkInk, InkPinkPaper),
    PURPLE("purple", "Roxo", InkPurpleFill, InkPurpleInk, InkPurplePaper);

    companion object {
        fun fromWire(value: String?): InkColor =
            entries.firstOrNull { it.wire == value } ?: YELLOW
    }
}

enum class AnnotationKind(val wire: String, val label: String) {
    HIGHLIGHT("highlight", "Marca-texto"),
    UNDERLINE("underline", "Sublinhado"),
    INK("ink", "Caneta"),
    TEXT("text", "Nota");

    companion object {
        fun fromWire(value: String?): AnnotationKind =
            entries.firstOrNull { it.wire == value } ?: HIGHLIGHT
    }
}

enum class TargetUnit(val wire: String, val label: String) {
    PAGES("pages", "páginas"),
    HOURS("hours", "horas"),
    QUESTIONS("questions", "questões"),
    LESSONS("lessons", "aulas"),
    CARDS("cards", "cartões"),
    CUSTOM("custom", "itens");

    companion object {
        fun fromWire(value: String?): TargetUnit =
            entries.firstOrNull { it.wire == value } ?: PAGES
    }
}

enum class SocraticLevel(val wire: String, val label: String, val description: String) {
    SUBTLE("subtle", "Discreto", "Perguntas curtas e pistas pontuais."),
    ACTIVE("active", "Ativo", "Desafia sua fundamentação com contraexemplos."),
    GUIDED("guided", "Intensivo", "Condução passo a passo até a resposta completa.")
}

val SUBJECT_COLORS = listOf(
    "#2D65E8", "#8264D7", "#16A18D", "#E89139", "#DF6697", "#546B85"
)

fun parseHexColor(hex: String, fallback: Color = SubjectBlue): Color {
    return try {
        val clean = hex.removePrefix("#")
        if (clean.length == 6) {
            Color(android.graphics.Color.parseColor("#$clean"))
        } else {
            fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

fun todayDayKey(nowMs: Long = System.currentTimeMillis()): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
}

fun formatDurationClock(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

fun formatHoursShort(ms: Long): String {
    val totalMinutes = (ms.coerceAtLeast(0L)) / 60000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return "${hours}h ${String.format(Locale.US, "%02d", minutes)}min"
}

fun formatBytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale("pt", "BR"), "%.1f MB", mb)
    } else {
        String.format(Locale("pt", "BR"), "%.0f KB", (bytes / 1024.0).coerceAtLeast(1.0))
    }
}

@Keep
@IgnoreExtraProperties
data class SubjectModel(
    @DocumentId val id: String = "",
    val name: String = "",
    val color: String = "#2D65E8",
    val difficulty: Long = 3L,
    val knowledge: Long = 50L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PdfFolderModel(
    @DocumentId val id: String = "",
    val name: String = "",
    val tone: String = "blue",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PdfDocumentModel(
    @DocumentId val id: String = "",
    val title: String = "",
    val originalName: String = "",
    val localFileName: String = "",
    val bytes: Long = 0L,
    val subjectId: String? = null,
    val folderId: String? = null,
    val currentPage: Long = 1L,
    val totalPages: Long = 1L,
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PdfAnnotationModel(
    @DocumentId val id: String = "",
    val pdfId: String = "",
    val page: Long = 1L,
    val kind: String = "highlight",
    val color: String = "yellow",
    val strokeWidth: Double = 4.0,
    val text: String? = null,
    val comment: String? = null,
    val pointsData: String? = null,
    val grade: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotebookModel(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val subjectId: String? = null,
    val tone: String = "teal",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotebookNoteModel(
    @DocumentId val id: String = "",
    val notebookId: String = "",
    val pdfId: String? = null,
    val page: Long = 0L,
    val section: String? = null,
    val quote: String = "",
    val comment: String = "",
    val color: String = "yellow",
    val lastGrade: String? = null,
    val stability: Double? = null,
    val difficulty: Double? = null,
    val lastReviewedAtMs: Long? = null,
    val reviewCount: Long = 0L,
    val lapses: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FlashcardModel(
    @DocumentId val id: String = "",
    val front: String = "",
    val back: String = "",
    val subjectId: String? = null,
    val pdfId: String? = null,
    val sourceTitle: String = "",
    val sourcePage: Long = 0L,
    val sourceKind: String = "manual",
    val stability: Double? = null,
    val difficulty: Double? = null,
    val lastReviewedAtMs: Long? = null,
    val lastGrade: String? = null,
    val reviewCount: Long = 0L,
    val lapses: Long = 0L,
    val lastResult: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toMemory(): FsrsMemory? {
        val s = stability ?: return null
        val d = difficulty ?: return null
        val at = lastReviewedAtMs ?: return null
        val g = FsrsGrade.fromWire(lastGrade) ?: return null
        return FsrsMemory(
            s = s,
            d = d,
            at = at,
            grade = g,
            count = reviewCount.toInt(),
            lapses = lapses.toInt()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class StudySessionModel(
    @DocumentId val id: String = "",
    val subjectId: String? = null,
    val activity: String = "theory",
    val durationMs: Long = 0L,
    val notes: String = "",
    val source: String = "timer",
    val dayKey: String = todayDayKey(),
    val startedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuestionPracticeModel(
    @DocumentId val id: String = "",
    val subjectId: String? = null,
    val board: String = "",
    val total: Long = 0L,
    val correct: Long = 0L,
    val wrong: Long = 0L,
    val blank: Long = 0L,
    val seconds: Long = 0L,
    val dayKey: String = todayDayKey(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyTargetModel(
    @DocumentId val id: String = "",
    val subjectId: String? = null,
    val title: String = "",
    val unit: String = "pages",
    val target: Double = 1.0,
    val progress: Double = 0.0,
    val dueDate: String = "",
    val notes: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPreferencesModel(
    @DocumentId val id: String = "default",
    val retention: Long = 90L,
    val dailyHours: Double = 3.0,
    val weeklyHours: Double = 18.0,
    val pomodoroMinutes: Long = 25L,
    val breakMinutes: Long = 5L,
    val darkMode: Boolean = false,
    val controlsHidden: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

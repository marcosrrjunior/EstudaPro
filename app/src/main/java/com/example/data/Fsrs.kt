package com.example.data

import kotlin.math.exp
import kotlin.math.expm1
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong

enum class FsrsGrade(val wire: String, val label: String, val index: Int) {
    AGAIN("again", "Errei", 1),
    HARD("hard", "Difícil", 2),
    GOOD("good", "Bom", 3),
    EASY("easy", "Fácil", 4);

    companion object {
        fun fromWire(value: String?): FsrsGrade? =
            entries.firstOrNull { it.wire == value }
    }
}

data class FsrsMemory(
    val s: Double,
    val d: Double,
    val at: Long,
    val grade: FsrsGrade,
    val count: Int,
    val lapses: Int
)

/**
 * Port 1:1 do motor FSRS-6 do repositório EstudaPro (lib/fsrs.ts).
 */
object FsrsEngine {
    private val w = doubleArrayOf(
        0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194,
        0.001, 1.8722, 0.1666, 0.796, 1.4835, 0.0614, 0.2629,
        1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542
    )
    private const val DAY_MS = 86_400_000.0
    private val FACTOR = 0.9.pow(-1.0 / w[20]) - 1.0

    private fun initialD(gradeIndex: Int): Double =
        w[4] - exp(w[5] * (gradeIndex - 1)) + 1.0

    private fun elapsedDays(memory: FsrsMemory, nowMs: Long): Double =
        max(0.0, (nowMs - memory.at) / DAY_MS)

    fun recall(memory: FsrsMemory, nowMs: Long): Double =
        (1.0 + FACTOR * elapsedDays(memory, nowMs) / memory.s).pow(-w[20])

    fun step(memory: FsrsMemory?, grade: FsrsGrade, atMs: Long): FsrsMemory {
        val g = grade.index
        var s = w[g - 1]
        var d = initialD(g)
        if (memory != null) {
            val prevS = memory.s
            val prevD = memory.d
            d = w[7] * initialD(4) + (1.0 - w[7]) * (prevD - w[6] * (g - 3) * (10.0 - prevD) / 9.0)
            s = if (elapsedDays(memory, atMs) < 1.0) {
                val change = prevS.pow(-w[19]) * exp(w[17] * (g - 3 + w[18]))
                prevS * (if (g == 1) change else max(change, 1.0))
            } else {
                val loss = 1.0 - recall(memory, atMs)
                if (g == 1) {
                    min(
                        w[11] * prevD.pow(-w[12]) * ((prevS + 1.0).pow(w[13]) - 1.0) * exp(w[14] * loss),
                        prevS * exp(-w[17] * w[18])
                    )
                } else {
                    prevS * (1.0 + exp(w[8]) * (11.0 - prevD) * prevS.pow(-w[9]) *
                        expm1(w[10] * loss) *
                        (if (g == 2) w[15] else 1.0) *
                        (if (g == 4) w[16] else 1.0))
                }
            }
        }
        return FsrsMemory(
            s = s.coerceIn(0.001, 36500.0),
            d = d.coerceIn(1.0, 10.0),
            at = atMs,
            grade = grade,
            count = (memory?.count ?: 0) + 1,
            lapses = (memory?.lapses ?: 0) + if (grade == FsrsGrade.AGAIN) 1 else 0
        )
    }

    fun intervalMs(memory: FsrsMemory, retentionPercent: Int = 90): Long {
        if (memory.grade == FsrsGrade.AGAIN) return 60_000L
        if (memory.grade == FsrsGrade.HARD && memory.s < 1.5) return 600_000L
        val target = retentionPercent.coerceIn(80, 97) / 100.0
        val days = (memory.s / FACTOR * (target.pow(-1.0 / w[20]) - 1.0))
            .roundToLong()
            .coerceIn(1L, 36500L)
        return days * 86_400_000L
    }

    fun dueAtMs(memory: FsrsMemory, retentionPercent: Int = 90): Long =
        memory.at + intervalMs(memory, retentionPercent)

    fun isDue(memory: FsrsMemory?, retentionPercent: Int = 90, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (memory == null) return true
        return dueAtMs(memory, retentionPercent) <= nowMs
    }

    fun previewLabel(
        memory: FsrsMemory?,
        grade: FsrsGrade,
        retentionPercent: Int = 90,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val ms = intervalMs(step(memory, grade, nowMs), retentionPercent)
        return when {
            ms < 86_400_000L -> "${ms / 60_000L} min"
            ms == 86_400_000L -> "1 dia"
            else -> "${ms / 86_400_000L} dias"
        }
    }
}

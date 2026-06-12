package com.agenda.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    indices = [Index(value = ["dayDate"])]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dayDate: String,           // formato "yyyy-MM-dd"
    val orderIndex: Int,           // posizione nella lista
    val text: String,
    val textSize: Int = 2,         // 1=piccolo, 2=medio default, 3=grande
    val textColor: Int = 0,        // 0=Neutro, 1=Verde, 2=Arancione, 3=Rosso
    val emoji: String? = null,     // emoji tag, all'inizio del testo
    val isCompleted: Boolean = false,
    val parentTaskId: Long? = null, // null = task principale, non-null = sotto-impegno
    val reminderTime: String? = null, // formato "HH:mm"
    // Campo legacy (singolo offset) — mantenuto per backward compat con DB v1
    val reminderOffset: Int? = null,
    // Nuovo formato multi-offset: CSV di minuti, es. "10,60" — ore e mezz'ora insieme
    val reminderOffsets: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    // ── Ricorrenza ────────────────────────────────────────────────────────────
    // NULL = occorrenza singola (comportamento corrente); non-NULL = template ricorrente.
    val recurrenceType: String? = null,           // DAILY|WEEKLY|MONTHLY_BY_DAY|MONTHLY_BY_WEEKDAY|YEARLY
    @ColumnInfo(defaultValue = "1")
    val recurrenceInterval: Int = 1,              // ogni N unità
    val recurrenceWeekdays: String? = null,       // CSV ISO 1..7 (1=Lun) per WEEKLY
    val recurrenceWeekOfMonth: Int? = null,       // 1..4 o -1 (ultimo) per MONTHLY_BY_WEEKDAY
    val recurrenceEndType: String? = null,        // NEVER|ON_DATE|AFTER_COUNT
    val recurrenceEndDate: String? = null,        // yyyy-MM-dd; valido se endType=ON_DATE
    val recurrenceEndCount: Int? = null,          // N occorrenze totali incluso anchor; valido se endType=AFTER_COUNT
    val recurrenceExceptions: String? = null      // CSV yyyy-MM-dd di date escluse
) {
    /**
     * Ritorna la lista degli offset effettivi in minuti.
     * Preferisce il formato nuovo (reminderOffsets CSV), con fallback al campo
     * legacy (reminderOffset) per task create prima della migrazione.
     */
    fun effectiveOffsets(): List<Int> {
        val fromCsv = reminderOffsets
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.filter { it >= 0 }
            ?.distinct()
            ?.sorted()
            ?: emptyList()
        if (fromCsv.isNotEmpty()) return fromCsv
        return reminderOffset?.let { listOf(it) } ?: emptyList()
    }

    companion object {
        fun offsetsToCsv(offsets: List<Int>): String? {
            val clean = offsets.filter { it >= 0 }.distinct().sorted()
            return if (clean.isEmpty()) null else clean.joinToString(",")
        }
    }
}

package com.agenda.data.recurrence

import com.agenda.data.model.TaskEntity
import java.time.LocalDate

/**
 * Wrapper per una task (reale o virtuale) in un giorno specifico.
 *
 * Le task reali ([isVirtual] = false) sono persistite con [task.dayDate] == [occurrenceDate].
 * Le task virtuali ([isVirtual] = true) sono proiettate dal template ricorrente:
 * [task.dayDate] è la data del primo anchor, [occurrenceDate] è il giorno specifico.
 * Lo stato di completamento di un'occorrenza virtuale è in [isCompletedOverride]
 * (letto da recurrence_overrides); null = non ancora impostato (usa task.isCompleted del template).
 */
data class DayEvent(
    val task: TaskEntity,
    val isVirtual: Boolean,
    val occurrenceDate: LocalDate,
    val isCompletedOverride: Boolean? = null
) {
    val effectiveIsCompleted: Boolean
        get() = isCompletedOverride ?: task.isCompleted
}

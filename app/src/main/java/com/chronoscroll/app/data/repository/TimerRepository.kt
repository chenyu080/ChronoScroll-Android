package com.chronoscroll.app.data.repository

import com.chronoscroll.app.data.dao.MilestoneDao
import com.chronoscroll.app.data.dao.MilestoneNoteDao
import com.chronoscroll.app.data.dao.TimerEventDao
import com.chronoscroll.app.data.entity.toDomain
import com.chronoscroll.app.data.entity.toEntity
import com.chronoscroll.app.domain.model.Milestone
import com.chronoscroll.app.domain.model.MilestoneNote
import com.chronoscroll.app.domain.model.TimeUnitFormat
import com.chronoscroll.app.domain.model.TimerEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TimerRepository(
    private val timerEventDao: TimerEventDao,
    private val milestoneDao: MilestoneDao,
    private val milestoneNoteDao: MilestoneNoteDao
) {
    fun observeActiveTimers(): Flow<List<TimerEvent>> =
        timerEventDao.observeActiveTimers().map { list -> list.map { it.toDomain() } }

    fun observeArchivedTimers(): Flow<List<TimerEvent>> =
        timerEventDao.observeArchivedTimers().map { list -> list.map { it.toDomain() } }

    fun observeTimerById(id: Long): Flow<TimerEvent?> =
        timerEventDao.observeTimerById(id).map { it?.toDomain() }

    suspend fun getAllTimersOnce(): List<TimerEvent> =
        timerEventDao.getAllTimersOnce().map { it.toDomain() }

    suspend fun getActiveTimersOnce(): List<TimerEvent> =
        timerEventDao.getActiveTimersOnce().map { it.toDomain() }

    suspend fun getTimerByIdOnce(id: Long): TimerEvent? =
        timerEventDao.getTimerByIdOnce(id)?.toDomain()

    suspend fun insertTimer(timer: TimerEvent): Long =
        timerEventDao.insert(timer.toEntity())

    suspend fun updateTimer(timer: TimerEvent) =
        timerEventDao.update(timer.copy(updatedAtEpochMillis = System.currentTimeMillis()).toEntity())

    suspend fun deleteTimer(id: Long) =
        timerEventDao.deleteById(id)

    suspend fun setPinned(id: Long, isPinned: Boolean) =
        timerEventDao.updatePinStatus(id, isPinned)

    suspend fun setArchived(id: Long, isArchived: Boolean) =
        timerEventDao.updateArchiveStatus(
            id = id,
            isArchived = isArchived,
            archivedAt = if (isArchived) System.currentTimeMillis() else null
        )

    suspend fun updatePreferredUnit(id: Long, unit: TimeUnitFormat) =
        timerEventDao.updatePreferredUnit(id, unit.name)

    suspend fun updateManualOrders(orders: List<Pair<Long, Int>>) =
        timerEventDao.updateManualOrders(orders)

    // Milestones
    fun observeMilestones(timerId: Long): Flow<List<Milestone>> =
        milestoneDao.observeByTimerId(timerId).map { list -> list.map { it.toDomain() } }

    suspend fun getMilestonesOnce(timerId: Long): List<Milestone> =
        milestoneDao.getByTimerIdOnce(timerId).map { it.toDomain() }

    suspend fun getAllMilestonesOnce(): List<Milestone> =
        milestoneDao.getAllOnce().map { it.toDomain() }

    suspend fun insertMilestone(milestone: Milestone): Long =
        milestoneDao.insert(milestone.toEntity())

    suspend fun updateMilestone(milestone: Milestone) =
        milestoneDao.update(milestone.toEntity())

    suspend fun toggleMilestoneCompleted(id: Long, isCompleted: Boolean) =
        milestoneDao.toggleCompleted(id, isCompleted)

    suspend fun deleteMilestone(id: Long) =
        milestoneDao.deleteById(id)

    // Milestone Notes
    fun observeNotes(timerId: Long): Flow<List<MilestoneNote>> =
        milestoneNoteDao.observeByTimerId(timerId).map { list -> list.map { it.toDomain() } }

    suspend fun getNotesOnce(timerId: Long): List<MilestoneNote> =
        milestoneNoteDao.getByTimerIdOnce(timerId).map { it.toDomain() }

    suspend fun getAllNotesOnce(): List<MilestoneNote> =
        milestoneNoteDao.getAllOnce().map { it.toDomain() }

    suspend fun insertNote(note: MilestoneNote): Long =
        milestoneNoteDao.insert(note.toEntity())

    suspend fun updateNote(note: MilestoneNote) =
        milestoneNoteDao.update(note.toEntity())

    suspend fun deleteNote(id: Long) =
        milestoneNoteDao.deleteById(id)
}

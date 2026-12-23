package com.example.shamsicalendar.data.reminder

import kotlinx.coroutines.flow.Flow

class ReminderRepository(
    private val dao: ReminderDao
) {
    fun observeAll(): Flow<List<Reminder>> = dao.observeAll()

    suspend fun getAll(): List<Reminder> = dao.getAll()

    suspend fun getById(id: Long): Reminder? = dao.getById(id)

    /**
     * Inserts a new reminder (id == 0) or updates an existing one.
     * @return the persisted reminder id.
     */
    suspend fun save(reminder: Reminder): Long {
        return if (reminder.id == 0L) {
            dao.insert(reminder)
        } else {
            dao.update(reminder)
            reminder.id
        }
    }

    suspend fun delete(reminder: Reminder) = dao.delete(reminder)
}

package com.example.lab9.data

import kotlinx.coroutines.flow.Flow

class TaskRepository(
    private val taskDao: TaskDao,
    private val settingsManager: SettingsManager // DataStore передан как зависимость
) {
    fun getTasksForDate(date: Long): Flow<List<Task>> = taskDao.getTasksForDate(date)

    fun getAllTasks(): Flow<List<Task>> = taskDao.getAllTasksSortedByTitle()

    suspend fun addTask(task: Task) = taskDao.insertTask(task)
    suspend fun updateTask(task: Task) = taskDao.updateTask(task)
    suspend fun deleteTask(task: Task) = taskDao.deleteTask(task)

    val selectedDate = settingsManager.selectedDate
    val sortOrder = settingsManager.sortOrder

    suspend fun setSelectedDate(date: Long) = settingsManager.saveDate(date)
    suspend fun setSortOrder(order: String) = settingsManager.saveSortOrder(order)
}
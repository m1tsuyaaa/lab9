package com.example.lab9.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lab9.data.Task
import com.example.lab9.data.TaskRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class TaskViewModel(private val repository: TaskRepository) : ViewModel() {

    val selectedDate: StateFlow<Long> = repository.selectedDate
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val sortOrder: StateFlow<String> = repository.sortOrder
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "DATE_ASC")

    @OptIn(ExperimentalCoroutinesApi::class)
    val tasks: StateFlow<List<Task>> = combine(selectedDate, sortOrder) { date, sort ->
        date to sort
    }.flatMapLatest { (date, sort) ->
        repository.getTasksForDate(date).map { tasks ->
            when (sort) {
                // Сортируем по строке времени (ЧЧ:ММ), так как "14:30" лексикографически идет после "09:15"
                "DATE_ASC" -> tasks.sortedBy { it.time }
                "DATE_DESC" -> tasks.sortedByDescending { it.time }
                "ALPHABET" -> tasks.sortedBy { it.title.lowercase() }
                else -> tasks
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setDate(dateMillis: Long) {
        viewModelScope.launch { repository.setSelectedDate(dateMillis) }
    }

    fun setSortOrder(order: String) {
        viewModelScope.launch { repository.setSortOrder(order) }
    }

    fun saveTask(task: Task) {
        viewModelScope.launch {
            if (task.id == 0) repository.addTask(task) else repository.updateTask(task)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch { repository.deleteTask(task) }
    }
}
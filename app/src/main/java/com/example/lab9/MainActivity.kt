package com.example.lab9

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import com.example.lab9.data.AppDatabase
import com.example.lab9.data.SettingsManager
import com.example.lab9.data.Task
import com.example.lab9.data.TaskRepository
import com.example.lab9.ui.TaskViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var db: AppDatabase
    private lateinit var settings: SettingsManager
    private lateinit var repository: TaskRepository

    private val viewModel: TaskViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                db = Room.databaseBuilder(applicationContext, AppDatabase::class.java, "tasks_db").build()
                settings = SettingsManager(applicationContext)
                repository = TaskRepository(db.taskDao(), settings)
                return TaskViewModel(repository) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TaskSchedulerScreen(viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskSchedulerScreen(viewModel: TaskViewModel) {
    val context = LocalContext.current
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()

    val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
    val calendar = Calendar.getInstance().apply { timeInMillis = selectedDate }

    var showAddDialog by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<Task?>(null) }

    // --- Календарь ---
    fun showDatePicker() {
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val newDate = Calendar.getInstance().apply {
                    timeInMillis = selectedDate
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }.timeInMillis
                viewModel.setDate(newDate)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // --- Дата и листание ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.setDate(selectedDate - 86400000L) }) {
                Icon(Icons.Default.ArrowBack, "Назад")
            }
            Text(
                text = dateFormat.format(calendar.time),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.clickable { showDatePicker() } // Выбор даты через календарь
            )
            IconButton(onClick = { viewModel.setDate(selectedDate + 86400000L) }) {
                Icon(Icons.Default.ArrowForward, "Вперед")
            }
        }

        // --- Сортировка ---
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = sortOrder == "DATE_ASC",
                onClick = { viewModel.setSortOrder("DATE_ASC") },
                label = { Text("По времени ↑") }
            )
            FilterChip(
                selected = sortOrder == "DATE_DESC",
                onClick = { viewModel.setSortOrder("DATE_DESC") },
                label = { Text("По времени ↓") }
            )
            FilterChip(
                selected = sortOrder == "ALPHABET",
                onClick = { viewModel.setSortOrder("ALPHABET") },
                label = { Text("А-Я") }
            )
        }

        HorizontalDivider()

        // --- Список задач ---
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(tasks, key = { it.id }) { task ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Просмотр деталей задачи
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text("Время: ${task.time}", style = MaterialTheme.typography.bodyMedium)
                            if (task.description.isNotBlank()) {
                                Text("Описание: ${task.description}", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        // Редактирование
                        IconButton(onClick = { taskToEdit = task }) {
                            Icon(Icons.Default.Edit, "Редактировать", tint = MaterialTheme.colorScheme.primary)
                        }

                        // Удаление
                        IconButton(onClick = { viewModel.deleteTask(task) }) {
                            Icon(Icons.Default.Delete, "Удалить", tint = Color.Red)
                        }
                    }
                }
            }
        }

        // --- Кнопка добавления ---
        Button(
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) {
            Icon(Icons.Default.Add, "Добавить")
            Spacer(Modifier.width(8.dp))
            Text("Новая задача")
        }
    }

    // --- Диалог добавления/редактирования ---
    if (showAddDialog || taskToEdit != null) {
        val isEditing = taskToEdit != null
        var title by remember { mutableStateOf(taskToEdit?.title ?: "") }
        var desc by remember { mutableStateOf(taskToEdit?.description ?: "") }
        var time by remember { mutableStateOf(taskToEdit?.time ?: "12:00") }

        // TimePicker
        val timeCalendar = Calendar.getInstance().apply {
            val parts = time.split(":")
            set(Calendar.HOUR_OF_DAY, parts.getOrNull(0)?.toIntOrNull() ?: 12)
            set(Calendar.MINUTE, parts.getOrNull(1)?.toIntOrNull() ?: 0)
        }

        val timePickerDialog = TimePickerDialog(
            context,
            { _, hour, minute ->
                time = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
            },
            timeCalendar.get(Calendar.HOUR_OF_DAY),
            timeCalendar.get(Calendar.MINUTE),
            true
        )

        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                taskToEdit = null
            },
            title = { Text(if (isEditing) "Детали задачи" else "Новая задача") },
            text = {
                Column {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Название") })
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Описание") })
                    Spacer(Modifier.height(8.dp))

                    // Кнопка выбора времени вместо текстового поля
                    OutlinedButton(onClick = { timePickerDialog.show() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Время: $time")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val newTask = Task(
                        id = taskToEdit?.id ?: 0,
                        title = title,
                        description = desc,
                        date = selectedDate,
                        time = time
                    )
                    viewModel.saveTask(newTask)
                    showAddDialog = false
                    taskToEdit = null
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddDialog = false
                    taskToEdit = null
                }) { Text("Отмена") }
            }
        )
    }
}
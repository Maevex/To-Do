package com.example.quizlohya

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.quizlohya.ui.theme.QuizLohYaTheme
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*


@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QuizLohYaTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        TopAppBar(
                            title = { Text("My To-Do List") },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                ) { innerPadding ->
                    TaskScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskScreen(modifier: Modifier = Modifier) {

    var taskList by remember { mutableStateOf<List<Task>>(emptyList()) }
    var taskName by remember { mutableStateOf(TextFieldValue("")) }

 //state buat time picker
    var selectedDateTime by remember { mutableStateOf<Calendar?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    val timePickerState = rememberTimePickerState()

    val context = LocalContext.current

    val dateTimeFormatter = SimpleDateFormat("dd/MM/yyyy – HH:mm", Locale.getDefault())


    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedDate = Calendar.getInstance().apply {
                            timeInMillis = datePickerState.selectedDateMillis!!
                        }
                        selectedDateTime = selectedDate
                        showDatePicker = false
                        showTimePicker = true
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } // <-- Ganti
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }


    if (showTimePicker) {
        TimePickerDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedDateTime?.set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                        selectedDateTime?.set(Calendar.MINUTE, timePickerState.minute)
                        showTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } // <-- Ganti
            }
        ) {
            TimePicker(state = timePickerState, modifier = Modifier.padding(16.dp))
        }
    }

    //init firebase
    val db = FirebaseFirestore.getInstance()
    val tasksCollection = db.collection("kegiatan")

    fun addTask() {
        if (taskName.text.isEmpty()) {

            Toast.makeText(context, "Task name cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedDateTime == null) {

            Toast.makeText(context, "Please select a date and time first", Toast.LENGTH_SHORT).show()
            return
        }

        val finalDateString = dateTimeFormatter.format(selectedDateTime!!.time)
        val newTask = hashMapOf(
            "name" to taskName.text,
            "date" to finalDateString,
            "isDone" to false
        )

        tasksCollection.add(newTask)
            .addOnSuccessListener {

                Toast.makeText(context, "Task added successfully", Toast.LENGTH_SHORT).show()
                taskName = TextFieldValue("")
                selectedDateTime = null
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    fun updateTaskStatus(taskId: String, newStatus: Boolean) {
        tasksCollection.document(taskId)
            .update("isDone", newStatus)
            .addOnFailureListener { e ->

                Toast.makeText(context, "Update error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    fun deleteTask(taskId: String) {
        tasksCollection.document(taskId)
            .delete()
            .addOnSuccessListener {

                Toast.makeText(context, "Task deleted successfully", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->

                Toast.makeText(context, "Delete error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // display dataaa
    DisposableEffect(Unit) {
        val listenerRegistration = tasksCollection
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(context, "Error listening: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val newList = snapshot.documents.mapNotNull { doc ->
                        Task(
                            id = doc.id,
                            name = doc.getString("name"),
                            date = doc.getString("date"),
                            isDone = doc.getBoolean("isDone") ?: false
                        )
                    }

                    //sorting based tanggalll
                    val sortedList = newList.sortedWith(
                        compareByDescending {
                            try {
                                dateTimeFormatter.parse(it.date ?: "")
                            } catch (e: Exception) {
                                Date(0)
                            }
                        }
                    )
                    taskList = sortedList
                }
            }
        onDispose {
            listenerRegistration.remove()
        }
    }

    //bikin list jadi terpisah antara todo dan doneee
    val (todoList, doneList) = remember(taskList) {
        taskList.partition { !it.isDone }
    }

    // bagian uiii
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        //bagian input bwang
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "New Task",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = taskName,
                    onValueChange = { taskName = it },
                    label = { Text("Task Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Icon(
                        Icons.Default.CalendarToday,
                        contentDescription = "Select Date",
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text(
                        text = selectedDateTime?.let {
                            dateTimeFormatter.format(it.time)
                        } ?: "Select Date & Time"
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { addTask() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Add Task")
                }
            }
        }

        //list task
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {

            //list task yang belum selesaiii
            item {
                Text(
                    text = "To-Do",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Divider()
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Cek kalau todoList kosong
            if (todoList.isEmpty()) {
                item {
                    Text(

                        text = "No tasks here.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                    )
                }
            } else {
                // Tampilkan list tugas yang belum selesai
                items(todoList) { task ->
                    TaskItem(
                        task = task,
                        onCheckedChange = { newStatus ->
                            updateTaskStatus(task.id, newStatus)
                        },
                        onDelete = {
                            deleteTask(task.id)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // task yang udah selesai
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Completed",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Divider()
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Cek kalau doneList kosong
            if (doneList.isEmpty()) {
                item {
                    Text(

                        text = "No completed tasks yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                    )
                }
            } else {
                // Tampilkan list tugas yang sudah selesai
                items(doneList) { task ->
                    TaskItem(
                        task = task,
                        onCheckedChange = { newStatus ->
                            updateTaskStatus(task.id, newStatus)
                        },
                        onDelete = {
                            deleteTask(task.id)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

//timepicker dialog
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(vertical = 24.dp, horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                content()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    dismissButton()
                    Spacer(modifier = Modifier.width(8.dp))
                    confirmButton()
                }
            }
        }
    }
}


//item tasks
@Composable
fun TaskItem(
    task: Task,
    onCheckedChange: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val cardColors = if (task.isDone) {
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    } else {
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (task.isDone) 1.dp else 2.dp
        ),
        colors = cardColors
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isDone,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    uncheckedColor = MaterialTheme.colorScheme.outline
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                val textStyle = if (task.isDone) {
                    TextStyle(
                        textDecoration = TextDecoration.LineThrough,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Normal,
                        fontSize = 18.sp
                    )
                } else {
                    TextStyle(
                        textDecoration = TextDecoration.None,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }

                Text(
                    text = task.name ?: "Untitled Task",
                    style = textStyle
                )

                Text(
                    text = task.date ?: "No Date",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (task.isDone) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.outline
                    )
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Task",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
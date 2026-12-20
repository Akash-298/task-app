package com.example.todo.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.data.Priority
import com.example.todo.data.RecurrenceType
import com.example.todo.data.SubtaskEntity
import com.example.todo.data.TaskEntity
import com.example.todo.data.TaskWithSubtasks
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TodoAppRoot(vm: TodoViewModel) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val categoryFilter by vm.categoryFilter.collectAsStateWithLifecycle()
    val dark by vm.darkMode.collectAsStateWithLifecycle(initialValue = false)

    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TaskWithSubtasks?>(null) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) { vm.exportJson(uri); Toast.makeText(context, "Exported JSON", Toast.LENGTH_SHORT).show() }
    }
    val exportCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) { vm.exportCsv(uri); Toast.makeText(context, "Exported CSV", Toast.LENGTH_SHORT).show() }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) vm.importJson(uri) { n -> Toast.makeText(context, "Imported $n tasks", Toast.LENGTH_SHORT).show() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Tasks", fontWeight = FontWeight.SemiBold) },
                actions = {
                    IconButton(onClick = { showSearch = !showSearch }) { Icon(Icons.Default.Search, "Search") }
                    IconButton(onClick = { vm.setDarkMode(!dark) }) {
                        Icon(if (dark) Icons.Default.LightMode else Icons.Default.DarkMode, "Theme")
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Default.MoreVert, "More") }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(text = { Text("Export JSON") }, leadingIcon = { Icon(Icons.Default.FileDownload, null) }, onClick = { menuOpen = false; exportJsonLauncher.launch("todo-backup.json") })
                            DropdownMenuItem(text = { Text("Export CSV") }, leadingIcon = { Icon(Icons.Default.FileDownload, null) }, onClick = { menuOpen = false; exportCsvLauncher.launch("todo-backup.csv") })
                            DropdownMenuItem(text = { Text("Import JSON backup") }, leadingIcon = { Icon(Icons.Default.FileUpload, null) }, onClick = { menuOpen = false; importLauncher.launch(arrayOf("application/json", "text/*")) })
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { editing = null; showEditor = true }, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Add task") })
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (showSearch) {
                OutlinedTextField(
                    value = query, onValueChange = { vm.query.value = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder = { Text("Search tasks, notes, categories...") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton({ vm.query.value = "" }) { Icon(Icons.Default.Close, null) } }
                )
            }

            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                var sortMenu by remember { mutableStateOf(false) }
                Box {
                    AssistChip(onClick = { sortMenu = true }, label = { Text("Sort: ${sort.label()}") })
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        SortOption.entries.forEach { opt ->
                            DropdownMenuItem(text = { Text(opt.label()) }, onClick = { vm.sort.value = opt; sortMenu = false })
                        }
                    }
                }
                if (categoryFilter != null) {
                    AssistChip(onClick = { vm.categoryFilter.value = null }, label = { Text("Category: $categoryFilter ✕") })
                } else if (categories.isNotEmpty()) {
                    var catMenu by remember { mutableStateOf(false) }
                    Box {
                        AssistChip(onClick = { catMenu = true }, label = { Text("Category") })
                        DropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
                            categories.forEach { c ->
                                DropdownMenuItem(text = { Text(c) }, onClick = { vm.categoryFilter.value = c; catMenu = false })
                            }
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(FilterOption.ALL, FilterOption.ACTIVE, FilterOption.COMPLETED, FilterOption.PINNED).forEach { f ->
                    FilterChip(selected = filter == f, onClick = { vm.filter.value = f }, label = { Text(f.name.lowercase().replaceFirstChar { it.uppercase() }) })
                }
            }

            val active = tasks.filter { !it.task.isCompleted }
            val done = tasks.filter { it.task.isCompleted }

            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (active.isEmpty() && done.isEmpty()) {
                    item { Text("No tasks yet. Tap “Add task” to create one.", modifier = Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                if (active.isNotEmpty()) {
                    item { SectionHeader("To do (${active.size})") }
                    items(active, key = { "a-${it.task.id}" }) { t ->
                        TaskRow(
                            item = t,
                            onToggle = { vm.toggleComplete(t.task) },
                            onPin = { vm.togglePin(t.task) },
                            onEdit = { editing = t; showEditor = true },
                            onDelete = {
                                val taskCopy = t.task
                                val subs = t.subtasks
                                vm.deleteTask(taskCopy)
                                scope.launch {
                                    val r = snackbar.showSnackbar("Task deleted", "Undo")
                                    if (r == SnackbarResult.ActionPerformed) vm.restoreTask(taskCopy, subs)
                                }
                            },
                            onSubtaskToggle = { vm.toggleSubtask(it) }
                        )
                    }
                }
                if (done.isNotEmpty()) {
                    item { Spacer(Modifier.height(8.dp)); SectionHeader("Completed (${done.size})") }
                    items(done, key = { "d-${it.task.id}" }) { t ->
                        TaskRow(
                            item = t,
                            onToggle = { vm.toggleComplete(t.task) },
                            onPin = { vm.togglePin(t.task) },
                            onEdit = { editing = t; showEditor = true },
                            onDelete = {
                                val taskCopy = t.task
                                val subs = t.subtasks
                                vm.deleteTask(taskCopy)
                                scope.launch {
                                    val r = snackbar.showSnackbar("Task deleted", "Undo")
                                    if (r == SnackbarResult.ActionPerformed) vm.restoreTask(taskCopy, subs)
                                }
                            },
                            onSubtaskToggle = { vm.toggleSubtask(it) }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        TaskEditorSheet(
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { draft -> vm.saveDraft(draft); showEditor = false }
        )
    }
}

private fun SortOption.label() = when (this) {
    SortOption.DUE_DATE -> "Due date"
    SortOption.PRIORITY -> "Priority"
    SortOption.CREATED_DATE -> "Created"
    SortOption.TITLE -> "Title"
}

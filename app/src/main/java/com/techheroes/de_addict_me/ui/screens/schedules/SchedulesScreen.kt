package com.techheroes.de_addict_me.ui.screens.schedules

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techheroes.de_addict_me.domain.model.FocusSchedule
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchedulesScreen(
    viewModel: SchedulesViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    val schedules by viewModel.schedules.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scheduled Focus") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Schedule")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (schedules.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No schedules set. Add one to start focus automatically.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            items(schedules, key = { it.id }) { schedule ->
                ScheduleItem(
                    schedule = schedule,
                    onToggle = { enabled -> viewModel.toggleSchedule(schedule.id, enabled) },
                    onDelete = { viewModel.deleteSchedule(schedule.id) }
                )
            }
        }

        if (showAddDialog) {
            AddScheduleDialog(
                onDismiss = { showAddDialog = false },
                onConfirm = { label, start, end, days ->
                    viewModel.addSchedule(label, start, end, days)
                    showAddDialog = false
                }
            )
        }
    }
}

@Composable
fun ScheduleItem(
    schedule: FocusSchedule,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(schedule.label, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${schedule.startTime.format(timeFormatter)} - ${schedule.endTime.format(timeFormatter)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    schedule.daysOfWeek.joinToString(", ") { it.name.take(3) },
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = schedule.isEnabled, onCheckedChange = onToggle)
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun AddScheduleDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, LocalTime, LocalTime, Set<DayOfWeek>) -> Unit,
) {
    var label by remember { mutableStateOf("Work Focus") }
    var startHour by remember { mutableStateOf("09") }
    var startMin by remember { mutableStateOf("00") }
    var endHour by remember { mutableStateOf("17") }
    var endMin by remember { mutableStateOf("00") }
    val days = remember { mutableStateOf(DayOfWeek.entries.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startHour, onValueChange = { if(it.length <= 2) startHour = it }, label = { Text("Start H") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = startMin, onValueChange = { if(it.length <= 2) startMin = it }, label = { Text("Start M") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = endHour, onValueChange = { if(it.length <= 2) endHour = it }, label = { Text("End H") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endMin, onValueChange = { if(it.length <= 2) endMin = it }, label = { Text("End M") }, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val s = LocalTime.of(startHour.toIntOrNull() ?: 0, startMin.toIntOrNull() ?: 0)
                val e = LocalTime.of(endHour.toIntOrNull() ?: 0, endMin.toIntOrNull() ?: 0)
                onConfirm(label, s, e, days.value)
            }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

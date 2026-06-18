package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.viewmodel.FitnessViewModel
import com.example.ui.components.NeonGlassCard
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(viewModel: FitnessViewModel) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val allProgress by viewModel.allProgress.collectAsState()
    val logs by viewModel.getLogsForDate(selectedDate).collectAsState()
    
    val selectedProgress = allProgress.firstOrNull { it.date == selectedDate }
    var showLogDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tərəqqi İzləmə", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (selectedDate == viewModel.currentDateStr) {
                FloatingActionButton(
                    onClick = { showLogDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ) {
                    Text("+ Qeyd", modifier = Modifier.padding(horizontal = 16.dp), fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            // Calendar Strip (Simple 7 days showing history)
            CalendarStrip(selectedDate = selectedDate, onDateSelected = { viewModel.setSelectedDate(it) })
            
            NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Tarix: $selectedDate", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        com.example.ui.components.MetricText("Çəki", selectedProgress?.weight?.toString() ?: "--", "kq")
                        com.example.ui.components.MetricText("Hərəkət", logs.size.toString(), "ədəd")
                    }
                }
            }
            
            Text("Məşq Qeydləri", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            
            if (logs.isEmpty()) {
                Text("Bu tarix üçün qeyd yoxdur.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(logs) { log ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(16.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(log.exerciseName, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                Text("${log.weight}kg x ${log.reps}", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        Dialog(onDismissRequest = { showLogDialog = false }) {
            var exercise by remember { mutableStateOf("") }
            var weight by remember { mutableStateOf("") }
            var reps by remember { mutableStateOf("") }
            
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Yeni Qeyd", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(
                        value = exercise,
                        onValueChange = { exercise = it },
                        label = { Text("Hərəkət (məs. Bench Press)") }
                    )
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("Ağırlıq (kq)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { reps = it },
                        label = { Text("Təkrar") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showLogDialog = false }) { Text("Ləğv", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Button(
                            onClick = {
                                if (exercise.isNotBlank() && weight.isNotBlank() && reps.isNotBlank()) {
                                    viewModel.logWorkout(exercise, weight.toFloat(), reps.toInt())
                                    showLogDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Saxla", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarStrip(selectedDate: String, onDateSelected: (String) -> Unit) {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val displayFormat = SimpleDateFormat("dd", Locale.getDefault())
    val today = Calendar.getInstance()
    
    // Generate last 7 days
    val dates = (0..6).map { i ->
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -i)
        val dateStr = dateFormat.format(cal.time)
        val displayStr = displayFormat.format(cal.time)
        Pair(dateStr, displayStr)
    }.reversed() // Ascending

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        dates.forEach { (dateStr, displayStr) ->
            val isSelected = dateStr == selectedDate
            val bgColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
            val textColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
            
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(bgColor)
                    .clickable { onDateSelected(dateStr) },
                contentAlignment = Alignment.Center
            ) {
                Text(displayStr, color = textColor, fontWeight = FontWeight.Bold)
            }
        }
    }
}

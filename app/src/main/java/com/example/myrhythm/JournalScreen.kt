package com.example.myrhythm

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun JournalScreen(vm: RhythmViewModel) {
    var discardDialog by rememberSaveable { mutableStateOf(false) }
    val opened = vm.openedWorkout
    ScreenColumn {
        ScreenHeading("Журнал", "Каждый подход имеет значение")
        TabRow(selectedTabIndex = if (vm.history) 1 else 0, containerColor = RhythmLilac) {
            Tab(selected = !vm.history, onClick = { vm.history = false; vm.openedWorkout = null }, text = { Text("Запись") })
            Tab(selected = vm.history, onClick = { vm.history = true; vm.openedWorkout = null }, text = { Text("История") })
        }
        when {
            opened != null -> WorkoutDetails(opened) { vm.openedWorkout = null }
            vm.history -> {
                ExportHistoryButton(vm)

                WorkoutList(vm) {
                    vm.openedWorkout = it
                }
            }
            vm.workoutDraft == null -> {
                RhythmCard(tinted = true) {
                    Text("Какую тренировку запишем?", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Выбери один из своих планов", color = RhythmMuted, fontSize = 14.sp)
                }
                vm.data.plans.forEach { plan ->
                    SecondaryButton("${weekDays[plan.day]} · ${plan.name}") { vm.startWorkout(plan) }
                }
            }
            else -> {
                val draft = vm.workoutDraft!!
                Text(draft.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                WorkoutDate(draft.date) { vm.workoutDraft = draft.copy(date = it) }
                draft.exercises.forEach { exercise ->
                    key(exercise.id) {
                        RhythmCard {
                            Text(exercise.name, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("№", modifier = Modifier.width(26.dp), color = RhythmMuted, fontSize = 12.sp)
                                Text("Вес, кг", Modifier.weight(1f), color = RhythmMuted, fontSize = 12.sp)
                                Text("Повторы", Modifier.weight(1f), color = RhythmMuted, fontSize = 12.sp)
                                Spacer(Modifier.width(38.dp))
                            }
                            exercise.sets.forEachIndexed { index, entry ->
                                key(entry.id) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text("${index + 1}", Modifier.width(21.dp), fontSize = 14.sp, color = RhythmMuted)
                                        RhythmField("кг", entry.weight, { value ->
                                            vm.updateWorkoutExercise(exercise.id) { e -> e.copy(sets = e.sets.map {
                                                if (it.id == entry.id) it.copy(weight = value) else it
                                            }) }
                                        }, Modifier.weight(1f), decimal = true)
                                        RhythmField("раз", entry.reps, { value ->
                                            vm.updateWorkoutExercise(exercise.id) { e -> e.copy(sets = e.sets.map {
                                                if (it.id == entry.id) it.copy(reps = value) else it
                                            }) }
                                        }, Modifier.weight(1f), numeric = true)
                                        TextButton(onClick = {
                                            vm.updateWorkoutExercise(exercise.id) { e -> e.copy(sets = e.sets.filter { it.id != entry.id }) }
                                        }, modifier = Modifier.width(32.dp), contentPadding = PaddingValues(0.dp)) {
                                            Text("×", fontSize = 22.sp)
                                        }
                                    }
                                }
                            }
                            TextButton(onClick = {
                                vm.updateWorkoutExercise(exercise.id) { e ->
                                    e.copy(sets = e.sets + SetEntry(weight = e.sets.lastOrNull()?.weight ?: "0",
                                        reps = e.sets.lastOrNull()?.reps ?: "12"))
                                }
                            }) { Text("＋ Добавить подход") }
                        }
                    }
                }
                PrimaryButton("Сохранить тренировку", vm::saveWorkout, !vm.busy)
                TextButton(onClick = { discardDialog = true }) { Text("Отменить запись") }
            }
        }
    }
    if (discardDialog) AlertDialog(onDismissRequest = { discardDialog = false },
        title = { Text("Отменить запись?") }, text = { Text("Введённые подходы этой тренировки будут удалены.") },
        confirmButton = { TextButton(onClick = { vm.workoutDraft = null; discardDialog = false }) { Text("Удалить запись") } },
        dismissButton = { TextButton(onClick = { discardDialog = false }) { Text("Продолжить") } })
}

@Composable
private fun WorkoutDate(date: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    SecondaryButton(readableDate(date)) {
        val calendar = Calendar.getInstance()
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date)?.let { calendar.time = it }
        DatePickerDialog(context, { _, year, month, day ->
            val chosen = Calendar.getInstance().apply { set(year, month, day) }
            onChange(dateKey(chosen))
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }
}


@Composable
fun ColumnScope.WorkoutList(
    vm: RhythmViewModel,
    onOpen: (WorkoutEntry) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var dateFilter by rememberSaveable { mutableStateOf("") }
    var sortByName by rememberSaveable { mutableStateOf(false) }
    var deleteWorkoutId by rememberSaveable { mutableStateOf<String?>(null) }

    var selectedType by rememberSaveable { mutableStateOf<String?>(null) }
    var typeMenuExpanded by remember { mutableStateOf(false) }
    val types = vm.data.workouts.map { it.name }.distinct().sorted()

    val filteredWorkouts = vm.data.workouts
        .filter { workout ->
            val matchesQuery =
                workout.name.contains(query, ignoreCase = true) ||
                        workout.exercises.any {
                            it.name.contains(query, ignoreCase = true)
                        }

            val matchesDate =
                dateFilter.isBlank() || workout.date == dateFilter.trim()

            matchesQuery && matchesDate &&
                (selectedType == null || workout.name == selectedType)
        }
        .let { workouts ->
            if (sortByName) {
                workouts.sortedBy { it.name.lowercase() }
            } else {
                workouts.sortedByDescending { it.date }
            }
        }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Поиск тренировки или упражнения") },
        singleLine = true
    )

    OutlinedTextField(
        value = dateFilter,
        onValueChange = { dateFilter = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Дата: ГГГГ-ММ-ДД") },
        placeholder = { Text("2026-12-07") },
        singleLine = true
    )

    TextButton(onClick = { dateFilter = "" }) {
        Text("Сбросить фильтр даты")
    }

    OutlinedButton(
        onClick = { sortByName = !sortByName },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            if (sortByName)
                "Сортировка: по названию"
            else
                "Сортировка: по дате"
        )
    }

    Box {
        OutlinedButton(
            onClick = { typeMenuExpanded = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Тип: ${selectedType ?: "Все тренировки"}")
        }
        DropdownMenu(
            expanded = typeMenuExpanded,
            onDismissRequest = { typeMenuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Все тренировки") },
                onClick = { selectedType = null; typeMenuExpanded = false }
            )
            types.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type) },
                    onClick = { selectedType = type; typeMenuExpanded = false }
                )
            }
        }
    }

    if (filteredWorkouts.isEmpty()) {
        Text(
            "Тренировки не найдены.",
            color = RhythmMuted,
            modifier = Modifier.padding(vertical = 24.dp)
        )
    }

    filteredWorkouts.forEach { workout ->
        RhythmCard {
            Text(
                readableDate(workout.date),
                fontSize = 13.sp,
                color = RhythmMuted
            )

            Text(
                workout.name,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "${workout.exercises.size} упражнений · " +
                        "${workout.exercises.sumOf { it.sets.size }} подходов",
                fontSize = 13.sp,
                color = RhythmMuted
            )

            SecondaryButton("Вся тренировка") {
                onOpen(workout)
            }

            TextButton(onClick = { vm.editWorkout(workout) }) {
                Text("Редактировать тренировку")
            }

            TextButton(
                onClick = { deleteWorkoutId = workout.id },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Удалить тренировку",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }

    deleteWorkoutId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteWorkoutId = null },
            title = { Text("Удалить тренировку?") },
            text = {
                Text("Запись и все её подходы будут удалены из истории.")
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteWorkout(id)
                    deleteWorkoutId = null
                }) {
                    Text(
                        "Удалить",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteWorkoutId = null }) {
                    Text("Отмена")
                }
            }
        )
    }
}


@Composable
fun ColumnScope.WorkoutDetails(workout: WorkoutEntry, onBack: () -> Unit) {
    TextButton(onClick = onBack) { Text("‹ К списку тренировок") }
    Text(workout.name, fontSize = 23.sp, fontWeight = FontWeight.Bold)
    Text("${readableDate(workout.date)} · вся тренировка", fontSize = 14.sp, color = RhythmMuted)
    workout.exercises.forEach { exercise ->
        RhythmCard {
            Text(exercise.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            exercise.sets.forEachIndexed { index, set ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Подход ${index + 1}", color = RhythmMuted, fontSize = 14.sp)
                    Text("${set.weight} кг × ${set.reps}", fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

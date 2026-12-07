
package com.example.myrhythm

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PlanScreen(vm: RhythmViewModel) {

    var query by rememberSaveable { mutableStateOf("") }
    var selectedDay by rememberSaveable { mutableIntStateOf(-1) }
    var sortByName by rememberSaveable { mutableStateOf(false) }
    var deletePlanId by rememberSaveable { mutableStateOf<String?>(null) }

    val filteredPlans = vm.data.plans
        .filter { plan ->
            val matchesQuery =
                plan.name.contains(query, ignoreCase = true) ||
                        plan.exercises.any {
                            it.name.contains(query, ignoreCase = true)
                        }

            val matchesDay =
                selectedDay == -1 || plan.day == selectedDay

            matchesQuery && matchesDay
        }
        .let { plans ->
            if (sortByName) plans.sortedBy { it.name.lowercase() }
            else plans.sortedBy { it.day }
        }

    ScreenColumn {
        ScreenHeading("Мой план", "Тренировки, которые подходят тебе")

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Поиск тренировок и упражнений") },
            singleLine = true
        )

        Text("День недели", color = RhythmMuted)

        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(-1 to "Все", 0 to "Пн", 1 to "Вт",
                2 to "Ср", 3 to "Чт", 4 to "Пт",
                5 to "Сб", 6 to "Вс").forEach { (day, title) ->

                FilterChip(
                    selected = selectedDay == day,
                    onClick = { selectedDay = day },
                    label = { Text(title) }
                )
            }
        }

        OutlinedButton(
            onClick = { sortByName = !sortByName },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (sortByName)
                    "Сортировка: по названию"
                else
                    "Сортировка: по дню недели"
            )
        }

        if (filteredPlans.isEmpty()) {
            Text(
                "Тренировки не найдены",
                color = RhythmMuted,
                modifier = Modifier.padding(vertical = 20.dp)
            )
        }

        filteredPlans.forEach { plan ->

            RhythmCard {
                Text(
                    "${weekDays[plan.day]} · ${plan.exercises.size} упр.",
                    color = RhythmMuted,
                    fontSize = 13.sp
                )

                Text(
                    plan.name,
                    color = RhythmInk,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                plan.exercises.forEach { exercise ->
                    Text(exercise.name, fontWeight = FontWeight.Medium)
                    Text(
                        "${exercise.sets} × ${exercise.reps} · " +
                                "${exercise.weight} кг · ${exercise.rest} сек",
                        color = RhythmMuted,
                        fontSize = 13.sp
                    )
                }

                SecondaryButton("Записать тренировку") {
                    if (vm.workoutDraft == null) {
                        vm.startWorkout(plan)
                    } else {
                        vm.history = false
                        vm.navigate("journal")
                    }
                }

                OutlinedButton(
                    onClick = { vm.editPlan(plan) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Редактировать")
                }

                TextButton(
                    onClick = { deletePlanId = plan.id },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Удалить план", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        PrimaryButton("＋ Создать план", { vm.editPlan() })
    }

    deletePlanId?.let { id ->
        AlertDialog(
            onDismissRequest = { deletePlanId = null },
            title = { Text("Удалить план?") },
            text = {
                Text("План будет удалён без возможности восстановления.")
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deletePlan(id)
                    deletePlanId = null
                }) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletePlanId = null }) {
                    Text("Отмена")
                }
            }
        )
    }
}

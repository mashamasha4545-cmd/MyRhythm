package com.example.myrhythm

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CreatePlanScreen(vm: RhythmViewModel) {
    val draft = vm.planDraft ?: return
    ScreenColumn {
        ScreenHeading("Создать план", "Собери свою тренировку")
        RhythmField("Название тренировки", draft.name, { vm.planDraft = draft.copy(name = it) }, Modifier.fillMaxWidth())
        Text("День недели", color = RhythmMuted, fontSize = 14.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            weekDays.forEachIndexed { index, day ->
                val selected = draft.day == index
                TextButton(onClick = { vm.planDraft = draft.copy(day = index) },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp), contentPadding = PaddingValues(0.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = if (selected) RhythmPurple else RhythmLilac,
                        contentColor = if (selected) androidx.compose.ui.graphics.Color.White else RhythmMuted)) {
                    Text(day, fontSize = 12.sp)
                }
            }
        }
        Text("Упражнения", fontSize = 21.sp, fontWeight = FontWeight.Bold)
        draft.exercises.forEachIndexed { index, exercise ->
            androidx.compose.runtime.key(exercise.id) {
                RhythmCard(tinted = true) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("Упражнение ${index + 1}", color = RhythmMuted, fontSize = 13.sp)
                        TextButton(onClick = { vm.planDraft = draft.copy(exercises = draft.exercises.filter { it.id != exercise.id }) }) {
                            Text("Удалить", fontSize = 12.sp)
                        }
                    }
                    RhythmField("Название упражнения", exercise.name,
                        { value -> vm.updateExercise(exercise.id) { it.copy(name = value) } }, Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RhythmField("Подходы", exercise.sets,
                            { value -> vm.updateExercise(exercise.id) { it.copy(sets = value) } }, Modifier.weight(1f), numeric = true)
                        RhythmField("Повторы", exercise.reps,
                            { value -> vm.updateExercise(exercise.id) { it.copy(reps = value) } }, Modifier.weight(1f), numeric = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RhythmField("Вес, кг", exercise.weight,
                            { value -> vm.updateExercise(exercise.id) { it.copy(weight = value) } }, Modifier.weight(1f), decimal = true)
                        RhythmField("Отдых, сек", exercise.rest,
                            { value -> vm.updateExercise(exercise.id) { it.copy(rest = value) } }, Modifier.weight(1f), numeric = true)
                    }
                }
            }
        }
        SecondaryButton("＋ Добавить упражнение") {
            vm.planDraft = draft.copy(exercises = draft.exercises + ExercisePlan())
        }
        PrimaryButton("Сохранить план", vm::savePlan, !vm.busy)
        TextButton(onClick = { vm.navigate("plan") }) { Text("К списку планов") }
    }
}

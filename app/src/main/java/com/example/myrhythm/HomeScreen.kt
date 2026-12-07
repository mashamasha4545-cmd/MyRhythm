package com.example.myrhythm

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun HomeScreen(vm: RhythmViewModel) {
    var showGoal by rememberSaveable { mutableStateOf(false) }
    var goalText by rememberSaveable { mutableStateOf("") }
    val completed = vm.data.workouts.count { it.date.startsWith(todayKey().take(7)) }
    val percent = (completed * 100.0 / vm.data.goal).toInt()
    ScreenColumn {
        Text("ТВОЙ ТЕМП. ТВОЙ РИТМ.", fontSize = 12.sp, color = RhythmMuted, letterSpacing = 1.5.sp)
        ScreenHeading("Мой ритм", SimpleDateFormat("EEEE, d MMMM", russianLocale).format(Date()))
        Spacer(Modifier.height(5.dp))
        Text(
            text = vm.syncStatus,
            style = MaterialTheme.typography.bodySmall
        )

        OutlinedButton(
            onClick = vm::syncCloud,
            enabled = !vm.syncing && !vm.busy && !vm.loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (vm.syncing) {
                    "Синхронизация…"
                } else {
                    "Синхронизировать с Firebase"
                }
            )
        }
        RhythmCard(tinted = true) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("◎  Цель месяца", fontWeight = FontWeight.Medium)
                TextButton(onClick = { goalText = vm.data.goal.toString(); showGoal = true }) { Text("Изменить") }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(completed.toString(), fontSize = 44.sp, fontWeight = FontWeight.Bold)
                Text("из ${vm.data.goal}", fontSize = 23.sp, color = RhythmMuted, modifier = Modifier.padding(bottom = 6.dp))
            }
            Text("тренировок за месяц", color = RhythmMuted, fontSize = 14.sp)
            LinearProgressIndicator(progress = { (completed.toFloat() / vm.data.goal).coerceIn(0f,1f) },
                modifier = Modifier.fillMaxWidth().height(9.dp), trackColor = androidx.compose.ui.graphics.Color(0xFFD9CDF5))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (completed >= vm.data.goal) "Цель достигнута!" else "Каждая тренировка считается", fontSize = 12.sp, color = RhythmMuted)
                Text("$percent%", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text("Что сегодня?", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        HomeAction("Посмотреть план", "plan") { vm.navigate("plan") }
        PrimaryButton("Записать тренировку", { vm.history = false; vm.navigate("journal") })
        HomeAction("Календарь", "calendar") { vm.navigate("calendar") }
        Text("Маленькие шаги — твой большой результат", fontSize = 12.sp, color = RhythmMuted,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp))
    }
    if (showGoal) AlertDialog(onDismissRequest = { showGoal = false }, title = { Text("Цель месяца") },
        text = { RhythmField("Количество тренировок", goalText, { goalText = it }, numeric = true) },
        confirmButton = { TextButton(onClick = {
            val goal = goalText.toIntOrNull()
            if (goal != null && goal in 1..100) { vm.saveGoal(goal); showGoal = false }
            else vm.message = "Введи целое число от 1 до 100"
        }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = { showGoal = false }) { Text("Отмена") } })
}

@Composable
private fun HomeAction(title: String, icon: String, onClick: () -> Unit) {
    OutlinedButton(onClick, Modifier.fillMaxWidth().heightIn(min = 66.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(15.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, RhythmBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = RhythmInk)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(15.dp)) {
            RhythmIcon(icon)
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

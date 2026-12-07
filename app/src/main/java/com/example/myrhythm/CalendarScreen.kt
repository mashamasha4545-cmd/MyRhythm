package com.example.myrhythm

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar

@Composable
fun CalendarScreen(vm: RhythmViewModel) {
    var year by rememberSaveable { mutableIntStateOf(Calendar.getInstance().get(Calendar.YEAR)) }
    var month by rememberSaveable { mutableIntStateOf(Calendar.getInstance().get(Calendar.MONTH)) }
    val first = Calendar.getInstance().apply { set(year, month, 1) }
    val offset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val total = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    val rows = (offset + total + 6) / 7
    val opened = vm.openedWorkout
    ScreenColumn {
        ScreenHeading("Календарь", "Твои дни движения")
        if (opened != null) {
            WorkoutDetails(opened) { vm.openedWorkout = null }
        } else {
            RhythmCard(tinted = true) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = {
                        first.add(Calendar.MONTH, -1)
                        year = first.get(Calendar.YEAR); month = first.get(Calendar.MONTH)
                        vm.selectedDate = dateKey(first)
                    }, contentPadding = PaddingValues(0.dp), modifier = Modifier.width(35.dp)) { Text("‹", fontSize = 25.sp) }
                    Text(SimpleDateFormat("LLLL yyyy", russianLocale).format(first.time),
                        fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    TextButton(onClick = {
                        first.add(Calendar.MONTH, 1)
                        year = first.get(Calendar.YEAR); month = first.get(Calendar.MONTH)
                        vm.selectedDate = dateKey(first)
                    }, contentPadding = PaddingValues(0.dp), modifier = Modifier.width(35.dp)) { Text("›", fontSize = 25.sp) }
                }
            }
            Row(Modifier.fillMaxWidth()) {
                weekDays.forEach { day ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(day, fontSize = 13.sp, color = RhythmMuted)
                    }
                }
            }
            repeat(rows) { row ->
                Row(Modifier.fillMaxWidth()) {
                    repeat(7) { column ->
                        val day = row * 7 + column - offset + 1
                        Box(Modifier.weight(1f).height(46.dp), contentAlignment = Alignment.Center) {
                            if (day in 1..total) {
                                val date = dateKey(Calendar.getInstance().apply { set(year, month, day) })
                                val selected = date == vm.selectedDate
                                val done = vm.data.workouts.any { it.date == date }
                                val todayBorder = if (date == todayKey()) Modifier.border(1.dp, RhythmPurple, RoundedCornerShape(12.dp)) else Modifier
                                TextButton(onClick = { vm.selectedDate = date },
                                    modifier = Modifier.fillMaxSize().padding(1.dp).then(todayBorder),
                                    contentPadding = PaddingValues(0.dp), shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.textButtonColors(
                                        containerColor = if (selected) RhythmPurple else Color.Transparent,
                                        contentColor = if (selected) Color.White else RhythmInk)) {
                                    Text(day.toString(), fontSize = 15.sp)
                                }
                                if (done) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                                    .size(5.dp).background(if (selected) Color.White else Color(0xFF60AE79), CircleShape))
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("●  День с тренировкой", fontSize = 12.sp, color = Color(0xFF50815E))
                TextButton(onClick = {
                    val now = Calendar.getInstance()
                    year = now.get(Calendar.YEAR); month = now.get(Calendar.MONTH)
                    vm.selectedDate = todayKey()
                }) { Text("Сегодня") }
            }
            Text(readableDate(vm.selectedDate), fontWeight = FontWeight.Bold, fontSize = 20.sp)
            val workoutsForDate = vm.data.workouts.filter {
                it.date == vm.selectedDate
            }

            if (workoutsForDate.isEmpty()) {
                Text(
                    text = "В этот день тренировок нет.",
                    color = RhythmMuted,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }

            workoutsForDate.forEach { workout ->
                RhythmCard {
                    Text(
                        text = workout.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "${workout.exercises.size} упражнений · " +
                                "${workout.exercises.sumOf { it.sets.size }} подходов",
                        color = RhythmMuted,
                        fontSize = 13.sp
                    )

                    SecondaryButton("Вся тренировка") {
                        vm.openedWorkout = workout
                    }
                }
            }
        }
    }
}

package com.example.myrhythm

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ExportHistoryButton(vm: RhythmViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var exporting by remember {
        mutableStateOf(false)
    }

    var selectingFile by remember {
        mutableStateOf(false)
    }

    var status by remember {
        mutableStateOf("")
    }

    val createDocument = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "text/csv"
        )
    ) { uri ->
        selectingFile = false

        if (uri == null) {
            status = "Экспорт отменён."
        } else {
            // Экспортируем сохранённую историю,
            // актуальную на момент выбора файла.
            val workouts = vm.data.workouts.toList()

            exporting = true
            status = ""

            scope.launch {
                try {
                    val exportedSets = withContext(Dispatchers.IO) {
                        val csv = workoutsToCsv(workouts)

                        val output = checkNotNull(
                            context.contentResolver.openOutputStream(
                                uri,
                                "wt"
                            )
                        ) {
                            "Не удалось открыть файл для записи"
                        }

                        output.bufferedWriter(Charsets.UTF_8).use {
                            it.write(csv)
                        }

                        workouts.sumOf { workout ->
                            workout.exercises.sumOf { exercise ->
                                exercise.sets.size
                            }
                        }
                    }

                    status = "CSV сохранён. " +
                            "Тренировок: ${workouts.size}, " +
                            "подходов: $exportedSets."
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    android.util.Log.e(
                        "MyRhythmExport",
                        "Ошибка экспорта CSV",
                        error
                    )

                    status = "Не удалось записать CSV. " +
                            "Выбери другую папку и повтори. " +
                            "В выбранной папке мог остаться неполный файл."
                } finally {
                    exporting = false
                }
            }
        }
    }

    Column {
        OutlinedButton(
            onClick = {
                try {
                    selectingFile = true
                    status = ""

                    createDocument.launch(
                        "myrhythm_history_${todayKey()}.csv"
                    )
                } catch (_: Exception) {
                    selectingFile = false
                    status = "Не удалось открыть окно сохранения."
                }
            },
            enabled = !exporting &&
                    !selectingFile &&
                    !vm.loading &&
                    !vm.busy &&
                    !vm.loadError &&
                    vm.data.workouts.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (exporting) {
                    "Сохраняем CSV…"
                } else {
                    "Экспорт истории в CSV"
                }
            )
        }

        if (vm.data.workouts.isEmpty()) {
            Text(
                text = "Для экспорта сначала сохрани тренировку.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (status.isNotBlank()) {
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
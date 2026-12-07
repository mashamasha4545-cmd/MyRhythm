package com.example.myrhythm

private fun csvCell(value: String): String {
    // Не даём названиям превращаться в формулы Excel.
    val firstCharacter = value.trimStart().firstOrNull()

    val safeValue = if (
        firstCharacter in listOf('=', '+', '-', '@') ||
        value.startsWith('\t') ||
        value.startsWith('\r')
    ) {
        "'$value"
    } else {
        value
    }

    return "\"" + safeValue.replace("\"", "\"\"") + "\""
}

fun workoutsToCsv(workouts: List<WorkoutEntry>): String {
    return buildString {
        // Помогает Excel правильно распознать русский текст.
        append('\uFEFF')

        append(
            listOf(
                "Дата",
                "Тренировка",
                "Упражнение",
                "Подход",
                "Вес, кг",
                "Повторы"
            ).joinToString(";") { csvCell(it) }
        )

        append("\r\n")

        workouts.sortedBy { it.date }.forEach { workout ->
            workout.exercises.forEach { exercise ->
                exercise.sets.forEachIndexed { index, entry ->
                    val row = listOf(
                        workout.date,
                        workout.name,
                        exercise.name,
                        (index + 1).toString(),
                        entry.weight.replace('.', ','),
                        entry.reps
                    )

                    append(
                        row.joinToString(";") {
                            csvCell(it)
                        }
                    )

                    append("\r\n")
                }
            }
        }
    }
}
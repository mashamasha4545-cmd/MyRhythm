package com.example.myrhythm

import org.junit.Assert.*
import org.junit.Test

class ValidationTest {

    @Test
    fun decimalCommaIsAccepted() {
        assertEquals(
            12.5,
            number(" 12,5 ")!!,
            0.0001
        )
    }

    @Test
    fun nonFiniteWeightIsRejected() {
        assertNull(number("NaN"))
        assertNull(number("Infinity"))
    }

    @Test
    fun setRejectsNegativeWeight() {
        assertFalse(
            validSet(
                SetEntry(
                    weight = "-5",
                    reps = "12"
                )
            )
        )
    }

    @Test
    fun setChecksRepetitionBoundaries() {
        assertFalse(validSet(SetEntry(reps = "0")))
        assertTrue(validSet(SetEntry(reps = "1")))
        assertTrue(validSet(SetEntry(reps = "1000")))
        assertFalse(validSet(SetEntry(reps = "1001")))
    }

    @Test
    fun planRequiresNameAndExercises() {
        val exercise = ExercisePlan(name = "Тяга")

        assertFalse(
            validPlan(
                WorkoutPlan(
                    name = "",
                    exercises = listOf(exercise)
                )
            )
        )

        assertFalse(
            validPlan(
                WorkoutPlan(
                    name = "Спина",
                    exercises = emptyList()
                )
            )
        )

        assertTrue(
            validPlan(
                WorkoutPlan(
                    name = "Спина",
                    exercises = listOf(exercise)
                )
            )
        )
    }

    @Test
    fun planRejectsTooManySets() {
        val plan = WorkoutPlan(
            name = "Спина",
            exercises = listOf(
                ExercisePlan(
                    name = "Тяга",
                    sets = "21"
                )
            )
        )

        assertFalse(validPlan(plan))
    }

    @Test
    fun workoutRejectsExerciseWithoutSets() {
        val workout = WorkoutEntry(
            name = "Спина",
            date = "2026-12-07",
            exercises = listOf(
                ExerciseEntry(
                    name = "Тяга",
                    sets = emptyList()
                )
            )
        )

        assertFalse(validWorkout(workout))
    }
}
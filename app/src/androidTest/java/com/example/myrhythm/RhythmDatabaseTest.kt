package com.example.myrhythm

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RhythmDatabaseTest {

    private lateinit var database: RhythmDatabase
    private lateinit var dao: RhythmDao

    @Before
    fun createDatabase() {
        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        database = Room.inMemoryDatabaseBuilder(
            context,
            RhythmDatabase::class.java
        ).build()

        dao = database.rhythmDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun sampleData(): AppData {
        return AppData(
            goal = 12,
            plans = listOf(
                WorkoutPlan(
                    id = "plan-1",
                    name = "Спина",
                    day = 0,
                    exercises = listOf(
                        ExercisePlan(
                            id = "plan-exercise-1",
                            name = "Тяга",
                            sets = "3",
                            reps = "12",
                            weight = "25",
                            rest = "120"
                        )
                    )
                )
            ),
            workouts = listOf(
                WorkoutEntry(
                    id = "workout-1",
                    name = "Спина",
                    date = "2026-12-07",
                    exercises = listOf(
                        ExerciseEntry(
                            id = "workout-exercise-1",
                            name = "Тяга",
                            sets = listOf(
                                SetEntry(
                                    id = "set-1",
                                    weight = "25",
                                    reps = "12"
                                ),
                                SetEntry(
                                    id = "set-2",
                                    weight = "27.5",
                                    reps = "10"
                                )
                            )
                        )
                    )
                )
            )
        )
    }

    @Test
    fun savesAndReadsEntireWorkout() {
        val original = sampleData()

        dao.saveData(original)

        assertEquals(original, dao.readData())
    }

    @Test
    fun repeatedInitializationDoesNotOverwriteData() {
        val original = sampleData()

        dao.initializeIfNeeded(original)

        dao.initializeIfNeeded(
            AppData(
                goal = 99,
                plans = emptyList(),
                workouts = emptyList()
            )
        )

        assertEquals(original, dao.readData())
    }

    @Test
    fun deletingWorkoutRemovesItsExercisesAndSets() {
        val original = sampleData()
        dao.saveData(original)

        dao.saveData(
            original.copy(workouts = emptyList())
        )

        assertTrue(dao.workouts().isEmpty())
        assertTrue(dao.workoutExercises().isEmpty())
        assertTrue(dao.workoutSets().isEmpty())

        // Удаление истории не должно удалять планы.
        assertEquals(original.plans, dao.readData().plans)
    }

    @Test
    fun deletingPlanRemovesItsExercisesButKeepsHistory() {
        val original = sampleData()
        dao.saveData(original)

        dao.saveData(
            original.copy(plans = emptyList())
        )

        assertTrue(dao.plans().isEmpty())
        assertTrue(dao.planExercises().isEmpty())

        assertEquals(
            original.workouts,
            dao.readData().workouts
        )
    }

    @Test
    fun failedSaveRollsBackPreviousData() {
        val original = sampleData()
        dao.saveData(original)

        // Два плана с одинаковым первичным ключом:
        // сохранение обязано завершиться ошибкой.
        val invalid = original.copy(
            plans = listOf(
                original.plans.first(),
                original.plans.first()
            )
        )

        var failed = false

        try {
            dao.saveData(invalid)
        } catch (_: Exception) {
            failed = true
        }

        assertTrue(
            "Ожидалась ошибка повторного первичного ключа",
            failed
        )

        // Несмотря на DELETE в начале saveData(),
        // транзакция должна восстановить старые записи.
        assertEquals(original, dao.readData())
    }

    @Test
    fun localSaveMarksDataAsPendingForSync() {
        val original = sampleData()

        dao.saveData(original)

        dao.ensureSyncState(
            hasExistingData = false
        )

        val previousRevision =
            dao.syncState()!!.localRevision

        dao.saveLocal(
            original.copy(goal = 15)
        )

        val state = dao.syncState()!!

        assertTrue(state.dirty)
        assertNotEquals(
            previousRevision,
            state.localRevision
        )

        assertEquals(15, dao.readData().goal)
    }

    @Test
    fun acceptingCloudUpdatesDataAndClearsPendingFlag() {
        dao.saveData(sampleData())
        dao.ensureSyncState(hasExistingData = true)

        val cloudData = sampleData().copy(goal = 18)

        dao.acceptCloud(
            data = cloudData,
            revision = "server-revision-1"
        )

        val state = dao.syncState()!!

        assertEquals(cloudData, dao.readData())
        assertFalse(state.dirty)
        assertEquals(
            "server-revision-1",
            state.baseRevision
        )
        assertEquals(
            "server-revision-1",
            state.localRevision
        )
    }
}
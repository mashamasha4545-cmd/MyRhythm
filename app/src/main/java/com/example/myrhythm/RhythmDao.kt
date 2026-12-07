package com.example.myrhythm

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
abstract class RhythmDao {

    @Query("SELECT * FROM settings WHERE id = 1")
    abstract fun settings(): SettingsEntity?

    @Query("SELECT * FROM plans ORDER BY position")
    abstract fun plans(): List<PlanEntity>

    @Query("SELECT * FROM plan_exercises ORDER BY position")
    abstract fun planExercises(): List<PlanExerciseEntity>

    @Query("SELECT * FROM workouts ORDER BY position")
    abstract fun workouts(): List<WorkoutEntity>

    @Query("SELECT * FROM workout_exercises ORDER BY position")
    abstract fun workoutExercises(): List<WorkoutExerciseEntity>

    @Query("SELECT * FROM workout_sets ORDER BY position")
    abstract fun workoutSets(): List<WorkoutSetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract fun putSettings(value: SettingsEntity)

    @Insert
    abstract fun insertPlans(values: List<PlanEntity>)

    @Insert
    abstract fun insertPlanExercises(values: List<PlanExerciseEntity>)

    @Insert
    abstract fun insertWorkouts(values: List<WorkoutEntity>)

    @Insert
    abstract fun insertWorkoutExercises(
        values: List<WorkoutExerciseEntity>
    )

    @Insert
    abstract fun insertWorkoutSets(values: List<WorkoutSetEntity>)

    // Дочерние упражнения удаляются по внешним ключам.
    @Query("DELETE FROM plans")
    abstract fun clearPlans()

    @Query("DELETE FROM workouts")
    abstract fun clearWorkouts()

    @Transaction
    open fun readData(): AppData {
        val savedSettings = checkNotNull(settings()) {
            "База данных ещё не инициализирована"
        }

        val exercisesByPlan = planExercises().groupBy {
            it.planId
        }

        val exercisesByWorkout = workoutExercises().groupBy {
            it.workoutId
        }

        val setsByExercise = workoutSets().groupBy {
            it.exerciseId
        }

        val savedPlans = plans().map { plan ->
            WorkoutPlan(
                id = plan.id,
                name = plan.name,
                day = plan.day,
                exercises = exercisesByPlan[plan.id]
                    .orEmpty()
                    .map { exercise ->
                        ExercisePlan(
                            id = exercise.id,
                            name = exercise.name,
                            sets = exercise.sets,
                            reps = exercise.reps,
                            weight = exercise.weight,
                            rest = exercise.rest
                        )
                    }
            )
        }

        val savedWorkouts = workouts().map { workout ->
            WorkoutEntry(
                id = workout.id,
                name = workout.name,
                date = workout.date,
                exercises = exercisesByWorkout[workout.id]
                    .orEmpty()
                    .map { exercise ->
                        ExerciseEntry(
                            id = exercise.id,
                            name = exercise.name,
                            sets = setsByExercise[exercise.id]
                                .orEmpty()
                                .map { entry ->
                                    SetEntry(
                                        id = entry.id,
                                        weight = entry.weight,
                                        reps = entry.reps
                                    )
                                }
                        )
                    }
            )
        }

        return AppData(
            goal = savedSettings.goal,
            plans = savedPlans,
            workouts = savedWorkouts
        )
    }

    @Transaction
    open fun saveData(data: AppData) {
        require(data.goal in 1..100)

        clearPlans()
        clearWorkouts()

        insertPlans(
            data.plans.mapIndexed { index, plan ->
                PlanEntity(
                    id = plan.id,
                    name = plan.name,
                    day = plan.day,
                    position = index
                )
            }
        )

        insertPlanExercises(
            data.plans.flatMap { plan ->
                plan.exercises.mapIndexed { index, exercise ->
                    PlanExerciseEntity(
                        id = exercise.id,
                        planId = plan.id,
                        name = exercise.name,
                        sets = exercise.sets,
                        reps = exercise.reps,
                        weight = exercise.weight,
                        rest = exercise.rest,
                        position = index
                    )
                }
            }
        )

        insertWorkouts(
            data.workouts.mapIndexed { index, workout ->
                WorkoutEntity(
                    id = workout.id,
                    name = workout.name,
                    date = workout.date,
                    position = index
                )
            }
        )

        insertWorkoutExercises(
            data.workouts.flatMap { workout ->
                workout.exercises.mapIndexed { index, exercise ->
                    WorkoutExerciseEntity(
                        id = exercise.id,
                        workoutId = workout.id,
                        name = exercise.name,
                        position = index
                    )
                }
            }
        )

        insertWorkoutSets(
            data.workouts.flatMap { workout ->
                workout.exercises.flatMap { exercise ->
                    exercise.sets.mapIndexed { index, entry ->
                        WorkoutSetEntity(
                            id = entry.id,
                            exerciseId = exercise.id,
                            weight = entry.weight,
                            reps = entry.reps,
                            position = index
                        )
                    }
                }
            }
        )

        // Наличие этой строки означает успешную инициализацию.
        // Она сохраняется в одной транзакции со всеми данными.
        putSettings(
            SettingsEntity(goal = data.goal)
        )
    }

    @Transaction
    open fun initializeIfNeeded(initialData: AppData) {
        if (settings() == null) {
            saveData(initialData)
        }
    }

    @Query("SELECT * FROM sync_state WHERE id = 1")
    abstract fun syncState(): SyncStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract fun putSyncState(value: SyncStateEntity)

    // Данные и отметка об изменениях сохраняются вместе.
    @Transaction
    open fun saveLocal(data: AppData) {
        val previousState = checkNotNull(syncState()) {
            "Состояние синхронизации не инициализировано"
        }

        saveData(data)

        putSyncState(
            previousState.copy(
                localRevision = newId(),
                dirty = true
            )
        )
    }

    // Записываем подтверждённый сервером снимок и его версию.
    @Transaction
    open fun acceptCloud(
        data: AppData,
        revision: String
    ) {
        saveData(data)

        putSyncState(
            SyncStateEntity(
                baseRevision = revision,
                localRevision = revision,
                dirty = false
            )
        )
    }

    @Transaction
    open fun ensureSyncState(hasExistingData: Boolean) {
        if (syncState() == null) {
            putSyncState(
                SyncStateEntity(
                    baseRevision = null,
                    localRevision = newId(),
                    dirty = hasExistingData
                )
            )
        }
    }
}
package com.example.myrhythm

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import java.util.concurrent.Executors

class RhythmViewModel(
    application: Application,
    private val ownerKey: String
) : AndroidViewModel(application) {
    var data by mutableStateOf(AppData())
        private set
    var loading by mutableStateOf(true)
        private set
    var busy by mutableStateOf(false)
        private set
    var loadError by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
    var screen by mutableStateOf("home")
    var planDraft by mutableStateOf<WorkoutPlan?>(null)
    var workoutDraft by mutableStateOf<WorkoutEntry?>(null)
    var history by mutableStateOf(false)
    var openedWorkout by mutableStateOf<WorkoutEntry?>(null)
    var selectedDate by mutableStateOf(todayKey())

    var syncing by mutableStateOf(false)
        private set

    var syncStatus by mutableStateOf(
        if (ownerKey == "guest") {
            "Гостевой режим: данные только на устройстве"
        } else {
            "Облачная синхронизация ещё не выполнена"
        }
    )
        private set

    @Volatile private var cleared = false

    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val repository = RhythmRepository(
        application,
        ownerKey
    )

    private var loadStarted = false

    init { load() }

    fun load() {
        if (cleared || loading && loadStarted) return
        loadStarted = true
        if (busy || syncing) return

        loading = true

        worker.execute {
            val result = runCatching {
                repository.load()
            }

            main.post {
                if (cleared) return@post
                loading = false
                loadError = result.isFailure

                result.onSuccess {
                    data = it

                    // Сначала показываем Room,
                    // затем пробуем обменяться с сервером.
                    syncCloud()
                }.onFailure { error ->
                    android.util.Log.e(
                        "MyRhythmDatabase",
                        "Ошибка загрузки",
                        error
                    )

                    message = "Не удалось загрузить локальную базу. " +
                            "Повтори попытку."
                }
            }
        }
    }

    private fun persist(
        next: AppData,
        after: () -> Unit
    ) {
        if (cleared) return
        if (syncing) {
            message = "Дождись завершения синхронизации и повтори сохранение."
            return
        }

        if (busy || loading || loadError) return

        busy = true

        worker.execute {
            val result = runCatching {
                repository.save(next)
            }

            main.post {
                if (cleared) return@post
                busy = false

                result.onSuccess {
                    data = next
                    after()

                    // Локальное сохранение уже выполнено.
                    syncCloud()
                }.onFailure { error ->
                    android.util.Log.e(
                        "MyRhythmDatabase",
                        "Ошибка сохранения",
                        error
                    )

                    message = "Не удалось сохранить данные на устройстве."
                }
            }
        }
    }

    fun syncCloud() {
        if (cleared) return
        if (ownerKey == "guest") return
        if (busy || loading || loadError || syncing) return

        syncing = true
        syncStatus = "Синхронизация…"

        worker.execute {
            val result = runCatching {
                repository.sync()
            }

            main.post {
                if (cleared) return@post
                syncing = false

                result.onSuccess { syncedData ->
                    data = syncedData

                    openedWorkout = openedWorkout?.let { opened ->
                        syncedData.workouts.find {
                            it.id == opened.id
                        }
                    }

                    syncStatus = "Данные синхронизированы"
                }.onFailure { error ->
                    android.util.Log.e(
                        "MyRhythmSync",
                        "Ошибка синхронизации",
                        error
                    )

                    syncStatus = if (error is SyncConflictException) {
                        error.message ?: "Конфликт версий"
                    } else {
                        "Не удалось синхронизировать. " +
                                "Локальные записи сохранены. " +
                                "Проверь интернет и повтори."
                    }
                }
            }
        }
    }

    fun navigate(destination: String) { screen = destination; openedWorkout = null }
    fun editPlan(plan: WorkoutPlan = WorkoutPlan()) { planDraft = plan; navigate("create") }
    fun updateExercise(id: String, update: (ExercisePlan) -> ExercisePlan) {
        planDraft = planDraft?.let { plan -> plan.copy(exercises = plan.exercises.map { if (it.id == id) update(it) else it }) }
    }
    fun savePlan() {
        val plan = planDraft ?: return
        if (!validPlan(plan)) {
            message = "Заполни названия. Подходы: 1–20, повторы: 1–1000, вес: от 0, отдых: 1–3600 сек."
            return
        }
        val clean = plan.copy(name = plan.name.trim(), exercises = plan.exercises.map {
            it.copy(name = it.name.trim(), weight = it.weight.trim().replace(',', '.'))
        })
        val plans = if (data.plans.any { it.id == clean.id }) data.plans.map { if (it.id == clean.id) clean else it }
        else data.plans + clean
        persist(data.copy(plans = plans)) { planDraft = null; navigate("plan"); message = "План сохранён" }
    }
    fun startWorkout(plan: WorkoutPlan) {
        workoutDraft = WorkoutEntry(name = plan.name, exercises = plan.exercises.map { exercise ->
            ExerciseEntry(name = exercise.name, sets = List(exercise.sets.toInt()) {
                SetEntry(weight = exercise.weight, reps = exercise.reps)
            })
        })
        history = false
        navigate("journal")
    }
    fun updateWorkoutExercise(id: String, update: (ExerciseEntry) -> ExerciseEntry) {
        workoutDraft = workoutDraft?.let { draft -> draft.copy(exercises = draft.exercises.map {
            if (it.id == id) update(it) else it
        }) }
    }
    fun editWorkout(workout: WorkoutEntry) {
        if (workoutDraft != null) {
            message = "Сначала сохрани или отмени текущую запись."
            return
        }
        workoutDraft = workout
        history = false
        navigate("journal")
    }

    fun saveWorkout() {
        val workout = workoutDraft ?: return
        if (!validWorkout(workout)) {
            message = "В каждом упражнении нужен хотя бы один подход, вес от 0 и повторы от 1 до 1000."
            return
        }
        val clean = workout.copy(exercises = workout.exercises.map { exercise -> exercise.copy(
            sets = exercise.sets.map { it.copy(weight = it.weight.trim().replace(',', '.')) }
        ) })
        val updatedWorkouts = if (data.workouts.any { it.id == clean.id }) {
            data.workouts.map { if (it.id == clean.id) clean else it }
        } else {
            data.workouts + clean
        }
        persist(data.copy(workouts = updatedWorkouts)) {
            workoutDraft = null; openedWorkout = clean; history = true
            message = "Тренировка сохранена"
        }
    }
    fun saveGoal(goal: Int) {
        if (goal !in 1..100) { message = "Введи число от 1 до 100"; return }
        persist(data.copy(goal = goal)) { message = "Цель обновлена" }
    }
    override fun onCleared() {
        cleared = true
        worker.shutdown()
        super.onCleared()
    }
    // Удаление тренировочного плана
    fun deletePlan(planId: String) {
        val updatedPlans = data.plans.filter { it.id != planId }

        persist(data.copy(plans = updatedPlans)) {
            message = "План удалён"
        }
    }

    // Удаление сохранённой тренировки
    fun deleteWorkout(workoutId: String) {
        val updatedWorkouts = data.workouts.filter {
            it.id != workoutId
        }

        persist(data.copy(workouts = updatedWorkouts)) {
            openedWorkout = null
            message = "Тренировка удалена"
        }
    }
}

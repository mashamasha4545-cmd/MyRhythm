package com.example.myrhythm

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

data class ExercisePlan(
    val id: String = newId(),
    val name: String = "",
    val sets: String = "3",
    val reps: String = "12",
    val weight: String = "0",
    val rest: String = "120"
)

data class WorkoutPlan(
    val id: String = newId(),
    val name: String = "",
    val day: Int = 0,
    val exercises: List<ExercisePlan> = listOf(ExercisePlan())
)

data class SetEntry(val id: String = newId(), val weight: String = "0", val reps: String = "12")
data class ExerciseEntry(val id: String = newId(), val name: String, val sets: List<SetEntry>)
data class WorkoutEntry(
    val id: String = newId(),
    val name: String,
    val date: String = todayKey(),
    val exercises: List<ExerciseEntry>
)
data class AppData(
    val goal: Int = 12,
    val plans: List<WorkoutPlan> = initialPlans(),
    val workouts: List<WorkoutEntry> = emptyList()
)

val weekDays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
val russianLocale: Locale = Locale.forLanguageTag("ru-RU")
fun todayKey(): String = dateKey(Calendar.getInstance())
fun dateKey(calendar: Calendar): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
fun readableDate(key: String): String {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(key) ?: return key
    return SimpleDateFormat("d MMMM yyyy", russianLocale).format(date)
}
fun number(value: String): Double? = value.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
fun validSet(set: SetEntry): Boolean = number(set.weight)?.let { it >= 0 } == true &&
    set.reps.toIntOrNull()?.let { it in 1..1000 } == true
fun validPlan(plan: WorkoutPlan): Boolean = plan.name.isNotBlank() && plan.exercises.isNotEmpty() &&
    plan.exercises.all { exercise ->
        exercise.name.isNotBlank() && exercise.sets.toIntOrNull()?.let { it in 1..20 } == true &&
            exercise.reps.toIntOrNull()?.let { it in 1..1000 } == true &&
            number(exercise.weight)?.let { it >= 0 } == true &&
            exercise.rest.toIntOrNull()?.let { it in 1..3600 } == true
    }
fun validWorkout(workout: WorkoutEntry): Boolean = workout.exercises.isNotEmpty() &&
    workout.exercises.all { it.sets.isNotEmpty() && it.sets.all(::validSet) }
fun initialPlans(): List<WorkoutPlan> = listOf(
    WorkoutPlan(name = "Ягодицы", day = 0, exercises = listOf(
        ExercisePlan(name = "Румынская тяга", weight = "25"),
        ExercisePlan(name = "Ягодичный мост", sets = "4", weight = "70"),
        ExercisePlan(name = "Болгарские выпады", weight = "8")
    )),
    WorkoutPlan(name = "Верх тела", day = 2, exercises = listOf(
        ExercisePlan(name = "Тяга сверху", weight = "35"),
        ExercisePlan(name = "Горизонтальная тяга", weight = "25"),
        ExercisePlan(name = "Жим на грудь", weight = "25"),
        ExercisePlan(name = "Разведения гантелей в стороны", weight = "5")
    )),
    WorkoutPlan(name = "Ягодицы и ноги", day = 4, exercises = listOf(
        ExercisePlan(name = "Ягодичный мост", sets = "4", weight = "70"),
        ExercisePlan(name = "Жим ногами", weight = "60"),
        ExercisePlan(name = "Разведение ног", reps = "20", weight = "50")
    ))
)

private fun <T> JSONArray.toList(convert: (JSONObject) -> T): List<T> =
    (0 until length()).map { convert(getJSONObject(it)) }
private fun <T> List<T>.json(convert: (T) -> JSONObject): JSONArray =
    JSONArray().also { array -> forEach { array.put(convert(it)) } }

fun AppData.encode(): String = JSONObject().apply {
    put("version", 1)
    put("goal", goal)
    put("plans", plans.json { plan -> JSONObject().apply {
        put("id", plan.id); put("name", plan.name); put("day", plan.day)
        put("exercises", plan.exercises.json { exercise -> JSONObject().apply {
            put("id", exercise.id); put("name", exercise.name); put("sets", exercise.sets)
            put("reps", exercise.reps); put("weight", exercise.weight); put("rest", exercise.rest)
        } })
    } })
    put("workouts", workouts.json { workout -> JSONObject().apply {
        put("id", workout.id); put("name", workout.name); put("date", workout.date)
        put("exercises", workout.exercises.json { exercise -> JSONObject().apply {
            put("id", exercise.id); put("name", exercise.name)
            put("sets", exercise.sets.json { set -> JSONObject().apply {
                put("id", set.id); put("weight", set.weight); put("reps", set.reps)
            } })
        } })
    } })
}.toString()

fun decodeData(text: String): AppData {
    val root = JSONObject(text)
    require(root.getInt("version") == 1) { "Неподдерживаемая версия данных" }
    val goal = root.getInt("goal")
    require(goal in 1..100)
    return AppData(goal, root.getJSONArray("plans").toList { plan ->
        WorkoutPlan(plan.getString("id"), plan.getString("name"), plan.getInt("day"),
            plan.getJSONArray("exercises").toList { exercise ->
                ExercisePlan(exercise.getString("id"), exercise.getString("name"),
                    exercise.getString("sets"), exercise.getString("reps"),
                    exercise.getString("weight"), exercise.getString("rest"))
            })
    }, root.getJSONArray("workouts").toList { workout ->
        WorkoutEntry(workout.getString("id"), workout.getString("name"), workout.getString("date"),
            workout.getJSONArray("exercises").toList { exercise ->
                ExerciseEntry(exercise.getString("id"), exercise.getString("name"),
                    exercise.getJSONArray("sets").toList { set ->
                        SetEntry(set.getString("id"), set.getString("weight"), set.getString("reps"))
                    })
            })
    })
}

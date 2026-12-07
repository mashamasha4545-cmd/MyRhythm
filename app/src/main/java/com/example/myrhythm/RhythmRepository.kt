package com.example.myrhythm

import android.content.Context
import android.util.AtomicFile
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import java.util.concurrent.TimeUnit

class SyncConflictException(message: String) :
    IllegalStateException(message)

private data class CloudExchange(
    val payload: String,
    val revision: String
)

class RhythmRepository(
    context: Context,
    private val ownerKey: String
) {

    private val appContext = context.applicationContext

    private val dao = RhythmDatabase
        .get(context, ownerKey)
        .rhythmDao()

    private val legacyFile = AtomicFile(
        File(
            context.applicationContext.filesDir,
            if (ownerKey == "guest") {
                "my_rhythm.json"
            } else {
                "my_rhythm_$ownerKey.json"
            }
        )
    )

    // Все методы вызываются последовательно в фоновом потоке.
    fun load(): AppData {
        val hadDatabase = dao.settings() != null
        var hadLegacyFile = false

        if (!hadDatabase) {
            val baseFile = legacyFile.baseFile
            val backupFile = File(baseFile.path + ".bak")

            hadLegacyFile =
                baseFile.exists() || backupFile.exists()

            val initialData = if (hadLegacyFile) {
                val text = legacyFile.openRead()
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }

                decodeData(text)
            } else {
                AppData()
            }

            validateData(initialData)
            dao.initializeIfNeeded(initialData)
        }

        // Старую базу считаем ценной локальной версией.
        // Новое устройство со стартовыми примерами —
        // ещё не изменённой локальной базой.
        dao.ensureSyncState(
            hasExistingData = hadDatabase || hadLegacyFile
        )

        return dao.readData()
    }

    fun save(data: AppData) {
        validateData(data)
        dao.saveLocal(data)
    }

    fun sync(): AppData {
        if (ownerKey == "guest") {
            return dao.readData()
        }

        checkCurrentUser()

        val localData = dao.readData()
        val localPayload = localData.encode()

        val state = checkNotNull(dao.syncState()) {
            "Сначала необходимо загрузить локальную базу"
        }

        // Снимок хранится одним документом.
        // Ограничиваем размер с запасом под остальные поля.
        require(
            localPayload.toByteArray(Charsets.UTF_8).size < 800_000
        ) {
            "История слишком велика для синхронизации одним документом"
        }

        val document = FirebaseFirestore.getInstance()
            .collection("users")
            .document(ownerKey)
            .collection("sync")
            .document("app")

        val task = FirebaseFirestore.getInstance()
            .runTransaction { transaction ->
                checkCurrentUser()

                val snapshot = transaction.get(document)

                if (!snapshot.exists()) {
                    // Если облако раньше было, его исчезновение
                    // не считаем разрешением создать всё заново.
                    if (state.baseRevision != null) {
                        throw SyncConflictException(
                            "Облачный документ удалён. " +
                                    "Локальные данные сохранены."
                        )
                    }

                    transaction.set(
                        document,
                        mapOf(
                            "formatVersion" to 1,
                            "revision" to state.localRevision,
                            "payload" to localPayload,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    CloudExchange(
                        payload = localPayload,
                        revision = state.localRevision
                    )
                } else {
                    val remoteRevision = checkNotNull(
                        snapshot.getString("revision")
                    ) {
                        "В облаке отсутствует номер версии"
                    }

                    val remotePayload = checkNotNull(
                        snapshot.getString("payload")
                    ) {
                        "В облаке отсутствуют данные"
                    }

                    require(
                        snapshot.getLong("formatVersion") == 1L
                    ) {
                        "Неподдерживаемый формат облачных данных"
                    }

                    when {
                        // Предыдущая отправка могла завершиться,
                        // хотя устройство не успело получить ответ.
                        remoteRevision == state.localRevision -> {
                            CloudExchange(
                                remotePayload,
                                remoteRevision
                            )
                        }

                        !state.dirty -> {
                            // Локальных изменений нет:
                            // берём актуальную серверную версию.
                            CloudExchange(
                                remotePayload,
                                remoteRevision
                            )
                        }

                        state.baseRevision == remoteRevision -> {
                            // Облако не изменилось с момента
                            // последнего успешного обмена.
                            transaction.set(
                                document,
                                mapOf(
                                    "formatVersion" to 1,
                                    "revision" to state.localRevision,
                                    "payload" to localPayload,
                                    "updatedAt" to
                                            FieldValue.serverTimestamp()
                                )
                            )

                            CloudExchange(
                                localPayload,
                                state.localRevision
                            )
                        }

                        else -> {
                            throw SyncConflictException(
                                "Локальные и облачные данные отличаются. " +
                                        "Автоматическая замена остановлена. " +
                                        "Обе версии сохранены."
                            )
                        }
                    }
                }
            }

        // Ожидаем только в фоновом потоке.
        // При тайм-ауте локальные изменения остаются pending.
        // Сама сетевая операция может завершиться позже;
        // localRevision позволяет распознать её при повторе.
        val exchange = try {
            Tasks.await(task, 15, TimeUnit.SECONDS)
        } catch (error: Exception) {
            var cause: Throwable? = error

            while (cause != null) {
                if (cause is SyncConflictException) {
                    throw cause
                }
                cause = cause.cause
            }

            throw error
        }

        checkCurrentUser()

        val cloudData = decodeData(exchange.payload)
        validateData(cloudData)

        // Локальная страховочная копия перед заменой данных облачным снимком.
        if (localPayload != exchange.payload) {
            val backup = AtomicFile(File(appContext.filesDir, "before_cloud_$ownerKey.json"))
            val output = backup.startWrite()
            try {
                output.write(localPayload.toByteArray(Charsets.UTF_8))
                backup.finishWrite(output)
            } catch (error: Exception) {
                backup.failWrite(output)
                throw error
            }
        }

        dao.acceptCloud(
            data = cloudData,
            revision = exchange.revision
        )

        return cloudData
    }

    private fun checkCurrentUser() {
        check(
            FirebaseAuth.getInstance().currentUser?.uid == ownerKey
        ) {
            "Аккаунт изменился. Открой приложение заново."
        }
    }

    private fun validateData(data: AppData) {
        require(data.goal in 1..100)

        require(
            data.plans.all { it.day in 0..6 }
        ) {
            "Обнаружен неверный день недели"
        }
    }
}
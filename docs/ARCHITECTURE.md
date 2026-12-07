# Архитектура и данные

MVVM: Compose показывает состояние ViewModel и вызывает её действия. ViewModel проверяет ввод и обращается к Repository. Repository работает с Room через DAO и обменивается снимком с Cloud Firestore. Ввод-вывод выполняется в фоновом потоке, UI обновляется в основном.

```mermaid
flowchart TD
  UI[Compose экраны] --> VM[RhythmViewModel]
  VM --> R[RhythmRepository]
  R --> DAO[RhythmDao / Room]
  R --> F[Cloud Firestore]
```

Авторизацию обслуживает отдельный AuthViewModel и Firebase Authentication. FCM отвечает за удалённые push, WorkManager — за локальные напоминания. Это разные механизмы.

```mermaid
erDiagram
  plans ||--o{ plan_exercises : contains
  workouts ||--o{ workout_exercises : contains
  workout_exercises ||--o{ workout_sets : contains
```

plans: id, name, day, position. plan_exercises: id, planId, name, sets, reps, weight, rest, position. workouts: id, name, date, position. workout_exercises: id, workoutId, name, position. workout_sets: id, exerciseId, weight, reps, position. settings содержит месячную цель; sync_state — состояние обмена и ревизии. Полный состав и типы полей зафиксированы в app/schemas.

Дочерние строки связаны внешними ключами с каскадным удалением. Сохранение снимка и чтение связанных данных выполняются транзакциями. История не зависит от существования исходного плана: удаление плана не удаляет выполненные тренировки.

На каждого ownerKey создаётся отдельная локальная база. Файл лежит в приватном каталоге databases приложения; имя включает хеш идентификатора. Исходный JSON импортируется при первой инициализации и не удаляется. Перед принятием отличающегося облачного снимка создаётся локальная страховочная копия before_cloud_<ownerKey>.json.

Firestore хранит снимок пользователя по пути users/{uid}/sync/app. Для доступа требуется совпадение uid авторизованного пользователя с владельцем. Обмен проверяет ревизию, чтобы обнаружить независимые изменения. Ограничение размера снимка в коде — 800 000 байт; масштабирование на большие журналы потребует раздельных документов.

Room обеспечивает работу без сети. Синхронизация после возвращения сети выполняется при следующем запуске или нажатии кнопки. Проверка двух устройств обязательна: текст статуса сам по себе не доказывает восстановление с сервера.

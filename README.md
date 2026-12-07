# MyRhythm — Мой ритм

Android-приложение для планирования тренировок и ведения журнала. Kotlin, Jetpack Compose, MVVM, Room, Firebase Authentication, Cloud Firestore, FCM и WorkManager.

## Возможности

- Регистрация, вход, восстановление пароля и гостевой режим.
- Создание, просмотр, изменение и удаление планов и записей тренировок.
- Поиск, фильтрация истории и сортировка; календарь и месячная цель.
- Аватар из галереи или камеры; экспорт тренировок в CSV.
- Локальные ежедневные напоминания с выбором времени и текста; push через FCM.
- Локальная Room и обмен данными с Firestore для зарегистрированного пользователя.

## Запуск

1. Распакуйте проект в отдельную папку, откройте её в Android Studio.
2. Установите Android SDK 37. Проект содержит Gradle Wrapper 9.6.0; daemon JVM настроена на Java 25 в gradle/gradle-daemon-jvm.properties. Java 11 в compileOptions обозначает уровень исходного кода, а не JVM для запуска Gradle.
3. Дождитесь Gradle Sync. local.properties с путём SDK создаётся на вашем компьютере.
4. Проверьте конфигурацию своего Firebase: Android applicationId com.example.myrhythm, app/google-services.json, Email/Password в Authentication и базу Cloud Firestore.
5. Установите правила из firestore.rules в консоли Firebase. Сам файл в проекте правила на сервере не меняет.
6. Выберите эмулятор с Google Play Services либо телефон Android 7.0+ и нажмите Run. Для уведомлений разрешите их показ.

Не удаляйте установленное приложение и не очищайте его данные ради проверки: это удаляет локальную Room. Обновляйте APK с прежним applicationId и подписью.

## Проверки и APK

Из корня проекта в терминале Windows:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
.\gradlew.bat assembleDebug
```

Для второго запуска нужен работающий эмулятор/телефон. APK ищите в app/build/outputs/apk/debug либо через ссылку locate в Android Studio после сборки.

В исходном загруженном архиве отчёты подтверждают 7 модульных и 7 интеграционных тестов без ошибок. После изменений в этой копии сборку и тесты необходимо повторить: Android SDK в среде проверки отсутствует. Новый APK в этот архив не включён.

## Структура

Исходники находятся в app/src/main/java/com/example/myrhythm. *Screen.kt и UiComponents.kt — интерфейс; AuthViewModel и RhythmViewModel — состояние и действия; RhythmRepository — хранение и обмен с сервером; RhythmDao, RhythmEntities и RhythmDatabase — Room. Модели и проверки ввода — в Models.kt (см. фактические имена файлов в пакете). Тесты: app/src/test и app/src/androidTest. Экспортированные схемы Room — app/schemas.

## Ограничения

Синхронизация запускается при загрузке, сохранении и вручную. Фоновая отправка сразу после восстановления сети не реализована. При независимых изменениях двух устройств обмен останавливается с сообщением о конфликте; автоматического слияния нет. Аватар и настройки напоминаний остаются локальными. Время WorkManager приблизительное. Черновики переживают поворот экрана, но не гарантированно уничтожение процесса. Google-вход, тёмная тема и публикация в магазине в эту версию не включены.

Подробнее: docs/ARCHITECTURE.md, docs/MANUAL_TESTS.md, docs/REVIEW.md, docs/DEFENSE.md.

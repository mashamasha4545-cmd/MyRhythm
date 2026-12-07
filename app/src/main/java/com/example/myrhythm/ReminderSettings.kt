package com.example.myrhythm

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Composable
fun ReminderSettings() {
    val context = LocalContext.current

    var enabled by remember {
        mutableStateOf(ReminderScheduler.isEnabled(context))
    }

    var hour by remember {
        mutableIntStateOf(ReminderScheduler.hour(context))
    }

    var minute by remember {
        mutableIntStateOf(ReminderScheduler.minute(context))
    }

    var status by remember {
        mutableStateOf("")
    }

    var reminderText by remember {
        mutableStateOf(ReminderScheduler.message(context))
    }

    fun updateEnabled(value: Boolean) {
        ReminderScheduler.setEnabled(context, value)
        enabled = value

        status = if (value) {
            "Ежедневное напоминание включено."
        } else {
            "Напоминание выключено."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            updateEnabled(true)
        } else {
            status = "Для напоминаний разреши уведомления " +
                    "в настройках Android."
        }
    }

    RhythmCard {
        Text(
            text = "Напоминания",
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            text = "Настройка для этого устройства.",
            style = MaterialTheme.typography.bodySmall
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Напоминать ежедневно",
                modifier = Modifier.weight(1f)
            )

            Switch(
                checked = enabled,
                onCheckedChange = { value ->
                    val needsPermission =
                        Build.VERSION.SDK_INT >=
                                Build.VERSION_CODES.TIRAMISU &&
                                androidx.core.content.ContextCompat
                                    .checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED

                    if (value && needsPermission) {
                        permissionLauncher.launch(
                            Manifest.permission.POST_NOTIFICATIONS
                        )
                    } else {
                        updateEnabled(value)
                    }
                }
            )
        }

        OutlinedButton(
            onClick = {
                TimePickerDialog(
                    context,
                    { _, selectedHour, selectedMinute ->
                        hour = selectedHour
                        minute = selectedMinute

                        ReminderScheduler.saveTime(
                            context,
                            hour,
                            minute
                        )

                        status = "Время сохранено."
                    },
                    hour,
                    minute,
                    true
                ).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Время: " + String.format(
                    Locale.getDefault(),
                    "%02d:%02d",
                    hour,
                    minute
                )
            )
        }

        Text(
            text = "Android может показать напоминание позже " +
                    "из-за режима энергосбережения.",
            style = MaterialTheme.typography.bodySmall
        )


        OutlinedTextField(
            value = reminderText,
            onValueChange = {
                if (it.length <= 300) {
                    reminderText = it
                }
            },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("Текст напоминания")
            },
            placeholder = {
                Text("Например: взять форму и сходить на тренировку")
            },
            minLines = 2,
            maxLines = 5,
            supportingText = {
                Text("${reminderText.length}/300")
            },
            isError = reminderText.isBlank()
        )

        OutlinedButton(
            onClick = {
                ReminderScheduler.saveMessage(
                    context,
                    reminderText
                )

                status = "Текст напоминания сохранён."
            },
            enabled = reminderText.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Сохранить текст")
        }



        TextButton(
            onClick = {
                status = if (
                    ReminderNotifications.show(context, test = true)
                ) {
                    "Тестовое уведомление отправлено в шторку."
                } else {
                    "Уведомления приложения или канал напоминаний " +
                            "отключены в Android."
                }
            }
        ) {
            Text("Проверить показ уведомления")
        }

        TextButton(
            onClick = {
                val intent = Intent(
                    Settings.ACTION_APP_NOTIFICATION_SETTINGS
                ).putExtra(
                    Settings.EXTRA_APP_PACKAGE,
                    context.packageName
                )

                context.startActivity(intent)
            }
        ) {
            Text("Настройки уведомлений Android")
        }

        if (status.isNotBlank()) {
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
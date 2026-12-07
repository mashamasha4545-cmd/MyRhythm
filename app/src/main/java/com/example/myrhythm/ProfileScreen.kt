package com.example.myrhythm

import android.content.Intent
import android.net.Uri
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import java.io.File

@Composable
fun ProfileScreen(vm: AuthViewModel) {
    val context = LocalContext.current

    var name by rememberSaveable(vm.ownerKey) {
        mutableStateOf(vm.displayName)
    }

    var logoutDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var cameraMessage by rememberSaveable {
        mutableStateOf("")
    }

    // Сохраняем информацию о незавершённой съёмке
    // при пересоздании экрана.
    var pendingPhotoPath by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var pendingPhotoUri by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var pendingPhotoOwner by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(vm.displayName) {
        name = vm.displayName
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )

                vm.saveAvatar(uri)
                cameraMessage = ""
            } catch (_: Exception) {
                vm.reportAvatarError()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingPhotoPath
        val uri = pendingPhotoUri
        val sameOwner = pendingPhotoOwner == vm.ownerKey

        val photoFile = path?.let { File(it) }

        if (
            success &&
            sameOwner &&
            uri != null &&
            photoFile != null &&
            photoFile.exists() &&
            photoFile.length() > 0
        ) {
            vm.saveAvatar(Uri.parse(uri))
            cameraMessage = "Фото сохранено."
        } else {
            photoFile?.delete()

            cameraMessage = if (success) {
                "Не удалось сохранить фотографию."
            } else {
                "Съёмка отменена. Прежний аватар сохранён."
            }
        }

        pendingPhotoPath = null
        pendingPhotoUri = null
        pendingPhotoOwner = null
    }

    ScreenColumn {
        ScreenHeading(
            title = "Профиль",
            subtitle = if (vm.guest) {
                "Гостевой режим"
            } else {
                "Твой аккаунт"
            }
        )

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val avatar = vm.avatarUri

            if (avatar == null) {
                Surface(
                    modifier = Modifier.size(112.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Box(
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = name.trim()
                                .firstOrNull()
                                ?.uppercaseChar()
                                ?.toString() ?: "Г",
                            style = MaterialTheme.typography.headlineLarge
                        )
                    }
                }
            } else {
                AndroidView(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape),
                    factory = { viewContext ->
                        ImageView(viewContext).apply {
                            scaleType = ImageView.ScaleType.CENTER_CROP
                            contentDescription = "Аватар пользователя"
                        }
                    },
                    update = { imageView ->
                        try {
                            imageView.setImageURI(
                                Uri.parse(avatar)
                            )
                        } catch (_: Exception) {
                            imageView.setImageDrawable(null)
                        }
                    }
                )
            }
        }

        OutlinedButton(
            onClick = {
                photoPicker.launch(arrayOf("image/*"))
            },
            enabled = !vm.busy && pendingPhotoPath == null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Выбрать аватар из галереи")
        }

        OutlinedButton(
            onClick = {
                var createdFile: File? = null

                try {
                    val directory = File(
                        context.filesDir,
                        "avatars"
                    )

                    check(
                        directory.isDirectory || directory.mkdirs()
                    ) {
                        "Не удалось создать папку фотографий"
                    }

                    val photoFile = File.createTempFile(
                        "avatar_",
                        ".jpg",
                        directory
                    )

                    createdFile = photoFile

                    val photoUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        photoFile
                    )

                    pendingPhotoPath = photoFile.absolutePath
                    pendingPhotoUri = photoUri.toString()
                    pendingPhotoOwner = vm.ownerKey
                    cameraMessage = ""

                    cameraLauncher.launch(photoUri)
                } catch (_: Exception) {
                    createdFile?.delete()

                    pendingPhotoPath = null
                    pendingPhotoUri = null
                    pendingPhotoOwner = null

                    cameraMessage =
                        "Не удалось открыть камеру. Проверь, " +
                                "что на устройстве есть приложение камеры."
                }
            },
            enabled = !vm.busy && pendingPhotoPath == null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Сделать фото")
        }

        if (cameraMessage.isNotBlank()) {
            Text(
                text = cameraMessage,
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (vm.avatarUri != null) {
            TextButton(
                onClick = {
                    vm.removeAvatar()
                    cameraMessage = ""
                },
                enabled = !vm.busy && pendingPhotoPath == null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Удалить аватар")
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Имя") },
            singleLine = true,
            enabled = !vm.busy
        )

        OutlinedTextField(
            value = vm.user?.email ?: "Без регистрации",
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Электронная почта") },
            singleLine = true,
            readOnly = true
        )

        PrimaryButton(
            text = "Сохранить имя",
            onClick = { vm.saveName(name) },
            enabled = !vm.busy
        )

        if (vm.busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp)
            )
        }

        if (!vm.guest) {
            TextButton(
                onClick = {
                    vm.resetPassword(
                        vm.user?.email.orEmpty()
                    )
                },
                enabled = !vm.busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Отправить письмо для смены пароля")
            }
        }

        Text(
            text = "Аватар сохраняется на этом устройстве.",
            style = MaterialTheme.typography.bodySmall,
            color = RhythmMuted
        )

        ReminderSettings()

        TextButton(
            onClick = {
                logoutDialog = true
            },
            enabled = !vm.busy && pendingPhotoPath == null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Выйти",
                color = MaterialTheme.colorScheme.error
            )
        }
    }

    if (logoutDialog) {
        AlertDialog(
            onDismissRequest = {
                logoutDialog = false
            },
            title = {
                Text("Выйти из профиля?")
            },
            text = {
                Text(
                    "Сохранённые тренировки останутся на устройстве. " +
                            "Незавершённая запись будет сброшена."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        logoutDialog = false
                        vm.logout()
                    }
                ) {
                    Text("Выйти")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        logoutDialog = false
                    }
                ) {
                    Text("Отмена")
                }
            }
        )
    }
}
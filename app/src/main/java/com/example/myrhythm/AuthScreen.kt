package com.example.myrhythm

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun AuthScreen(vm: AuthViewModel) {
    var registration by rememberSaveable {
        mutableStateOf(false)
    }

    var name by rememberSaveable {
        mutableStateOf("")
    }

    var email by rememberSaveable {
        mutableStateOf("")
    }

    // Пароли не сохраняем при восстановлении процесса приложения.
    var password by remember {
        mutableStateOf("")
    }

    var repeatedPassword by remember {
        mutableStateOf("")
    }

    ScreenColumn {
        ScreenHeading(
            title = "Мой ритм",
            subtitle = if (registration) {
                "Создай аккаунт"
            } else {
                "Войди, чтобы продолжить"
            }
        )

        if (registration) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Имя") },
                singleLine = true,
                enabled = !vm.busy
            )
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Электронная почта") },
            singleLine = true,
            enabled = !vm.busy,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            )
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Пароль") },
            singleLine = true,
            enabled = !vm.busy,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            )
        )

        if (registration) {
            OutlinedTextField(
                value = repeatedPassword,
                onValueChange = { repeatedPassword = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Повтори пароль") },
                singleLine = true,
                enabled = !vm.busy,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password
                )
            )
        }

        if (vm.busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp)
            )
        }

        PrimaryButton(
            text = if (registration) {
                "Зарегистрироваться"
            } else {
                "Войти"
            },
            onClick = {
                if (registration) {
                    vm.register(
                        name,
                        email,
                        password,
                        repeatedPassword
                    )
                } else {
                    vm.login(email, password)
                }
            },
            enabled = !vm.busy
        )

        TextButton(
            onClick = {
                registration = !registration
                password = ""
                repeatedPassword = ""
                vm.clearMessage()
            },
            enabled = !vm.busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (registration) {
                    "Уже есть аккаунт? Войти"
                } else {
                    "Нет аккаунта? Зарегистрироваться"
                }
            )
        }

        if (!registration) {
            TextButton(
                onClick = { vm.resetPassword(email) },
                enabled = !vm.busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Забыли пароль?")
            }
        }

        OutlinedButton(
            onClick = vm::enterGuest,
            enabled = !vm.busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Продолжить как гость")
        }

        Text(
            text = "Гостевой режим работает без интернета. " +
                    "Гостевые тренировки сохраняются на устройстве " +
                    "и автоматически не переносятся в аккаунт.",
            style = MaterialTheme.typography.bodySmall,
            color = RhythmMuted
        )
    }
}
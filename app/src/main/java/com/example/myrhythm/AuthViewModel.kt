package com.example.myrhythm

import android.app.Application
import android.net.Uri
import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class AuthViewModel(application: Application) :
    AndroidViewModel(application) {

    val sessionStoreOwner = object : androidx.lifecycle.ViewModelStoreOwner {
        override val viewModelStore = androidx.lifecycle.ViewModelStore()
    }

    private val auth = FirebaseAuth.getInstance()

    private val preferences = application.getSharedPreferences(
        "user_profiles",
        Application.MODE_PRIVATE
    )

    var user by mutableStateOf(auth.currentUser)
        private set

    var guest by mutableStateOf(
        auth.currentUser == null &&
                preferences.getBoolean("guest_session", false)
    )
        private set

    var busy by mutableStateOf(false)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    var profileName by mutableStateOf("")
        private set

    var avatarUri by mutableStateOf<String?>(null)
        private set

    val signedIn: Boolean
        get() = user != null || guest

    val ownerKey: String
        get() = user?.uid ?: "guest"

    val displayName: String
        get() = profileName

    private fun loadProfile() {
        profileName = if (guest) {
            preferences.getString("guest_name", "Гость") ?: "Гость"
        } else {
            user?.displayName.orEmpty()
        }

        avatarUri = preferences.getString(
            "avatar_$ownerKey",
            null
        )
    }

    private val authListener = FirebaseAuth.AuthStateListener {
        user = it.currentUser

        if (user != null) {
            guest = false

            preferences.edit()
                .putBoolean("guest_session", false)
                .apply()
        }

        loadProfile()
    }

    init {
        auth.setLanguageCode("ru")
        loadProfile()
        auth.addAuthStateListener(authListener)
    }

    fun clearMessage() {
        message = null
    }

    private fun validEmail(email: String): Boolean {
        return Patterns.EMAIL_ADDRESS
            .matcher(email.trim())
            .matches()
    }

    fun login(email: String, password: String) {
        if (busy) return

        if (!validEmail(email) || password.isEmpty()) {
            message = "Введи корректную почту и пароль."
            return
        }

        busy = true
        message = null

        auth.signInWithEmailAndPassword(
            email.trim(),
            password
        ).addOnCompleteListener { task ->
            busy = false

            if (task.isSuccessful) {
                user = auth.currentUser
                guest = false
                loadProfile()
            } else {
                message = "Не удалось войти. " +
                        "Проверь почту, пароль и подключение к интернету."
            }
        }
    }

    fun register(
        name: String,
        email: String,
        password: String,
        repeatedPassword: String
    ) {
        if (busy) return

        when {
            name.isBlank() -> {
                message = "Введи имя."
                return
            }

            !validEmail(email) -> {
                message = "Введи корректную почту."
                return
            }

            password.length < 6 -> {
                message = "В пароле должно быть минимум 6 символов."
                return
            }

            password != repeatedPassword -> {
                message = "Пароли не совпадают."
                return
            }
        }

        busy = true
        message = null

        auth.createUserWithEmailAndPassword(
            email.trim(),
            password
        ).addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                busy = false
                message = "Не удалось зарегистрироваться. " +
                        "Почта может быть занята. " +
                        "Также проверь интернет и требования к паролю."

                return@addOnCompleteListener
            }

            val createdUser = task.result?.user

            if (createdUser == null) {
                busy = false
                message = "Не удалось получить данные аккаунта."
                return@addOnCompleteListener
            }

            val changes = UserProfileChangeRequest.Builder()
                .setDisplayName(name.trim())
                .build()

            createdUser.updateProfile(changes)
                .addOnCompleteListener { profileTask ->
                    user = auth.currentUser
                    guest = false
                    loadProfile()
                    busy = false

                    message = if (profileTask.isSuccessful) {
                        "Аккаунт создан."
                    } else {
                        "Аккаунт создан, но имя не сохранилось. " +
                                "Укажи его в профиле."
                    }
                }
        }
    }

    fun resetPassword(email: String) {
        if (busy) return

        val address = email.trim()

        if (!validEmail(address)) {
            message = "Введи корректную почту."
            return
        }

        busy = true
        message = null

        auth.sendPasswordResetEmail(address)
            .addOnCompleteListener { task ->
                busy = false

                if (task.isSuccessful) {
                    message = "Firebase принял запрос для $address. " +
                            "Это ещё не подтверждает доставку письма."
                } else {
                    val error = task.exception

                    val code = (
                            error as? com.google.firebase.auth.FirebaseAuthException
                            )?.errorCode ?: error?.javaClass?.simpleName

                    message = "Ошибка: $code. ${error?.localizedMessage}"
                }
            }
    }

    fun enterGuest() {
        if (busy) return

        guest = true

        preferences.edit()
            .putBoolean("guest_session", true)
            .apply()

        message = null
        loadProfile()
    }

    fun saveName(name: String) {
        if (busy) return

        if (name.isBlank()) {
            message = "Имя не должно быть пустым."
            return
        }

        val cleanName = name.trim()

        if (guest) {
            preferences.edit()
                .putString("guest_name", cleanName)
                .apply()

            profileName = cleanName
            message = "Имя сохранено."
            return
        }

        val currentUser = auth.currentUser ?: return

        busy = true

        val changes = UserProfileChangeRequest.Builder()
            .setDisplayName(cleanName)
            .build()

        currentUser.updateProfile(changes)
            .addOnCompleteListener { task ->
                busy = false

                if (task.isSuccessful) {
                    user = auth.currentUser
                    profileName = cleanName
                    message = "Имя сохранено."
                } else {
                    message = "Не удалось сохранить имя. Проверь интернет."
                }
            }
    }

    fun saveAvatar(uri: Uri) {
        avatarUri = uri.toString()

        preferences.edit()
            .putString("avatar_$ownerKey", uri.toString())
            .apply()

        message = "Аватар сохранён."
    }

    fun removeAvatar() {
        preferences.edit()
            .remove("avatar_$ownerKey")
            .apply()

        avatarUri = null
        message = "Аватар удалён."
    }

    fun reportAvatarError() {
        message = "Не удалось открыть изображение. Выбери другое."
    }

    fun logout() {
        if (busy) return

        guest = false

        preferences.edit()
            .putBoolean("guest_session", false)
            .apply()

        sessionStoreOwner.viewModelStore.clear()
        auth.signOut()

        user = null
        profileName = ""
        avatarUri = null
        message = null
    }

    override fun onCleared() {
        sessionStoreOwner.viewModelStore.clear()
        auth.removeAuthStateListener(authListener)
        super.onCleared()
    }
}
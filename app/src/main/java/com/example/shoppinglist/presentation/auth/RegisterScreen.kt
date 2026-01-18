package com.example.shoppinglist.presentation.auth

import android.app.Activity
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.text.KeyboardOptions
import com.example.shoppinglist.R
import com.example.shoppinglist.ui.components.PasswordTextField
import com.example.shoppinglist.ui.components.ShoppingListButton
import com.example.shoppinglist.ui.components.ShoppingListTextField

@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit, // Только этот параметр нужен для навигации назад
    viewModel: AuthViewModel = hiltViewModel() // ViewModel внедряем через Hilt
) {
    // Привязываем активность к ViewModel для перезапуска приложения
    val context = LocalContext.current
    LaunchedEffect(context) {
        if (context is Activity) {
            viewModel.attachActivity(context)
        }
    }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf("") }
    var firstNameError by remember { mutableStateOf("") }
    var lastNameError by remember { mutableStateOf("") }

    val authState by viewModel.authState.collectAsState()
    val error by viewModel.error.collectAsState()
    val isLoading = authState.isLoading
    val scrollState = rememberScrollState()

    // Сброс ошибок при изменении полей
    LaunchedEffect(email, password, firstName, lastName) {
        emailError = ""
        passwordError = ""
        firstNameError = ""
        lastNameError = ""
    }

    // Обработка ошибок
    LaunchedEffect(error) {
        if (error != null) {
            Log.e("RegisterScreen", "Auth error: $error")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )

                    Text(
                        text = stringResource(R.string.register_subtitle),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    ShoppingListTextField(
                        label = stringResource(R.string.first_name),
                        value = firstName,
                        onValueChange = {
                            firstName = it
                            firstNameError = ""
                        },
                        leadingIcon = Icons.Default.Person,
                        placeholder = "Иван",
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Next
                        ),
                        isError = firstNameError.isNotEmpty(),
                        errorMessage = firstNameError
                    )

                    ShoppingListTextField(
                        label = stringResource(R.string.last_name),
                        value = lastName,
                        onValueChange = {
                            lastName = it
                            lastNameError = ""
                        },
                        leadingIcon = Icons.Default.Person,
                        placeholder = "Иванов",
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Next
                        ),
                        isError = lastNameError.isNotEmpty(),
                        errorMessage = lastNameError
                    )

                    ShoppingListTextField(
                        label = stringResource(R.string.email),
                        value = email,
                        onValueChange = {
                            email = it
                            emailError = ""
                        },
                        leadingIcon = Icons.Default.Email,
                        placeholder = "example@email.com",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        isError = emailError.isNotEmpty(),
                        errorMessage = emailError
                    )

                    PasswordTextField(
                        password = password,
                        onPasswordChange = {
                            password = it
                            passwordError = ""
                        },
                        label = stringResource(R.string.password),
                        placeholder = stringResource(R.string.enter_password),
                        isError = passwordError.isNotEmpty(),
                        errorMessage = passwordError,
                        imeAction = ImeAction.Done
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    ShoppingListButton(
                        onClick = {
                            Log.d("RegisterScreen", "Register button clicked")
                            if (validateRegisterForm(
                                    firstName = firstName,
                                    lastName = lastName,
                                    email = email,
                                    password = password,
                                    onFirstNameError = { firstNameError = it },
                                    onLastNameError = { lastNameError = it },
                                    onEmailError = { emailError = it },
                                    onPasswordError = { passwordError = it }
                                )) {
                                // Вызов регистрации в ViewModel
                                viewModel.register(
                                    email = email.trim(),
                                    password = password,
                                    firstName = firstName.trim(),
                                    lastName = lastName.trim()
                                )
                            }
                        },
                        text = stringResource(R.string.register),
                        loading = isLoading,
                        leadingIcon = Icons.Default.PersonAdd,
                        modifier = Modifier.fillMaxWidth()
                    )

                    AnimatedVisibility(
                        visible = !error.isNullOrEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = error ?: "",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.have_account),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                )
                TextButton(onClick = onNavigateToLogin) {
                    Text(
                        text = stringResource(R.string.login),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Функция валидации формы регистрации
 */
private fun validateRegisterForm(
    firstName: String,
    lastName: String,
    email: String,
    password: String,
    onFirstNameError: (String) -> Unit,
    onLastNameError: (String) -> Unit,
    onEmailError: (String) -> Unit,
    onPasswordError: (String) -> Unit
): Boolean {
    var isValid = true

    if (firstName.isBlank()) {
        onFirstNameError("Пожалуйста, введите имя")
        isValid = false
    }

    if (lastName.isBlank()) {
        onLastNameError("Пожалуйста, введите фамилию")
        isValid = false
    }

    if (email.isBlank()) {
        onEmailError("Пожалуйста, введите email")
        isValid = false
    } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
        onEmailError("Неверный формат email")
        isValid = false
    }

    if (password.isBlank()) {
        onPasswordError("Пожалуйста, введите пароль")
        isValid = false
    } else if (password.length < 8) {
        onPasswordError("Пароль должен быть не менее 8 символов")
        isValid = false
    }

    return isValid
}
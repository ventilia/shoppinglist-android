package com.example.shoppinglist.presentation.auth

import android.annotation.SuppressLint
import android.app.Activity
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Login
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.shoppinglist.R
import com.example.shoppinglist.ui.components.PasswordTextField
import com.example.shoppinglist.ui.components.ShoppingListButton
import com.example.shoppinglist.ui.components.ShoppingListTextField

@SuppressLint("StateFlowValueCalledInComposition")
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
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
    var emailError by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf("") }
    val authState = viewModel.authState.value
    val isLoading = authState.isLoading
    val error by viewModel.error.collectAsState()

    // Сброс ошибок при изменении полей
    LaunchedEffect(email, password) {
        emailError = ""
        passwordError = ""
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
                        text = stringResource(R.string.login_subtitle),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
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
                            Log.d("LoginScreen", "Login button clicked")
                            if (validateLoginForm(email, password,
                                    onEmailError = { emailError = it },
                                    onPasswordError = { passwordError = it })) {
                                viewModel.login(email, password)
                            }
                        },
                        text = stringResource(R.string.login),
                        loading = isLoading,
                        leadingIcon = Icons.Default.Login,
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
                    text = stringResource(R.string.no_account),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                )
                TextButton(onClick = onNavigateToRegister) {
                    Text(
                        text = stringResource(R.string.register),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

private fun validateLoginForm(
    email: String,
    password: String,
    onEmailError: (String) -> Unit,
    onPasswordError: (String) -> Unit
): Boolean {
    var isValid = true
    if (email.isBlank()) {
        onEmailError("Пожалуйста, введите email")
        isValid = false
    } else if (!isValidEmailFormat(email)) {
        onEmailError("Неверный формат email")
        isValid = false
    }
    if (password.isBlank()) {
        onPasswordError("Пожалуйста, введите пароль")
        isValid = false
    } else if (password.length < 6) {
        onPasswordError("Пароль должен быть не менее 6 символов")
        isValid = false
    }
    return isValid
}

private fun isValidEmailFormat(email: String): Boolean {
    return email.trim().run {
        val atIndex = indexOf('@')
        val dotIndex = lastIndexOf('.')
        atIndex > 0 && dotIndex > atIndex + 1 && dotIndex < length - 1
    }
}
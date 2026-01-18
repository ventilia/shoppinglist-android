package com.example.shoppinglist.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction


@Composable
fun PasswordTextField(
    password: String,
    onPasswordChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Пароль",
    placeholder: String = "Введите пароль",
    isError: Boolean = false,
    errorMessage: String? = null,
    imeAction: ImeAction = ImeAction.Done
) {
    ShoppingListTextField(
        label = label,
        value = password,
        onValueChange = onPasswordChange,
        leadingIcon = Icons.Default.Lock,
        placeholder = placeholder,
        isPassword = true,
        isError = isError,
        errorMessage = errorMessage,
        keyboardOptions = KeyboardOptions(
            imeAction = imeAction
        ),
        modifier = modifier
    )
}
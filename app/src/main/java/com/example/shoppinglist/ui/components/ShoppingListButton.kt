package com.example.shoppinglist.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.shoppinglist.ui.theme.GrayColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListButton(
    onClick: () -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    loading: Boolean = false,
    enabled: Boolean = true,
    buttonType: ButtonType = ButtonType.PRIMARY,
    shape: Shape = RoundedCornerShape(12.dp),
    border: BorderStroke? = null,
    elevation: ButtonElevation? = null,
    colors: ButtonColors = when (buttonType) {
        ButtonType.PRIMARY -> ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            disabledContainerColor = GrayColor,
            disabledContentColor = Color.White
        )
        ButtonType.OUTLINE -> ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = GrayColor
        )
        ButtonType.DANGER -> ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = Color.White,
            disabledContainerColor = GrayColor,
            disabledContentColor = Color.White
        )
    }
) {
    when (buttonType) {
        ButtonType.OUTLINE -> {
            OutlinedButton(
                onClick = onClick,
                modifier = modifier.height(56.dp),
                enabled = enabled,
                shape = shape,
                border = border ?: BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                colors = colors,
                elevation = elevation
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
        else -> {
            Button(
                onClick = onClick,
                modifier = modifier.height(56.dp),
                enabled = enabled,
                shape = shape,
                colors = colors,
                elevation = elevation,
                border = border
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = if (buttonType == ButtonType.DANGER) Color.White else MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
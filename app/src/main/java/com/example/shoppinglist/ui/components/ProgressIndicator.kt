package com.example.shoppinglist.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
fun ProgressIndicator(
    checkedCount: Int,
    totalCount: Int
) {
    val progress = if (totalCount > 0) checkedCount.toFloat() / totalCount else 0f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .background(
                color = androidx.compose.ui.graphics.Color(0xFFE0E0E0),
                shape = RoundedCornerShape(5.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress)
                .height(10.dp)
                .background(
                    color = androidx.compose.ui.graphics.Color(0xFF4361EE),
                    shape = RoundedCornerShape(5.dp)
                )
        )
    }
}
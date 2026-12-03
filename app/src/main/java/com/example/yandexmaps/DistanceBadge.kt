package com.example.yandexmaps.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yandexmaps.ui.theme.AppColors

@Composable
fun DistanceBadge(
    distance: Double,
    isTriangle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val formatted = if (distance >= 1000) {
        "%.2f км".format(distance / 1000)
    } else {
        "%.0f м".format(distance)
    }

    val label = if (isTriangle) "Периметр: $formatted" else "Расстояние: $formatted"

    Box(
        modifier = modifier
            .background(AppColors.Primary, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = AppColors.OnPrimary,
            fontSize = 16.sp
        )
    }
}

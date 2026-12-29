package com.taskgo.app

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale

@Composable
fun TGLogo(modifier: Modifier) {
    val navy = Color(0xFF0D1026)
    val gold = Color(0xFFD4AF5A)
    Canvas(modifier) {
        scale(size.minDimension / 108f, pivot = Offset.Zero) {
            drawRoundRect(navy, size = Size(108f, 108f), cornerRadius = CornerRadius(24f))
            drawArc(gold, -40f, -320f, false, Offset(30f, 30f), Size(48f, 48f),
                style = Stroke(5f, cap = StrokeCap.Round))
            drawLine(gold, Offset(62f, 54f), Offset(78f, 54f), 5f, StrokeCap.Round)
            drawLine(Color.White, Offset(43f, 43f), Offset(63f, 43f), 5f, StrokeCap.Round)
            drawLine(Color.White, Offset(53f, 43f), Offset(53f, 68f), 5f, StrokeCap.Round)
        }
    }
}

package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.network.WifiQrUtil

@Composable
fun QrCodeCanvas(
    payload: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.White,
    moduleColor: Color = Color(0xFF121417)
) {
    val bitMatrix = remember(payload) {
        WifiQrUtil.generateQrBitMatrix(payload)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val matrixSize = bitMatrix.size
            val cellSize = size.minDimension / matrixSize

            for (r in 0 until matrixSize) {
                for (c in 0 until matrixSize) {
                    if (bitMatrix[r][c]) {
                        val topLeft = Offset(c * cellSize, r * cellSize)
                        drawRoundRect(
                            color = moduleColor,
                            topLeft = topLeft,
                            size = Size(cellSize, cellSize),
                            cornerRadius = CornerRadius(cellSize * 0.2f, cellSize * 0.2f)
                        )
                    }
                }
            }
        }
    }
}

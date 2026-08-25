package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElegantBlueContainer
import com.example.ui.theme.ElegantBluePrimary
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.WarningAmber

@Composable
fun DeviceTypeIcon(
    deviceType: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 24.dp
) {
    val (icon: ImageVector, bgColor: Color, iconColor: Color) = when (deviceType.uppercase()) {
        "ROUTER" -> Triple(Icons.Default.Router, ElegantBlueContainer, ElegantBluePrimary)
        "PHONE" -> Triple(Icons.Default.Smartphone, ElegantBlueContainer.copy(alpha = 0.6f), ElegantBluePrimary)
        "COMPUTER" -> Triple(Icons.Default.Computer, ElegantBlueContainer.copy(alpha = 0.8f), ElegantBluePrimary)
        "IOT" -> Triple(Icons.Default.Sensors, OnlineGreen.copy(alpha = 0.15f), OnlineGreen)
        "PRINTER" -> Triple(Icons.Default.Print, WarningAmber.copy(alpha = 0.15f), WarningAmber)
        "TV" -> Triple(Icons.Default.Tv, ElegantBlueContainer, ElegantBluePrimary)
        else -> Triple(Icons.Default.DevicesOther, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = deviceType,
            tint = iconColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

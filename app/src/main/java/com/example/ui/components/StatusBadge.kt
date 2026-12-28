package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AttendanceStatus
import com.example.ui.theme.StatusAbsentBgLight
import com.example.ui.theme.StatusAbsentColor
import com.example.ui.theme.StatusLateBgLight
import com.example.ui.theme.StatusLateColor
import com.example.ui.theme.StatusLeaveBgLight
import com.example.ui.theme.StatusLeaveColor
import com.example.ui.theme.StatusPresentBgLight
import com.example.ui.theme.StatusPresentColor

@Composable
fun StatusBadge(
    status: AttendanceStatus?,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor, label) = when (status) {
        AttendanceStatus.PRESENT -> Triple(StatusPresentBgLight, StatusPresentColor, "PRESENT")
        AttendanceStatus.ABSENT -> Triple(StatusAbsentBgLight, StatusAbsentColor, "ABSENT")
        AttendanceStatus.LEAVE -> Triple(StatusLeaveBgLight, StatusLeaveColor, "ON LEAVE")
        AttendanceStatus.LATE -> Triple(StatusLateBgLight, StatusLateColor, "LATE")
        null -> Triple(Color(0xFFEEEEEE), Color(0xFF757575), "UNMARKED")
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
    }
}

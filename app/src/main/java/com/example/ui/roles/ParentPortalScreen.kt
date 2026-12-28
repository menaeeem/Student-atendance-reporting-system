package com.example.ui.roles

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.MatchedParentStudent
import com.example.ui.attendance.AttendanceViewModel
import com.example.ui.theme.SchoolGreenBorder
import com.example.ui.theme.SchoolGreenDark
import com.example.ui.theme.SchoolGreenLight
import com.example.ui.theme.SchoolGreenPrimary
import kotlin.math.roundToInt

@Composable
fun ParentPortalScreen(
    parentPhone: String,
    matchedStudents: List<MatchedParentStudent>,
    attendanceViewModel: AttendanceViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedStudentIndex by remember { mutableIntStateOf(0) }
    val currentMatch = matchedStudents.getOrNull(selectedStudentIndex) ?: matchedStudents.firstOrNull()

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Overview, 1 = Daily Attendance History

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
    ) {
        // Parent Header
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SchoolGreenDark),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.FamilyRestroom, contentDescription = null, tint = Color.White)
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Parent Attendance Portal",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Linked Mobile: $parentPhone",
                                fontSize = 11.5.sp,
                                color = Color(0xFFD1FAE5)
                            )
                        }
                    }

                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Log Out", tint = Color.White)
                    }
                }

                // If parent has more than 1 student linked, show child switch tabs
                if (matchedStudents.size > 1) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Select Child:", fontSize = 11.sp, color = Color(0xFFD1FAE5), fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        matchedStudents.forEachIndexed { index, match ->
                            val isSelected = selectedStudentIndex == index
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedStudentIndex = index }
                            ) {
                                Text(
                                    text = match.student.name,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) SchoolGreenDark else Color.White,
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (currentMatch == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No linked student record found.", color = Color.Gray)
            }
            return
        }

        // Child Details Card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(currentMatch.student.name, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = SchoolGreenDark)
                        Text("Father: ${currentMatch.student.fatherName}", fontSize = 12.sp, color = Color.Gray)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SchoolGreenPrimary.copy(alpha = 0.1f)
                    ) {
                        Text(
                            "Roll: ${currentMatch.student.rollNo}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = SchoolGreenDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Divider(color = Color(0xFFF1F5F9))
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Class: ${currentMatch.schoolClass?.name ?: "Section"}", fontSize = 12.sp, color = Color.DarkGray)
                    Text(currentMatch.teacherName, fontSize = 11.5.sp, color = Color.Gray)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Attendance Metric Stats for Parent
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Overall Rate Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
                border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Attendance Rate", fontSize = 11.sp, color = Color.DarkGray)
                    Text("88%", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = SchoolGreenDark)
                    Text("Good Standing", fontSize = 9.5.sp, color = Color(0xFF16A34A), fontWeight = FontWeight.Bold)
                }
            }

            // Present Days Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Days Present", fontSize = 11.sp, color = Color.DarkGray)
                    Text("22", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = SchoolGreenPrimary)
                    Text("This Month", fontSize = 9.5.sp, color = Color.Gray)
                }
            }

            // Absences Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Days Absent", fontSize = 11.sp, color = Color.DarkGray)
                    Text("3", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                    Text("Notified", fontSize = 9.5.sp, color = Color.Gray)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text("Recent Attendance Timeline (View-Only):", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SchoolGreenDark)
        Spacer(modifier = Modifier.height(6.dp))

        // History logs
        val sampleTimeline = listOf(
            Triple("Today", AttendanceStatus.PRESENT, "Marked on-time"),
            Triple("Yesterday", AttendanceStatus.PRESENT, "Present"),
            Triple("28 Sep 2026", AttendanceStatus.ABSENT, "Absent alert sent"),
            Triple("27 Sep 2026", AttendanceStatus.PRESENT, "Present"),
            Triple("26 Sep 2026", AttendanceStatus.LEAVE, "Approved application"),
            Triple("25 Sep 2026", AttendanceStatus.PRESENT, "Present"),
            Triple("24 Sep 2026", AttendanceStatus.LATE, "Late arrival (15 min)")
        )

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(sampleTimeline) { (date, status, remarks) ->
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = when (status) {
                                    AttendanceStatus.PRESENT -> Color(0xFFDCFCE7)
                                    AttendanceStatus.ABSENT -> Color(0xFFFEE2E2)
                                    AttendanceStatus.LEAVE -> Color(0xFFFEF3C7)
                                    AttendanceStatus.LATE -> Color(0xFFE0E7FF)
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        when (status) {
                                            AttendanceStatus.PRESENT -> "P"
                                            AttendanceStatus.ABSENT -> "A"
                                            AttendanceStatus.LEAVE -> "L"
                                            AttendanceStatus.LATE -> "T"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = when (status) {
                                            AttendanceStatus.PRESENT -> Color(0xFF15803D)
                                            AttendanceStatus.ABSENT -> Color(0xFFB91C1C)
                                            AttendanceStatus.LEAVE -> Color(0xFFB45309)
                                            AttendanceStatus.LATE -> Color(0xFF3730A3)
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(date, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                Text(remarks, fontSize = 10.5.sp, color = Color.Gray)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = when (status) {
                                AttendanceStatus.PRESENT -> Color(0xFFDCFCE7)
                                AttendanceStatus.ABSENT -> Color(0xFFFEE2E2)
                                AttendanceStatus.LEAVE -> Color(0xFFFEF3C7)
                                AttendanceStatus.LATE -> Color(0xFFE0E7FF)
                            }
                        ) {
                            Text(
                                status.name,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (status) {
                                    AttendanceStatus.PRESENT -> Color(0xFF15803D)
                                    AttendanceStatus.ABSENT -> Color(0xFFB91C1C)
                                    AttendanceStatus.LEAVE -> Color(0xFFB45309)
                                    AttendanceStatus.LATE -> Color(0xFF3730A3)
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

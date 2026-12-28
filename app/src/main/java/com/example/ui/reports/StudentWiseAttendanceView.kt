package com.example.ui.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.attendance.AttendanceSortOption
import com.example.ui.attendance.AttendanceViewModel
import com.example.ui.attendance.ReportPeriod
import com.example.ui.attendance.StudentPeriodicAttendance
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolGoldLight
import com.example.ui.theme.SchoolGreenBorder
import com.example.ui.theme.SchoolGreenDark
import com.example.ui.theme.SchoolGreenLight
import com.example.ui.theme.SchoolGreenPrimary
import com.example.ui.theme.StatusAbsentColor
import com.example.ui.theme.StatusLateColor
import com.example.ui.theme.StatusLeaveColor
import com.example.ui.theme.StatusPresentColor
import com.example.ui.theme.WhatsAppGreen
import com.example.util.NotificationHelper
import java.util.Locale

@Composable
fun StudentWiseAttendanceView(
    viewModel: AttendanceViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val classes by viewModel.allClasses.collectAsStateWithLifecycle()
    val selectedClass by viewModel.selectedClass.collectAsStateWithLifecycle()
    val studentWiseList by viewModel.studentWiseAttendance.collectAsStateWithLifecycle()
    val currentPeriod by viewModel.studentWisePeriod.collectAsStateWithLifecycle()
    val searchQuery by viewModel.studentWiseSearch.collectAsStateWithLifecycle()
    val currentSort by viewModel.studentWiseSort.collectAsStateWithLifecycle()
    val schoolProfile by viewModel.schoolProfile.collectAsStateWithLifecycle()

    var showSortMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF0E7C66),
                        0.30f to Color(0xFFBFEFE2),
                        0.48f to Color(0xFFF3FCF9),
                        1.00f to Color(0xFFF3FCF9)
                    )
                )
            )
    ) {
        // 1. Class Selector Tabs
        if (classes.isNotEmpty()) {
            ScrollableTabRow(
                selectedTabIndex = classes.indexOfFirst { it.id == selectedClass?.id }.coerceAtLeast(0),
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                classes.forEach { schoolClass ->
                    val isSelected = schoolClass.id == selectedClass?.id
                    Tab(
                        selected = isSelected,
                        onClick = { viewModel.selectClass(schoolClass) },
                        text = {
                            Text(
                                text = schoolClass.name,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        }
                    )
                }
            }
        }

        // 2. Period Selector Chips: Weekly, Monthly, Yearly (Request 3)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Period:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ReportPeriod.values().forEach { period ->
                    val isSelected = currentPeriod == period
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setStudentWisePeriod(period) },
                        label = {
                            Text(
                                text = period.title,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SchoolGreenPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // 3. Search and Sort Controls Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setStudentWiseSearch(it) },
                placeholder = { Text("Search by roll no or name...", fontSize = 12.5.sp) },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setStudentWiseSearch("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            )

            // Sort Dropdown Menu
            Box {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SchoolGreenPrimary.copy(alpha = 0.6f)),
                    modifier = Modifier.clickable { showSortMenu = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Sort, contentDescription = "Sort", tint = SchoolGreenPrimary, modifier = Modifier.size(16.dp))
                        Text(text = currentSort.shortName, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SchoolGreenPrimary)
                    }
                }

                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    AttendanceSortOption.values().forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.title,
                                    fontWeight = if (currentSort == option) FontWeight.Bold else FontWeight.Normal,
                                    color = if (currentSort == option) SchoolGreenPrimary else Color.Unspecified
                                )
                            },
                            leadingIcon = {
                                if (currentSort == option) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = SchoolGreenPrimary, modifier = Modifier.size(16.dp))
                                }
                            },
                            onClick = {
                                viewModel.setStudentWiseSort(option)
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
        }

        // 4. Overall Class Summary Header & WhatsApp Class Export Button
        if (studentWiseList.isNotEmpty()) {
            val totalStudents = studentWiseList.size
            val avgAttendance = if (totalStudents > 0) {
                studentWiseList.map { it.attendanceRate }.average().toFloat()
            } else 0f

            ElevatedCard(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "${currentPeriod.title} Overview (${currentPeriod.subtitle})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SchoolGreenDark
                        )
                        Text(
                            text = "$totalStudents Students • Avg Rate: ${String.format(Locale.getDefault(), "%.1f", avgAttendance)}%",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            val report = viewModel.getShareableClassPeriodicReport(currentPeriod)
                            NotificationHelper.shareTextReport(
                                context = context,
                                title = "${schoolProfile.schoolName.ifBlank { "Student Attendance & Reporting System" }} ${currentPeriod.title} Attendance Report",
                                content = report
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share Class", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 5. Student List
        Box(modifier = Modifier.weight(1f)) {
            if (studentWiseList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isNotEmpty()) "No students match your search" else "No attendance records in this period",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Mark daily attendance to build ${currentPeriod.title.lowercase()} student logs",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(studentWiseList, key = { it.student.id }) { item ->
                        StudentPeriodicCard(
                            item = item,
                            period = currentPeriod,
                            onSendWhatsApp = {
                                val report = viewModel.getShareableStudentWiseReport(item, currentPeriod)
                                if (item.student.parentPhone.isNotBlank()) {
                                    NotificationHelper.sendWhatsAppMessage(
                                        context = context,
                                        phone = item.student.parentPhone,
                                        message = report,
                                        onSuccess = {}
                                    )
                                } else {
                                    NotificationHelper.shareTextReport(
                                        context = context,
                                        title = "Attendance Report - ${item.student.name}",
                                        content = report
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudentPeriodicCard(
    item: StudentPeriodicAttendance,
    period: ReportPeriod,
    onSendWhatsApp: () -> Unit
) {
    val rate = item.attendanceRate
    val rateColor = when {
        rate >= 80f -> StatusPresentColor
        rate >= 60f -> SchoolGold
        else -> StatusAbsentColor
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SchoolGreenBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header: Roll No, Name, Percentage Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SchoolGreenLight,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = item.student.rollNo,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = SchoolGreenDark
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = item.student.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "s/o ${item.student.fatherName}",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Rate Badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = rateColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, rateColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "${String.format(Locale.getDefault(), "%.1f", rate)}%",
                        color = rateColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Progress Bar
            LinearProgressIndicator(
                progress = { (rate / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = rateColor,
                trackColor = Color(0xFFE5E7EB)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Stat Counter Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatPill(title = "P", count = item.presentCount, color = StatusPresentColor)
                    StatPill(title = "A", count = item.absentCount, color = StatusAbsentColor)
                    StatPill(title = "L", count = item.leaveCount, color = StatusLeaveColor)
                    StatPill(title = "T", count = item.lateCount, color = StatusLateColor)
                    Text(
                        text = "Total: ${item.totalDays}d",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                }

                // WhatsApp Send Button for this student's periodic report
                OutlinedButton(
                    onClick = onSendWhatsApp,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, WhatsAppGreen)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share Report",
                        tint = WhatsAppGreen,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Report",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhatsAppGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun StatPill(title: String, count: Int, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = "$title:", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = color)
            Text(text = count.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

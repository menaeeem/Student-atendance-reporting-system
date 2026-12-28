package com.example.ui.reports

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AttendanceStatus
import com.example.data.model.DailyAttendanceLog
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.StudentWithAttendance
import com.example.ui.attendance.AttendanceViewModel
import com.example.ui.components.StatusBadge
import com.example.ui.theme.SchoolGold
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun PastAttendanceView(
    viewModel: AttendanceViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val classes by viewModel.allClasses.collectAsStateWithLifecycle()
    val selectedClass by viewModel.pastSelectedClass.collectAsStateWithLifecycle()
    val selectedDate by viewModel.pastSelectedDate.collectAsStateWithLifecycle()
    val statusFilter by viewModel.pastStatusFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.pastSearchQuery.collectAsStateWithLifecycle()

    val pastStudentsWithAttendance by viewModel.pastStudentsWithAttendance.collectAsStateWithLifecycle()
    val pastSummary by viewModel.pastDailySummary.collectAsStateWithLifecycle()
    val pastDailyLog by viewModel.pastDailyLog.collectAsStateWithLifecycle()
    val distinctPastDates by viewModel.distinctDatesWithLogs.collectAsStateWithLifecycle()
    val allDailyLogs by viewModel.allDailyLogs.collectAsStateWithLifecycle()

    var showSaveLogDialog by remember { mutableStateOf(false) }
    var logRemarksInput by remember { mutableStateOf("") }
    var showArchiveLogsSheet by remember { mutableStateOf(false) }

    // DatePicker setup
    val calendar = Calendar.getInstance()
    val dateParts = try {
        val parts = selectedDate.split("-")
        Triple(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
    } catch (e: Exception) {
        Triple(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH))
    }

    val datePickerDialog = remember(selectedDate) {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val newDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                viewModel.selectPastDate(newDate)
            },
            dateParts.first,
            dateParts.second,
            dateParts.third
        )
    }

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
        // --- 1. CLASS FILTER CHIPS ---
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = null,
                            tint = SchoolGreenPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Filter by Class:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SchoolGreenDark
                        )
                    }

                    // Archive logs count badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SchoolGreenLight)
                            .clickable { showArchiveLogsSheet = !showArchiveLogsSheet }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = null,
                            tint = SchoolGreenPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${allDailyLogs.size} Room Logs",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SchoolGreenPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    classes.forEach { schoolClass ->
                        val isSelected = schoolClass.id == selectedClass?.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.selectPastClass(schoolClass) },
                            label = {
                                Text(
                                    text = schoolClass.name,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SchoolGreenPrimary,
                                selectedLabelColor = Color.White
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) SchoolGreenPrimary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("past_class_chip_${schoolClass.id}")
                        )
                    }
                }
            }
        }

        // --- 2. DATE FILTER & PICKER BAR ---
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                // Navigation row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Prev Day Button
                    IconButton(
                        onClick = {
                            try {
                                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                                val cal = Calendar.getInstance()
                                cal.time = sdf.parse(selectedDate) ?: Date()
                                cal.add(Calendar.DAY_OF_YEAR, -1)
                                viewModel.selectPastDate(sdf.format(cal.time))
                            } catch (e: Exception) {
                                // ignore
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous Day",
                            tint = SchoolGreenPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Current Date Display with DatePicker launcher
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, SchoolGreenBorder, RoundedCornerShape(8.dp))
                            .clickable { datePickerDialog.show() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Select Date",
                            tint = SchoolGreenPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = viewModel.getFormattedPastDate(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap to pick date from calendar ($selectedDate)",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Next Day Button
                    IconButton(
                        onClick = {
                            try {
                                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                                val cal = Calendar.getInstance()
                                cal.time = sdf.parse(selectedDate) ?: Date()
                                cal.add(Calendar.DAY_OF_YEAR, 1)
                                viewModel.selectPastDate(sdf.format(cal.time))
                            } catch (e: Exception) {
                                // ignore
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Next Day",
                            tint = SchoolGreenPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Quick Dates Chips from Database
                if (distinctPastDates.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Past Dates:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        distinctPastDates.take(6).forEach { dateStr ->
                            val isSelectedDate = dateStr == selectedDate
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelectedDate) SchoolGreenPrimary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelectedDate) SchoolGreenPrimary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clickable { viewModel.selectPastDate(dateStr) }
                                    .padding(vertical = 2.dp)
                            ) {
                                Text(
                                    text = dateStr,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelectedDate) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelectedDate) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- 3. SEARCH & STATUS FILTER ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setPastSearchQuery(it) },
                placeholder = { Text("Search name or roll #", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setPastSearchQuery("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            )

            // Status Filter Dropdown or Quick Chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StatusFilterPill(
                    label = "All",
                    count = pastSummary.totalStudents,
                    isSelected = statusFilter == null,
                    color = MaterialTheme.colorScheme.onSurface,
                    onClick = { viewModel.setPastStatusFilter(null) }
                )
                StatusFilterPill(
                    label = "Present",
                    count = pastSummary.presentCount,
                    isSelected = statusFilter == AttendanceStatus.PRESENT,
                    color = StatusPresentColor,
                    onClick = { viewModel.setPastStatusFilter(AttendanceStatus.PRESENT) }
                )
                StatusFilterPill(
                    label = "Absent",
                    count = pastSummary.absentCount,
                    isSelected = statusFilter == AttendanceStatus.ABSENT,
                    color = StatusAbsentColor,
                    onClick = { viewModel.setPastStatusFilter(AttendanceStatus.ABSENT) }
                )
                StatusFilterPill(
                    label = "Leave",
                    count = pastSummary.leaveCount,
                    isSelected = statusFilter == AttendanceStatus.LEAVE,
                    color = SchoolGold,
                    onClick = { viewModel.setPastStatusFilter(AttendanceStatus.LEAVE) }
                )
                StatusFilterPill(
                    label = "Late",
                    count = pastSummary.lateCount,
                    isSelected = statusFilter == AttendanceStatus.LATE,
                    color = StatusLateColor,
                    onClick = { viewModel.setPastStatusFilter(AttendanceStatus.LATE) }
                )
            }
        }

        // --- 4. MAIN LIST CONTENT ---
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // --- ROOM DATABASE DAILY LOG CARD ---
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = SchoolGreenLight,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Storage,
                                        contentDescription = null,
                                        tint = SchoolGreenPrimary,
                                        modifier = Modifier
                                            .padding(5.dp)
                                            .fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Room Database Daily Log",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = SchoolGreenDark
                                    )
                                    Text(
                                        text = if (pastDailyLog != null) "✓ Synchronized in Local SQLite" else "Pending Log Generation",
                                        fontSize = 11.sp,
                                        color = if (pastDailyLog != null) SchoolGreenPrimary else StatusAbsentColor,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            // Attendance Rate Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (pastSummary.attendanceRate >= 75f)
                                            SchoolGreenLight
                                        else
                                            Color(0xFFFCE8E6)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${String.format(Locale.getDefault(), "%.1f", pastSummary.attendanceRate)}% Rate",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pastSummary.attendanceRate >= 75f) SchoolGreenPrimary else StatusAbsentColor
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Metric Breakdown Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            PastMetricItem(title = "Total", count = pastSummary.totalStudents, color = MaterialTheme.colorScheme.onSurface)
                            PastMetricItem(title = "Present", count = pastSummary.presentCount, color = StatusPresentColor)
                            PastMetricItem(title = "Absent", count = pastSummary.absentCount, color = StatusAbsentColor)
                            PastMetricItem(title = "Leave", count = pastSummary.leaveCount, color = SchoolGold)
                            PastMetricItem(title = "Late", count = pastSummary.lateCount, color = StatusLateColor)
                        }

                        // Remarks or recorded by if available
                        pastDailyLog?.let { log ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Incharge: ${log.recordedBy}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (log.remarks.isNotBlank()) {
                                    Text(
                                        text = "Note: ${log.remarks}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = SchoolGreenPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Action Buttons: Save to Room DB & Share Report
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    logRemarksInput = pastDailyLog?.remarks ?: ""
                                    showSaveLogDialog = true
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (pastDailyLog != null) Icons.Default.CheckCircle else Icons.Default.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (pastDailyLog != null) "Update Room Log" else "Save Log to Room",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Share Past Report
                            OutlinedButton(
                                onClick = {
                                    val report = viewModel.getShareablePastReport()
                                    NotificationHelper.shareTextReport(
                                        context = context,
                                        title = "Past Attendance Report - ${selectedClass?.name ?: ""}",
                                        content = report
                                    )
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    tint = WhatsAppGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share", fontSize = 12.sp, color = WhatsAppGreen)
                            }

                            // Copy Past Report
                            OutlinedButton(
                                onClick = {
                                    val report = viewModel.getShareablePastReport()
                                    clipboardManager.setText(AnnotatedString(report))
                                    Toast.makeText(context, "Past attendance report copied!", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // --- ALL SAVED LOGS ARCHIVE EXPANDABLE VIEW ---
            if (showArchiveLogsSheet) {
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SchoolGreenLight.copy(alpha = 0.5f)),
                        border = BorderStroke(1.dp, SchoolGreenBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = SchoolGreenPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Room Database Logs Archive (${allDailyLogs.size} logs)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SchoolGreenDark
                                    )
                                }
                                TextButton(
                                    onClick = { showArchiveLogsSheet = false },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("Close", fontSize = 11.sp, color = SchoolGreenPrimary)
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            if (allDailyLogs.isEmpty()) {
                                Text(
                                    text = "No daily attendance logs saved in Room DB yet.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                allDailyLogs.forEach { log ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                            .clickable {
                                                // Jump to this class and date!
                                                val targetClass = classes.find { it.id == log.classId }
                                                if (targetClass != null) {
                                                    viewModel.selectPastClass(targetClass)
                                                }
                                                viewModel.selectPastDate(log.date)
                                                showArchiveLogsSheet = false
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = "${log.className} • ${log.date}",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Present: ${log.presentCount}/${log.totalStudents} • Absent: ${log.absentCount} • Incharge: ${log.recordedBy}",
                                                    fontSize = 10.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(if (log.attendanceRate >= 75f) SchoolGreenLight else Color(0xFFFCE8E6))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "${String.format(Locale.getDefault(), "%.0f", log.attendanceRate)}%",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (log.attendanceRate >= 75f) SchoolGreenPrimary else StatusAbsentColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- STUDENT REGISTER HEADER ---
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ATTENDANCE REGISTER (${pastStudentsWithAttendance.size} STUDENTS)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 0.5.sp
                    )

                    Text(
                        text = "Class: ${selectedClass?.name ?: "All"}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = SchoolGreenPrimary
                    )
                }
            }

            // --- STUDENT LIST ---
            if (pastStudentsWithAttendance.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No records found matching current filters",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Try selecting a different date or clearing the search query.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(pastStudentsWithAttendance, key = { it.student.id }) { item ->
                    PastStudentAttendanceCard(
                        item = item,
                        date = selectedDate,
                        className = selectedClass?.name ?: "",
                        onMarkStatus = { newStatus ->
                            selectedClass?.let { cls ->
                                viewModel.markAttendance(item.student, newStatus)
                            }
                        }
                    )
                }
            }
        }
    }

    // --- DIALOG: SAVE / UPDATE ROOM DAILY ATTENDANCE LOG ---
    if (showSaveLogDialog) {
        AlertDialog(
            onDismissRequest = { showSaveLogDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Storage,
                        contentDescription = null,
                        tint = SchoolGreenPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Save Daily Log to Room DB",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            },
            text = {
                Column {
                    Text(
                        text = "Store official daily attendance summary for ${selectedClass?.name ?: ""} on $selectedDate into the local SQLite Room database.",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "• Total Students: ${pastSummary.totalStudents}",
                                fontSize = 12.sp
                            )
                            Text(
                                text = "• Present: ${pastSummary.presentCount} | Absent: ${pastSummary.absentCount} | Leave: ${pastSummary.leaveCount}",
                                fontSize = 12.sp
                            )
                            Text(
                                text = "• Official Rate: ${String.format(Locale.getDefault(), "%.1f", pastSummary.attendanceRate)}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SchoolGreenPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = logRemarksInput,
                        onValueChange = { logRemarksInput = it },
                        label = { Text("Daily Remarks / Notes (Optional)") },
                        placeholder = { Text("e.g., Science test day, Rain, etc.") },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.syncPastDailyLogManually(notes = logRemarksInput) {
                            Toast.makeText(context, "Daily attendance log saved to Room database!", Toast.LENGTH_SHORT).show()
                        }
                        showSaveLogDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary)
                ) {
                    Text("Save to Room DB", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveLogDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun PastMetricItem(title: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = count.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = color)
        Text(text = title, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun StatusFilterPill(
    label: String,
    count: Int,
    isSelected: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isSelected) color.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isSelected) color else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .clickable { onClick() }
            .padding(vertical = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = "$label ($count)",
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) color else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun PastStudentAttendanceCard(
    item: StudentWithAttendance,
    date: String,
    className: String,
    onMarkStatus: (AttendanceStatus) -> Unit
) {
    val context = LocalContext.current
    var showEditMenu by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            when (item.attendance?.status) {
                AttendanceStatus.ABSENT -> StatusAbsentColor.copy(alpha = 0.4f)
                AttendanceStatus.PRESENT -> SchoolGreenBorder
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Roll number & Student name
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "#${item.student.rollNo}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = SchoolGreenPrimary,
                        modifier = Modifier.width(42.dp)
                    )
                    Column {
                        Text(
                            text = item.student.name,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "s/o ${item.student.fatherName} • ${item.student.parentPhone}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Status Badge & Quick correction toggle
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(status = item.attendance?.status)

                    IconButton(
                        onClick = { showEditMenu = !showEditMenu },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "Edit Attendance",
                            tint = SchoolGreenPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Expandable status quick-picker if editing past attendance
            AnimatedVisibility(visible = showEditMenu) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    HorizontalDivider(modifier = Modifier.padding(bottom = 6.dp))
                    Text(
                        text = "Update attendance mark for $date:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuickStatusButton("P", AttendanceStatus.PRESENT, StatusPresentColor) {
                            onMarkStatus(AttendanceStatus.PRESENT)
                            showEditMenu = false
                        }
                        QuickStatusButton("A", AttendanceStatus.ABSENT, StatusAbsentColor) {
                            onMarkStatus(AttendanceStatus.ABSENT)
                            showEditMenu = false
                        }
                        QuickStatusButton("L", AttendanceStatus.LEAVE, SchoolGold) {
                            onMarkStatus(AttendanceStatus.LEAVE)
                            showEditMenu = false
                        }
                        QuickStatusButton("T", AttendanceStatus.LATE, StatusLateColor) {
                            onMarkStatus(AttendanceStatus.LATE)
                            showEditMenu = false
                        }

                        // WhatsApp notify action if absent
                        if (item.student.parentPhone.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    NotificationHelper.sendWhatsAppMessage(
                                        context = context,
                                        phone = item.student.parentPhone,
                                        message = NotificationHelper.buildMessage(
                                            template = NotificationHelper.TEMPLATE_ROMAN_URDU,
                                            studentName = item.student.name,
                                            rollNo = item.student.rollNo,
                                            className = className,
                                            status = item.attendance?.status ?: AttendanceStatus.ABSENT,
                                            date = date
                                        )
                                    )
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "WhatsApp",
                                    tint = WhatsAppGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStatusButton(
    label: String,
    status: AttendanceStatus,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
        modifier = Modifier
            .clickable { onClick() }
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = "$label - ${status.name}",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

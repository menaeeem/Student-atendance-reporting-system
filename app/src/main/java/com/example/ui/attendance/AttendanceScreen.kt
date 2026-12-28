package com.example.ui.attendance

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AttendanceStatus
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.StudentWithAttendance
import com.example.ui.components.DonationDialog
import com.example.ui.components.SchoolHeader
import com.example.ui.components.SchoolProfileDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolGreenDark
import com.example.ui.theme.SchoolGreenPrimary
import com.example.ui.theme.SmsBlue
import com.example.ui.theme.StatusAbsentBgLight
import com.example.ui.theme.StatusAbsentColor
import com.example.ui.theme.StatusLateBgLight
import com.example.ui.theme.StatusLateColor
import com.example.ui.theme.StatusLeaveBgLight
import com.example.ui.theme.StatusLeaveColor
import com.example.ui.theme.StatusPresentBgLight
import com.example.ui.theme.StatusPresentColor
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.SchoolGoldLight
import com.example.ui.theme.SchoolGreenBorder
import com.example.ui.theme.WhatsAppGreen
import com.example.util.NotificationHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    viewModel: AttendanceViewModel,
    onNavigateToStudents: () -> Unit,
    onOpenFontSize: (() -> Unit)? = null,
    onOpenAbout: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val classes by viewModel.allClasses.collectAsStateWithLifecycle()
    val selectedClass by viewModel.selectedClass.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val studentsWithAttendance by viewModel.studentsWithAttendance.collectAsStateWithLifecycle()
    val summary by viewModel.dailySummary.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val statusFilter by viewModel.attendanceStatusFilter.collectAsStateWithLifecycle()
    val sortOption by viewModel.attendanceSortOption.collectAsStateWithLifecycle()
    val schoolProfile by viewModel.schoolProfile.collectAsStateWithLifecycle()
    val currentAuthUser by viewModel.currentAuthUser.collectAsStateWithLifecycle()
    val canEditProfile = currentAuthUser?.role == com.example.data.model.UserRole.PRINCIPAL || (currentAuthUser?.role == com.example.data.model.UserRole.TEACHER && currentAuthUser?.isIndependent == true)

    var showAbsenteeSheet by remember { mutableStateOf(false) }
    var showDonationDialog by remember { mutableStateOf(false) }
    var showSchoolProfileDialog by remember { mutableStateOf(false) }
    Box(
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

    if (showDonationDialog) {
        DonationDialog(onDismiss = { showDonationDialog = false })
    }

    if (showSchoolProfileDialog) {
        SchoolProfileDialog(
            currentProfile = schoolProfile,
            onDismiss = { showSchoolProfileDialog = false },
            onSave = { updated ->
                viewModel.updateSchoolProfile(updated)
                showSchoolProfileDialog = false
            },
            onClear = {
                viewModel.clearSchoolProfile()
                showSchoolProfileDialog = false
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // School Brand Header with dynamic school profile and donation button
        SchoolHeader(
            schoolProfile = schoolProfile,
            onEnterProfile = if (canEditProfile) { { showSchoolProfileDialog = true } } else null,
            onOpenFontSize = onOpenFontSize,
            onOpenDonate = { showDonationDialog = true },
            onOpenAbout = onOpenAbout
        )

        if (classes.isEmpty()) {
            // Empty Class State when no classes exist yet
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, SchoolGreenBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(2.dp, Color(0xFF063319)),
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(96.dp)
                        ) {
                            if (!schoolProfile.logoUri.isNullOrEmpty()) {
                                coil.compose.AsyncImage(
                                    model = schoolProfile.logoUri,
                                    contentDescription = "School Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.sars_logo),
                                    contentDescription = "School Monogram",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp)
                                    )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (schoolProfile.isConfigured) {
                            Text(
                                text = schoolProfile.schoolName,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = SchoolGreenDark,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )

                            val details = listOfNotNull(
                                schoolProfile.schoolLevel.takeIf { it.isNotBlank() },
                                schoolProfile.gender.takeIf { it.isNotBlank() },
                                schoolProfile.address.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")

                            if (details.isNotBlank()) {
                                Text(
                                    text = details,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }

                            if (schoolProfile.motto.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    color = SchoolGoldLight,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = schoolProfile.motto,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SchoolGreenDark,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Students Attendence System",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = SchoolGreenDark,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )

                            Text(
                                text = "Parental Reporting & Attendance Tracking",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(top = 2.dp)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = { showSchoolProfileDialog = true },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Enter School Profile", fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "No classes added yet. Start by importing a student roster from an Excel sheet or add your class manually.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 19.sp
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = onNavigateToStudents,
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Manage Classes & Students", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // Class Chips Selector
            ClassSelectorBar(
                classes = classes,
                selectedClass = selectedClass,
                onSelectClass = { viewModel.selectClass(it) },
                onManageStudents = onNavigateToStudents
            )

            // Date Controller Bar
            DateControllerBar(
                displayDate = viewModel.getFormattedSelectedDate(),
                isToday = selectedDate == viewModel.todayDateString,
                onPrevDay = { viewModel.changeDateByDays(-1) },
                onNextDay = { viewModel.changeDateByDays(1) },
                onResetToday = { viewModel.resetToToday() }
            )

            // Summary Card
            DailySummaryCard(
                summary = summary,
                absentCount = summary.absentCount,
                onOpenAbsenteeSheet = { showAbsenteeSheet = true }
            )

            // Fast Actions & Search Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Mark All Present
                Button(
                    onClick = { viewModel.markAllPresent() },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("mark_all_present_button")
                ) {
                    Icon(imageVector = Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("All Present", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Quick Absentees Alert Button
                if (summary.absentCount > 0) {
                    Button(
                        onClick = { showAbsenteeSheet = true },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusAbsentColor),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("absentees_alert_button")
                    ) {
                        Icon(imageVector = Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Notify (${summary.absentCount})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Clear Day's Attendance
                OutlinedButton(
                    onClick = { viewModel.clearAttendanceForSelectedDay() },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", fontSize = 11.sp)
                }
            }

            // Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Search by Roll No or Student Name...", fontSize = 13.sp) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .height(50.dp)
            )

            // Attendance Filter & Sort Toolbar (Request 2)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sort Menu Button
                var showSortMenu by remember { mutableStateOf(false) }
                Box {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, SchoolGreenPrimary.copy(alpha = 0.6f)),
                        modifier = Modifier.clickable { showSortMenu = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sort,
                                contentDescription = "Sort order",
                                tint = SchoolGreenPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = sortOption.shortName,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SchoolGreenPrimary
                            )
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
                                        fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sortOption == option) SchoolGreenPrimary else Color.Unspecified
                                    )
                                },
                                leadingIcon = {
                                    if (sortOption == option) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = SchoolGreenPrimary, modifier = Modifier.size(16.dp))
                                    }
                                },
                                onClick = {
                                    viewModel.setAttendanceSortOption(option)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Status Filter Chips (Horizontal Scrollable)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // All Chip
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { viewModel.setAttendanceStatusFilter(null) },
                        label = { Text("All (${summary.totalStudents})", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SchoolGreenPrimary,
                            selectedLabelColor = Color.White
                        )
                    )

                    // Present Chip
                    FilterChip(
                        selected = statusFilter == AttendanceStatus.PRESENT,
                        onClick = {
                            viewModel.setAttendanceStatusFilter(
                                if (statusFilter == AttendanceStatus.PRESENT) null else AttendanceStatus.PRESENT
                            )
                        },
                        label = { Text("Present (${summary.presentCount})", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StatusPresentColor,
                            selectedLabelColor = Color.White
                        )
                    )

                    // Absent Chip
                    FilterChip(
                        selected = statusFilter == AttendanceStatus.ABSENT,
                        onClick = {
                            viewModel.setAttendanceStatusFilter(
                                if (statusFilter == AttendanceStatus.ABSENT) null else AttendanceStatus.ABSENT
                            )
                        },
                        label = { Text("Absent (${summary.absentCount})", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StatusAbsentColor,
                            selectedLabelColor = Color.White
                        )
                    )

                    // Leave Chip
                    FilterChip(
                        selected = statusFilter == AttendanceStatus.LEAVE,
                        onClick = {
                            viewModel.setAttendanceStatusFilter(
                                if (statusFilter == AttendanceStatus.LEAVE) null else AttendanceStatus.LEAVE
                            )
                        },
                        label = { Text("Leave (${summary.leaveCount})", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StatusLeaveColor,
                            selectedLabelColor = Color.White
                        )
                    )

                    // Late Chip
                    FilterChip(
                        selected = statusFilter == AttendanceStatus.LATE,
                        onClick = {
                            viewModel.setAttendanceStatusFilter(
                                if (statusFilter == AttendanceStatus.LATE) null else AttendanceStatus.LATE
                            )
                        },
                        label = { Text("Late (${summary.lateCount})", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StatusLateColor,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Student List Box with weight
            Box(modifier = Modifier.weight(1f)) {
                if (studentsWithAttendance.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (searchQuery.isNotEmpty()) "No students match your search" else "No students in this class yet",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onNavigateToStudents,
                                colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary)
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add / Enroll Students")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(studentsWithAttendance, key = { it.student.id }) { item ->
                            StudentAttendanceCard(
                                item = item,
                                onStatusChange = { status ->
                                    viewModel.markAttendance(item.student, status)
                                },
                                onSendWhatsApp = {
                                    val message = viewModel.getMessageForStudent(item.student, item.attendance?.status ?: AttendanceStatus.ABSENT)
                                    NotificationHelper.sendWhatsAppMessage(
                                        context = context,
                                        phone = item.student.parentPhone,
                                        message = message,
                                        onSuccess = { viewModel.markParentNotified(item.student.id) }
                                    )
                                },
                                onSendSms = {
                                    val message = viewModel.getMessageForStudent(item.student, item.attendance?.status ?: AttendanceStatus.ABSENT)
                                    NotificationHelper.sendSmsMessage(
                                        context = context,
                                        phone = item.student.parentPhone,
                                        message = message,
                                        onSuccess = { viewModel.markParentNotified(item.student.id) }
                                    )
                                },
                                onCallParent = {
                                    NotificationHelper.dialPhone(context, item.student.parentPhone)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Sheet for Absentees
    if (showAbsenteeSheet) {
        val absentees = studentsWithAttendance.filter { it.attendance?.status == AttendanceStatus.ABSENT }
        AbsenteeAlertSheet(
            absentStudents = absentees,
            className = selectedClass?.name ?: "Class",
            date = viewModel.getFormattedSelectedDate(),
            onDismiss = { showAbsenteeSheet = false },
            onMarkNotified = { studentId -> viewModel.markParentNotified(studentId) },
            getMessageForStudent = { student, status -> viewModel.getMessageForStudent(student, status) },
            getBulkAbsenteeReport = { viewModel.getBulkAbsenteeReport() },
            schoolName = schoolProfile.schoolName.ifBlank { "Student Attendance & Reporting System" }
        )
    }
    }
}

@Composable
fun ClassSelectorBar(
    classes: List<SchoolClass>,
    selectedClass: SchoolClass?,
    onSelectClass: (SchoolClass) -> Unit,
    onManageStudents: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        classes.forEach { schoolClass ->
            val isSelected = schoolClass.id == selectedClass?.id
            FilterChip(
                selected = isSelected,
                onClick = { onSelectClass(schoolClass) },
                label = {
                    Text(
                        text = schoolClass.name,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 13.sp
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SchoolGreenPrimary,
                    selectedLabelColor = Color.White
                )
            )
        }

        // Quick add class chip
        OutlinedButton(
            onClick = onManageStudents,
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.height(32.dp)
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Manage", fontSize = 12.sp)
        }
    }
}

@Composable
fun DateControllerBar(
    displayDate: String,
    isToday: Boolean,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onResetToday: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrevDay, modifier = Modifier.size(36.dp)) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Day", modifier = Modifier.size(18.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onResetToday() }
            ) {
                Icon(
                    imageVector = Icons.Default.Today,
                    contentDescription = null,
                    tint = SchoolGreenPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = displayDate,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isToday) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(SchoolGreenPrimary)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text("TODAY", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            IconButton(onClick = onNextDay, modifier = Modifier.size(36.dp)) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Day", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun DailySummaryCard(
    summary: com.example.data.model.DailyClassSummary,
    absentCount: Int,
    onOpenAbsenteeSheet: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Metrics Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SummaryCounter(label = "Total", count = summary.totalStudents, color = MaterialTheme.colorScheme.onSurface)
                SummaryCounter(label = "Present", count = summary.presentCount, color = StatusPresentColor)
                SummaryCounter(label = "Absent", count = summary.absentCount, color = StatusAbsentColor)
                SummaryCounter(label = "Leave", count = summary.leaveCount, color = StatusLeaveColor)
                SummaryCounter(label = "Late", count = summary.lateCount, color = StatusLateColor)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Attendance Rate Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                LinearProgressIndicator(
                    progress = { (summary.attendanceRate / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (summary.attendanceRate >= 75f) SchoolGreenPrimary else StatusAbsentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${String.format("%.0f", summary.attendanceRate)}% Attendance",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (summary.attendanceRate >= 75f) SchoolGreenPrimary else StatusAbsentColor
                )
            }
        }
    }
}

@Composable
fun SummaryCounter(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = count.toString(), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
        Text(text = label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun StudentAttendanceCard(
    item: StudentWithAttendance,
    onStatusChange: (AttendanceStatus) -> Unit,
    onSendWhatsApp: () -> Unit,
    onSendSms: () -> Unit,
    onCallParent: () -> Unit
) {
    val student = item.student
    val currentStatus = item.attendance?.status
    val isNotified = item.attendance?.notifiedParent == true
    val needsNotification = currentStatus == AttendanceStatus.ABSENT || currentStatus == AttendanceStatus.LEAVE || currentStatus == AttendanceStatus.LATE

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = when (currentStatus) {
                AttendanceStatus.PRESENT -> StatusPresentBgLight.copy(alpha = 0.4f)
                AttendanceStatus.ABSENT -> StatusAbsentBgLight.copy(alpha = 0.5f)
                AttendanceStatus.LEAVE -> StatusLeaveBgLight.copy(alpha = 0.4f)
                AttendanceStatus.LATE -> StatusLateBgLight.copy(alpha = 0.4f)
                null -> MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            1.dp,
            when (currentStatus) {
                AttendanceStatus.PRESENT -> StatusPresentColor.copy(alpha = 0.3f)
                AttendanceStatus.ABSENT -> StatusAbsentColor.copy(alpha = 0.4f)
                AttendanceStatus.LEAVE -> StatusLeaveColor.copy(alpha = 0.3f)
                AttendanceStatus.LATE -> StatusLateColor.copy(alpha = 0.3f)
                null -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Top Row: Roll No, Name, and Status Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Roll Number Circle Badge
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            when (currentStatus) {
                                AttendanceStatus.PRESENT -> StatusPresentColor
                                AttendanceStatus.ABSENT -> StatusAbsentColor
                                AttendanceStatus.LEAVE -> StatusLeaveColor
                                AttendanceStatus.LATE -> StatusLateColor
                                null -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = student.rollNo,
                        color = if (currentStatus != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Name & Father Name
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "s/o ${student.fatherName}",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Attendance Status Toggles: [P] [A] [L] [Late]
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusTogglePill(
                        label = "P",
                        isActive = currentStatus == AttendanceStatus.PRESENT,
                        activeColor = StatusPresentColor,
                        onClick = { onStatusChange(AttendanceStatus.PRESENT) }
                    )
                    StatusTogglePill(
                        label = "A",
                        isActive = currentStatus == AttendanceStatus.ABSENT,
                        activeColor = StatusAbsentColor,
                        onClick = { onStatusChange(AttendanceStatus.ABSENT) }
                    )
                    StatusTogglePill(
                        label = "L",
                        isActive = currentStatus == AttendanceStatus.LEAVE,
                        activeColor = StatusLeaveColor,
                        onClick = { onStatusChange(AttendanceStatus.LEAVE) }
                    )
                    StatusTogglePill(
                        label = "Late",
                        isActive = currentStatus == AttendanceStatus.LATE,
                        activeColor = StatusLateColor,
                        onClick = { onStatusChange(AttendanceStatus.LATE) }
                    )
                }
            }

            // Expandable Parent Reporting Actions Bar
            AnimatedVisibility(
                visible = needsNotification,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Parent Phone Info & Status
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isNotified) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Parent Notified",
                                        tint = SchoolGreenPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Notified",
                                        color = SchoolGreenPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Text(
                                        text = "Parent: ${student.parentPhone.ifEmpty { "No phone" }}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Notification Action Buttons
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                // WhatsApp Action
                                Button(
                                    onClick = onSendWhatsApp,
                                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text("WhatsApp", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }

                                // SMS Action
                                Button(
                                    onClick = onSendSms,
                                    colors = ButtonDefaults.buttonColors(containerColor = SmsBlue),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text("SMS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }

                                // Call
                                IconButton(
                                    onClick = onCallParent,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Call,
                                        contentDescription = "Call",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
}

@Composable
fun StatusTogglePill(
    label: String,
    isActive: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = if (label.length > 2) 38.dp else 30.dp, height = 30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isActive) activeColor else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

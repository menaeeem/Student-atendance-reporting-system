package com.example.ui.roles

import android.widget.Toast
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebase.FirestoreErrorHandler
import com.example.data.model.AccountStatus
import com.example.data.model.AuditLogEntry
import com.example.data.model.ExamLockRecord
import com.example.data.model.UserAccount
import com.example.data.repository.AuthRepository
import com.example.ui.attendance.AttendanceViewModel
import com.example.ui.theme.SchoolGreenBorder
import com.example.ui.theme.SchoolGreenDark
import com.example.ui.theme.SchoolGreenLight
import com.example.ui.theme.SchoolGreenPrimary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PrincipalDashboard(
    authRepository: AuthRepository,
    attendanceViewModel: AttendanceViewModel,
    currentUser: UserAccount,
    onNavigateToAttendance: () -> Unit,
    onNavigateToStudents: () -> Unit,
    onNavigateToReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Teachers, 1 = Audit Logs, 2 = Exam Locks

    val teachers by authRepository.getTeachersBySchool(currentUser.schoolCode)
        .collectAsStateWithLifecycle(emptyList())

    val auditLogs by authRepository.getAuditLogsByWorkspace(currentUser.workspaceId)
        .collectAsStateWithLifecycle(emptyList())

    val examLocks by authRepository.getAllExamLocks(currentUser.workspaceId)
        .collectAsStateWithLifecycle(emptyList())

    val pendingTeachers = teachers.filter { it.status == AccountStatus.PENDING }
    val activeTeachers = teachers.filter { it.status == AccountStatus.ACTIVE }
    val disabledTeachers = teachers.filter { it.status == AccountStatus.DISABLED }

    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    var passwordResetUser by remember { mutableStateOf<UserAccount?>(null) }
    var newPasswordInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
    ) {
        // Principal Top Header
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
                    Column {
                        Text(
                            text = "Principal / Admin Console",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "School: ${currentUser.schoolCode.ifBlank { "Main Campus" }} • Administrator: ${currentUser.fullName}",
                            fontSize = 11.5.sp,
                            color = Color(0xFFD1FAE5)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.SupervisorAccount, contentDescription = null, tint = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quick Navigation Shortcuts to existing Attendance, Students, Reports
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onNavigateToAttendance,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Attendance", fontSize = 11.sp, color = SchoolGreenDark, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onNavigateToStudents,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Students", fontSize = 11.sp, color = SchoolGreenDark, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onNavigateToReports,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reports", fontSize = 11.sp, color = SchoolGreenDark, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tabs: Teachers, Audit Logs, Exam Locks
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.White,
            contentColor = SchoolGreenDark,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = SchoolGreenPrimary,
                    height = 3.dp
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Teachers (${teachers.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        if (pendingTeachers.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFEF4444),
                                modifier = Modifier.size(16.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("${pendingTeachers.size}", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text("Audit Log", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = {
                    Text("Exam Locks", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tab Content
        when (selectedTab) {
            0 -> {
                // Teachers Management
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (pendingTeachers.isNotEmpty()) {
                        item {
                            Text(
                                text = "Pending Approval (${pendingTeachers.size})",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309),
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                        items(pendingTeachers) { teacher ->
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
                                border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(teacher.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Username: @${teacher.username} • Phone: ${teacher.phoneNumber.ifBlank { "N/A" }}", fontSize = 11.sp, color = Color.DarkGray)
                                        Text("Registered: ${dateFormat.format(Date(teacher.createdAt))}", fontSize = 10.sp, color = Color.Gray)
                                    }
                                    Button(
                                        onClick = {
                                            coroutineScope.launch {
                                                try {
                                                    authRepository.approveTeacher(
                                                        teacherUsername = teacher.username,
                                                        principalUsername = currentUser.username,
                                                        schoolCode = currentUser.schoolCode
                                                    )
                                                    Toast.makeText(context, "Teacher @${teacher.username} approved!", Toast.LENGTH_SHORT).show()
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (e: Exception) {
                                                    Toast.makeText(
                                                        context,
                                                        FirestoreErrorHandler.toUserFriendlyMessage(e, "Failed to approve teacher."),
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Approve", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Active & Enrolled Teachers (${activeTeachers.size})",
                            fontWeight = FontWeight.Bold,
                            color = SchoolGreenDark,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    if (activeTeachers.isEmpty()) {
                        item {
                            Text("No active teachers enrolled yet. Teachers can self-register using school code '${currentUser.schoolCode}'.", fontSize = 12.sp, color = Color.Gray)
                        }
                    } else {
                        items(activeTeachers) { teacher ->
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                shape = CircleShape,
                                                color = SchoolGreenPrimary.copy(alpha = 0.1f),
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Default.Person, contentDescription = null, tint = SchoolGreenDark, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(teacher.fullName, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                                Text("@${teacher.username} • Phone: ${teacher.phoneNumber.ifBlank { "N/A" }}", fontSize = 11.sp, color = Color.Gray)
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFFDCFCE7)
                                        ) {
                                            Text("ACTIVE", fontSize = 10.sp, color = Color(0xFF15803D), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Actions: Disable, Reset Password
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = {
                                                passwordResetUser = teacher
                                                newPasswordInput = ""
                                            }
                                        ) {
                                            Icon(Icons.Default.LockReset, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Reset Password", fontSize = 11.sp)
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        OutlinedButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    try {
                                                        authRepository.disableTeacher(
                                                            teacherUsername = teacher.username,
                                                            principalUsername = currentUser.username,
                                                            schoolCode = currentUser.schoolCode
                                                        )
                                                        Toast.makeText(context, "Teacher @${teacher.username} disabled.", Toast.LENGTH_SHORT).show()
                                                    } catch (e: CancellationException) {
                                                        throw e
                                                    } catch (e: Exception) {
                                                        Toast.makeText(
                                                            context,
                                                            FirestoreErrorHandler.toUserFriendlyMessage(e, "Failed to disable teacher."),
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text("Disable", fontSize = 11.sp, color = Color.Red)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (disabledTeachers.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Disabled Accounts (${disabledTeachers.size})",
                                fontWeight = FontWeight.Bold,
                                color = Color.Red,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                        items(disabledTeachers) { teacher ->
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                                border = BorderStroke(1.dp, Color(0xFFFECACA)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(teacher.fullName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.DarkGray)
                                        Text("@${teacher.username} (Disabled)", fontSize = 11.sp, color = Color.Red)
                                    }
                                    Button(
                                        onClick = {
                                            coroutineScope.launch {
                                                try {
                                                    authRepository.approveTeacher(
                                                        teacherUsername = teacher.username,
                                                        principalUsername = currentUser.username,
                                                        schoolCode = currentUser.schoolCode
                                                    )
                                                    Toast.makeText(context, "Teacher re-enabled.", Toast.LENGTH_SHORT).show()
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (e: Exception) {
                                                    Toast.makeText(
                                                        context,
                                                        FirestoreErrorHandler.toUserFriendlyMessage(e, "Failed to re-enable teacher."),
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text("Re-enable", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Audit Logs View
                if (auditLogs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No audit log records yet.", color = Color.Gray, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(auditLogs) { log ->
                            Card(
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = SchoolGreenPrimary.copy(alpha = 0.1f)
                                        ) {
                                            Text(log.action, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SchoolGreenDark, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                        Text(dateFormat.format(Date(log.timestamp)), fontSize = 10.sp, color = Color.Gray)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("By: ${log.performedBy} (${log.userRole}) • Target: ${log.target}", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    if (log.details.isNotBlank()) {
                                        Text(log.details, fontSize = 11.sp, color = Color.DarkGray)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Exam Locks & Finalized Attendance
                if (examLocks.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No exam locks created yet.", color = Color.Gray, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(examLocks) { lock ->
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, if (lock.isLocked) Color(0xFFFCA5A5) else Color(0xFFE2E8F0)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(lock.examName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (lock.isLocked) Color(0xFFFEE2E2) else Color(0xFFDCFCE7)
                                        ) {
                                            Text(
                                                if (lock.isLocked) "LOCKED" else "UNLOCKED",
                                                color = if (lock.isLocked) Color.Red else Color(0xFF15803D),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text("Class: ${lock.className} • Period: ${lock.startDate} to ${lock.endDate}", fontSize = 11.5.sp, color = Color.DarkGray)
                                    Text("Min Attendance Requirement: ${lock.minPercentage}%", fontSize = 11.sp, color = SchoolGreenDark)
                                    Text("Locked by: ${lock.lockedBy} on ${dateFormat.format(Date(lock.lockedAt))}", fontSize = 10.sp, color = Color.Gray)

                                    if (lock.isLocked) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Button(
                                            onClick = {
                                                coroutineScope.launch {
                                                    try {
                                                        authRepository.unlockAttendance(
                                                            lockId = lock.id,
                                                            principalUsername = currentUser.username,
                                                            workspaceId = currentUser.workspaceId,
                                                            userRole = currentUser.role
                                                        )
                                                        Toast.makeText(context, "Attendance unlocked for exam ${lock.examName}", Toast.LENGTH_SHORT).show()
                                                    } catch (e: CancellationException) {
                                                        throw e
                                                    } catch (e: Exception) {
                                                        Toast.makeText(
                                                            context,
                                                            FirestoreErrorHandler.toUserFriendlyMessage(e, "Failed to unlock attendance."),
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenDark),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Principal Unlock", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Password Reset Dialog
    val resetTarget = passwordResetUser
    if (resetTarget != null) {
        AlertDialog(
            onDismissRequest = { passwordResetUser = null },
            title = { Text("Reset Password for @${resetTarget.username}", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Enter new password for teacher ${resetTarget.fullName}:", fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPasswordInput,
                        onValueChange = { newPasswordInput = it },
                        label = { Text("New Password") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPasswordInput.trim().length < 4) {
                            Toast.makeText(context, "Password must be at least 4 characters.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        coroutineScope.launch {
                            try {
                                authRepository.resetTeacherPassword(
                                    teacherUsername = resetTarget.username,
                                    newPassword = newPasswordInput.trim(),
                                    principalUsername = currentUser.username,
                                    workspaceId = currentUser.workspaceId
                                )
                                Toast.makeText(context, "Password reset logged for @${resetTarget.username}. Ask them to use Forgot Password on login.", Toast.LENGTH_LONG).show()
                                passwordResetUser = null
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    FirestoreErrorHandler.toUserFriendlyMessage(e, "Failed to reset password."),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary)
                ) {
                    Text("Save New Password")
                }
            },
            dismissButton = {
                TextButton(onClick = { passwordResetUser = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

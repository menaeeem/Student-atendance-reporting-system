package com.example.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AttendanceStatus
import com.example.data.model.SchoolProfile
import com.example.ui.attendance.AttendanceViewModel
import com.example.ui.attendance.FontSizePreference
import com.example.ui.components.ContactUsCard
import com.example.ui.components.DonationDialog
import com.example.ui.components.JazzCashRed
import com.example.ui.components.SchoolHeader
import com.example.ui.components.SchoolProfileDialog
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolGoldDark
import com.example.ui.theme.SchoolGoldLight
import com.example.ui.theme.SchoolGreenBorder
import com.example.ui.theme.SchoolGreenDark
import com.example.ui.theme.SchoolGreenLight
import com.example.ui.theme.SchoolGreenPrimary
import com.example.ui.theme.WhatsAppGreen
import com.example.util.NotificationHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: AttendanceViewModel,
    onOpenAbout: (() -> Unit)? = null,
    onOpenSignUp: (() -> Unit)? = null,
    onOpenWelcome: (() -> Unit)? = null,
    onLogout: (() -> Unit)? = null,
    onOpenPrincipalConsole: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val templateType by viewModel.selectedTemplateType.collectAsStateWithLifecycle()
    val customTemplate by viewModel.customTemplateText.collectAsStateWithLifecycle()
    val fontPreference by viewModel.fontSizePreference.collectAsStateWithLifecycle()
    val currentSchoolProfile by viewModel.schoolProfile.collectAsStateWithLifecycle()
    val currentUserProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val currentAuthUser by viewModel.currentAuthUser.collectAsStateWithLifecycle()
    val canEditProfile = currentAuthUser?.role == com.example.data.model.UserRole.PRINCIPAL || (currentAuthUser?.role == com.example.data.model.UserRole.TEACHER && currentAuthUser?.isIndependent == true)

    var showDonationDialog by remember { mutableStateOf(false) }
    var showSchoolProfileDialog by remember { mutableStateOf(false) }
    var showProfileScreen by remember { mutableStateOf(false) }
    var showJoinSchoolDialog by remember { mutableStateOf(false) }
    var showLeaveSchoolDialog by remember { mutableStateOf(false) }
    var joinSchoolCodeInput by remember { mutableStateOf("") }

    var previewStatus by remember { mutableStateOf(AttendanceStatus.ABSENT) }

    val samplePreview = NotificationHelper.buildMessage(
        template = customTemplate,
        studentName = "Muhammad Ali",
        rollNo = "101",
        className = "10th - Science",
        status = previewStatus,
        date = viewModel.todayDateString,
        schoolName = currentSchoolProfile.schoolName.ifBlank { "Student Attendence & Reporting System" }
    )

    if (showProfileScreen) {
        ProfileScreen(
            viewModel = viewModel,
            onDismiss = { showProfileScreen = false },
            modifier = modifier
        )
        return
    }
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
            currentProfile = currentSchoolProfile,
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

    // Join a School Dialog with Confirmation Warning
    if (showJoinSchoolDialog) {
        var confirmedWarning by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showJoinSchoolDialog = false },
            title = { Text("Join a School", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "Enter the School Code provided by your Principal:",
                        fontSize = 12.5.sp,
                        color = Color.DarkGray
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = joinSchoolCodeInput,
                        onValueChange = { joinSchoolCodeInput = it },
                        label = { Text("School Code") },
                        placeholder = { Text("e.g. 31240009") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = Color(0xFFFEF2F2),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("⚠️ Confirmation Warning", fontWeight = FontWeight.Bold, color = Color(0xFFB91C1C), fontSize = 11.5.sp)
                            Text(
                                "Joining this school will transfer all your personal classes, students, and attendance records into that school's workspace.",
                                fontSize = 10.5.sp,
                                color = Color(0xFF991B1B)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (joinSchoolCodeInput.trim().isNotBlank()) {
                            viewModel.joinSchool(joinSchoolCodeInput.trim()) { success ->
                                if (success) {
                                    Toast.makeText(context, "Request sent to school ${joinSchoolCodeInput.uppercase()}! Please sign in again once your Principal approves your account.", Toast.LENGTH_LONG).show()
                                }
                                showJoinSchoolDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary)
                ) {
                    Text("Confirm & Move Data")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinSchoolDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Leave School Dialog with Confirmation Warning
    if (showLeaveSchoolDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveSchoolDialog = false },
            title = { Text("Leave School", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "Are you sure you want to leave this school?",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = Color(0xFFFEF3C7),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Confirmation: You will detach and keep a personal workspace copy of your own classes and students in Independent Teacher mode.",
                            fontSize = 11.sp,
                            color = Color(0xFF92400E),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.leaveSchool { success ->
                            if (success) {
                                Toast.makeText(context, "You are now in Independent Teacher mode.", Toast.LENGTH_LONG).show()
                            }
                            showLeaveSchoolDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Leave School")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveSchoolDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Surface Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.5.dp, SchoolGreenPrimary),
                    modifier = Modifier.size(42.dp)
                ) {
                    if (!currentSchoolProfile.logoUri.isNullOrEmpty()) {
                        AsyncImage(
                            model = currentSchoolProfile.logoUri,
                            contentDescription = "School Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.sars_logo),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "School & System Settings",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreenDark
                    )
                    Text(
                        text = "School Profile, Donations, Eye Sight & Alerts",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (onOpenWelcome != null) {
                    IconButton(
                        onClick = onOpenWelcome,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Welcome Screen & Monogram",
                            tint = SchoolGreenPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                IconButton(
                    onClick = { showDonationDialog = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VolunteerActivism,
                        contentDescription = "Donate via JazzCash",
                        tint = JazzCashRed,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // User Account / Profile Card
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, SchoolGreenBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SchoolGreenLight,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        tint = SchoolGreenDark,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (currentUserProfile.isLoggedIn && currentUserProfile.name.isNotBlank()) currentUserProfile.name else "Registered User",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SchoolGreenDark
                                )
                                Text(
                                    text = if (currentUserProfile.emailOrPhone.isNotBlank()) "${currentUserProfile.role} • ${currentUserProfile.emailOrPhone}" else "Signed in with SARS Account",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Independent / School Teacher actions
                        val authUser by viewModel.currentAuthUser.collectAsStateWithLifecycle()
                        if (authUser?.role == com.example.data.model.UserRole.TEACHER) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val isIndep = authUser?.isIndependent == true || authUser?.schoolCode.isNullOrBlank()
                            if (isIndep) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFF0FDF4),
                                    border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Independent Teacher Mode", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = SchoolGreenDark)
                                            Text("Personal private workspace. No school code linked.", fontSize = 10.5.sp, color = Color.Gray)
                                        }
                                        Button(
                                            onClick = { showJoinSchoolDialog = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text("Join a School", fontSize = 11.sp)
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFEFF6FF),
                                    border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("School Teacher: ${authUser?.schoolCode}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF1D4ED8))
                                            Text("Attached to school workspace.", fontSize = 10.5.sp, color = Color.Gray)
                                        }
                                        OutlinedButton(
                                            onClick = { showLeaveSchoolDialog = true },
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text("Leave School", fontSize = 11.sp, color = Color.Red)
                                        }
                                    }
                                }
                            }
                        }

                        if (onOpenPrincipalConsole != null && authUser?.role == com.example.data.model.UserRole.PRINCIPAL) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = onOpenPrincipalConsole,
                                colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenDark),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.SupervisorAccount, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Principal Console (Manage Teachers & Audits)", fontSize = 12.sp)
                            }
                        }

                        if (onLogout != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onLogout,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.ExitToApp, contentDescription = null, tint = Color.Red, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sign Out / Log Out", fontSize = 12.sp, color = Color.Red, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // PROFILE CARD (Styled like other Settings items)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, SchoolGreenBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SchoolGreenLight,
                                border = BorderStroke(1.5.dp, SchoolGreenPrimary),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Badge,
                                        contentDescription = null,
                                        tint = SchoolGreenPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Profile",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SchoolGreenDark
                                )
                                Text(
                                    text = "View profile details and manage password",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = { showProfileScreen = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Badge,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Open Profile",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // SCHOOL PROFILE CARD (With button to enter/edit profile)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, if (currentSchoolProfile.isConfigured) SchoolGreenPrimary else Color(0xFFCBD5E1)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (currentSchoolProfile.isConfigured) SchoolGreenLight else Color(0xFFF1F5F9),
                                border = if (currentSchoolProfile.isConfigured) BorderStroke(1.5.dp, SchoolGreenPrimary) else null,
                                modifier = Modifier.size(46.dp)
                            ) {
                                if (currentSchoolProfile.isConfigured && !currentSchoolProfile.logoUri.isNullOrEmpty()) {
                                    AsyncImage(
                                        model = currentSchoolProfile.logoUri,
                                        contentDescription = "School Logo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else if (currentSchoolProfile.isConfigured) {
                                    Image(
                                        painter = painterResource(id = R.drawable.sars_logo),
                                        contentDescription = "School Monogram",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp)
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.School,
                                            contentDescription = null,
                                            tint = SchoolGreenPrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                if (currentSchoolProfile.isConfigured) {
                                    Text(
                                        text = currentSchoolProfile.schoolName,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SchoolGreenDark
                                    )
                                    val details = listOfNotNull(
                                        currentSchoolProfile.schoolLevel.takeIf { it.isNotBlank() },
                                        currentSchoolProfile.gender.takeIf { it.isNotBlank() },
                                        currentSchoolProfile.address.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    if (details.isNotBlank()) {
                                        Text(
                                            text = details,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "School Profile",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SchoolGreenDark
                                    )
                                    Text(
                                        text = "No school profile configured yet",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (canEditProfile) {
                            // Button to enter profile
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showSchoolProfileDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (currentSchoolProfile.isConfigured) Icons.Default.Edit else Icons.Default.School,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (currentSchoolProfile.isConfigured) "Edit School Profile" else "Enter School Profile",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (currentSchoolProfile.isConfigured) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.clearSchoolProfile()
                                            Toast.makeText(context, "School profile cleared", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                                        border = BorderStroke(1.dp, Color.Red.copy(alpha = 0.5f))
                                    ) {
                                        Text("Clear", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // CLOUD FIRESTORE MIGRATION & SYNC CARD (Requirement 8)
            item {
                val migrationState by viewModel.migrationState.collectAsStateWithLifecycle()
                val isMigrationAlreadyDone = viewModel.isCloudMigrationDone()

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, SchoolGreenBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SchoolGreenLight,
                                border = BorderStroke(1.5.dp, SchoolGreenPrimary),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isMigrationAlreadyDone) Icons.Default.CloudDone else Icons.Default.CloudUpload,
                                        contentDescription = null,
                                        tint = SchoolGreenPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cloud Data Sync",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SchoolGreenDark
                                )
                                Text(
                                    text = "Upload phone database to Cloud Firestore",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        when (val state = migrationState) {
                            is com.example.ui.attendance.AttendanceViewModel.MigrationState.Loading -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = SchoolGreenPrimary
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Uploading existing phone data to cloud...",
                                        fontSize = 12.sp,
                                        color = SchoolGreenDark,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            is com.example.ui.attendance.AttendanceViewModel.MigrationState.Success -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SchoolGreenLight,
                                    border = BorderStroke(1.dp, SchoolGreenBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = SchoolGreenPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Cloud Upload Complete!",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SchoolGreenDark
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Migrated ${state.result.classesMigrated} classes, ${state.result.studentsMigrated} students, ${state.result.attendanceMigrated} attendance records, and ${state.result.dailyLogsMigrated} logs.",
                                            fontSize = 11.5.sp,
                                            color = SchoolGreenDark
                                        )
                                    }
                                }
                            }
                            is com.example.ui.attendance.AttendanceViewModel.MigrationState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFFEF2F2),
                                    border = BorderStroke(1.dp, Color(0xFFFECACA)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.ErrorOutline,
                                                contentDescription = null,
                                                tint = Color.Red,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Upload Failed",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.Red
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = state.message,
                                            fontSize = 11.5.sp,
                                            color = Color(0xFF991B1B)
                                        )
                                    }
                                }
                            }
                            is com.example.ui.attendance.AttendanceViewModel.MigrationState.Idle -> {
                                if (isMigrationAlreadyDone) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(SchoolGreenLight.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                            .padding(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = SchoolGreenPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Phone data has been uploaded to cloud workspace.",
                                            fontSize = 11.5.sp,
                                            color = SchoolGreenDark
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = { viewModel.uploadPhoneDataToCloud() },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            enabled = migrationState !is com.example.ui.attendance.AttendanceViewModel.MigrationState.Loading
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Upload existing phone data to cloud",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 2. DONATION OPTION VIA JAZZCASH (User Request 1)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9F9)),
                    border = BorderStroke(1.5.dp, JazzCashRed),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = JazzCashRed.copy(alpha = 0.12f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.VolunteerActivism,
                                            contentDescription = null,
                                            tint = JazzCashRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Donate for App Work",
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SchoolGreenDark
                                    )
                                    Text(
                                        text = "Accepted via JazzCash Mobile Account",
                                        fontSize = 11.5.sp,
                                        color = JazzCashRed,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = JazzCashRed,
                                modifier = Modifier.padding(start = 4.dp)
                            ) {
                                Text(
                                    text = "JazzCash",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Divider(modifier = Modifier.padding(vertical = 12.dp), color = JazzCashRed.copy(alpha = 0.2f))

                        Text(
                            text = "Support the continuous engineering, zero-server architecture, and classroom tech modernization created by Naeem Sidhu.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Account Details Container
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, JazzCashRed.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Account Holder: Muhammad Naeem Shahzad",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text(
                                            text = "+923017755057",
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = JazzCashRed,
                                            letterSpacing = 0.5.sp
                                        )
                                        Text(
                                            text = "Local dialing: 03017755057",
                                            fontSize = 10.5.sp,
                                            color = Color.Gray
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("JazzCash Number", "+923017755057"))
                                            Toast.makeText(context, "JazzCash number copied: +923017755057", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = JazzCashRed)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copy", fontSize = 11.5.sp, color = JazzCashRed, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showDonationDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = JazzCashRed),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Donation Instructions", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    try {
                                        val url = "https://api.whatsapp.com/send?phone=923017755057&text=" +
                                                Uri.encode("Assalam-o-Alaikum Naeem Sidhu Sb, I want to donate for the Students Attendance & Parental Reporting System app.")
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "WhatsApp not available", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("WhatsApp Developer", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }

            // 3. CONTACT US SECTION (User Request 4)
            item {
                ContactUsCard()
            }

            // 4. Eye-Sight Font Scaling
            item {
                    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.FormatSize,
                    contentDescription = null,
                    tint = SchoolGreenPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Eye Sight & Font Scaling",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Adjust text size across the student list and attendance rolls:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
            )

            FontSizePreference.values().forEach { pref ->
                val isSelected = fontPreference == pref
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) SchoolGreenLight else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.dp, SchoolGreenPrimary) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { viewModel.setFontSizePreference(pref) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { viewModel.setFontSizePreference(pref) },
                            colors = RadioButtonDefaults.colors(selectedColor = SchoolGreenPrimary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))

                        // Single-line layout: Title + subtitle on ONE row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = pref.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) SchoolGreenDark else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "• ${pref.subtitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }
            }
        }
    }
}
            // 5. Template Selector & Customizer
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Parent Alert Message Template",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Select preset language or customize the notification text sent to parents via SMS and WhatsApp:",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                        )

                        // Preset Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = templateType == "ROMAN_URDU",
                                onClick = { viewModel.setTemplateType("ROMAN_URDU") },
                                label = { Text("Roman Urdu (Standard)") }
                            )
                            FilterChip(
                                selected = templateType == "URDU",
                                onClick = { viewModel.setTemplateType("URDU") },
                                label = { Text("اردو (Urdu)") }
                            )
                            FilterChip(
                                selected = templateType == "ENGLISH",
                                onClick = { viewModel.setTemplateType("ENGLISH") },
                                label = { Text("English") }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = customTemplate,
                            onValueChange = { viewModel.updateCustomTemplate(it) },
                            label = { Text("Message Body Template") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 4,
                            maxLines = 8,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Tap tag to insert placeholder:",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "{student_name}",
                                "{roll_no}",
                                "{class_name}",
                                "{date}",
                                "{status}",
                                "{school_name}"
                            ).forEach { tag ->
                                AssistChip(
                                    onClick = {
                                        viewModel.updateCustomTemplate("$customTemplate $tag")
                                    },
                                    label = { Text(tag, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }

            // Live Preview Card
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "💬 Live Parent Preview",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                FilterChip(
                                    selected = previewStatus == AttendanceStatus.ABSENT,
                                    onClick = { previewStatus = AttendanceStatus.ABSENT },
                                    label = { Text("Absent", fontSize = 10.sp) }
                                )
                                FilterChip(
                                    selected = previewStatus == AttendanceStatus.LEAVE,
                                    onClick = { previewStatus = AttendanceStatus.LEAVE },
                                    label = { Text("Leave", fontSize = 10.sp) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Message Balloon
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(topStart = 0.dp, topEnd = 12.dp, bottomEnd = 12.dp, bottomStart = 12.dp))
                                .background(WhatsAppGreen.copy(alpha = 0.12f))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = samplePreview,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
}

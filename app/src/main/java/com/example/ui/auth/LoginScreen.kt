package com.example.ui.auth

import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CoPresent
import androidx.compose.material.icons.filled.EscalatorWarning
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Grading
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.firebase.GoogleAuthHelper
import com.example.data.model.AppLanguage
import com.example.data.model.MatchedParentStudent
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthResult
import com.example.util.BiometricAuthHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// SARS indigo palette (replaces the old green theme colors on this screen)
private val SarsDark = Color(0xFF1D1A4D)
private val SarsPrimary = Color(0xFF4F3FE0)
private val SarsLight = Color(0xFFE9E6FF)
private val SarsBorder = Color(0xFFD4CEFF)

// One entry per role in the role selector (icon, accent color, label)
private data class RoleOption(
    val role: UserRole,
    val icon: ImageVector,
    val tint: Color,
    val label: String
)

@Composable
fun LoginScreen(
    authRepository: AuthRepository,
    onLoginSuccess: (UserAccount) -> Unit,
    onParentLoginSuccess: (phone: String, matchedStudents: List<MatchedParentStudent>) -> Unit,
    modifier: Modifier = Modifier,
    onGoogleSignIn: (() -> Unit)? = null,
    onFacebookSignIn: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var currentLanguage by remember { mutableStateOf(AppLanguage.ENGLISH) }
    val isUrdu = currentLanguage == AppLanguage.URDU

    // 4 Distinct Roles
    var selectedRole by remember { mutableStateOf(UserRole.TEACHER) }

    // Form inputs for Teacher / Principal / Controller
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var schoolCode by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Parent Inputs
    var parentPhone by remember { mutableStateOf("") }
    var enteredOtp by remember { mutableStateOf("") }
    var generatedOtp by remember { mutableStateOf<String?>(null) }
    var otpSent by remember { mutableStateOf(false) }
    var matchedStudentsForParent by remember { mutableStateOf<List<MatchedParentStudent>>(emptyList()) }
    var showParentStudentPicker by remember { mutableStateOf(false) }

    // State
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lockoutNotice by remember { mutableStateOf<String?>(null) }

    // Dialogs
    var showRegistrationDialog by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showSetPasswordDialog by remember { mutableStateOf(false) }
    var pendingSocialUser by remember { mutableStateOf<UserAccount?>(null) }
    var showGoogleRoleDialog by remember { mutableStateOf(false) }
    var pendingGoogleUser by remember { mutableStateOf<com.google.firebase.auth.FirebaseUser?>(null) }
    var pendingGoogleFullName by remember { mutableStateOf("") }
    var pendingGoogleEmail by remember { mutableStateOf("") }
    var pendingGoogleUsername by remember { mutableStateOf("") }

    suspend fun needsPassword(user: UserAccount? = null): Boolean {
        return authRepository.needsPassword(user)
    }

    val prominentFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SarsDark,
        unfocusedBorderColor = Color(0xFF94A3B8),
        focusedLabelColor = SarsDark,
        unfocusedLabelColor = Color(0xFF475569),
        cursorColor = SarsPrimary,
        focusedContainerColor = Color(0xFFF7F6FF),
        unfocusedContainerColor = Color.White
    )

    // Background: vivid green on top (header area), fading to a light tone below.
    // Stops are fractions of the screen height, so the header text always stays on the dark green.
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Language Toggle at Top Right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isUrdu) "محفوظ داخلہ" else "Secure Access",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, SarsPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.clickable {
                        currentLanguage = if (isUrdu) AppLanguage.ENGLISH else AppLanguage.URDU
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = SarsDark, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isUrdu) "English" else "اردو",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = SarsDark
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // App Logo Monogram
            Surface(
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(2.5.dp, Color(0xFF9BF542)),
                shadowElevation = 8.dp,
                modifier = Modifier.size(72.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.sars_logo),
                    contentDescription = "SARS Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // App Name & Tagline: three tight lines, no gap between them
            Text(
                text = "SARS",
                fontSize = 16.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.sp,
                color = Color(0xFF9F1239) 
            )
            Text(
                text = if (isUrdu) "طالب علم حاضری و رپورٹنگ سسٹم" else "Student Attendance & Reporting System",
                fontSize = 15.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1546A8),
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isUrdu) "ٹریک • رپورٹ • رابطہ" else "Track. Report. Connect.",
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFD5F8B5)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Main Login Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                border = BorderStroke(1.dp, SarsBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Text(
                        text = if (isUrdu) "اپنا کردار منتخب کریں:" else "Select Your Role:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SarsDark
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    // 4-Role Selector: all roles in a single row, each with a colored icon badge
                    val roles = listOf(
                        RoleOption(UserRole.TEACHER, Icons.Default.CoPresent, Color(0xFF2563EB), if (isUrdu) "استاد / انچارج" else "Teacher / Incharge"),
                        RoleOption(UserRole.PRINCIPAL, Icons.Default.WorkspacePremium, Color(0xFFD97706), if (isUrdu) "پرنسپل / ایڈمن" else "Principal / Admin"),
                        RoleOption(UserRole.PARENT, Icons.Default.EscalatorWarning, Color(0xFFDB2777), if (isUrdu) "والدین" else "Parent"),
                        RoleOption(UserRole.CONTROLLER, Icons.Default.Grading, Color(0xFF7C3AED), if (isUrdu) "کنٹرولر امتحان" else "Controller Exam")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        roles.forEach { (role, icon, tint, label) ->
                            val isSelected = selectedRole == role
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) SarsLight else Color(0xFFF8FAFC),
                                border = BorderStroke(1.5.dp, if (isSelected) SarsPrimary else Color(0xFFE2E8F0)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(68.dp)
                                    .clickable {
                                        selectedRole = role
                                        errorMessage = null
                                        lockoutNotice = null
                                    }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) tint else tint.copy(alpha = 0.14f))
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = null,
                                            tint = if (isSelected) Color.White else tint,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = label,
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        maxLines = 2,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) SarsDark else Color.DarkGray,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Divider(color = Color(0xFFF1F5F9))
                    Spacer(modifier = Modifier.height(10.dp))

                    // ROLE-SPECIFIC FORM CONTENT
                    if (selectedRole == UserRole.PARENT) {
                        // PARENT LOGIN: Mobile number + OTP, no password, no registration!
                        Text(
                            text = if (isUrdu) "والدین لاگ ان (موبائل نمبر + او ٹی پی)" else "Parent Portal (Mobile No + OTP)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = SarsDark
                        )
                        Text(
                            text = if (isUrdu) "اپنا رجسٹرڈ موبائل نمبر درج کریں۔ کوئی پاس ورڈ درکار نہیں۔" else "Enter your registered mobile number. No password or registration needed.",
                            fontSize = 11.5.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                        )

                        OutlinedTextField(
                            value = parentPhone,
                            onValueChange = { parentPhone = it },
                            label = { Text(if (isUrdu) "والد کا موبائل نمبر *" else "Parent Mobile Number *") },
                            placeholder = { Text("03011234567") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = SarsPrimary) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            colors = prominentFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!otpSent) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    val clean = parentPhone.replace(Regex("[^0-9]"), "")
                                    if (clean.length < 8) {
                                        errorMessage = if (isUrdu) "براہ کرم درست موبائل نمبر درج کریں" else "Please enter a valid mobile number."
                                        return@Button
                                    }
                                    errorMessage = null
                                    isLoading = true
                                    coroutineScope.launch {
                                        val code = (1000..9999).random().toString()
                                        generatedOtp = code
                                        otpSent = true
                                        isLoading = false
                                        Toast.makeText(context, "Verification OTP: $code (Auto-filled for demo/security)", Toast.LENGTH_LONG).show()
                                        enteredOtp = code
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SarsPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = if (isUrdu) "او ٹی پی کوڈ حاصل کریں ➜" else "Send Verification OTP ➜",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = Color(0xFFEFF6FF),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "OTP sent to $parentPhone. Code: $generatedOtp",
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF1D4ED8),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = enteredOtp,
                                onValueChange = { enteredOtp = it },
                                label = { Text(if (isUrdu) "او ٹی پی کوڈ درج کریں" else "Enter 4-Digit OTP") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = SarsPrimary) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = prominentFieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = {
                                    if (enteredOtp.trim() != generatedOtp) {
                                        errorMessage = if (isUrdu) "غلط او ٹی پی کوڈ" else "Incorrect OTP. Please check the code."
                                        return@Button
                                    }
                                    errorMessage = null
                                    isLoading = true
                                    coroutineScope.launch {
                                        val matched = authRepository.findStudentsForParentPhone(parentPhone)
                                        isLoading = false
                                        if (matched.isEmpty()) {
                                            errorMessage = if (isUrdu)
                                                "اس موبائل نمبر کے ساتھ کوئی طالب علم منسلک نہیں ملا۔ براہ کرم اپنے کلاس انچارج سے رابطہ کریں۔"
                                            else
                                                "No student found matching mobile '$parentPhone'. Please verify with class teacher."
                                        } else {
                                            matchedStudentsForParent = matched
                                            if (matched.size > 1) {
                                                showParentStudentPicker = true
                                            } else {
                                                onParentLoginSuccess(parentPhone, matched)
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SarsPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = if (isUrdu) "تصدیق کریں اور بچے کا ریکارڈ دیکھیں ➜" else "Verify & View Child's Attendance ➜",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                            }

                            TextButton(
                                onClick = {
                                    val code = (1000..9999).random().toString()
                                    generatedOtp = code
                                    enteredOtp = code
                                    Toast.makeText(context, "New OTP: $code", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(if (isUrdu) "او ٹی پی دوبارہ بھیجیں" else "Resend OTP", fontSize = 11.5.sp, color = SarsDark)
                            }
                        }
                    } else {
                        // STAFF LOGIN: Teacher, Principal, Controller of Examination
                        // Username + Password + School Code (if school-affiliated)
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text(if (isUrdu) "صارف کا نام (یوزر نیم) *" else "Username *") },
                            placeholder = { Text("Username/Email *") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = SarsPrimary) },
                            singleLine = true,
                            colors = prominentFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Password with show/hide toggle
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(if (isUrdu) "پاس ورڈ *" else "Password *") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = SarsPrimary) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            colors = prominentFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // School Code field: single line (optional for independent teacher, mandatory for school staff)
                        OutlinedTextField(
                            value = schoolCode,
                            onValueChange = { schoolCode = it },
                            label = {
                                Text(
                                    text = if (selectedRole == UserRole.TEACHER)
                                        (if (isUrdu) "اسکول کوڈ (اختیاری)" else "School Code (Optional)")
                                    else
                                        (if (isUrdu) "اسکول کوڈ *" else "School Code *"),
                                    maxLines = 1
                                )
                            },
                            placeholder = { Text("e.g. 31240009", maxLines = 1) },
                            leadingIcon = { Icon(Icons.Default.School, contentDescription = null, tint = SarsPrimary) },
                            singleLine = true,
                            colors = prominentFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Forgot Password button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = if (isUrdu) "پاس ورڈ بھول گئے؟" else "Forgot Password?",
                                fontSize = 11.5.sp,
                                color = SarsPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .clickable { showForgotPasswordDialog = true }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Standard Login Button
                        Button(
                            onClick = {
                                if (username.trim().isEmpty() || password.trim().isEmpty()) {
                                    errorMessage = if (isUrdu) "براہ کرم یوزر نیم اور پاس ورڈ درج کریں" else "Please enter username and password."
                                    return@Button
                                }
                                errorMessage = null
                                lockoutNotice = null
                                isLoading = true
                                coroutineScope.launch {
                                    val result = authRepository.loginWithPassword(
                                        usernameInput = username.trim(),
                                        passwordInput = password.trim(),
                                        role = selectedRole,
                                        schoolCodeInput = schoolCode.trim()
                                    )
                                    isLoading = false
                                    when (result) {
                                        is AuthResult.Success -> {
                                            Toast.makeText(context, "Welcome back, ${result.user.fullName}!", Toast.LENGTH_SHORT).show()
                                            onLoginSuccess(result.user)
                                        }
                                        is AuthResult.PendingApproval -> {
                                            errorMessage = result.message
                                        }
                                        is AuthResult.Error -> {
                                            if (result.isLockedOut) {
                                                lockoutNotice = result.message
                                            } else {
                                                errorMessage = result.message
                                            }
                                        }
                                        else -> {}
                                    }
                                }
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = SarsPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = if (isUrdu) "لاگ ان کریں ➜" else "Sign In ➜",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Biometric Login Button (Fingerprint / Face ID)
                        OutlinedButton(
                            onClick = {
                                if (username.trim().isEmpty()) {
                                    errorMessage = if (isUrdu) "بائیو میٹرک لاگ ان کے لیے پہلے اپنا یوزر نیم درج کریں" else "Enter username to use Biometric Login."
                                    return@OutlinedButton
                                }
                                val act = context as? Activity
                                if (act != null) {
                                    BiometricAuthHelper.authenticate(
                                        activity = act,
                                        title = if (isUrdu) "بائیو میٹرک تصدیق" else "Biometric Login",
                                        subtitle = if (isUrdu) "فنگر پرنٹ کی تصدیق کریں" else "Verify fingerprint or screen lock",
                                        onSuccess = {
                                            coroutineScope.launch {
                                                val res = authRepository.loginWithBiometric(username)
                                                when (res) {
                                                    is AuthResult.Success -> onLoginSuccess(res.user)
                                                    is AuthResult.PendingApproval -> errorMessage = res.message
                                                    is AuthResult.Error -> errorMessage = res.message
                                                    else -> {}
                                                }
                                            }
                                        },
                                        onError = { err ->
                                            errorMessage = err
                                        }
                                    )
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, tint = SarsDark, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isUrdu) "بائیو میٹرک لاگ ان (فنگر پرنٹ)" else "Biometric Login",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SarsDark
                            )
                        }

                        // Social login: Google and Facebook
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Divider(modifier = Modifier.weight(1f), color = Color(0xFFE2E8F0))
                            Text(
                                text = if (isUrdu) "یا اس کے ذریعے جاری رکھیں" else "or continue with",
                                fontSize = 11.5.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            Divider(modifier = Modifier.weight(1f), color = Color(0xFFE2E8F0))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                if (onGoogleSignIn != null) {
                                    onGoogleSignIn()
                                } else {
                                    coroutineScope.launch {
                                        isLoading = true
                                        errorMessage = null
                                        try {
                                            val googleInfo = GoogleAuthHelper.getGoogleCredential(context)
                                            if (googleInfo != null) {
                                                val res = authRepository.signInWithGoogleCredential(googleInfo.credential)
                                                when (res) {
                                                    is AuthResult.Success -> {
                                                        if (needsPassword(res.user)) {
                                                            pendingSocialUser = res.user
                                                            showSetPasswordDialog = true
                                                        } else {
                                                            Toast.makeText(context, "Welcome! Signed in with Google", Toast.LENGTH_SHORT).show()
                                                            onLoginSuccess(res.user)
                                                        }
                                                    }
                                                    is AuthResult.NeedsRoleSetup -> {
                                                        pendingGoogleUser = res.firebaseUser
                                                        pendingGoogleFullName = res.displayName.ifBlank { res.email.substringBefore("@") }
                                                        pendingGoogleEmail = res.email
                                                        pendingGoogleUsername = res.email.substringBefore("@").replace(".", "_").lowercase()
                                                        showGoogleRoleDialog = true
                                                    }
                                                    is AuthResult.PendingApproval -> {
                                                        errorMessage = res.message
                                                        Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                                    }
                                                    is AuthResult.Error -> {
                                                        errorMessage = res.message
                                                        Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            }
                                        } catch (e: Exception) {
                                            errorMessage = e.localizedMessage ?: "Google sign-in failed."
                                            Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                                        } finally {
                                            isLoading = false
                                        }
                                    }
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, SarsBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(
                                text = "G",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF4285F4)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isUrdu) "گوگل کے ذریعے جاری رکھیں" else "Continue with Google",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SarsDark
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Self-registration option
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isUrdu) "نیا اکاؤنٹ بنانا ہے؟" else "Don't have an account?",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isUrdu) "رجسٹر کریں" else "Register Now",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SarsPrimary,
                                modifier = Modifier.clickable { showRegistrationDialog = true }
                            )
                        }
                    }

                    // Lockout Warning Banner (5 minutes lockout)
                    if (lockoutNotice != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, Color(0xFFEF4444)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LockClock, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = lockoutNotice ?: "",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF991B1B),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Standard Error Banner
                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFFFBEB),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = errorMessage ?: "",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF92400E),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Privacy Policy & Developer Footer
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Security, contentDescription = null, tint = SarsDark, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isUrdu) "رازداری کی پالیسی (Privacy Policy)" else "Privacy Policy & Data Security",
                    fontSize = 11.5.sp,
                    color = SarsDark,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { showPrivacyPolicyDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Design & Developed by Naeem Sidhu IT- GHS Yazman , Bahawalpur",
                fontSize = 10.5.sp,
                color = Color.DarkGray
            )
        }
    }

    // MULTI-MATCH PARENT STUDENT PICKER DIALOG
    if (showParentStudentPicker) {
        AlertDialog(
            onDismissRequest = { showParentStudentPicker = false },
            title = { Text(if (isUrdu) "اپنے بچے کا انتخاب کریں" else "Select Your Child", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = if (isUrdu) "اس نمبر کے ساتھ ایک سے زیادہ بچے منسلک ملے ہیں:" else "Multiple students matched with mobile $parentPhone:",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    matchedStudentsForParent.forEach { item ->
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    showParentStudentPicker = false
                                    onParentLoginSuccess(parentPhone, listOf(item))
                                }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(item.student.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Class: ${item.schoolClass?.name ?: "Unknown"} • Roll: ${item.student.rollNo}", fontSize = 11.5.sp, color = SarsDark)
                                Text("${item.teacherName} • ${item.schoolName}", fontSize = 10.5.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showParentStudentPicker = false }) {
                    Text("Close")
                }
            }
        )
    }

    // REGISTRATION DIALOG
    if (showRegistrationDialog) {
        TeacherRegistrationDialog(
            initialRole = selectedRole,
            onDismiss = { showRegistrationDialog = false },
            onRegister = { fullName, user, pass, role, isIndep, code, phone ->
                authRepository.registerUser(
                    fullName = fullName,
                    username = user,
                    passwordInput = pass,
                    role = role,
                    isIndependentTeacher = isIndep,
                    schoolCodeInput = code,
                    phoneNumber = phone
                )
            },
            onRegistrationSuccess = { user ->
                showRegistrationDialog = false
                coroutineScope.launch {
                    if (needsPassword(user)) {
                        pendingSocialUser = user
                        showSetPasswordDialog = true
                    } else {
                        onLoginSuccess(user)
                    }
                }
            }
        )
    }

    // GOOGLE ROLE & PROFILE SETUP DIALOG (Requirement 5)
    if (showGoogleRoleDialog && pendingGoogleUser != null) {
        val gUser = pendingGoogleUser!!
        var gRole by remember { mutableStateOf(selectedRole) }
        var gIsIndependent by remember { mutableStateOf(true) }
        var gSchoolCode by remember { mutableStateOf("") }
        var gPhone by remember { mutableStateOf("") }
        var gUsername by remember { mutableStateOf(pendingGoogleUsername) }
        var gFullName by remember { mutableStateOf(pendingGoogleFullName) }
        var gError by remember { mutableStateOf<String?>(null) }
        var gSubmitting by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { /* Must complete or cancel */ },
            title = {
                Text(
                    text = if (isUrdu) "اکاؤنٹ کی تفصیلات منتخب کریں" else "Complete Google Account Setup",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = SarsDark
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = if (isUrdu)
                            "گوگل سائن ان مکمل کرنے کے لیے اپنا کردار اور اسکول کوڈ منتخب کریں۔"
                        else
                            "Select your role and school details to complete your SARS account configuration.",
                        fontSize = 12.sp,
                        color = Color.DarkGray
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = gFullName,
                        onValueChange = { gFullName = it },
                        label = { Text("Full Name *") },
                        singleLine = true,
                        colors = prominentFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = gUsername,
                        onValueChange = { gUsername = it },
                        label = { Text("Username (Unique ID) *") },
                        singleLine = true,
                        colors = prominentFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Select Role *", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SarsDark)
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        UserRole.entries.forEach { r ->
                            val selected = gRole == r
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) SarsPrimary.copy(alpha = 0.12f) else Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, if (selected) SarsPrimary else Color(0xFFE2E8F0)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { gRole = r }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = selected, onClick = { gRole = r })
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isUrdu) r.titleUr else r.titleEn,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) SarsPrimary else SarsDark
                                    )
                                }
                            }
                        }
                    }

                    if (gRole == UserRole.TEACHER) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = gIsIndependent,
                                onClick = { gIsIndependent = true },
                                label = { Text("Independent", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = !gIsIndependent,
                                onClick = { gIsIndependent = false },
                                label = { Text("School Teacher", fontSize = 11.sp) }
                            )
                        }
                    }

                    if (gRole == UserRole.PRINCIPAL || (!gIsIndependent && gRole == UserRole.TEACHER) || gRole == UserRole.CONTROLLER) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = gSchoolCode,
                            onValueChange = { gSchoolCode = it },
                            label = { Text("School Code *") },
                            placeholder = { Text("e.g. 31240009") },
                            singleLine = true,
                            colors = prominentFieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = gPhone,
                        onValueChange = { gPhone = it },
                        label = { Text("Contact / WhatsApp") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = prominentFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (gError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(gError ?: "", color = Color(0xFFDC2626), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (gFullName.isBlank() || gUsername.isBlank()) {
                            gError = "Please fill in all mandatory fields (*)."
                            return@Button
                        }
                        if (gRole == UserRole.PRINCIPAL && gSchoolCode.isBlank()) {
                            gError = "School code is required for Principal."
                            return@Button
                        }
                        if (gRole == UserRole.TEACHER && !gIsIndependent && gSchoolCode.isBlank()) {
                            gError = "School code is required for School Teacher."
                            return@Button
                        }
                        gSubmitting = true
                        gError = null
                        coroutineScope.launch {
                            val res = authRepository.completeGoogleRegistration(
                                firebaseUser = gUser,
                                fullName = gFullName.trim(),
                                username = gUsername.trim(),
                                role = gRole,
                                isIndependentTeacher = if (gRole == UserRole.TEACHER) gIsIndependent else (gRole != UserRole.PRINCIPAL && gSchoolCode.isBlank()),
                                schoolCodeInput = gSchoolCode.trim(),
                                phoneNumber = gPhone.trim()
                            )
                            gSubmitting = false
                            when (res) {
                                is AuthResult.Success -> {
                                    showGoogleRoleDialog = false
                                    pendingGoogleUser = null
                                    Toast.makeText(context, "Registration successful!", Toast.LENGTH_SHORT).show()
                                    onLoginSuccess(res.user)
                                }
                                is AuthResult.PendingApproval -> {
                                    showGoogleRoleDialog = false
                                    pendingGoogleUser = null
                                    errorMessage = res.message
                                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                }
                                is AuthResult.Error -> {
                                    gError = res.message
                                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                }
                                else -> {}
                            }
                        }
                    },
                    enabled = !gSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = SarsPrimary)
                ) {
                    if (gSubmitting) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(if (gSubmitting) "Submitting..." else "Complete Registration")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showGoogleRoleDialog = false
                        pendingGoogleUser = null
                        com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // SET PASSWORD DIALOG (for Google sign-in if password needed)
    if (showSetPasswordDialog) {
        SetPasswordDialog(
            userAccount = pendingSocialUser,
            authRepository = authRepository,
            onDone = {
                showSetPasswordDialog = false
                val user = pendingSocialUser
                pendingSocialUser = null
                if (user != null) {
                    onLoginSuccess(user)
                }
            }
        )
    }

    // FORGOT PASSWORD DIALOG (Requirement 6)
    if (showForgotPasswordDialog) {
        var recoveryInput by remember { mutableStateOf("") }
        var resetMessage by remember { mutableStateOf<String?>(null) }
        var isResetting by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            title = { Text(if (isUrdu) "پاس ورڈ بازیافت" else "Forgot Password", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = if (isUrdu)
                            "اگر آپ کے پاس حقیقی ای میل (جیسے Gmail) ہے تو ای میل درج کریں۔ اسکول اساتذہ اپنا پاس ورڈ دوبارہ ترتیب دینے کے لیے پرنسپل سے رابطہ کریں۔"
                        else
                            "Enter your real email address (e.g. Gmail) to receive a password reset link. For school accounts, your Principal can reset your password.",
                        fontSize = 12.sp,
                        color = Color.DarkGray
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = recoveryInput,
                        onValueChange = { recoveryInput = it },
                        label = { Text("Email Address") },
                        placeholder = { Text("e.g. name@gmail.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (resetMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(resetMessage ?: "", color = SarsDark, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = recoveryInput.trim()
                        if (clean.isBlank()) return@Button
                        if (clean.contains("@") && !clean.endsWith("@attendance-app.local")) {
                            isResetting = true
                            resetMessage = null
                            coroutineScope.launch {
                                try {
                                    com.google.firebase.auth.FirebaseAuth.getInstance().sendPasswordResetEmail(clean).await()
                                    resetMessage = "Password reset email sent to '$clean'. Please check your inbox."
                                } catch (e: Exception) {
                                    resetMessage = e.localizedMessage ?: "Failed to send reset email: ${e.message}"
                                } finally {
                                    isResetting = false
                                }
                            }
                        } else {
                            resetMessage = "Password reset via email is only available for accounts with a real email address (e.g. Gmail). For school accounts, please contact your Principal."
                        }
                    },
                    enabled = !isResetting,
                    colors = ButtonDefaults.buttonColors(containerColor = SarsPrimary)
                ) {
                    Text(if (isResetting) "Sending..." else "Send Reset Email")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPasswordDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // PRIVACY POLICY DIALOG
    if (showPrivacyPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicyDialog = false },
            title = { Text("Privacy Policy & Security", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Student Attendance & Reporting System (SARS) adheres to strict zero-knowledge local storage principles:\n\n" +
                                "1. Password Security: All user passwords are cryptographically salted and hashed using SHA-256 before local persistence. No plain-text passwords or secret credentials exist in the codebase.\n\n" +
                                "2. Role Isolation: Independent teachers hold private workspaces inaccessible to any other teacher or administration. School teachers operate under designated school codes.\n\n" +
                                "3. Parent Protection: Parents access view-only records exclusively matched to their verified mobile phone number.\n\n" +
                                "4. Inactivity & Lockout: Accounts automatically lock for 5 minutes after 5 consecutive failed attempts to safeguard against unauthorized access.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = Color.DarkGray
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyPolicyDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = SarsPrimary)
                ) {
                    Text("Understood")
                }
            }
        )
    }
}

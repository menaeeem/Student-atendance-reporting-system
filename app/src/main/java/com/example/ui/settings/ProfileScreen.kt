package com.example.ui.settings

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UserProfile
import com.example.ui.attendance.AttendanceViewModel
import com.example.ui.theme.SchoolGreenBorder
import com.example.ui.theme.SchoolGreenDark
import com.example.ui.theme.SchoolGreenLight
import com.example.ui.theme.SchoolGreenPrimary
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val SarsDark = Color(0xFF1D1A4D)
private val SarsPrimary = Color(0xFF4F3FE0)
private val SarsBorder = Color(0xFFD4CEFF)

@Composable
fun ProfileScreen(
    viewModel: AttendanceViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val auth = FirebaseAuth.getInstance()
    val db = com.example.data.firebase.FirebaseProvider.getFirestore()
    val currentUser = auth.currentUser

    val authUser by viewModel.currentAuthUser.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()

    var fullName by remember { mutableStateOf(authUser?.fullName ?: userProfile.name) }
    var phoneNumber by remember { mutableStateOf(authUser?.phoneNumber ?: "") }
    var emailOrUser by remember { mutableStateOf(currentUser?.email ?: authUser?.username ?: userProfile.emailOrPhone) }

    // Password fields
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var hasPasswordProvider by remember {
        mutableStateOf(currentUser?.providerData?.any { it.providerId == "password" } == true)
    }
    val hasGoogleProvider = currentUser?.providerData?.any { it.providerId == "google.com" } == true

    var isSavingProfile by remember { mutableStateOf(false) }
    var isSavingPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successNotice by remember { mutableStateOf<String?>(null) }

    BackHandler { onDismiss() }

    LaunchedEffect(Unit) {
        val fbUser = auth.currentUser
        if (fbUser != null) {
            hasPasswordProvider = fbUser.providerData.any { it.providerId == "password" }
            if (fbUser.email != null) {
                emailOrUser = fbUser.email!!
            }
        }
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "User Profile & Security",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Manage account details and password",
                        fontSize = 11.5.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Profile Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, SchoolGreenBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {

                    // User Identity Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SchoolGreenLight,
                            border = BorderStroke(2.dp, SchoolGreenPrimary),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = SchoolGreenDark,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fullName.ifBlank { "SARS User" },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = SchoolGreenDark
                            )
                            Text(
                                text = emailOrUser,
                                fontSize = 12.sp,
                                color = Color.Gray
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SchoolGreenLight,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                ) {
                                    Text(
                                        text = authUser?.role?.titleEn ?: userProfile.role,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SchoolGreenDark,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }

                                if (hasGoogleProvider) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFFE8F0FE),
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Google Account",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1A73E8),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Divider(color = Color(0xFFE2E8F0))
                    Spacer(modifier = Modifier.height(14.dp))

                    // SECTION 1: Personal Details
                    Text(
                        text = "Account Information",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SarsDark
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = SarsPrimary) },
                        singleLine = true,
                        colors = prominentFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = emailOrUser,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Email / Username (Permanent)") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = Color.Gray) },
                        singleLine = true,
                        colors = prominentFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it },
                        label = { Text("Phone Number") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = SarsPrimary) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = prominentFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (authUser?.schoolCode?.isNotBlank() == true) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = authUser?.schoolCode ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("School Code") },
                            leadingIcon = { Icon(Icons.Default.School, contentDescription = null, tint = Color.Gray) },
                            singleLine = true,
                            colors = prominentFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (fullName.trim().isBlank()) {
                                errorMessage = "Full Name cannot be empty."
                                return@Button
                            }
                            isSavingProfile = true
                            errorMessage = null
                            successNotice = null
                            coroutineScope.launch {
                                try {
                                    val user = auth.currentUser
                                    if (user != null) {
                                        val db = com.example.data.firebase.FirebaseProvider.getFirestore()
                                        db.collection("users").document(user.uid).update(
                                            mapOf(
                                                "name" to fullName.trim(),
                                                "phoneNumber" to phoneNumber.trim()
                                            )
                                        ).await()
                                    }
                                    viewModel.saveUserProfile(
                                        UserProfile(
                                            isLoggedIn = true,
                                            name = fullName.trim(),
                                            emailOrPhone = emailOrUser,
                                            authType = userProfile.authType,
                                            role = userProfile.role
                                        )
                                    )
                                    val currentAcc = authUser
                                    if (currentAcc != null) {
                                        val updated = currentAcc.copy(
                                            fullName = fullName.trim(),
                                            phoneNumber = phoneNumber.trim()
                                        )
                                        viewModel.setCurrentAuthUser(updated)
                                    }
                                    successNotice = "Profile details updated successfully!"
                                    Toast.makeText(context, "Profile details updated", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    errorMessage = e.localizedMessage ?: "Failed to update profile."
                                } finally {
                                    isSavingProfile = false
                                }
                            }
                        },
                        enabled = !isSavingProfile,
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isSavingProfile) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("Save Profile Changes", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Divider(color = Color(0xFFE2E8F0))
                    Spacer(modifier = Modifier.height(16.dp))

                    // SECTION 2: Password Management
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = SarsPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasPasswordProvider) "Change Password" else "Set Password for Email Login",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SarsDark
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (hasPasswordProvider)
                            "Enter a new password below to update your account password."
                        else
                            "You signed in with Google. Set a password below to allow logging in directly with your email and password.",
                        fontSize = 11.5.sp,
                        color = Color.DarkGray
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    if (hasPasswordProvider) {
                        OutlinedTextField(
                            value = currentPassword,
                            onValueChange = { currentPassword = it },
                            label = { Text("Current Password *") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = SarsPrimary) },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            colors = prominentFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text(if (hasPasswordProvider) "New Password *" else "Password *") },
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

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirm Password *") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = SarsPrimary) },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        colors = prominentFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (hasPasswordProvider && currentPassword.trim().isEmpty()) {
                                errorMessage = "Please enter your current password."
                                return@Button
                            }
                            if (newPassword.trim().length < 6) {
                                errorMessage = "Password must be at least 6 characters long."
                                return@Button
                            }
                            if (newPassword.trim() != confirmPassword.trim()) {
                                errorMessage = "Passwords do not match."
                                return@Button
                            }

                            isSavingPassword = true
                            errorMessage = null
                            successNotice = null

                            coroutineScope.launch {
                                try {
                                    val user = auth.currentUser
                                    if (user == null) {
                                        errorMessage = "Please log in again."
                                        isSavingPassword = false
                                        return@launch
                                    }
                                    val email = user.email ?: "$emailOrUser@attendance-app.local"

                                    val cleanNewPass = newPassword.trim()
                                    if (hasPasswordProvider) {
                                        // Requirement 6: re-authenticate first, then updatePassword
                                        val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(email, currentPassword.trim())
                                        user.reauthenticate(credential).await()
                                        user.updatePassword(cleanNewPass).await()
                                        successNotice = "Password updated successfully!"
                                    } else {
                                        // Set password for user with Google provider
                                        val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(email, cleanNewPass)
                                        user.linkWithCredential(credential).await()
                                        val username = (authUser?.username ?: email.substringBefore("@").replace(".", "_")).lowercase()
                                        db.collection("usernames").document(username).set(mapOf("uid" to user.uid, "email" to email)).await()
                                        try {
                                            db.collection("users").document(user.uid).update("hasPassword", true).await()
                                        } catch (e: Exception) {
                                            android.util.Log.w("ProfileScreen", "Failed to update hasPassword: ${e.message}")
                                        }
                                        hasPasswordProvider = true
                                        successNotice = "Password set successfully! You can now log in with email and password."
                                    }

                                    currentPassword = ""
                                    newPassword = ""
                                    confirmPassword = ""
                                    Toast.makeText(context, successNotice ?: "Password updated", Toast.LENGTH_LONG).show()
                                } catch (e: Exception) {
                                    val msg = e.localizedMessage ?: e.message ?: "Failed to set/update password."
                                    errorMessage = msg
                                } finally {
                                    isSavingPassword = false
                                }
                            }
                        },
                        enabled = !isSavingPassword,
                        colors = ButtonDefaults.buttonColors(containerColor = SarsPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isSavingPassword) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (hasPasswordProvider) "Update Password" else "Set Password",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }

                    // Notice and Error Banners
                    if (successNotice != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF0FDF4),
                            border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = successNotice ?: "",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF166534),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = errorMessage ?: "",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF991B1B),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

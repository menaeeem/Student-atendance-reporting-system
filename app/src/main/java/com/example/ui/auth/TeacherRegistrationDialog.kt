package com.example.ui.auth

import android.widget.Toast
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
import androidx.compose.material.icons.filled.CheckCircle 
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CoPresent
import androidx.compose.material.icons.filled.Grading
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.firebase.GoogleAuthHelper
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.data.repository.AuthResult
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// SARS indigo palette (replaces the old green theme colors on this screen)
private val SarsDark = Color(0xFF1D1A4D)
private val SarsPrimary = Color(0xFF4F3FE0)
private val SarsLight = Color(0xFFE9E6FF)
private val SarsBorder = Color(0xFFD4CEFF)

// One entry per role in the role selector (matches LoginScreen)
private data class RegRoleOption(
    val role: UserRole,
    val icon: ImageVector,
    val tint: Color,
    val label: String
)

@Composable
fun TeacherRegistrationDialog(
    initialRole: UserRole = UserRole.TEACHER,
    onDismiss: () -> Unit,
    onRegister: suspend (
        fullName: String,
        username: String,
        password: String,
        role: UserRole,
        isIndependent: Boolean,
        schoolCode: String,
        phoneNumber: String
    ) -> AuthResult,
    onRegisterWithGoogle: (suspend (
        fullName: String,
        gmail: String,
        password: String,
        role: UserRole,
        isIndependent: Boolean,
        schoolCode: String,
        phoneNumber: String
    ) -> AuthResult)? = null,
    onRegistrationSuccess: ((UserAccount) -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // ---- SAME STATE (unchanged) ----
    var selectedRole by remember { mutableStateOf(initialRole) }
    var isIndependentTeacher by remember { mutableStateOf(true) }
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var schoolCode by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }

    var isGoogleLinked by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successNotice by remember { mutableStateOf<String?>(null) }

    // ---- Field colors (unchanged) ----
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SarsPrimary,
        unfocusedBorderColor = Color(0xFFE2E8F0),
        focusedLabelColor = SarsPrimary,
        unfocusedLabelColor = Color(0xFF94A3B8),
        cursorColor = SarsPrimary,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        focusedLeadingIconColor = SarsPrimary,
        unfocusedLeadingIconColor = Color(0xFF94A3B8)
    )
    val prominentFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SarsDark,
        unfocusedBorderColor = Color(0xFF94A3B8),
        focusedLabelColor = SarsDark,
        unfocusedLabelColor = Color(0xFF475569),
        cursorColor = SarsPrimary,
        focusedContainerColor = Color(0xFFF7F6FF),
        unfocusedContainerColor = Color.White
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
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
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                // ---------- TOP BAR ----------
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "New Account",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // ---------- LOGO + TITLES ----------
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
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = "Create Account",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Register to access SARS",
                    fontSize = 13.sp,
                    color = Color.Red.copy(alpha = 0.85f)
                )

                Spacer(modifier = Modifier.height(7.dp))

                // ---------- MAIN CARD ----------
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    tonalElevation = 4.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {

                        // ---------- ROLE SELECTOR (matches LoginScreen) ----------
                        Text(
                            "Register as",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0F4C9C)
                        )
                        Spacer(modifier = Modifier.height(5.dp))

                        // 3 roles with icon badges — same style as LoginScreen
                        val roles = listOf(
                            RegRoleOption(
                                UserRole.TEACHER,
                                Icons.Default.CoPresent,
                                Color(0xFF2563EB),
                                "Teacher / Incharge"
                            ),
                            RegRoleOption(
                                UserRole.PRINCIPAL,
                                Icons.Default.WorkspacePremium,
                                Color(0xFFD97706),
                                "Principal / Admin"
                            ),
                            RegRoleOption(
                                UserRole.CONTROLLER,
                                Icons.Default.Grading,
                                Color(0xFF7C3AED),
                                "Controller Exam"
                            )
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
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (isSelected) SarsPrimary else Color(0xFFE2E8F0)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(68.dp)
                                        .clickable { selectedRole = role }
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
                                                .background(
                                                    if (isSelected) tint else tint.copy(alpha = 0.14f)
                                                )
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

                        Spacer(modifier = Modifier.height(10.dp))

                        // ---------- TEACHER MODE ----------
if (selectedRole == UserRole.TEACHER) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF1F5F9),
        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Teacher Mode",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E293B),
                letterSpacing = 0.4.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeRow(
                    selected = isIndependentTeacher,
                    title = "Independent Teacher",
                    subtitle = "No school code. Personal workspace.",
                    modifier = Modifier.weight(1f),
                    onClick = { isIndependentTeacher = true }
                )
                ModeRow(
                    selected = !isIndependentTeacher,
                    title = "School Teacher",
                    subtitle = "Requires school code. Principal approval.",
                    modifier = Modifier.weight(1f),
                    onClick = { isIndependentTeacher = false }
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
}

                        // Google Sign-In for registration
                      
                        // ---------- FIELDS ----------
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("Full Name *") },
                            placeholder = { Text("e.g. Muhammad Naeem Shahzad") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = SarsPrimary) },
                            singleLine = true,
                            colors = prominentFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(7.dp))

                        OutlinedTextField(
                            value = username,
                            onValueChange = { if (!isGoogleLinked) username = it },
                            readOnly = isGoogleLinked,
                            label = { Text("Username (Unique ID) *") },     
                            placeholder = { Text("e.g. naeem_sidhu") },    
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = SarsPrimary) },
                            singleLine = true,
                            colors = prominentFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(7.dp))          

                        if (selectedRole != UserRole.TEACHER || !isIndependentTeacher) {
                            OutlinedTextField(
                                value = schoolCode,
                                onValueChange = { schoolCode = it },
                                label = { Text("School Code *") },
                                placeholder = { Text("e.g. 31240009") },
                                leadingIcon = { Icon(Icons.Default.School, contentDescription = null, tint = SarsPrimary) },
                                singleLine = true,
                                colors = prominentFieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(7.dp))
                        }

                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = { phoneNumber = it },
                            label = { Text("Contact / WhatsApp") },
                            placeholder = { Text("e.g. 03017755057") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = SarsPrimary) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            colors = prominentFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(7.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password *") },
                            placeholder = { Text("Enter password") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = SarsPrimary) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = SarsPrimary
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            colors = prominentFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(7.dp))

                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text("Confirm Password *") },
                            placeholder = { Text("Re-enter password") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = SarsPrimary) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            colors = prominentFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // ---------- MESSAGES ----------
                        if (errorMessage != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFEF2F2),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = null,
                                        tint = Color(0xFFDC2626),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        errorMessage ?: "",
                                        color = Color(0xFFDC2626),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        if (successNotice != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFF0FDF4),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF15803D),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        successNotice ?: "",
                                        color = Color(0xFF15803D),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // ---------- SUBMIT ----------
                        Button(
                            onClick = {
                                errorMessage = null
                                if (fullName.trim().isEmpty() || username.trim().isEmpty() || password.trim().isEmpty()) {
                                    errorMessage = "Please fill in all mandatory fields (*)."
                                    return@Button
                                }
                                val trimmedPassword = password.trim()
                                val trimmedConfirm = confirmPassword.trim()
                                if (trimmedPassword.length < 6) {
                                    errorMessage = "Password must be at least 6 characters long."
                                    return@Button
                                }
                                if (trimmedPassword != trimmedConfirm) {
                                    errorMessage = "Passwords do not match."
                                    return@Button
                                }
                                if (selectedRole != UserRole.TEACHER || !isIndependentTeacher) {
                                    if (schoolCode.trim().isEmpty()) {
                                        errorMessage = "School code is required for school accounts."
                                        return@Button
                                    }
                                }

                                isSubmitting = true
                                coroutineScope.launch {
                                    val res = if (isGoogleLinked && onRegisterWithGoogle != null) {
                                        onRegisterWithGoogle(
                                            fullName.trim(),
                                            username.trim(),
                                            trimmedPassword,
                                            selectedRole,
                                            isIndependentTeacher,
                                            schoolCode.trim(),
                                            phoneNumber.trim()
                                        )
                                    } else {
                                        onRegister(
                                            fullName.trim(),
                                            username.trim(),
                                            trimmedPassword,
                                            selectedRole,
                                            isIndependentTeacher,
                                            schoolCode.trim(),
                                            phoneNumber.trim()
                                        )
                                    }
                                    isSubmitting = false
                                    when (res) {
                                        is AuthResult.Success -> {
                                            Toast.makeText(context, "Registration successful!", Toast.LENGTH_LONG).show()
                                            if (isGoogleLinked && onRegistrationSuccess != null) {
                                                onRegistrationSuccess(res.user)
                                            } else {
                                                onDismiss()
                                            }
                                        }
                                        is AuthResult.PendingApproval -> {
                                            successNotice = res.message
                                            Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                        }
                                        is AuthResult.Error -> {
                                            errorMessage = res.message
                                        }
                                        else -> {}
                                    }
                                }
                            },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SarsPrimary,
                                disabledContainerColor = SarsPrimary.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                if (isSubmitting) "Registering..." else "Complete Registration",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // ---------- FOOTER ----------
                        Text(
                            text = "Already have an account? Log in",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .clickable { onDismiss() }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

// ---------- Helpers (unchanged) ----------

@Composable
private fun ModeRow(
    selected: Boolean,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) SarsPrimary.copy(alpha = 0.06f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp)
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = SarsPrimary),
            modifier = Modifier.size(28.dp)
        )
        Column(modifier = Modifier.padding(start = 2.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 13.sp, color = Color(0xFF0F172A))
            Text(subtitle, fontSize = 9.sp, lineHeight = 11.sp, color = Color(0xFF64748B))
        }
    }
}

@Composable
private fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: ImageVector? = null,
    colors: TextFieldColors,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onToggleVisibility: (() -> Unit)? = null,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(12.dp),
    leadingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 11.sp) },
        placeholder = { Text(placeholder, fontSize = 11.5.sp, color = Color(0xFF94A3B8)) },
        leadingIcon = leadingIcon ?: icon?.let {
            { Icon(it, contentDescription = null, modifier = Modifier.size(17.dp)) }
        },
        trailingIcon = if (isPassword && onToggleVisibility != null) {
            {
                IconButton(onClick = onToggleVisibility, modifier = Modifier.size(34.dp)) {
                    Icon(
                        if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                        tint = Color(0xFF94A3B8)
                    )
                }
            }
        } else null,
        visualTransformation = if (isPassword && !passwordVisible)
            PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = singleLine,
        colors = colors,
        shape = shape,
        modifier = modifier
    )
}
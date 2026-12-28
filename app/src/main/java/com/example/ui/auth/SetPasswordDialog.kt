package com.example.ui.auth

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.UserAccount
import com.example.data.repository.AuthRepository
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val SarsDark = Color(0xFF1D1A4D)
private val SarsPrimary = Color(0xFF4F3FE0)
private val SarsBorder = Color(0xFFD4CEFF)

@Composable
fun SetPasswordDialog(
    userAccount: UserAccount? = null,
    authRepository: AuthRepository? = null,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val prominentFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SarsDark,
        unfocusedBorderColor = Color(0xFF94A3B8),
        focusedLabelColor = SarsDark,
        unfocusedLabelColor = Color(0xFF475569),
        cursorColor = SarsPrimary,
        focusedContainerColor = Color(0xFFF7F6FF),
        unfocusedContainerColor = Color.White
    )

    // The dialog must not be dismissible until a password is set
    Dialog(
        onDismissRequest = { /* Non-dismissible until password set */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Shield / Lock Icon Header
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .background(SarsPrimary.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = SarsPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Set Account Password",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = SarsDark
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "You signed in with Google/Facebook. Please set a password so you can also log in directly with your email or username.",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // New Password Field
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password *", fontSize = 12.sp) },
                    placeholder = { Text("Enter password (min 6 characters)", fontSize = 11.5.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = SarsPrimary, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null,
                                tint = SarsPrimary,
                                modifier = Modifier.size(18.dp)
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

                Spacer(modifier = Modifier.height(10.dp))

                // Confirm Password Field
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm Password *", fontSize = 12.sp) },
                    placeholder = { Text("Re-enter password", fontSize = 11.5.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = SarsPrimary, modifier = Modifier.size(18.dp))
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    colors = prominentFieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Error Message Notice
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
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

                Spacer(modifier = Modifier.height(16.dp))

                // Submit Button
                Button(
                    onClick = {
                        val cleanPassword = password.trim()
                        val cleanConfirm = confirmPassword.trim()

                        errorMessage = null
                        if (cleanPassword.isEmpty()) {
                            errorMessage = "Please enter a password."
                            return@Button
                        }
                        if (cleanPassword.length < 6) {
                            errorMessage = "Password must be at least 6 characters long."
                            return@Button
                        }
                        if (cleanPassword != cleanConfirm) {
                            errorMessage = "Passwords do not match."
                            return@Button
                        }

                        isSubmitting = true
                        coroutineScope.launch {
                            try {
                                val currentUser = FirebaseAuth.getInstance().currentUser
                                if (currentUser == null) {
                                    errorMessage = "No authenticated user found. Please sign in again."
                                    isSubmitting = false
                                    return@launch
                                }
                                val email = currentUser.email ?: (userAccount?.username + "@attendance-app.local")
                                if (email.isBlank()) {
                                    errorMessage = "Authenticated user does not have an email address."
                                    isSubmitting = false
                                    return@launch
                                }

                                val hasPassword = currentUser.providerData.any { it.providerId == "password" }
                                if (hasPassword) {
                                    currentUser.updatePassword(cleanPassword).await()
                                } else {
                                    val credential = EmailAuthProvider.getCredential(email, cleanPassword)
                                    currentUser.linkWithCredential(credential).await()
                                }

                                val username = (userAccount?.username ?: email.substringBefore("@").replace(".", "_")).lowercase()
                                val db = com.example.data.firebase.FirebaseProvider.getFirestore()
                                val usernameDocRef = db.collection("usernames").document(username)
                                usernameDocRef.set(mapOf("uid" to currentUser.uid, "email" to email)).await()

                                try {
                                    db.collection("users").document(currentUser.uid).update("hasPassword", true).await()
                                } catch (e: Exception) {
                                    android.util.Log.w("SetPasswordDialog", "Could not update hasPassword: ${e.message}")
                                }

                                Toast.makeText(context, "Password set successfully!", Toast.LENGTH_SHORT).show()
                                isSubmitting = false
                                onDone()
                            } catch (e: Exception) {
                                isSubmitting = false
                                errorMessage = e.localizedMessage ?: e.message ?: "Failed to set password."
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = SarsPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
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
                        text = if (isSubmitting) "Saving..." else "Save Password & Continue ➜",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

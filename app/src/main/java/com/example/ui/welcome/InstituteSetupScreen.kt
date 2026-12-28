package com.example.ui.welcome

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.SchoolProfile
import com.example.ui.theme.SchoolGreenBorder
import com.example.ui.theme.SchoolGreenDark
import com.example.ui.theme.SchoolGreenLight
import com.example.ui.theme.SchoolGreenPrimary

/**
 * Step 2 of 2 Onboarding: Institute Profile Setup.
 * Compulsory setup before the user can access application features.
 */
@Composable
fun InstituteSetupScreen(
    initialProfile: SchoolProfile = SchoolProfile(),
    userName: String = "",
    onSaveProfile: (SchoolProfile) -> Unit,
    onBackToRegistration: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var schoolName by remember { mutableStateOf(initialProfile.schoolName) }
    var schoolLevel by remember { mutableStateOf(initialProfile.schoolLevel.ifBlank { "High School" }) }
    var gender by remember { mutableStateOf(initialProfile.gender.ifBlank { "Co-Education" }) }
    var address by remember { mutableStateOf(initialProfile.address) }
    var emisCode by remember { mutableStateOf(initialProfile.emisCode) }
    var motto by remember { mutableStateOf(initialProfile.motto) }
    var phone by remember { mutableStateOf(initialProfile.phone) }
    var logoUriString by remember { mutableStateOf(initialProfile.logoUri) }

    val levels = listOf("Primary", "Middle School", "High School", "Higher Secondary", "College / Academy")
    val genders = listOf("Boys", "Girls", "Co-Education")

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Ignore if persistable permission is unavailable
            }
            logoUriString = uri.toString()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SchoolGreenDark,
        unfocusedBorderColor = SchoolGreenPrimary.copy(alpha = 0.6f),
        focusedLabelColor = SchoolGreenDark,
        cursorColor = SchoolGreenPrimary,
        focusedContainerColor = Color(0xFFF9FAF9),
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
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBackToRegistration != null) {
                    IconButton(onClick = onBackToRegistration) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Registration",
                            tint = Color.White
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                Text(
                    text = "Step 2 of 2: Institute Profile",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(48.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Step status badge
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
            ) {
                Text(
                    text = "Registration complete ✓ • Now configure your School",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFD1FAE5),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Form Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, SchoolGreenBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Institute Information",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreenDark
                    )
                    Text(
                        text = "This information will be displayed on the application header, attendance logs, and parental WhatsApp/SMS messages.",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                    )

                    // Logo Selection
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF9FAF9), RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(1.5.dp, SchoolGreenBorder),
                            modifier = Modifier.size(56.dp)
                        ) {
                            if (!logoUriString.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(Uri.parse(logoUriString))
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Institute Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.sars_logo),
                                    contentDescription = "Default Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Institute Logo / Crest",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = SchoolGreenDark
                            )
                            Text(
                                text = if (logoUriString.isNullOrBlank()) "Using default SARS logo" else "Custom logo attached",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenLight),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                tint = SchoolGreenDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Upload",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SchoolGreenDark
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // School Name
                    OutlinedTextField(
                        value = schoolName,
                        onValueChange = { schoolName = it },
                        label = { Text("School / Institute Name *") },
                        placeholder = { Text("e.g. Your School Name") },
                        leadingIcon = {
                            Icon(Icons.Default.School, contentDescription = null, tint = SchoolGreenDark)
                        },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Address / Location
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("City / Tehsil / Location *") },
                        placeholder = { Text("e.g. City, Province") },
                        leadingIcon = {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = SchoolGreenDark)
                        },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // School Level chips
                    Text(
                        text = "Institute Level",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreenDark,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        levels.take(3).forEach { lvl ->
                            val isSelected = schoolLevel == lvl
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) SchoolGreenLight else Color(0xFFF9FAF9),
                                border = BorderStroke(1.dp, if (isSelected) SchoolGreenPrimary else Color(0xFFE5E7EB)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { schoolLevel = lvl }
                            ) {
                                Text(
                                    text = lvl,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) SchoolGreenDark else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        levels.drop(3).forEach { lvl ->
                            val isSelected = schoolLevel == lvl
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) SchoolGreenLight else Color(0xFFF9FAF9),
                                border = BorderStroke(1.dp, if (isSelected) SchoolGreenPrimary else Color(0xFFE5E7EB)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { schoolLevel = lvl }
                            ) {
                                Text(
                                    text = lvl,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) SchoolGreenDark else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Campus Gender chips
                    Text(
                        text = "Campus / Gender",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreenDark,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        genders.forEach { g ->
                            val isSelected = gender == g
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) SchoolGreenLight else Color(0xFFF9FAF9),
                                border = BorderStroke(1.dp, if (isSelected) SchoolGreenPrimary else Color(0xFFE5E7EB)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { gender = g }
                            ) {
                                Text(
                                    text = g,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) SchoolGreenDark else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // EMIS Code & Official Phone
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = emisCode,
                            onValueChange = { emisCode = it },
                            label = { Text("EMIS / Code") },
                            placeholder = { Text("31230001") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone") },
                            placeholder = { Text("062-XXXXXXX") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Motto / Tagline
                    OutlinedTextField(
                        value = motto,
                        onValueChange = { motto = it },
                        label = { Text("School Motto / Tagline") },
                        placeholder = { Text("e.g. Knowledge is Power / علم بڑی دولت ہے") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Submit Button
                    Button(
                        onClick = {
                            if (schoolName.trim().isEmpty()) {
                                Toast.makeText(context, "Please enter your school or institute name", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (address.trim().isEmpty()) {
                                Toast.makeText(context, "Please enter your institute location/address", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            val profile = SchoolProfile(
                                schoolName = schoolName.trim(),
                                schoolLevel = schoolLevel.trim(),
                                gender = gender.trim(),
                                address = address.trim(),
                                emisCode = emisCode.trim(),
                                motto = motto.trim(),
                                phone = phone.trim(),
                                logoUri = logoUriString
                            )

                            Toast.makeText(context, "Setup completed! Welcome to SARS.", Toast.LENGTH_SHORT).show()
                            onSaveProfile(profile)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Save Institute & Unlock App",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Footer Developer Info
            Text(
                text = "Student Attendence & Reporting System (SARS)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SchoolGreenDark
            )
            Text(
                text = "Developer: Naeem Sidhu • me.naeeem@gmail.com • +923017755057",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

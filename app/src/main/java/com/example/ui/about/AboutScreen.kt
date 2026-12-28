package com.example.ui.about

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.SchoolProfile
import com.example.ui.components.ContactUsCard
import com.example.ui.components.DonationDialog
import com.example.ui.components.JazzCashRed
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolGoldDark
import com.example.ui.theme.SchoolGoldLight
import com.example.ui.theme.SchoolGreenBorder
import com.example.ui.theme.SchoolGreenDark
import com.example.ui.theme.SchoolGreenLight
import com.example.ui.theme.SchoolGreenPrimary
import com.example.ui.theme.WhatsAppGreen

@Composable
fun AboutScreen(
    schoolProfile: SchoolProfile = SchoolProfile(),
    onNavigateBack: (() -> Unit)? = null,
    onEnterProfile: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var showDonationDialog by remember { mutableStateOf(false) }
    var isUrdu by remember { mutableStateOf(false) }

    if (showDonationDialog) {
        DonationDialog(onDismiss = { showDonationDialog = false })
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
            .verticalScroll(scrollState)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (onNavigateBack != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onNavigateBack,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Back to App", fontSize = 13.sp)
                }
            }
        }

        // School Crest & Profile Card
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
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // School Monogram / Custom Logo
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(2.5.dp, Color(0xFF063319)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.size(120.dp)
                ) {
                    if (!schoolProfile.logoUri.isNullOrEmpty()) {
                        AsyncImage(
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
                                .padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (schoolProfile.isConfigured) {
                    Text(
                        text = schoolProfile.schoolName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SchoolGreenDark,
                        textAlign = TextAlign.Center
                    )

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

                    val details = listOfNotNull(
                        schoolProfile.schoolLevel.takeIf { it.isNotBlank() },
                        schoolProfile.gender.takeIf { it.isNotBlank() },
                        schoolProfile.address.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")

                    if (details.isNotBlank()) {
                        Text(
                            text = details,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Text(
                        text = "Student Attendence & Reporting System",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SchoolGreenDark,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "SARS — Track. Report. Connect.",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreenPrimary,
                        modifier = Modifier.padding(top = 2.dp),
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "No school profile configured yet",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                        textAlign = TextAlign.Center
                    )

                    if (onEnterProfile != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onEnterProfile,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Enter School Profile", fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // School Motto Badges
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = SchoolGreenLight,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SchoolGreenBorder)
                    ) {
                        Text(
                            text = schoolProfile.motto.ifBlank { "العلم نور (Knowledge is Light)" },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SchoolGreenDark,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    if (schoolProfile.emisCode.isNotBlank()) {
                        Surface(
                            color = SchoolGoldLight,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SchoolGold.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = schoolProfile.emisCode,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SchoolGoldDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // DONATION CARD (JAZZCASH) - User Request 1
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9F9)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, JazzCashRed)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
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
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.VolunteerActivism,
                                    contentDescription = null,
                                    tint = JazzCashRed,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Donate for App Work",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = SchoolGreenDark
                            )
                            Text(
                                text = "JazzCash Mobile Account Support",
                                fontSize = 11.5.sp,
                                color = JazzCashRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = JazzCashRed
                    ) {
                        Text(
                            text = "JAZZCASH",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 12.dp), color = JazzCashRed.copy(alpha = 0.2f))

                Text(
                    text = "Contributions directly encourage and fund software enhancements, feature expansion, and free education tools developed by Naeem Sidhu.",
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                // JazzCash Details Box
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, JazzCashRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Account Holder: Naeem Sidhu",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "+923017755057",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = JazzCashRed
                                )
                                Text(
                                    text = "Local dialing: 03017755057",
                                    fontSize = 11.sp,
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
                        Text("Transfer Instructions", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            try {
                                val url = "https://api.whatsapp.com/send?phone=923017755057&text=" +
                                        Uri.encode("Assalam-o-Alaikum Naeem Sidhu Sb, I want to donate for Students Attendance & Parental Reporting System app.")
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            } catch (e: Exception) {
                                Toast.makeText(context, "WhatsApp not available", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("WhatsApp Screenshot", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // CONTACT US CARD (User Request 4)
        ContactUsCard()

        Spacer(modifier = Modifier.height(16.dp))

        // Developer Effort & Tribute Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, SchoolGreenPrimary)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Developer Header Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(SchoolGreenPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Badge,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Naeem Sidhu",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = SchoolGreenDark
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Verified Staff",
                                tint = SchoolGreenPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "IT Incharge • Govt. Model High School Yazman",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SchoolGoldDark
                        )
                        Text(
                            text = "Lead Developer & System Architect",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Divider(
                    modifier = Modifier.padding(vertical = 16.dp),
                    color = SchoolGreenBorder
                )

                Text(
                    text = "About the Developer's Effort",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = SchoolGreenDark
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "This application was conceived and engineered by Naeem Sidhu (IT Department, GHS Yazman) to transform student attendance tracking and parent engagement.\n\nKey features engineered into this system:\n" +
                            "• Zero-Paper Workflow: Eliminates paper registers and manual tallying, saving instructional time for teachers.\n" +
                            "• Instant Parent Reporting: 1-tap WhatsApp and SMS absentee alerts bridge the communication gap between families and school staff.\n" +
                            "• Dynamic School Branding: Allows any school in Pakistan or worldwide to set its custom name, level, gender, address, and logo.\n" +
                            "• Bulk Excel / CSV Import: Easy onboarding of full student rosters directly from school spreadsheets or clipboard copy.\n" +
                            "• Eye-Sight Adaptive Typography: Custom font scaling so teachers of all ages can read rolls effortlessly without eye strain.\n" +
                            "• 100% Offline Database: Built on SQLite Room with zero recurring server costs or internet dependencies for daily roll calls.",
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // System Specifications Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "System Information",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SchoolGreenDark
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Application Name:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Students Attendence & Parental Reporting System", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Version:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("v2.0.0 (Universal Edition)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Active School:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(schoolProfile.schoolName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SchoolGreenPrimary)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Developer:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Naeem Sidhu (me.naeeem@gmail.com)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Prominent Bottom Signature
        Text(
            text = "Naeem Sidhu • IT GHS Yazman",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = SchoolGreenPrimary
        )
        Text(
            text = "Dedicated to Excellence in Education • Yazman, Bahawalpur",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 16.dp)
        )
    }
}

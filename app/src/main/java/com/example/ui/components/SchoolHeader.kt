package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.SchoolProfile
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolGoldLight
import com.example.ui.theme.SchoolGreenDark
import com.example.ui.theme.SchoolGreenPrimary

@Composable
fun SchoolHeader(
    modifier: Modifier = Modifier,
    schoolProfile: SchoolProfile = SchoolProfile(),
    onEnterProfile: (() -> Unit)? = null,
    onOpenFontSize: (() -> Unit)? = null,
    onOpenDonate: (() -> Unit)? = null,
    onOpenAbout: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(SchoolGreenDark, SchoolGreenPrimary)
                    ),
                    shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // School Monogram / Custom Logo
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 3.dp,
                    border = BorderStroke(2.dp, Color(0xFF063319)),
                    modifier = Modifier
                        .size(50.dp)
                        .clickable {
                            if (onEnterProfile != null) onEnterProfile()
                            else onOpenAbout?.invoke()
                        }
                ) {
                    if (!schoolProfile.logoUri.isNullOrEmpty()) {
                        AsyncImage(
                            model = schoolProfile.logoUri,
                            contentDescription = "School Logo",
                            contentScale = ContentScale.Crop,
                            error = painterResource(id = R.drawable.sars_logo),
                            placeholder = painterResource(id = R.drawable.sars_logo),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.sars_logo),
                            contentDescription = "School Crest",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                if (schoolProfile.isConfigured) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                if (onEnterProfile != null) onEnterProfile()
                                else onOpenAbout?.invoke()
                            }
                    ) {
                        Text(
                            text = schoolProfile.schoolName,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        val details = listOfNotNull(
                            schoolProfile.schoolLevel.takeIf { it.isNotBlank() },
                            schoolProfile.gender.takeIf { it.isNotBlank() },
                            schoolProfile.address.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")

                        if (details.isNotBlank()) {
                            Text(
                                text = details,
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.padding(top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (schoolProfile.motto.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(SchoolGold)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = schoolProfile.motto,
                                        color = Color.Black,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (schoolProfile.emisCode.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(alpha = 0.22f))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = schoolProfile.emisCode,
                                        color = Color.White,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Not configured by default: Clean Title and button to enter profile
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onEnterProfile?.invoke() }
                    ) {
                        Text(
                            text = "Students Attendence System",
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Parental Reporting System",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.5.sp,
                            maxLines = 1
                        )
                    }

                    if (onEnterProfile != null) {
                        Surface(
                            onClick = onEnterProfile,
                            shape = RoundedCornerShape(18.dp),
                            color = SchoolGold,
                            shadowElevation = 2.dp,
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Enter Profile",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }

                // Quick Action Buttons
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (schoolProfile.isConfigured && onEnterProfile != null) {
                        IconButton(
                            onClick = onEnterProfile,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit School Profile",
                                tint = SchoolGoldLight,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    if (onOpenDonate != null) {
                        IconButton(
                            onClick = onOpenDonate,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolunteerActivism,
                                contentDescription = "Donate via JazzCash",
                                tint = SchoolGoldLight,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (onOpenFontSize != null) {
                        IconButton(
                            onClick = onOpenFontSize,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatSize,
                                contentDescription = "Font Size Setting",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (onOpenAbout != null) {
                        IconButton(
                            onClick = onOpenAbout,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "About Developer & Contact",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

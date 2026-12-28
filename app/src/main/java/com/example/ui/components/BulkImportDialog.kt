package com.example.ui.components

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SchoolClass
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolGreenBorder
import com.example.ui.theme.SchoolGreenDark
import com.example.ui.theme.SchoolGreenLight
import com.example.ui.theme.SchoolGreenPrimary
import com.example.ui.theme.StatusAbsentColor
import com.example.ui.theme.StatusPresentColor
import com.example.util.ExcelImportHelper
import com.example.util.ParsedStudentItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkImportDialog(
    existingClasses: List<SchoolClass>,
    selectedClass: SchoolClass?,
    onImport: (className: String, grade: String, section: String, students: List<ParsedStudentItem>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var isNewClassMode by remember { mutableStateOf(existingClasses.isEmpty()) }
    var selectedExistingClass by remember { mutableStateOf(selectedClass ?: existingClasses.firstOrNull()) }
    var newClassName by remember { mutableStateOf("") }
    var newGrade by remember { mutableStateOf("") }
    var newSection by remember { mutableStateOf("") }

    var isClassDropdownExpanded by remember { mutableStateOf(false) }

    var rawInputText by remember { mutableStateOf("") }

    // Parse parsed items reactively
    val parsedItems by remember(rawInputText) {
        derivedStateOf { ExcelImportHelper.parseExcelText(rawInputText) }
    }

    val validCount by remember(parsedItems) {
        derivedStateOf { parsedItems.count { it.isValid } }
    }

    // CSV File Picker launcher
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val content = stream.bufferedReader().use { it.readText() }
                    rawInputText = content
                }
            } catch (e: Exception) {
                // Ignore or handle
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.UploadFile,
                    contentDescription = null,
                    tint = SchoolGreenPrimary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Import Students from Excel",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreenDark
                    )
                    Text(
                        text = "Bulk import class roster via copy/paste or CSV",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
            ) {
                // 1. Target Class Category Selection
                Text(
                    text = "1. Select or Create Class Category:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SchoolGreenDark,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (existingClasses.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { isNewClassMode = false },
                            shape = RoundedCornerShape(8.dp),
                            color = if (!isNewClassMode) SchoolGreenLight else Color(0xFFF3F4F6),
                            border = BorderStroke(
                                1.dp,
                                if (!isNewClassMode) SchoolGreenPrimary else Color(0xFFE5E7EB)
                            )
                        ) {
                            Text(
                                text = "Existing Class",
                                fontSize = 12.sp,
                                fontWeight = if (!isNewClassMode) FontWeight.Bold else FontWeight.Medium,
                                color = if (!isNewClassMode) SchoolGreenDark else Color.Gray,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { isNewClassMode = true },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isNewClassMode) SchoolGreenLight else Color(0xFFF3F4F6),
                        border = BorderStroke(
                            1.dp,
                            if (isNewClassMode) SchoolGreenPrimary else Color(0xFFE5E7EB)
                        )
                    ) {
                        Text(
                            text = "+ Create New Class",
                            fontSize = 12.sp,
                            fontWeight = if (isNewClassMode) FontWeight.Bold else FontWeight.Medium,
                            color = if (isNewClassMode) SchoolGreenDark else Color.Gray,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (!isNewClassMode && existingClasses.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = isClassDropdownExpanded,
                        onExpandedChange = { isClassDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedExistingClass?.name ?: "Select Class",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isClassDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SchoolGreenDark,
                                unfocusedBorderColor = SchoolGreenPrimary
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = isClassDropdownExpanded,
                            onDismissRequest = { isClassDropdownExpanded = false }
                        ) {
                            existingClasses.forEach { schoolClass ->
                                DropdownMenuItem(
                                    text = { Text(schoolClass.name) },
                                    onClick = {
                                        selectedExistingClass = schoolClass
                                        isClassDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = newClassName,
                        onValueChange = {
                            newClassName = it
                            if (newGrade.isBlank()) {
                                newGrade = it.split("-").firstOrNull()?.trim() ?: it
                            }
                        },
                        label = { Text("Class Name (e.g. 10th - Science A)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SchoolGreenDark,
                            unfocusedBorderColor = SchoolGreenPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2. Excel Data Input Header with Paste and File buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "2. Excel / CSV Data:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreenDark
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = clipboard.primaryClip
                                if (clip != null && clip.itemCount > 0) {
                                    rawInputText = clip.getItemAt(0).text?.toString() ?: ""
                                }
                            },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, SchoolGreenPrimary)
                        ) {
                            Icon(imageVector = Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(14.dp), tint = SchoolGreenPrimary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Paste", fontSize = 11.sp, color = SchoolGreenPrimary)
                        }

                        OutlinedButton(
                            onClick = { filePickerLauncher.launch("*/*") },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, Color(0xFF6B7280))
                        ) {
                            Icon(imageVector = Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF374151))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("CSV File", fontSize = 11.sp, color = Color(0xFF374151))
                        }

                        TextButton(
                            onClick = { rawInputText = ExcelImportHelper.SAMPLE_EXCEL_DATA },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text("Sample", fontSize = 11.sp, color = SchoolGold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = rawInputText,
                    onValueChange = { rawInputText = it },
                    placeholder = {
                        Text(
                            "Columns format: RollNo [Tab] Name [Tab] FatherName [Tab] Phone\n\nExample:\n101  Muhammad Ali  Tariq Mahmood  03001234567\n102  Hamza Khan    Abdul Khan     03019876543",
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = Color.Gray
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SchoolGreenDark,
                        unfocusedBorderColor = SchoolGreenPrimary
                    ),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 3. Live Preview Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Preview (${validCount} Valid Students):",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (validCount > 0) StatusPresentColor else Color.Gray
                    )
                    if (parsedItems.isNotEmpty() && validCount < parsedItems.size) {
                        Text(
                            text = "${parsedItems.size - validCount} invalid skipped",
                            fontSize = 11.sp,
                            color = StatusAbsentColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (parsedItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .background(Color(0xFFF9FAF9), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No student rows detected yet. Paste rows or load sample.",
                            fontSize = 11.5.sp,
                            color = Color.Gray
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .background(Color(0xFFF9FAF9), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(8.dp))
                            .padding(4.dp)
                    ) {
                        itemsIndexed(parsedItems) { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (item.isValid) SchoolGreenLight else Color(0xFFFEE2E2),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "#${item.rollNo}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.isValid) SchoolGreenDark else StatusAbsentColor,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "s/o ${item.fatherName} • ${if (item.phone.isNotBlank()) item.phone else "No Phone"}",
                                        fontSize = 10.sp,
                                        color = Color.Gray,
                                        maxLines = 1
                                    )
                                }
                                if (item.isValid) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Valid",
                                        tint = StatusPresentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Invalid",
                                        tint = StatusAbsentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val targetClassName = if (isNewClassMode) newClassName.trim() else (selectedExistingClass?.name ?: "")
            val canImport = validCount > 0 && targetClassName.isNotBlank()

            Button(
                onClick = {
                    val grade = if (isNewClassMode) newGrade.ifBlank { targetClassName } else (selectedExistingClass?.grade ?: targetClassName)
                    val section = if (isNewClassMode) newSection.ifBlank { "General" } else (selectedExistingClass?.section ?: "General")
                    onImport(targetClassName, grade, section, parsedItems.filter { it.isValid })
                },
                enabled = canImport,
                colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary)
            ) {
                Text(
                    text = if (validCount > 0) "Import $validCount Students" else "Import Students"
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.Gray)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    )
}

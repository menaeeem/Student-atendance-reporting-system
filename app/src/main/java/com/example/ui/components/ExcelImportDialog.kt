package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.TableChart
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Student
import com.example.ui.theme.SchoolGreenDark
import com.example.ui.theme.SchoolGreenPrimary
import com.example.util.ExcelImportHelper
import com.example.util.ExcelImportResult

@Composable
fun ExcelImportDialog(
    targetClassId: Long,
    targetClassName: String,
    workspaceId: String,
    createdByUsername: String,
    existingRollNumbers: Set<String>,
    onImportConfirmed: (List<Student>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var parseResult by remember { mutableStateOf<ExcelImportResult?>(null) }
    var pastedText by remember { mutableStateOf("") }
    var showPastedInput by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val result = ExcelImportHelper.parseStudentFile(
                context = context,
                uri = uri,
                targetClassId = targetClassId,
                workspaceId = workspaceId,
                createdByUsername = createdByUsername,
                existingRollNumbers = existingRollNumbers
            )
            parseResult = result
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SchoolGreenPrimary.copy(alpha = 0.15f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.TableChart, contentDescription = null, tint = SchoolGreenDark)
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Import Student List", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = SchoolGreenDark)
                            Text("Target: $targetClassName", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action Bar: Pick Excel file / Paste CSV / Copy Template
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            filePicker.launch(arrayOf("text/*", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "*/*"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Select .xlsx / .csv", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Student Template", ExcelImportHelper.CSV_TEMPLATE))
                            Toast.makeText(context, "Template copied to clipboard!", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Template", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Toggle for quick manual paste
                OutlinedButton(
                    onClick = { showPastedInput = !showPastedInput },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (showPastedInput) "Hide Paste Box" else "Or Paste CSV / Excel Data Directly", fontSize = 12.sp)
                }

                if (showPastedInput) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = pastedText,
                        onValueChange = { pastedText = it },
                        label = { Text("Paste CSV rows here (Roll, Name, Father, Phone)") },
                        placeholder = { Text(ExcelImportHelper.CSV_TEMPLATE) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            if (pastedText.isNotBlank()) {
                                parseResult = ExcelImportHelper.parseCsvText(
                                    csvContent = pastedText,
                                    targetClassId = targetClassId,
                                    workspaceId = workspaceId,
                                    createdByUsername = createdByUsername,
                                    existingRollNumbers = existingRollNumbers
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Validate & Parse Pasted Rows", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Parse Results & Preview Section
                val result = parseResult
                if (result != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAF8),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            // Summary stats
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Valid: ${result.validStudents.size} students", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                if (result.duplicatesCount > 0) {
                                    Text("Duplicates: ${result.duplicatesCount}", color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (result.errors.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    color = Color(0xFFFEF2F2),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text("Issues found (${result.errors.size}):", color = Color(0xFFB91C1C), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        result.errors.take(3).forEach { err ->
                                            Text("• $err", color = Color(0xFF991B1B), fontSize = 10.sp)
                                        }
                                        if (result.errors.size > 3) {
                                            Text("... and ${result.errors.size - 3} more issues", color = Color(0xFF991B1B), fontSize = 10.sp)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Preview valid students to import:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(4.dp))

                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(result.validStudents) { student ->
                                    Card(
                                        shape = RoundedCornerShape(8.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = SchoolGreenPrimary.copy(alpha = 0.1f),
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(student.rollNo, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SchoolGreenDark)
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text(student.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                    Text("F: ${student.fatherName}", fontSize = 10.sp, color = Color.Gray)
                                                }
                                            }
                                            Text(student.parentPhone, fontSize = 11.sp, color = Color.DarkGray)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Commit button
                    Button(
                        onClick = {
                            if (result.validStudents.isNotEmpty()) {
                                onImportConfirmed(result.validStudents)
                                Toast.makeText(context, "Successfully imported ${result.validStudents.size} students!", Toast.LENGTH_LONG).show()
                                onDismiss()
                            } else {
                                Toast.makeText(context, "No valid students to import.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = result.validStudents.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Confirm & Import ${result.validStudents.size} Students ➜", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(Color(0xFFF9FAFB), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(48.dp), tint = Color.LightGray)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Select an Excel (.xlsx) or CSV file", fontWeight = FontWeight.Medium, color = Color.Gray, fontSize = 13.sp)
                            Text("Expected headers: RollNo, StudentName, FatherName, ParentPhone", fontSize = 11.sp, color = Color.LightGray)
                        }
                    }
                }
            }
        }
    }
}

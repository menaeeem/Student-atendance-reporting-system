package com.example.ui.students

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.ui.attendance.AttendanceViewModel
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolGreenDark
import com.example.ui.theme.SchoolGreenPrimary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.components.BulkImportDialog
import com.example.ui.theme.SchoolGoldLight
import com.example.ui.theme.SchoolGreenBorder
import com.example.ui.theme.SchoolGreenLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentsScreen(
    viewModel: AttendanceViewModel,
    onOpenFontSize: (() -> Unit)? = null,
    onOpenAbout: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val classes by viewModel.allClasses.collectAsStateWithLifecycle()
    val allStudents by viewModel.allStudents.collectAsStateWithLifecycle()
    val schoolProfile by viewModel.schoolProfile.collectAsStateWithLifecycle()

    var selectedClassId by remember { mutableStateOf<Long?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    var showAddStudentDialog by remember { mutableStateOf(false) }
    var showAddClassDialog by remember { mutableStateOf(false) }
    var showBulkImportDialog by remember { mutableStateOf(false) }
    var studentToEdit by remember { mutableStateOf<Student?>(null) }
    var studentToDelete by remember { mutableStateOf<Student?>(null) }

    // Filter students
    val filteredStudents = allStudents.filter { student ->
        (selectedClassId == null || student.classId == selectedClassId) &&
        (searchQuery.isBlank() ||
            student.name.contains(searchQuery, ignoreCase = true) ||
            student.rollNo.contains(searchQuery, ignoreCase = true) ||
            student.fatherName.contains(searchQuery, ignoreCase = true))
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
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar
            SurfaceHeader(
                title = "Student Directory",
                subtitle = schoolProfile.schoolName,
                logoUri = schoolProfile.logoUri,
                onAddClass = { showAddClassDialog = true },
                onBulkImport = { showBulkImportDialog = true },
                onAddStudent = { showAddStudentDialog = true }
            )

            if (classes.isEmpty()) {
                // Empty state when no classes exist yet
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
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
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.sars_logo),
                                contentDescription = "School Monogram",
                                modifier = Modifier.size(90.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Student Directory",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = SchoolGreenDark
                            )

                            Text(
                                text = "No classes added yet. You can bulk import students from an Excel sheet or add classes & students manually.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = { showBulkImportDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(imageVector = Icons.Default.UploadFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Import Class & Students from Excel", fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = { showAddClassDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SchoolGreenPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(imageVector = Icons.Default.School, contentDescription = null, tint = SchoolGreenPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create Class Manually", color = SchoolGreenPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                // Class Tabs
                ScrollableTabRow(
                    selectedTabIndex = if (selectedClassId == null) 0 else (classes.indexOfFirst { it.id == selectedClassId } + 1).coerceAtLeast(0),
                    edgePadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = selectedClassId == null,
                        onClick = { selectedClassId = null },
                        text = { Text("All (${allStudents.size})", fontWeight = FontWeight.SemiBold) }
                    )
                    classes.forEach { schoolClass ->
                        val count = allStudents.count { it.classId == schoolClass.id }
                        Tab(
                            selected = selectedClassId == schoolClass.id,
                            onClick = { selectedClassId = schoolClass.id },
                            text = { Text("${schoolClass.name} ($count)", fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }

                // Search Box
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by name, father name, or roll number...") },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )

                // Students List
                Box(modifier = Modifier.weight(1f)) {
                    if (filteredStudents.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (searchQuery.isNotEmpty()) "No students match your search" else "No students enrolled in this class yet",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 15.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { showAddStudentDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary)
                                ) {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Enroll Student Manually")
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredStudents, key = { it.id }) { student ->
                                val className = classes.find { it.id == student.classId }?.name ?: "Class"
                                StudentDirectoryCard(
                                    student = student,
                                    className = className,
                                    onEdit = { studentToEdit = student },
                                    onDelete = { studentToDelete = student }
                                )
                            }
                        }
                    }
                }
            }
        }

        // FAB to Add Student
        if (classes.isNotEmpty()) {
            FloatingActionButton(
                onClick = { showAddStudentDialog = true },
                containerColor = SchoolGreenPrimary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 64.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Student")
            }
        }
    }

    // Bulk Import Dialog
    if (showBulkImportDialog) {
        BulkImportDialog(
            existingClasses = classes,
            selectedClass = classes.find { it.id == selectedClassId } ?: classes.firstOrNull(),
            onImport = { className, grade, section, students ->
                viewModel.bulkImportClassWithStudents(
                    className = className,
                    grade = grade,
                    section = section,
                    students = students
                ) {
                    showBulkImportDialog = false
                }
            },
            onDismiss = { showBulkImportDialog = false }
        )
    }

    // Add Student Dialog
    if (showAddStudentDialog) {
        AddEditStudentDialog(
            classes = classes,
            initialClassId = selectedClassId ?: classes.firstOrNull()?.id ?: 1L,
            student = null,
            onDismiss = { showAddStudentDialog = false },
            onSave = { rollNo, name, fatherName, classId, phone ->
                viewModel.addStudent(rollNo, name, fatherName, classId, phone)
                showAddStudentDialog = false
            }
        )
    }

    // Edit Student Dialog
    studentToEdit?.let { student ->
        AddEditStudentDialog(
            classes = classes,
            initialClassId = student.classId,
            student = student,
            onDismiss = { studentToEdit = null },
            onSave = { rollNo, name, fatherName, classId, phone ->
                viewModel.updateStudent(
                    student.copy(
                        rollNo = rollNo,
                        name = name,
                        fatherName = fatherName,
                        classId = classId,
                        parentPhone = phone
                    )
                )
                studentToEdit = null
            }
        )
    }

    // Delete Confirmation
    studentToDelete?.let { student ->
        AlertDialog(
            onDismissRequest = { studentToDelete = null },
            title = { Text("Delete Student") },
            text = { Text("Are you sure you want to remove Roll #${student.rollNo} ${student.name} from the school records?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteStudent(student)
                        studentToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { studentToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Class Dialog
    if (showAddClassDialog) {
        AddClassDialog(
            onDismiss = { showAddClassDialog = false },
            onAdd = { name, grade, section ->
                viewModel.addClass(name, grade, section)
                showAddClassDialog = false
            }
        )
    }

    // Excel & CSV Student List Import Dialog
    if (showBulkImportDialog) {
        val targetClass = classes.firstOrNull { it.id == selectedClassId } ?: classes.firstOrNull()
        if (targetClass != null) {
            com.example.ui.components.ExcelImportDialog(
                targetClassId = targetClass.id,
                targetClassName = targetClass.name,
                workspaceId = targetClass.workspaceId,
                createdByUsername = targetClass.createdByUsername,
                existingRollNumbers = allStudents.filter { it.classId == targetClass.id }.map { it.rollNo }.toSet(),
                onImportConfirmed = { students ->
                    viewModel.importStudentsFromExcel(students, targetClass.name)
                    showBulkImportDialog = false
                },
                onDismiss = { showBulkImportDialog = false }
            )
        }
    }
}

@Composable
fun SurfaceHeader(
    title: String,
    subtitle: String,
    logoUri: String? = null,
    onAddClass: () -> Unit,
    onBulkImport: () -> Unit,
    onAddStudent: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.5.dp, Color(0xFF063319)),
                    shadowElevation = 1.dp,
                    modifier = Modifier.size(42.dp)
                ) {
                    if (!logoUri.isNullOrEmpty()) {
                        coil.compose.AsyncImage(
                            model = logoUri,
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
                                .padding(3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(text = title, fontSize = 16.5.sp, fontWeight = FontWeight.Bold, color = SchoolGreenDark)
                    Text(text = subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onBulkImport,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, SchoolGreenPrimary)
                ) {
                    Icon(imageVector = Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp), tint = SchoolGreenPrimary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Excel", fontSize = 11.5.sp, color = SchoolGreenPrimary, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onAddClass,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(imageVector = Icons.Default.School, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Class", fontSize = 11.5.sp)
                }
            }
        }
    }
}

@Composable
fun StudentDirectoryCard(
    student: Student,
    className: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Roll No Badge
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(SchoolGreenPrimary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = student.rollNo,
                    color = SchoolGreenPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "s/o ${student.fatherName} • $className",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = SchoolGold,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = student.parentPhone.ifEmpty { "No phone registered" },
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Edit & Delete
            IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditStudentDialog(
    classes: List<SchoolClass>,
    initialClassId: Long,
    student: Student?,
    onDismiss: () -> Unit,
    onSave: (rollNo: String, name: String, fatherName: String, classId: Long, phone: String) -> Unit
) {
    var rollNo by remember { mutableStateOf(student?.rollNo ?: "") }
    var name by remember { mutableStateOf(student?.name ?: "") }
    var fatherName by remember { mutableStateOf(student?.fatherName ?: "") }
    var selectedClassId by remember { mutableStateOf(student?.classId ?: initialClassId) }
    var phone by remember { mutableStateOf(student?.parentPhone ?: "") }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val isEdit = student != null

    val prominentFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SchoolGreenDark,
        unfocusedBorderColor = SchoolGreenPrimary,
        focusedLabelColor = SchoolGreenDark,
        unfocusedLabelColor = SchoolGreenDark,
        cursorColor = SchoolGreenPrimary,
        focusedContainerColor = Color(0xFFF7FAF7),
        unfocusedContainerColor = Color.White
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Student Details" else "Enroll New Student") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = rollNo,
                    onValueChange = { rollNo = it },
                    label = { Text("Roll Number *") },
                    placeholder = { Text("e.g. 109") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = prominentFieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Full Name *") },
                    placeholder = { Text("e.g. Ali Raza") },
                    singleLine = true,
                    colors = prominentFieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = fatherName,
                    onValueChange = { fatherName = it },
                    label = { Text("Father / Guardian Name *") },
                    placeholder = { Text("e.g. Muhammad Aslam") },
                    singleLine = true,
                    colors = prominentFieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Class Selector Dropdown
                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = it }
                ) {
                    val currentClassName = classes.find { it.id == selectedClassId }?.name ?: "Select Class"
                    OutlinedTextField(
                        value = currentClassName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Class / Section *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                        colors = prominentFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        classes.forEach { schoolClass ->
                            DropdownMenuItem(
                                text = { Text(schoolClass.name) },
                                onClick = {
                                    selectedClassId = schoolClass.id
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Parent Mobile (SMS / WhatsApp) *") },
                    placeholder = { Text("e.g. 03001234567") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = prominentFieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (rollNo.isNotBlank() && name.isNotBlank() && fatherName.isNotBlank()) {
                        onSave(rollNo, name, fatherName, selectedClassId, phone)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddClassDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, grade: String, section: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("") }

    val prominentFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SchoolGreenDark,
        unfocusedBorderColor = SchoolGreenPrimary,
        focusedLabelColor = SchoolGreenDark,
        unfocusedLabelColor = SchoolGreenDark,
        cursorColor = SchoolGreenPrimary,
        focusedContainerColor = Color(0xFFF7FAF7),
        unfocusedContainerColor = Color.White
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Class") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Class Display Name *") },
                    placeholder = { Text("e.g. 9th - Computer Science") },
                    singleLine = true,
                    colors = prominentFieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = grade,
                    onValueChange = { grade = it },
                    label = { Text("Grade *") },
                    placeholder = { Text("e.g. 9th") },
                    singleLine = true,
                    colors = prominentFieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = section,
                    onValueChange = { section = it },
                    label = { Text("Section / Group") },
                    placeholder = { Text("e.g. CS / General") },
                    singleLine = true,
                    colors = prominentFieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onAdd(name, grade.ifBlank { name }, section)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SchoolGreenPrimary)
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "classes")
data class SchoolClass(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,         // e.g. "10th - Science A"
    val grade: String,        // e.g. "10th"
    val section: String,      // e.g. "Science A"
    val workspaceId: String = "default_school",
    val createdByUsername: String = ""
)

@Entity(
    tableName = "students",
    foreignKeys = [
        ForeignKey(
            entity = SchoolClass::class,
            parentColumns = ["id"],
            childColumns = ["classId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("classId"), Index("rollNo")]
)
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rollNo: String,
    val name: String,
    val fatherName: String,
    val classId: Long,
    val parentPhone: String,
    val parentWhatsApp: String = "",
    val workspaceId: String = "default_school",
    val createdByUsername: String = ""
)

enum class AttendanceStatus {
    PRESENT,
    ABSENT,
    LEAVE,
    LATE
}

@Entity(
    tableName = "attendance_records",
    foreignKeys = [
        ForeignKey(
            entity = Student::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SchoolClass::class,
            parentColumns = ["id"],
            childColumns = ["classId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["studentId", "date"], unique = true),
        Index("classId"),
        Index("date")
    ]
)
data class AttendanceRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val classId: Long,
    val date: String,             // Format: "yyyy-MM-dd"
    val status: AttendanceStatus,
    val remarks: String = "",
    val notifiedParent: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class StudentWithAttendance(
    val student: Student,
    val attendance: AttendanceRecord?
)

data class DailyClassSummary(
    val totalStudents: Int,
    val presentCount: Int,
    val absentCount: Int,
    val leaveCount: Int,
    val lateCount: Int
) {
    val attendanceRate: Float
        get() = if (totalStudents > 0) ((presentCount + lateCount).toFloat() / totalStudents) * 100f else 0f
}

@Entity(
    tableName = "daily_attendance_logs",
    foreignKeys = [
        ForeignKey(
            entity = SchoolClass::class,
            parentColumns = ["id"],
            childColumns = ["classId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["classId", "date"], unique = true),
        Index("date"),
        Index("classId")
    ]
)
data class DailyAttendanceLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val classId: Long,
    val className: String,
    val date: String,                   // Format: "yyyy-MM-dd"
    val totalStudents: Int,
    val presentCount: Int,
    val absentCount: Int,
    val leaveCount: Int,
    val lateCount: Int,
    val attendanceRate: Float,
    val recordedBy: String = "IT Incharge / Class Teacher",
    val timestamp: Long = System.currentTimeMillis(),
    val remarks: String = ""
)

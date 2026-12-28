package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserRole(val code: String, val titleEn: String, val titleUr: String) {
    TEACHER("TEACHER", "Teacher / Class Incharge", "استاد / انچارج"),
    PRINCIPAL("PRINCIPAL", "Principal / Admin", "پرنسپل / ایڈمن"),
    PARENT("PARENT", "Parent", "والدین"),
    CONTROLLER("CONTROLLER", "Controller of Examination", "کنٹرولر امتحانات");

    companion object {
        fun fromString(role: String): UserRole {
            return entries.firstOrNull { it.name.equals(role, ignoreCase = true) || it.code.equals(role, ignoreCase = true) }
                ?: TEACHER
        }
    }
}

enum class AccountStatus {
    ACTIVE,
    PENDING,
    DISABLED
}

@Entity(tableName = "user_accounts")
data class UserAccount(
    @PrimaryKey val username: String,
    val fullName: String,
    val passwordHash: String = "",
    val salt: String = "",
    val role: UserRole,
    val schoolCode: String = "",
    val workspaceId: String = "",
    val isIndependent: Boolean = false,
    val status: AccountStatus = AccountStatus.ACTIVE,
    val failedAttempts: Int = 0,
    val lockUntilTimestamp: Long = 0L,
    val biometricEnabled: Boolean = false,
    val phoneNumber: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String, // e.g. "ADD_STUDENT", "EDIT_STUDENT", "DELETE_STUDENT", "IMPORT_EXCEL", "LOCK_ATTENDANCE", "UNLOCK_ATTENDANCE", "DISABLE_USER", "APPROVE_USER", "JOIN_SCHOOL", "LEAVE_SCHOOL"
    val performedBy: String,
    val userRole: String,
    val workspaceId: String,
    val target: String,
    val details: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "exam_locks")
data class ExamLockRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examName: String,
    val classId: Long,
    val className: String,
    val startDate: String,
    val endDate: String,
    val minPercentage: Float = 75.0f,
    val isLocked: Boolean = true,
    val lockedBy: String,
    val lockedAt: Long = System.currentTimeMillis(),
    val unlockedBy: String? = null,
    val unlockedAt: Long? = null
)

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    URDU("ur", "اردو")
}

data class MatchedParentStudent(
    val student: Student,
    val schoolClass: SchoolClass?,
    val teacherName: String,
    val schoolName: String
)

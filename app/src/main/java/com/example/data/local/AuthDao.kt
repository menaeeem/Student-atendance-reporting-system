package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AccountStatus
import com.example.data.model.AuditLogEntry
import com.example.data.model.ExamLockRecord
import com.example.data.model.UserAccount
import kotlinx.coroutines.flow.Flow

@Dao
interface AuthDao {

    // --- User Accounts ---
    @Query("SELECT * FROM user_accounts WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): UserAccount?

    @Query("SELECT * FROM user_accounts")
    suspend fun getAllUsersDirect(): List<UserAccount>

    @Query("SELECT * FROM user_accounts WHERE role = 'TEACHER' AND schoolCode = :schoolCode ORDER BY fullName ASC")
    fun getTeachersBySchool(schoolCode: String): Flow<List<UserAccount>>

    @Query("SELECT * FROM user_accounts WHERE role = 'TEACHER' ORDER BY fullName ASC")
    fun getAllTeachers(): Flow<List<UserAccount>>

    @Query("SELECT * FROM user_accounts WHERE status = 'PENDING' AND schoolCode = :schoolCode ORDER BY createdAt DESC")
    fun getPendingTeachersBySchool(schoolCode: String): Flow<List<UserAccount>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserAccount)

    @Update
    suspend fun updateUser(user: UserAccount)

    @Query("UPDATE user_accounts SET failedAttempts = :attempts, lockUntilTimestamp = :lockUntil WHERE username = :username")
    suspend fun updateFailedAttempts(username: String, attempts: Int, lockUntil: Long)

    @Query("UPDATE user_accounts SET status = :status WHERE username = :username")
    suspend fun updateUserStatus(username: String, status: AccountStatus)

    @Query("UPDATE user_accounts SET passwordHash = :hash, salt = :salt, failedAttempts = 0, lockUntilTimestamp = 0 WHERE username = :username")
    suspend fun resetPassword(username: String, hash: String, salt: String)

    @Query("UPDATE user_accounts SET biometricEnabled = :enabled WHERE username = :username")
    suspend fun setBiometricEnabled(username: String, enabled: Boolean)

    @Query("UPDATE user_accounts SET schoolCode = :schoolCode, workspaceId = :workspaceId, isIndependent = 0, status = 'PENDING' WHERE username = :username")
    suspend fun attachTeacherToSchool(username: String, schoolCode: String, workspaceId: String)

    @Query("UPDATE user_accounts SET schoolCode = '', workspaceId = :personalWorkspaceId, isIndependent = 1, status = 'ACTIVE' WHERE username = :username")
    suspend fun detachTeacherToIndependent(username: String, personalWorkspaceId: String)

    @Query("SELECT COUNT(*) FROM user_accounts WHERE role = 'PRINCIPAL'")
    suspend fun getPrincipalCount(): Int

    // --- Audit Logs ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntry): Long

    @Query("SELECT * FROM audit_logs WHERE workspaceId = :workspaceId ORDER BY timestamp DESC LIMIT 200")
    fun getAuditLogsByWorkspace(workspaceId: String): Flow<List<AuditLogEntry>>

    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 200")
    fun getAllAuditLogs(): Flow<List<AuditLogEntry>>

    // --- Exam Locks ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamLock(lock: ExamLockRecord): Long

    @Query("SELECT * FROM exam_locks WHERE classId = :classId AND isLocked = 1")
    fun getActiveExamLocksForClass(classId: Long): Flow<List<ExamLockRecord>>

    @Query("SELECT * FROM exam_locks ORDER BY lockedAt DESC")
    fun getAllExamLocks(): Flow<List<ExamLockRecord>>

    @Query("SELECT * FROM exam_locks WHERE classId = :classId AND isLocked = 1 AND startDate <= :date AND endDate >= :date LIMIT 1")
    suspend fun getLockForClassAndDate(classId: Long, date: String): ExamLockRecord?

    @Query("UPDATE exam_locks SET isLocked = 0, unlockedBy = :unlockedBy, unlockedAt = :unlockedAt WHERE id = :lockId")
    suspend fun unlockExam(lockId: Long, unlockedBy: String, unlockedAt: Long)
}

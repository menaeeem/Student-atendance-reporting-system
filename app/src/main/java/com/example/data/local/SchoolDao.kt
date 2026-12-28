package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.DailyAttendanceLog
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import kotlinx.coroutines.flow.Flow

@Dao
interface SchoolDao {

    // --- Classes ---
    @Query("SELECT * FROM classes ORDER BY name ASC")
    fun getAllClasses(): Flow<List<SchoolClass>>

    @Query("SELECT * FROM classes")
    suspend fun getAllClassesDirect(): List<SchoolClass>

    @Query("SELECT * FROM classes WHERE workspaceId = :workspaceId ORDER BY name ASC")
    fun getClassesByWorkspace(workspaceId: String): Flow<List<SchoolClass>>

    @Query("SELECT * FROM classes WHERE createdByUsername = :username ORDER BY name ASC")
    fun getClassesByTeacher(username: String): Flow<List<SchoolClass>>

    @Query("SELECT * FROM classes WHERE createdByUsername = :username OR workspaceId = :workspaceId ORDER BY name ASC")
    fun getClassesForTeacherInWorkspace(username: String, workspaceId: String): Flow<List<SchoolClass>>

    @Query("SELECT * FROM classes WHERE id = :classId LIMIT 1")
    suspend fun getClassById(classId: Long): SchoolClass?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClass(schoolClass: SchoolClass): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClasses(classes: List<SchoolClass>): List<Long>

    @Delete
    suspend fun deleteClass(schoolClass: SchoolClass)

    @Query("UPDATE classes SET workspaceId = :newWorkspaceId WHERE workspaceId = :oldWorkspaceId")
    suspend fun transferClassesWorkspace(oldWorkspaceId: String, newWorkspaceId: String)

    @Query("UPDATE students SET workspaceId = :newWorkspaceId WHERE workspaceId = :oldWorkspaceId")
    suspend fun transferStudentsWorkspace(oldWorkspaceId: String, newWorkspaceId: String)

    // --- Students ---
    @Query("SELECT * FROM students WHERE classId = :classId ORDER BY CAST(rollNo AS INTEGER) ASC, rollNo ASC")
    fun getStudentsByClass(classId: Long): Flow<List<Student>>

    @Query("SELECT * FROM students ORDER BY classId ASC, CAST(rollNo AS INTEGER) ASC, rollNo ASC")
    fun getAllStudents(): Flow<List<Student>>

    @Query("SELECT * FROM students")
    suspend fun getAllStudentsDirect(): List<Student>

    @Query("SELECT * FROM students WHERE workspaceId = :workspaceId ORDER BY classId ASC, CAST(rollNo AS INTEGER) ASC, rollNo ASC")
    fun getStudentsByWorkspace(workspaceId: String): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE createdByUsername = :username ORDER BY classId ASC, CAST(rollNo AS INTEGER) ASC, rollNo ASC")
    fun getStudentsByTeacher(username: String): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE parentPhone = :phone OR parentWhatsApp = :phone")
    suspend fun getStudentsByParentPhone(phone: String): List<Student>

    @Query("SELECT * FROM students WHERE (:workspaceId = '' OR workspaceId = :workspaceId) AND (name LIKE '%' || :query || '%' OR rollNo LIKE '%' || :query || '%') ORDER BY name ASC")
    fun searchStudents(query: String, workspaceId: String = ""): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE workspaceId = :workspaceId AND (name LIKE '%' || :query || '%' OR rollNo LIKE '%' || :query || '%') ORDER BY name ASC")
    fun searchStudentsByWorkspace(workspaceId: String, query: String): Flow<List<Student>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: Student): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(students: List<Student>): List<Long>

    @Update
    suspend fun updateStudent(student: Student)

    @Delete
    suspend fun deleteStudent(student: Student)

    @Query("SELECT COUNT(*) FROM students WHERE classId = :classId")
    suspend fun getStudentCountForClass(classId: Long): Int

    // --- Attendance Records ---
    @Query("SELECT * FROM attendance_records")
    suspend fun getAllAttendanceDirect(): List<AttendanceRecord>

    @Query("SELECT * FROM attendance_records WHERE classId = :classId AND date = :date")
    fun getAttendanceForClassAndDate(classId: Long, date: String): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance_records WHERE date = :date")
    fun getAllAttendanceForDate(date: String): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance_records WHERE studentId = :studentId ORDER BY date DESC")
    fun getAttendanceHistoryForStudent(studentId: Long): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance_records WHERE classId = :classId AND date = :date AND status = 'ABSENT'")
    suspend fun getAbsenteesForClassAndDate(classId: Long, date: String): List<AttendanceRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateAttendance(record: AttendanceRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateAttendanceList(records: List<AttendanceRecord>)

    @Query("UPDATE attendance_records SET notifiedParent = :notified WHERE studentId = :studentId AND date = :date")
    suspend fun updateNotificationStatus(studentId: Long, date: String, notified: Boolean)

    @Query("DELETE FROM attendance_records WHERE classId = :classId AND date = :date")
    suspend fun clearAttendanceForClassAndDate(classId: Long, date: String)

    @Query("SELECT DISTINCT date FROM attendance_records ORDER BY date DESC")
    fun getDistinctAttendanceDates(): Flow<List<String>>

    @Query("SELECT DISTINCT date FROM attendance_records WHERE classId = :classId ORDER BY date DESC")
    fun getDistinctDatesForClass(classId: Long): Flow<List<String>>

    @Query("SELECT * FROM attendance_records WHERE classId = :classId AND date >= :startDate AND date <= :endDate ORDER BY date DESC")
    fun getAttendanceForClassBetweenDates(classId: Long, startDate: String, endDate: String): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance_records WHERE date >= :startDate AND date <= :endDate ORDER BY date DESC")
    fun getAllAttendanceBetweenDates(startDate: String, endDate: String): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance_records WHERE studentId = :studentId AND date >= :startDate AND date <= :endDate ORDER BY date DESC")
    fun getAttendanceForStudentBetweenDates(studentId: Long, startDate: String, endDate: String): Flow<List<AttendanceRecord>>

    // --- Daily Attendance Logs ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateDailyLog(log: DailyAttendanceLog): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateDailyLogs(logs: List<DailyAttendanceLog>)

    @Query("SELECT * FROM daily_attendance_logs ORDER BY date DESC, className ASC")
    fun getAllDailyLogs(): Flow<List<DailyAttendanceLog>>

    @Query("SELECT * FROM daily_attendance_logs")
    suspend fun getAllDailyLogsDirect(): List<DailyAttendanceLog>

    @Query("SELECT d.* FROM daily_attendance_logs d INNER JOIN classes c ON d.classId = c.id WHERE c.workspaceId = :workspaceId ORDER BY d.date DESC, d.className ASC")
    fun getDailyLogsByWorkspace(workspaceId: String): Flow<List<DailyAttendanceLog>>

    @Query("SELECT a.* FROM attendance_records a INNER JOIN classes c ON a.classId = c.id WHERE c.workspaceId = :workspaceId AND a.date = :date")
    fun getAttendanceForWorkspaceAndDate(workspaceId: String, date: String): Flow<List<AttendanceRecord>>

    @Query("SELECT a.* FROM attendance_records a INNER JOIN classes c ON a.classId = c.id WHERE c.workspaceId = :workspaceId AND a.date >= :startDate AND a.date <= :endDate ORDER BY a.date DESC")
    fun getAttendanceForWorkspaceBetweenDates(workspaceId: String, startDate: String, endDate: String): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM daily_attendance_logs WHERE classId = :classId ORDER BY date DESC")
    fun getDailyLogsByClass(classId: Long): Flow<List<DailyAttendanceLog>>

    @Query("SELECT * FROM daily_attendance_logs WHERE date = :date ORDER BY className ASC")
    fun getDailyLogsByDate(date: String): Flow<List<DailyAttendanceLog>>

    @Query("SELECT * FROM daily_attendance_logs WHERE classId = :classId AND date = :date LIMIT 1")
    fun getDailyLogForClassAndDate(classId: Long, date: String): Flow<DailyAttendanceLog?>

    @Query("SELECT * FROM daily_attendance_logs WHERE classId = :classId AND date = :date LIMIT 1")
    suspend fun getDailyLogForClassAndDateDirect(classId: Long, date: String): DailyAttendanceLog?

    @Query("SELECT DISTINCT date FROM daily_attendance_logs ORDER BY date DESC")
    fun getDatesWithDailyLogs(): Flow<List<String>>

    @Query("DELETE FROM daily_attendance_logs WHERE classId = :classId AND date = :date")
    suspend fun deleteDailyLog(classId: Long, date: String)
}

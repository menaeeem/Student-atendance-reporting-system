package com.example.data.repository

import com.example.data.local.SchoolDao
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.DailyAttendanceLog
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SchoolRepository(private val schoolDao: SchoolDao) {

    val allClasses: Flow<List<SchoolClass>> = schoolDao.getAllClasses()
    val allStudents: Flow<List<Student>> = schoolDao.getAllStudents()
    val distinctDates: Flow<List<String>> = schoolDao.getDistinctAttendanceDates()
    val allDailyLogs: Flow<List<DailyAttendanceLog>> = schoolDao.getAllDailyLogs()
    val datesWithDailyLogs: Flow<List<String>> = schoolDao.getDatesWithDailyLogs()

    fun getStudentsByClass(classId: Long): Flow<List<Student>> {
        return schoolDao.getStudentsByClass(classId)
    }

    fun searchStudents(query: String, workspaceId: String = ""): Flow<List<Student>> {
        return if (workspaceId.isNotBlank()) {
            schoolDao.searchStudentsByWorkspace(workspaceId, query)
        } else {
            schoolDao.searchStudents(query)
        }
    }

    fun getDailyLogsByWorkspace(workspaceId: String): Flow<List<DailyAttendanceLog>> {
        return schoolDao.getDailyLogsByWorkspace(workspaceId)
    }

    fun getAttendanceForWorkspaceAndDate(workspaceId: String, date: String): Flow<List<AttendanceRecord>> {
        return schoolDao.getAttendanceForWorkspaceAndDate(workspaceId, date)
    }

    fun getAttendanceForWorkspaceBetweenDates(workspaceId: String, startDate: String, endDate: String): Flow<List<AttendanceRecord>> {
        return schoolDao.getAttendanceForWorkspaceBetweenDates(workspaceId, startDate, endDate)
    }

    fun getAttendanceForClassAndDate(classId: Long, date: String): Flow<List<AttendanceRecord>> {
        return schoolDao.getAttendanceForClassAndDate(classId, date)
    }

    fun getAllAttendanceForDate(date: String): Flow<List<AttendanceRecord>> {
        return schoolDao.getAllAttendanceForDate(date)
    }

    fun getAttendanceHistoryForStudent(studentId: Long): Flow<List<AttendanceRecord>> {
        return schoolDao.getAttendanceHistoryForStudent(studentId)
    }

    fun getDistinctDatesForClass(classId: Long): Flow<List<String>> {
        return schoolDao.getDistinctDatesForClass(classId)
    }

    fun getAttendanceForClassBetweenDates(classId: Long, startDate: String, endDate: String): Flow<List<AttendanceRecord>> {
        return schoolDao.getAttendanceForClassBetweenDates(classId, startDate, endDate)
    }

    fun getAllAttendanceBetweenDates(startDate: String, endDate: String): Flow<List<AttendanceRecord>> {
        return schoolDao.getAllAttendanceBetweenDates(startDate, endDate)
    }

    fun getAttendanceForStudentBetweenDates(studentId: Long, startDate: String, endDate: String): Flow<List<AttendanceRecord>> {
        return schoolDao.getAttendanceForStudentBetweenDates(studentId, startDate, endDate)
    }

    fun getDailyLogsByClass(classId: Long): Flow<List<DailyAttendanceLog>> {
        return schoolDao.getDailyLogsByClass(classId)
    }

    fun getDailyLogsByDate(date: String): Flow<List<DailyAttendanceLog>> {
        return schoolDao.getDailyLogsByDate(date)
    }

    fun getDailyLogForClassAndDate(classId: Long, date: String): Flow<DailyAttendanceLog?> {
        return schoolDao.getDailyLogForClassAndDate(classId, date)
    }

    suspend fun getDailyLogForClassAndDateDirect(classId: Long, date: String): DailyAttendanceLog? {
        return schoolDao.getDailyLogForClassAndDateDirect(classId, date)
    }

    suspend fun getAbsenteesForClassAndDate(classId: Long, date: String): List<AttendanceRecord> {
        return schoolDao.getAbsenteesForClassAndDate(classId, date)
    }

    suspend fun saveAttendanceRecord(record: AttendanceRecord): Long {
        return schoolDao.insertOrUpdateAttendance(record)
    }

    suspend fun saveAttendanceRecords(records: List<AttendanceRecord>) {
        schoolDao.insertOrUpdateAttendanceList(records)
    }

    suspend fun markParentNotified(studentId: Long, date: String) {
        schoolDao.updateNotificationStatus(studentId, date, true)
    }

    suspend fun clearAttendance(classId: Long, date: String) {
        schoolDao.clearAttendanceForClassAndDate(classId, date)
        schoolDao.deleteDailyLog(classId, date)
    }

    // Daily Attendance Log Operations
    suspend fun saveDailyAttendanceLog(log: DailyAttendanceLog): Long {
        return schoolDao.insertOrUpdateDailyLog(log)
    }

    suspend fun syncDailyAttendanceLog(
        classId: Long,
        className: String,
        date: String,
        recordedBy: String = "Class Incharge"
    ): DailyAttendanceLog {
        val students = schoolDao.getStudentsByClass(classId).firstOrNull() ?: emptyList()
        val records = schoolDao.getAttendanceForClassAndDate(classId, date).firstOrNull() ?: emptyList()
        val recordMap = records.associateBy { it.studentId }

        var present = 0
        var absent = 0
        var leave = 0
        var late = 0

        students.forEach { student ->
            when (recordMap[student.id]?.status) {
                AttendanceStatus.PRESENT -> present++
                AttendanceStatus.ABSENT -> absent++
                AttendanceStatus.LEAVE -> leave++
                AttendanceStatus.LATE -> late++
                null -> {}
            }
        }

        val total = students.size
        val rate = if (total > 0) ((present + late).toFloat() / total) * 100f else 0f

        val log = DailyAttendanceLog(
            classId = classId,
            className = className,
            date = date,
            totalStudents = total,
            presentCount = present,
            absentCount = absent,
            leaveCount = leave,
            lateCount = late,
            attendanceRate = rate,
            recordedBy = recordedBy,
            timestamp = System.currentTimeMillis()
        )
        schoolDao.insertOrUpdateDailyLog(log)
        return log
    }

    suspend fun deleteDailyLog(classId: Long, date: String) {
        schoolDao.deleteDailyLog(classId, date)
    }

    // Class Operations
    suspend fun addClass(schoolClass: SchoolClass): Long {
        return schoolDao.insertClass(schoolClass)
    }

    suspend fun deleteClass(schoolClass: SchoolClass) {
        schoolDao.deleteClass(schoolClass)
    }

    // Student Operations
    suspend fun addStudent(student: Student): Long {
        return schoolDao.insertStudent(student)
    }

    suspend fun addStudents(students: List<Student>): List<Long> {
        return schoolDao.insertStudents(students)
    }

    suspend fun updateStudent(student: Student) {
        schoolDao.updateStudent(student)
    }

    suspend fun deleteStudent(student: Student) {
        schoolDao.deleteStudent(student)
    }

    suspend fun seedInitialDataIfEmpty() {
        // By user requirement: By default no sample data in the app.
        // Database starts completely clean for user-created classes and students.
    }
}
